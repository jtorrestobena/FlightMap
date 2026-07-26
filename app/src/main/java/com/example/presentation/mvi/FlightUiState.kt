package com.example.presentation.mvi

import com.example.domain.model.Flight
import com.example.domain.model.FlightStatus

enum class NavigationTab(val title: String) {
    LIVE_FLIGHTS("Vuelos en Vivo"),
    RADAR_MAP("Radar AR"),
    FAVORITES("Guardados")
}

data class FlightUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val flights: List<Flight> = emptyList(),
    val filteredFlights: List<Flight> = emptyList(),
    val favorites: List<Flight> = emptyList(),
    val searchQuery: String = "",
    val selectedStatusFilter: FlightStatus? = null,
    val selectedFlight: Flight? = null,
    val activeTab: NavigationTab = NavigationTab.LIVE_FLIGHTS,
    val errorMessage: String? = null,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)
