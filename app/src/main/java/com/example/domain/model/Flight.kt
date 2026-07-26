package com.example.domain.model

data class Flight(
    val flightIata: String,
    val flightIcao: String,
    val flightNumber: String,
    val airline: Airline,
    val departure: Airport,
    val arrival: Airport,
    val status: FlightStatus,
    val liveCoordinates: FlightCoordinates?,
    val aircraftModel: String?,
    val aircraftRegistration: String?,
    val baggageClaim: String? = null,
    val durationMinutes: Int,
    val isFavorite: Boolean = false
)
