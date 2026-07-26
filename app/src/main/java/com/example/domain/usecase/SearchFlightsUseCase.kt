package com.example.domain.usecase

import com.example.domain.model.Flight
import com.example.domain.model.FlightStatus
import com.example.domain.repository.FlightRepository

class SearchFlightsUseCase(
    private val flightRepository: FlightRepository
) {
    suspend operator fun invoke(query: String, statusFilter: FlightStatus? = null): List<Flight> {
        return flightRepository.searchFlights(query, statusFilter)
    }
}
