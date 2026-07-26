package com.example.domain.usecase

import com.example.domain.model.Flight
import com.example.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.Flow

class GetFavoritesUseCase(
    private val favoriteRepository: FavoriteRepository
) {
    operator fun invoke(): Flow<List<Flight>> {
        return favoriteRepository.getFavoriteFlights()
    }
}
