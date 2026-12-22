package com.shopflow.mobile.data
import androidx.room.*
import com.shopflow.mobile.domain.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName="products", primaryKeys=["ownerId","id"])
data class ProductEntity(val ownerId:String,val id:String,val sku:String,val name:String,val category:String,val price:Double,val stockQuantity:Int,val reorderLevel:Int,val active:Boolean,val version:Long,val updatedAt:String) {
    fun domain()=Product(id,sku,name,category,price,stockQuantity,reorderLevel,active,version,updatedAt)
    companion object { fun from(owner:String,p:Product)=ProductEntity(owner,p.id,p.sku,p.name,p.category,p.price,p.stockQuantity,p.reorderLevel,p.active,p.version,p.updatedAt) }
}
@Entity(tableName="outbox",indices=[Index(value=["ownerId","state","createdAt"])])
data class OutboxEntity(@PrimaryKey val operationId:String,val ownerId:String,val productId:String,val productName:String,val delta:Int,val kind:String,val reason:String,val createdAt:Long,val state:String="PENDING",val error:String?=null) {
    fun adjustment()=Adjustment(operationId,productId,delta,Kind.valueOf(kind),reason)
}
@Dao interface ProductDao {
    @Query("SELECT * FROM products WHERE ownerId=:owner ORDER BY name") fun observe(owner:String):Flow<List<ProductEntity>>
    @Query("SELECT * FROM products WHERE ownerId=:owner AND id=:id") suspend fun get(owner:String,id:String):ProductEntity?
    @Upsert suspend fun upsert(products:List<ProductEntity>)
    @Upsert suspend fun upsertOne(product:ProductEntity)
    @Query("DELETE FROM products WHERE ownerId=:owner") suspend fun clear(owner:String)
}
@Dao interface OutboxDao {
    @Query("SELECT * FROM outbox WHERE ownerId=:owner ORDER BY createdAt DESC") fun observe(owner:String):Flow<List<OutboxEntity>>
    @Query("SELECT * FROM outbox WHERE ownerId=:owner AND state='PENDING' ORDER BY createdAt ASC") suspend fun pending(owner:String):List<OutboxEntity>
    @Insert suspend fun insert(item:OutboxEntity)
    @Query("DELETE FROM outbox WHERE operationId=:id AND ownerId=:owner") suspend fun remove(id:String,owner:String)
    @Query("DELETE FROM outbox WHERE operationId=:id AND ownerId=:owner AND state='FAILED'") suspend fun discardFailed(id:String,owner:String)
    @Query("UPDATE outbox SET state='FAILED',error=:message WHERE operationId=:id AND ownerId=:owner") suspend fun fail(id:String,owner:String,message:String)
}
@Database(entities=[ProductEntity::class,OutboxEntity::class],version=1,exportSchema=true)
abstract class ShopDatabase:RoomDatabase(){abstract fun products():ProductDao;abstract fun outbox():OutboxDao}
