package com.shopflow.mobile.ui
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shopflow.mobile.data.*
import com.shopflow.mobile.domain.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import retrofit2.HttpException
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ShopViewModel @Inject constructor(private val repository:ShopRepository):ViewModel(){
    val session=repository.sessions.session
    val products=session.flatMapLatest{if(it==null)flowOf(emptyList())else repository.products(it.user.id)}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val outbox=session.flatMapLatest{if(it==null)flowOf(emptyList())else repository.outbox(it.user.id)}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    private val _history=MutableStateFlow<List<Movement>>(emptyList());val history=_history.asStateFlow()
    private val _busy=MutableStateFlow(false);val busy=_busy.asStateFlow()
    private val _message=MutableStateFlow<String?>(null);val message=_message.asStateFlow()
    init {viewModelScope.launch {session.collectLatest{ if(it!=null){repository.schedule(it.user.id);try{repository.refresh()}catch(e:CancellationException){throw e}catch(e:Exception){_message.value="Offline or unavailable. Showing cached stock."}}else{_history.value=emptyList()}}}}
    fun dismiss(){_message.value=null}
    private fun run(block:suspend ()->Unit){if(_busy.value)return;_busy.value=true;viewModelScope.launch{
        try{block()}catch(e:CancellationException){throw e}catch(e:Exception){_message.value=when(e){is HttpException->if(e.code()==401)"Sign in again or check credentials." else "Server request failed (${e.code()}).";is java.io.IOException->"Network unavailable. Check your connection.";else->e.message?:"Something went wrong."}}finally{_busy.value=false}
    }}
    fun login(email:String,password:String){run{repository.login(email,password)}}
    fun logout(){repository.logout()}
    fun refresh(){run{repository.refresh();session.value?.let{repository.schedule(it.user.id)};_message.value="Catalog refreshed"}}
    fun history(){run{_history.value=repository.movementHistory()}}
    fun adjust(p:Product,kind:Kind,units:Int,reason:String,done:()->Unit){run{repository.queue(p,kind,units,reason);_message.value="Adjustment queued for synchronization.";done()}}
    fun retry(){session.value?.let{repository.schedule(it.user.id);_message.value="Sync scheduled when connected."}}
    fun discard(id:String){run{repository.discardFailed(id);_message.value="Rejected adjustment discarded."}}
}
