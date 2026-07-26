package com.example.domain.usecase

import com.example.domain.model.Flight
import com.example.domain.repository.FavoriteRepository

class ToggleFavoriteUseCase(
    private val favoriteRepository: FavoriteRepository
) {
    suspend operator fun invoke(flight: Flight): Boolean {
        return favoriteRepository.toggleFavorite(flight)
    }
}
