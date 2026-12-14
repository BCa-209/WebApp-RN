package com.waoos.terrapuno.data.remote

import com.waoos.terrapuno.data.model.HealthResponse
import com.waoos.terrapuno.data.model.ModelInfoResponse
import com.waoos.terrapuno.data.model.PredictionResponse
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface TerraPunoApiService {

    @GET("health")
    suspend fun getHealth(): Response<HealthResponse>

    @GET("model/info")
    suspend fun getModelInfo(): Response<ModelInfoResponse>

    @Multipart
    @POST("predict")
    suspend fun predict(
        @Part file: MultipartBody.Part
    ): Response<PredictionResponse>
}
