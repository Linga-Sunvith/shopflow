package com.shopflow.mobile.data
import android.content.Context
import androidx.room.withTransaction
import androidx.work.*
import com.shopflow.mobile.domain.*
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
@Singleton
class ShopRepository @Inject constructor(private val api:ShopApi,private val db:ShopDatabase,val sessions:SessionStore,@ApplicationContext private val context:Context) {
    private val cacheLock=Mutex()
    fun products(owner:String)=db.products().observe(owner).map { it.map(ProductEntity::domain) }
    fun outbox(owner:String)=db.outbox().observe(owner)
    private fun auth(s:Session)="Bearer ${s.token}"
    private fun active():Session=sessions.session.value?.takeIf{Instant.parse(it.expiresAt).isAfter(Instant.now())}?:throw IllegalStateException("Sign in to continue.")
    suspend fun login(email:String,password:String){
        val session=api.login(LoginRequest(email.trim(),password))
        sessions.save(session); schedule(session.user.id)
    }
    fun logout(){sessions.clear()}
    suspend fun refresh(){
        val session=active()
        try {
            cacheLock.withLock {
                val fresh=api.products(auth(session))
                db.withTransaction {
                    db.products().clear(session.user.id)
                    db.products().upsert(fresh.map{ProductEntity.from(session.user.id,it)})
                }
            }
        }catch(e:HttpException){if(e.code()==401)sessions.clear(session.token);throw e}
    }
    suspend fun movementHistory():List<Movement> {
        val session=active()
        return try {api.movements(auth(session))}catch(e:HttpException){if(e.code()==401)sessions.clear(session.token);throw e}
    }
    suspend fun queue(product:Product,kind:Kind,units:Int,reason:String){
        val session=active()
        val delta=StockRules.delta(kind,units)
        val now=System.currentTimeMillis()
        db.withTransaction {
            val current=db.products().get(session.user.id,product.id)?.domain()?:error("Product not cached. Refresh first.")
            val pending=db.outbox().pending(session.user.id).filter{it.productId==product.id}.sumOf{it.delta}
            StockRules.validate(current.copy(stockQuantity=current.stockQuantity+pending),delta,reason)
            db.outbox().insert(OutboxEntity(UUID.randomUUID().toString(),session.user.id,product.id,product.name,delta,kind.name,reason.trim(),now))
        }
        schedule(session.user.id)
    }
    suspend fun discardFailed(id:String){val s=active();db.outbox().discardFailed(id,s.user.id)}
    fun schedule(owner:String){
        val request=OneTimeWorkRequestBuilder<SyncWorker>().setInputData(workDataOf("owner" to owner))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,30,java.util.concurrent.TimeUnit.SECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork("stock-sync-"+owner,ExistingWorkPolicy.APPEND_OR_REPLACE,request)
    }
    // WorkManager may retry after process death. The unchanged operation UUID is the server's idempotency key.
    suspend fun sync(owner:String):Boolean {
        val session=sessions.session.value?:return true
        if(session.user.id!=owner)return true
        if(!Instant.parse(session.expiresAt).isAfter(Instant.now())){sessions.clear(session.token);return true}
        for(item in db.outbox().pending(owner)){
            if(sessions.session.value?.token!=session.token)return true
            try{
                cacheLock.withLock {
                    val result=api.adjust(auth(session),item.adjustment())
                    db.withTransaction {
                        val stored=db.products().get(owner,result.product.id)
                        if(stored==null||result.product.version>=stored.version)db.products().upsertOne(ProductEntity.from(owner,result.product))
                        db.outbox().remove(item.operationId,owner)
                    }
                }
            }catch(e:CancellationException){throw e}
            catch(e:HttpException){
                when(e.code()){
                    401->{sessions.clear(session.token);return true}
                    400,403,404,409,422->db.outbox().fail(item.operationId,owner,"Server rejected adjustment (HTTP ${e.code()}). Review stock before discarding.")
                    else->return false
                }
            }catch(e:java.io.IOException){return false}
        }
        return true
    }
}
