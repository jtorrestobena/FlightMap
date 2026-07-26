package com.example.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenSkyApiService {
    @GET("states/all")
    suspend fun getLiveStates(
        @Query("lamin") lamin: Double? = 28.0,
        @Query("lomin") lomin: Double? = -20.0,
        @Query("lamax") lamax: Double? = 60.0,
        @Query("lomax") lomax: Double? = 35.0
    ): Response<OpenSkyResponseDto>
}
