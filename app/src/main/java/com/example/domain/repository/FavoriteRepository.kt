package com.example.domain.repository

import com.example.domain.model.Flight
import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {
    fun getFavoriteFlights(): Flow<List<Flight>>
    fun isFavorite(flightIata: String): Flow<Boolean>
    suspend fun toggleFavorite(flight: Flight): Boolean
    suspend fun addFavorite(flight: Flight)
    suspend fun removeFavorite(flightIata: String)
}
