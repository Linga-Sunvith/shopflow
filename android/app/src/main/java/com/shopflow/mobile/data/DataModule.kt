package com.shopflow.mobile.data
import android.content.Context
import androidx.room.Room
import com.shopflow.mobile.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
@Module @InstallIn(SingletonComponent::class)
object DataModule {
    @Provides @Singleton fun database(@ApplicationContext context:Context):ShopDatabase =
        Room.databaseBuilder(context,ShopDatabase::class.java,"shopflow.db").build()
    @Provides @Singleton fun api():ShopApi=
        Retrofit.Builder().baseUrl(BuildConfig.API_URL)
            .client(OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(25,TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create()).build().create(ShopApi::class.java)
}
