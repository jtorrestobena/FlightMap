package com.example.domain.repository

import com.example.domain.model.Flight
import com.example.domain.model.FlightStatus
import kotlinx.coroutines.flow.Flow

interface FlightRepository {
    fun getLiveFlightsStream(): Flow<List<Flight>>
    suspend fun refreshLiveFlights(): Result<List<Flight>>
    suspend fun searchFlights(query: String, statusFilter: FlightStatus?): List<Flight>
    suspend fun getFlightByIata(flightIata: String): Flight?
}
