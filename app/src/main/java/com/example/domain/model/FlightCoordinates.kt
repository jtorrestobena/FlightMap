package com.example.domain.model

data class FlightCoordinates(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double,
    val speedKmh: Double,
    val headingDegrees: Float,
    val progressPercent: Float,
    val remainingMinutes: Int
)
