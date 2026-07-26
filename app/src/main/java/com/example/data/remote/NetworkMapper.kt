package com.example.data.remote

import com.example.domain.model.Airline
import com.example.domain.model.Airport
import com.example.domain.model.Flight
import com.example.domain.model.FlightCoordinates
import com.example.domain.model.FlightStatus

object NetworkMapper {
    fun mapDtoToDomain(dto: FlightDto, isFavorite: Boolean = false): Flight {
        val flightIata = dto.flight?.iata ?: dto.flight?.number ?: "FL-${System.currentTimeMillis() % 1000}"
        val flightIcao = dto.flight?.icao ?: "FLI-${flightIata}"
        val flightNumber = dto.flight?.number ?: flightIata

        val airline = Airline(
            name = dto.airline?.name ?: "Aerolínea Internacional",
            iataCode = dto.airline?.iata ?: "XX",
            icaoCode = dto.airline?.icao ?: "XXX",
            logoUrl = null
        )

        val departure = Airport(
            iataCode = dto.departure?.iata ?: "MAD",
            name = dto.departure?.airport ?: "Madrid-Barajas Adolfo Suárez",
            city = "Madrid",
            country = "España",
            terminal = dto.departure?.terminal ?: "T4",
            gate = dto.departure?.gate ?: "H12",
            scheduledTime = formatTime(dto.departure?.scheduled, "10:30"),
            estimatedTime = dto.departure?.estimated?.let { formatTime(it, "10:35") },
            actualTime = dto.departure?.actual?.let { formatTime(it, "10:32") },
            delayMinutes = dto.departure?.delay ?: 0,
            latitude = 40.4839,
            longitude = -3.5680
        )

        val arrival = Airport(
            iataCode = dto.arrival?.iata ?: "JFK",
            name = dto.arrival?.airport ?: "John F. Kennedy International",
            city = "Nueva York",
            country = "EE. UU.",
            terminal = dto.arrival?.terminal ?: "T1",
            gate = dto.arrival?.gate ?: "4",
            scheduledTime = formatTime(dto.arrival?.scheduled, "13:45"),
            estimatedTime = dto.arrival?.estimated?.let { formatTime(it, "13:50") },
            actualTime = dto.arrival?.actual?.let { formatTime(it, "13:48") },
            delayMinutes = dto.arrival?.delay ?: 0,
            latitude = 40.6413,
            longitude = -73.7781
        )

        val status = FlightStatus.fromCode(dto.flightStatus)

        val liveCoords = dto.live?.let {
            FlightCoordinates(
                latitude = it.latitude ?: 40.0,
                longitude = it.longitude ?: -40.0,
                altitudeMeters = it.altitude ?: 10600.0,
                speedKmh = it.speedHorizontal ?: 890.0,
                headingDegrees = (it.direction ?: 270.0).toFloat(),
                progressPercent = 0.55f,
                remainingMinutes = 180
            )
        }

        return Flight(
            flightIata = flightIata,
            flightIcao = flightIcao,
            flightNumber = flightNumber,
            airline = airline,
            departure = departure,
            arrival = arrival,
            status = status,
            liveCoordinates = liveCoords,
            aircraftModel = dto.aircraft?.iata ?: dto.aircraft?.registration ?: "Boeing 787-9 Dreamliner",
            aircraftRegistration = dto.aircraft?.registration ?: "EC-NXD",
            baggageClaim = dto.arrival?.baggage ?: "B04",
            durationMinutes = 495,
            isFavorite = isFavorite
        )
    }

    private fun formatTime(isoDate: String?, defaultTime: String): String {
        val date = isoDate ?: return defaultTime
        if (date.isEmpty()) return defaultTime
        return try {
            if (date.contains("T")) {
                val timePart = date.split("T")[1]
                timePart.substring(0, 5)
            } else {
                date
            }
        } catch (e: Exception) {
            defaultTime
        }
    }
}
