package com.example.presentation.mvi

import com.example.domain.model.Flight
import com.example.domain.model.FlightStatus

sealed interface FlightIntent {
    object LoadFlights : FlightIntent
    object RefreshFlights : FlightIntent
    data class SearchQueryChanged(val query: String) : FlightIntent
    data class StatusFilterSelected(val status: FlightStatus?) : FlightIntent
    data class SelectFlight(val flight: Flight?) : FlightIntent
    data class ToggleFavorite(val flight: Flight) : FlightIntent
    data class SelectTab(val tab: NavigationTab) : FlightIntent
    object ClearError : FlightIntent
}
