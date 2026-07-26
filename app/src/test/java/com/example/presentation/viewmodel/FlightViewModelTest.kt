package com.example.presentation.viewmodel

import app.cash.turbine.test
import com.example.domain.model.Airline
import com.example.domain.model.Airport
import com.example.domain.model.Flight
import com.example.domain.model.FlightStatus
import com.example.domain.usecase.GetFavoritesUseCase
import com.example.domain.usecase.GetLiveFlightsUseCase
import com.example.domain.usecase.SearchFlightsUseCase
import com.example.domain.usecase.ToggleFavoriteUseCase
import com.example.presentation.mvi.FlightIntent
import com.example.presentation.mvi.FlightUiEffect
import com.example.presentation.mvi.NavigationTab
import com.example.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FlightViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getLiveFlightsUseCase: GetLiveFlightsUseCase = mockk()
    private val searchFlightsUseCase: SearchFlightsUseCase = mockk()
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase = mockk()
    private val getFavoritesUseCase: GetFavoritesUseCase = mockk()

    private val sampleFlight = Flight(
        flightIata = "IB3166",
        flightIcao = "IBE3166",
        flightNumber = "3166",
        airline = Airline("Iberia", "IB", "IBE"),
        departure = Airport("MAD", "Madrid Barajas", "Madrid", "España", scheduledTime = "14:30"),
        arrival = Airport("LHR", "Heathrow", "Londres", "Reino Unido", scheduledTime = "15:50"),
        status = FlightStatus.ACTIVE,
        liveCoordinates = null,
        aircraftModel = "A321 Neo",
        aircraftRegistration = "EC-NJU",
        durationMinutes = 140
    )

    @Before
    fun setUp() {
        coEvery { getFavoritesUseCase() } returns flowOf(emptyList())
        coEvery { getLiveFlightsUseCase() } returns flowOf(listOf(sampleFlight))
        coEvery { searchFlightsUseCase(any(), any()) } returns listOf(sampleFlight)
    }

    @Test
    fun `initialization loads flights sequentially and updates state`() = runTest {
        val viewModel = FlightViewModel(
            getLiveFlightsUseCase,
            searchFlightsUseCase,
            toggleFavoriteUseCase,
            getFavoritesUseCase
        )

        viewModel.uiState.test {
            val initialState = awaitItem()
            // Validate flight state is updated with loaded mock items
            assertEquals(1, initialState.flights.size)
            assertEquals("IB3166", initialState.flights.first().flightIata)
            assertFalse(initialState.isLoading)
        }
    }

    @Test
    fun `processIntent SearchQueryChanged updates searchQuery state immutably`() = runTest {
        val viewModel = FlightViewModel(
            getLiveFlightsUseCase,
            searchFlightsUseCase,
            toggleFavoriteUseCase,
            getFavoritesUseCase
        )

        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals("", initial.searchQuery)

            viewModel.processIntent(FlightIntent.SearchQueryChanged("Iberia"))

            val updated = awaitItem()
            assertEquals("Iberia", updated.searchQuery)
            assertEquals(1, updated.filteredFlights.size)
        }
    }

    @Test
    fun `processIntent SelectTab updates active tab`() = runTest {
        val viewModel = FlightViewModel(
            getLiveFlightsUseCase,
            searchFlightsUseCase,
            toggleFavoriteUseCase,
            getFavoritesUseCase
        )

        viewModel.uiState.test {
            awaitItem() // initial

            viewModel.processIntent(FlightIntent.SelectTab(NavigationTab.FAVORITES))

            val updated = awaitItem()
            assertEquals(NavigationTab.FAVORITES, updated.activeTab)
        }
    }

    @Test
    fun `when repository emits error on refresh, effect emits ShowSnackbar`() = runTest {
        coEvery { getLiveFlightsUseCase() } returns flow { throw Exception("Error de conexión con radar") }

        val viewModel = FlightViewModel(
            getLiveFlightsUseCase,
            searchFlightsUseCase,
            toggleFavoriteUseCase,
            getFavoritesUseCase
        )

        viewModel.effect.test {
            val effect = awaitItem()
            assertTrue(effect is FlightUiEffect.ShowSnackbar)
            assertTrue((effect as FlightUiEffect.ShowSnackbar).message.contains("Error de conexión con radar"))
        }
    }

    @Test
    fun `processIntent ToggleFavorite invokes usecase`() = runTest {
        coEvery { toggleFavoriteUseCase(sampleFlight) } returns true

        val viewModel = FlightViewModel(
            getLiveFlightsUseCase,
            searchFlightsUseCase,
            toggleFavoriteUseCase,
            getFavoritesUseCase
        )

        viewModel.processIntent(FlightIntent.ToggleFavorite(sampleFlight))

        coVerify { toggleFavoriteUseCase(sampleFlight) }
    }
}
