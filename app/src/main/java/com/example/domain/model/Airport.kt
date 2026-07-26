package com.example.domain.model

data class Airport(
    val iataCode: String,
    val name: String,
    val city: String,
    val country: String,
    val terminal: String? = null,
    val gate: String? = null,
    val scheduledTime: String,
    val estimatedTime: String? = null,
    val actualTime: String? = null,
    val delayMinutes: Int = 0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)
