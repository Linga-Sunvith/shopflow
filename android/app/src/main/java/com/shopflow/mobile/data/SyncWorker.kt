package com.shopflow.mobile.data
import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
@HiltWorker
class SyncWorker @AssistedInject constructor(@Assisted context:Context,@Assisted parameters:WorkerParameters,private val repo:ShopRepository):CoroutineWorker(context,parameters){
    override suspend fun doWork():Result{
        val owner=inputData.getString("owner")?:return Result.failure()
        return if(repo.sync(owner))Result.success() else Result.retry()
    }
}
