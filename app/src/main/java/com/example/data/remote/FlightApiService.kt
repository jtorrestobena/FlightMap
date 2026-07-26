package com.example.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface FlightApiService {
    @GET("v1/flights")
    suspend fun getRealtimeFlights(
        @Query("access_key") accessKey: String,
        @Query("flight_status") flightStatus: String? = null,
        @Query("limit") limit: Int = 50
    ): Response<AviationStackResponseDto>

    @GET("v1/flights")
    suspend fun searchFlightByIata(
        @Query("access_key") accessKey: String,
        @Query("flight_iata") flightIata: String
    ): Response<AviationStackResponseDto>
}
