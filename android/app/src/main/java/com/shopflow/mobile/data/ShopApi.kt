package com.shopflow.mobile.data
import com.shopflow.mobile.domain.*
import retrofit2.http.*
interface ShopApi {
    @POST("api/v1/auth/login") suspend fun login(@Body request: LoginRequest): Session
    @GET("api/v1/products") suspend fun products(@Header("Authorization") auth: String): List<Product>
    @POST("api/v1/inventory/adjustments") suspend fun adjust(@Header("Authorization") auth: String,@Body request: Adjustment): AdjustmentResult
    @GET("api/v1/inventory/movements") suspend fun movements(@Header("Authorization") auth: String,@Query("page") page: Int=0,@Query("size") size:Int=30): List<Movement>
}
