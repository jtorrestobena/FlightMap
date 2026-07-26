package com.example.domain.usecase

import com.example.domain.model.Flight
import com.example.domain.repository.FlightRepository
import kotlinx.coroutines.flow.Flow

class GetLiveFlightsUseCase(
    private val flightRepository: FlightRepository
) {
    operator fun invoke(): Flow<List<Flight>> {
        return flightRepository.getLiveFlightsStream()
    }

    suspend fun refresh(): Result<List<Flight>> {
        return flightRepository.refreshLiveFlights()
    }
}
