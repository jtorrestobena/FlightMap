package com.example.presentation.mvi

sealed interface FlightUiEffect {
    data class ShowSnackbar(val message: String) : FlightUiEffect
    data class FlightSelected(val flightIata: String) : FlightUiEffect
}
