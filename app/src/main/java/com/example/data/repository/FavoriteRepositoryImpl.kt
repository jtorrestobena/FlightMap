package com.example.data.repository

import com.example.data.local.FavoriteFlightDao
import com.example.data.local.FavoriteFlightEntity
import com.example.domain.model.Airline
import com.example.domain.model.Airport
import com.example.domain.model.Flight
import com.example.domain.model.FlightStatus
import com.example.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FavoriteRepositoryImpl(
    private val favoriteDao: FavoriteFlightDao
) : FavoriteRepository {

    override fun getFavoriteFlights(): Flow<List<Flight>> {
        return favoriteDao.getAllFavorites().map { entities ->
            entities.map { entity ->
                Flight(
                    flightIata = entity.flightIata,
                    flightIcao = entity.flightIcao,
                    flightNumber = entity.flightNumber,
                    airline = Airline(
                        name = entity.airlineName,
                        iataCode = entity.airlineIata,
                        icaoCode = entity.airlineIcao
                    ),
                    departure = Airport(
                        iataCode = entity.depIata,
                        name = entity.depName,
                        city = entity.depCity,
                        country = entity.depCountry,
                        terminal = entity.depTerminal,
                        gate = entity.depGate,
                        scheduledTime = entity.depScheduledTime
                    ),
                    arrival = Airport(
                        iataCode = entity.arrIata,
                        name = entity.arrName,
                        city = entity.arrCity,
                        country = entity.arrCountry,
                        terminal = entity.arrTerminal,
                        gate = entity.arrGate,
                        scheduledTime = entity.arrScheduledTime
                    ),
                    status = FlightStatus.fromCode(entity.status),
                    liveCoordinates = null,
                    aircraftModel = entity.aircraftModel,
                    aircraftRegistration = null,
                    durationMinutes = entity.durationMinutes,
                    isFavorite = true
                )
            }
        }
    }

    override fun isFavorite(flightIata: String): Flow<Boolean> {
        return favoriteDao.isFavorite(flightIata)
    }

    override suspend fun toggleFavorite(flight: Flight): Boolean {
        val exists = favoriteDao.isFavoriteDirect(flight.flightIata)
        if (exists) {
            favoriteDao.deleteFavorite(flight.flightIata)
            return false
        } else {
            addFavorite(flight)
            return true
        }
    }

    override suspend fun addFavorite(flight: Flight) {
        val entity = FavoriteFlightEntity(
            flightIata = flight.flightIata,
            flightIcao = flight.flightIcao,
            flightNumber = flight.flightNumber,
            airlineName = flight.airline.name,
            airlineIata = flight.airline.iataCode,
            airlineIcao = flight.airline.icaoCode,
            depIata = flight.departure.iataCode,
            depName = flight.departure.name,
            depCity = flight.departure.city,
            depCountry = flight.departure.country,
            depTerminal = flight.departure.terminal,
            depGate = flight.departure.gate,
            depScheduledTime = flight.departure.scheduledTime,
            arrIata = flight.arrival.iataCode,
            arrName = flight.arrival.name,
            arrCity = flight.arrival.city,
            arrCountry = flight.arrival.country,
            arrTerminal = flight.arrival.terminal,
            arrGate = flight.arrival.gate,
            arrScheduledTime = flight.arrival.scheduledTime,
            status = flight.status.name,
            aircraftModel = flight.aircraftModel,
            durationMinutes = flight.durationMinutes
        )
        favoriteDao.insertFavorite(entity)
    }

    override suspend fun removeFavorite(flightIata: String) {
        favoriteDao.deleteFavorite(flightIata)
    }
}
