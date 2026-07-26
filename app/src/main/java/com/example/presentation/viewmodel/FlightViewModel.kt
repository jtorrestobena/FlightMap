package com.example.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Flight
import com.example.domain.usecase.GetFavoritesUseCase
import com.example.domain.usecase.GetLiveFlightsUseCase
import com.example.domain.usecase.SearchFlightsUseCase
import com.example.domain.usecase.ToggleFavoriteUseCase
import com.example.presentation.mvi.FlightIntent
import com.example.presentation.mvi.FlightUiEffect
import com.example.presentation.mvi.FlightUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FlightViewModel(
    private val getLiveFlightsUseCase: GetLiveFlightsUseCase,
    private val searchFlightsUseCase: SearchFlightsUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val getFavoritesUseCase: GetFavoritesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlightUiState())
    val uiState: StateFlow<FlightUiState> = _uiState.asStateFlow()

    private val _effect = Channel<FlightUiEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    init {
        processIntent(FlightIntent.LoadFlights)
        observeFavorites()
    }

    fun processIntent(intent: FlightIntent) {
        viewModelScope.launch {
            try {
                when (intent) {
                    is FlightIntent.LoadFlights -> handleLoadFlights()
                    is FlightIntent.RefreshFlights -> handleRefreshFlights()
                    is FlightIntent.SearchQueryChanged -> handleSearchQuery(intent.query)
                    is FlightIntent.StatusFilterSelected -> handleStatusFilter(intent.status)
                    is FlightIntent.SelectFlight -> handleSelectFlight(intent.flight)
                    is FlightIntent.ToggleFavorite -> handleToggleFavorite(intent.flight)
                    is FlightIntent.SelectTab -> handleSelectTab(intent.tab)
                    is FlightIntent.ClearError -> _uiState.update { it.copy(errorMessage = null) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = e.localizedMessage ?: "Error inesperado de red") }
                _effect.send(FlightUiEffect.ShowSnackbar("Error: ${e.localizedMessage ?: "Consulte su conexión"}"))
            }
        }
    }

    private fun handleLoadFlights() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            getLiveFlightsUseCase().collect { rawFlights ->
                val favMap = _uiState.value.favorites.associateBy { it.flightIata }
                val updatedFlights = rawFlights.map { flight ->
                    flight.copy(isFavorite = favMap.containsKey(flight.flightIata))
                }

                _uiState.update { currentState ->
                    val filtered = applyFilterAndSearch(
                        flights = updatedFlights,
                        query = currentState.searchQuery,
                        statusFilter = currentState.selectedStatusFilter
                    )
                    currentState.copy(
                        isLoading = false,
                        flights = updatedFlights,
                        filteredFlights = filtered,
                        lastUpdatedTimestamp = System.currentTimeMillis()
                    )
                }
            }
        }
    }

    private fun handleRefreshFlights() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val result = getLiveFlightsUseCase.refresh()
            _uiState.update { it.copy(isRefreshing = false) }

            result.fold(
                onSuccess = {
                    _effect.send(FlightUiEffect.ShowSnackbar("Vuelos actualizados en tiempo real"))
                },
                onFailure = { error ->
                    _effect.send(FlightUiEffect.ShowSnackbar("Error al actualizar: ${error.localizedMessage}"))
                }
            )
        }
    }

    private fun handleSearchQuery(query: String) {
        viewModelScope.launch {
            val filtered = searchFlightsUseCase(query, _uiState.value.selectedStatusFilter)
            _uiState.update { currentState ->
                currentState.copy(searchQuery = query, filteredFlights = filtered)
            }
        }
    }

    private fun handleStatusFilter(status: com.example.domain.model.FlightStatus?) {
        viewModelScope.launch {
            val newFilter = if (_uiState.value.selectedStatusFilter == status) null else status
            val filtered = searchFlightsUseCase(_uiState.value.searchQuery, newFilter)
            _uiState.update { currentState ->
                currentState.copy(selectedStatusFilter = newFilter, filteredFlights = filtered)
            }
        }
    }

    private fun handleSelectFlight(flight: Flight?) {
        _uiState.update { it.copy(selectedFlight = flight) }
        flight?.let {
            viewModelScope.launch {
                _effect.send(FlightUiEffect.FlightSelected(it.flightIata))
            }
        }
    }

    private fun handleToggleFavorite(flight: Flight) {
        viewModelScope.launch {
            val isNowFavorite = toggleFavoriteUseCase(flight)
            val msg = if (isNowFavorite) "Vuelo ${flight.flightIata} añadido a favoritos" else "Vuelo ${flight.flightIata} eliminado de favoritos"
            _effect.send(FlightUiEffect.ShowSnackbar(msg))
        }
    }

    private fun handleSelectTab(tab: com.example.presentation.mvi.NavigationTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            getFavoritesUseCase().collect { favList ->
                val favMap = favList.associateBy { it.flightIata }
                _uiState.update { currentState ->
                    val updatedFlights = currentState.flights.map { flight ->
                        flight.copy(isFavorite = favMap.containsKey(flight.flightIata))
                    }
                    val updatedFiltered = currentState.filteredFlights.map { flight ->
                        flight.copy(isFavorite = favMap.containsKey(flight.flightIata))
                    }
                    val updatedSelected = currentState.selectedFlight?.let {
                        it.copy(isFavorite = favMap.containsKey(it.flightIata))
                    }

                    currentState.copy(
                        favorites = favList,
                        flights = updatedFlights,
                        filteredFlights = updatedFiltered,
                        selectedFlight = updatedSelected
                    )
                }
            }
        }
    }

    private fun applyFilterAndSearch(
        flights: List<Flight>,
        query: String,
        statusFilter: com.example.domain.model.FlightStatus?
    ): List<Flight> {
        val normalizedQuery = query.normalizeForSearch()
        val compactQuery = normalizedQuery.replace(" ", "").replace("-", "")

        val aliases = getCityAliases(normalizedQuery)

        fun String.containsQueryOrAlias(): Boolean {
            val norm = this.normalizeForSearch()
            if (norm.contains(normalizedQuery)) return true
            return aliases.any { alias -> norm.contains(alias) }
        }

        return flights.filter { flight ->
            val matchesQuery = normalizedQuery.isBlank() ||
                    flight.flightIata.normalizeForSearch().contains(normalizedQuery) ||
                    flight.flightIata.replace("-", "").replace(" ", "").lowercase().contains(compactQuery) ||
                    flight.flightIcao.normalizeForSearch().contains(normalizedQuery) ||
                    flight.flightNumber.normalizeForSearch().contains(normalizedQuery) ||
                    flight.airline.name.containsQueryOrAlias() ||
                    flight.airline.iataCode.normalizeForSearch().contains(normalizedQuery) ||
                    flight.airline.icaoCode.normalizeForSearch().contains(normalizedQuery) ||
                    flight.departure.city.containsQueryOrAlias() ||
                    flight.departure.name.containsQueryOrAlias() ||
                    flight.departure.country.containsQueryOrAlias() ||
                    flight.departure.iataCode.normalizeForSearch().contains(normalizedQuery) ||
                    flight.arrival.city.containsQueryOrAlias() ||
                    flight.arrival.name.containsQueryOrAlias() ||
                    flight.arrival.country.containsQueryOrAlias() ||
                    flight.arrival.iataCode.normalizeForSearch().contains(normalizedQuery) ||
                    (flight.aircraftModel?.containsQueryOrAlias() == true) ||
                    flight.status.displayName.containsQueryOrAlias()

            val matchesStatus = statusFilter == null || flight.status == statusFilter
            matchesQuery && matchesStatus
        }
    }

    private fun getCityAliases(query: String): List<String> {
        val q = query.lowercase().trim()
        val set = mutableSetOf(q)
        when {
            q.contains("londres") || q.contains("london") -> { set.add("londres"); set.add("london"); set.add("lhr"); set.add("lgw") }
            q.contains("madrid") -> { set.add("madrid"); set.add("mad"); set.add("barajas") }
            q.contains("barcelona") -> { set.add("barcelona"); set.add("bcn"); set.add("el prat") }
            q.contains("sevilla") || q.contains("seville") -> { set.add("sevilla"); set.add("seville"); set.add("svq") }
            q.contains("valencia") -> { set.add("valencia"); set.add("vlc") }
            q.contains("malaga") || q.contains("málaga") -> { set.add("malaga"); set.add("málaga"); set.add("agp") }
            q.contains("bilbao") -> { set.add("bilbao"); set.add("bio") }
            q.contains("palma") || q.contains("mallorca") -> { set.add("palma"); set.add("pmi") }
            q.contains("roma") || q.contains("rome") -> { set.add("roma"); set.add("rome"); set.add("fco") }
            q.contains("paris") || q.contains("parís") -> { set.add("paris"); set.add("parís"); set.add("cdg"); set.add("ory") }
            q.contains("nueva york") || q.contains("new york") -> { set.add("nueva york"); set.add("new york"); set.add("jfk") }
            q.contains("tokio") || q.contains("tokyo") -> { set.add("tokio"); set.add("tokyo"); set.add("hnd"); set.add("nrt") }
            q.contains("munich") || q.contains("múnich") -> { set.add("munich"); set.add("múnich"); set.add("muc") }
            q.contains("milan") || q.contains("milán") -> { set.add("milan"); set.add("milán"); set.add("mxp") }
            q.contains("venecia") || q.contains("venice") -> { set.add("venecia"); set.add("venice"); set.add("vce") }
            q.contains("bogota") || q.contains("bogotá") -> { set.add("bogota"); set.add("bogotá"); set.add("bog") }
            q.contains("mexico") || q.contains("méxico") -> { set.add("mexico"); set.add("méxico"); set.add("mex") }
            q.contains("cancun") || q.contains("cancún") -> { set.add("cancun"); set.add("cancún"); set.add("cun") }
            q.contains("lisboa") || q.contains("lisbon") -> { set.add("lisboa"); set.add("lisbon"); set.add("lis") }
            q.contains("dubai") || q.contains("dubái") -> { set.add("dubai"); set.add("dubái"); set.add("dxb") }
            q.contains("berlin") || q.contains("berlín") -> { set.add("berlin"); set.add("berlín"); set.add("ber") }
            q.contains("amsterdam") || q.contains("ámsterdam") -> { set.add("amsterdam"); set.add("ámsterdam"); set.add("ams") }
        }
        return set.toList()
    }

    private fun String.normalizeForSearch(): String {
        val normalized = java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").lowercase().trim()
    }

    class Factory(
        private val getLiveFlightsUseCase: GetLiveFlightsUseCase,
        private val searchFlightsUseCase: SearchFlightsUseCase,
        private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
        private val getFavoritesUseCase: GetFavoritesUseCase
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(FlightViewModel::class.java)) {
                return FlightViewModel(
                    getLiveFlightsUseCase,
                    searchFlightsUseCase,
                    toggleFavoriteUseCase,
                    getFavoritesUseCase
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
