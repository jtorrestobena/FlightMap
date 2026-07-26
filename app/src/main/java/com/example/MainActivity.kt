package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.BuildConfig
import com.example.data.local.AppDatabase
import com.example.data.remote.RetrofitClient
import com.example.data.repository.FavoriteRepositoryImpl
import com.example.data.repository.FlightRepositoryImpl
import com.example.domain.usecase.GetFavoritesUseCase
import com.example.domain.usecase.GetLiveFlightsUseCase
import com.example.domain.usecase.SearchFlightsUseCase
import com.example.domain.usecase.ToggleFavoriteUseCase
import com.example.presentation.ui.FlightTrackerApp
import com.example.presentation.viewmodel.FlightViewModel
import com.example.ui.theme.FlightTrackerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Database & Repositories (Clean Architecture Dependency Container)
        val database = AppDatabase.getDatabase(applicationContext)
        val favoriteDao = database.favoriteFlightDao()

        val flightApiService = try {
            RetrofitClient.flightApiService
        } catch (e: Exception) {
            null
        }

        // Secrets check or empty default
        val apiKey = try {
            BuildConfig::class.java.getField("AVIATIONSTACK_API_KEY").get(null) as? String
        } catch (e: Exception) {
            null
        }

        val flightRepository = FlightRepositoryImpl(flightApiService, apiKey)
        val favoriteRepository = FavoriteRepositoryImpl(favoriteDao)

        // Initialize Use Cases
        val getLiveFlightsUseCase = GetLiveFlightsUseCase(flightRepository)
        val searchFlightsUseCase = SearchFlightsUseCase(flightRepository)
        val toggleFavoriteUseCase = ToggleFavoriteUseCase(favoriteRepository)
        val getFavoritesUseCase = GetFavoritesUseCase(favoriteRepository)

        // Instantiate MVI ViewModel with Factory
        val viewModelFactory = FlightViewModel.Factory(
            getLiveFlightsUseCase = getLiveFlightsUseCase,
            searchFlightsUseCase = searchFlightsUseCase,
            toggleFavoriteUseCase = toggleFavoriteUseCase,
            getFavoritesUseCase = getFavoritesUseCase
        )

        val viewModel: FlightViewModel by viewModels { viewModelFactory }

        setContent {
            FlightTrackerTheme {
                FlightTrackerApp(viewModel = viewModel)
            }
        }
    }
}
