package com.example.presentation.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.example.domain.model.Airline
import com.example.domain.model.Airport
import com.example.domain.model.Flight
import com.example.domain.model.FlightStatus
import com.example.domain.usecase.GetFavoritesUseCase
import com.example.domain.usecase.GetLiveFlightsUseCase
import com.example.domain.usecase.SearchFlightsUseCase
import com.example.domain.usecase.ToggleFavoriteUseCase
import com.example.presentation.viewmodel.FlightViewModel
import com.example.ui.theme.FlightTrackerTheme
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FlightTrackerUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val getLiveFlightsUseCase: GetLiveFlightsUseCase = mockk()
    private val searchFlightsUseCase: SearchFlightsUseCase = mockk()
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase = mockk()
    private val getFavoritesUseCase: GetFavoritesUseCase = mockk()

    private val flightMADtoLHR = Flight(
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

    private val flightFRAtoSFO = Flight(
        flightIata = "LH450",
        flightIcao = "DLH450",
        flightNumber = "450",
        airline = Airline("Lufthansa", "LH", "DLH"),
        departure = Airport("FRA", "Frankfurt", "Frankfurt", "Alemania", scheduledTime = "10:20"),
        arrival = Airport("SFO", "San Francisco Intl", "San Francisco", "EE. UU.", scheduledTime = "13:35"),
        status = FlightStatus.ACTIVE,
        liveCoordinates = null,
        aircraftModel = "B747-8",
        aircraftRegistration = "D-ABYA",
        durationMinutes = 675
    )

    @Before
    fun setUp() {
        coEvery { getFavoritesUseCase() } returns flowOf(emptyList())
        coEvery { getLiveFlightsUseCase() } returns flowOf(listOf(flightMADtoLHR, flightFRAtoSFO))
        coEvery { searchFlightsUseCase(any(), any()) } answers { firstArg<String>().let { query ->
            val all = listOf(flightMADtoLHR, flightFRAtoSFO)
            if (query.isBlank()) all else all.filter { it.airline.name.contains(query, ignoreCase = true) || it.flightIata.contains(query, ignoreCase = true) }
        } }
    }

    @Test
    fun flightTrackerApp_rendersFlightCardsWithAirportCodesAndAirlineNames() {
        val viewModel = FlightViewModel(
            getLiveFlightsUseCase,
            searchFlightsUseCase,
            toggleFavoriteUseCase,
            getFavoritesUseCase
        )

        composeTestRule.setContent {
            FlightTrackerTheme {
                FlightTrackerApp(viewModel = viewModel)
            }
        }

        composeTestRule.waitForIdle()

        // Verify airline and flight codes
        composeTestRule.onNodeWithText("IBERIA • IB3166", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("LUFTHANSA • LH450", substring = true).assertIsDisplayed()

        // Verify airport codes
        composeTestRule.onNodeWithText("MAD").assertIsDisplayed()
        composeTestRule.onNodeWithText("LHR").assertIsDisplayed()
        composeTestRule.onNodeWithText("FRA").assertIsDisplayed()
        composeTestRule.onNodeWithText("SFO").assertIsDisplayed()
    }

    @Test
    fun flightTrackerApp_searchInputFiltersFlightList() {
        val viewModel = FlightViewModel(
            getLiveFlightsUseCase,
            searchFlightsUseCase,
            toggleFavoriteUseCase,
            getFavoritesUseCase
        )

        composeTestRule.setContent {
            FlightTrackerTheme {
                FlightTrackerApp(viewModel = viewModel)
            }
        }

        composeTestRule.waitForIdle()

        // Perform text input on search bar
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Lufthansa")

        composeTestRule.waitForIdle()

        // Lufthansa flight should be visible, Iberia flight should be filtered out
        composeTestRule.onNodeWithText("LUFTHANSA • LH450", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("IBERIA • IB3166").assertDoesNotExist()
    }
}
