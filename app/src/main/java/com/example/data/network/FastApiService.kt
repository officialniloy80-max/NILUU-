package com.example.data.network

import com.example.data.model.HealthResponse
import com.example.data.model.IncomingRoundPayload
import com.example.data.model.RoundSubmitRequest
import com.example.data.model.RoundsListResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface FastApiService {
    @GET("api/v1/health")
    suspend fun getHealth(): HealthResponse

    @GET("api/v1/rounds")
    suspend fun getRounds(@Query("limit") limit: Int = 100): RoundsListResponse

    @POST("api/v1/rounds")
    suspend fun submitRound(@Body request: RoundSubmitRequest): IncomingRoundPayload
}
