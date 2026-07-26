package com.example.domain.model

data class Airline(
    val name: String,
    val iataCode: String,
    val icaoCode: String,
    val logoUrl: String? = null
)
