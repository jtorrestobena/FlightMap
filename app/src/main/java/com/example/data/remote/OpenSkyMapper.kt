package com.example.data.remote

import com.example.domain.model.Airline
import com.example.domain.model.Airport
import com.example.domain.model.Flight
import com.example.domain.model.FlightCoordinates
import com.example.domain.model.FlightStatus

object OpenSkyMapper {

    fun mapStateToFlight(state: List<Any?>): Flight? {
        if (state.size < 11) return null

        val icao24 = (state[0] as? String)?.trim().orEmpty()
        val rawCallsign = (state[1] as? String)?.trim().orEmpty()
        if (rawCallsign.isEmpty()) return null

        val originCountry = (state[2] as? String)?.trim() ?: "Internacional"
        val lng = (state[5] as? Number)?.toDouble() ?: return null
        val lat = (state[6] as? Number)?.toDouble() ?: return null
        val altitudeMeters = (state[7] as? Number)?.toDouble() ?: 10000.0
        val onGround = (state[8] as? Boolean) ?: false
        val velocityMs = (state[9] as? Number)?.toDouble() ?: 220.0
        val trueTrack = (state[10] as? Number)?.toFloat() ?: 0f

        val speedKmh = velocityMs * 3.6

        val (airline, flightIata, flightNumber) = parseCallsign(rawCallsign, originCountry)
        val (departure, arrival) = estimateAirports(rawCallsign, originCountry, lat, lng, trueTrack)

        val status = if (onGround) FlightStatus.LANDED else FlightStatus.ACTIVE

        return Flight(
            flightIata = flightIata,
            flightIcao = rawCallsign,
            flightNumber = flightNumber,
            airline = airline,
            departure = departure,
            arrival = arrival,
            status = status,
            liveCoordinates = FlightCoordinates(
                latitude = lat,
                longitude = lng,
                altitudeMeters = altitudeMeters,
                speedKmh = speedKmh,
                headingDegrees = trueTrack,
                progressPercent = 0.5f,
                remainingMinutes = 45
            ),
            aircraftModel = "Airbus / Boeing",
            aircraftRegistration = icao24.uppercase(),
            baggageClaim = "B${(1..12).random()}",
            durationMinutes = 120
        )
    }

    private fun parseCallsign(callsign: String, country: String): Triple<Airline, String, String> {
        val clean = callsign.replace(" ", "").uppercase()
        val prefix3 = if (clean.length >= 3) clean.substring(0, 3) else clean
        val digits = clean.filter { it.isDigit() }.ifEmpty { "100" }

        val (airlineName, iataPrefix) = when (prefix3) {
            "IBE" -> "Iberia" to "IB"
            "VLG" -> "Vueling" to "VY"
            "RYR" -> "Ryanair" to "FR"
            "DLH" -> "Lufthansa" to "LH"
            "AEA" -> "Air Europa" to "UX"
            "AFR" -> "Air France" to "AF"
            "BAW" -> "British Airways" to "BA"
            "TAP" -> "TAP Air Portugal" to "TP"
            "EJU", "EZY" -> "EasyJet" to "U2"
            "AAL" -> "American Airlines" to "AA"
            "DAL" -> "Delta Air Lines" to "DL"
            "UAL" -> "United Airlines" to "UA"
            "UAE" -> "Emirates" to "EK"
            "KLM" -> "KLM Royal Dutch" to "KL"
            "SWR" -> "Swiss International" to "LX"
            "AEE" -> "Aegean Airlines" to "A3"
            "THY" -> "Turkish Airlines" to "TK"
            "ITA" -> "ITA Airways" to "AZ"
            "IWD" -> "Iberojet" to "E9"
            else -> "$country Air" to prefix3.take(2)
        }

        val airline = Airline(
            name = airlineName,
            iataCode = iataPrefix,
            icaoCode = prefix3
        )
        val flightIata = "$iataPrefix$digits"
        return Triple(airline, flightIata, digits)
    }

    private fun estimateAirports(
        callsign: String,
        country: String,
        lat: Double,
        lng: Double,
        heading: Float
    ): Pair<Airport, Airport> {
        val airports = listOf(
            Airport(iataCode = "MAD", name = "Adolfo Suárez Madrid-Barajas", city = "Madrid", country = "España", terminal = "T4", gate = "H12", scheduledTime = "14:00", estimatedTime = "14:00", latitude = 40.4839, longitude = -3.5680),
            Airport(iataCode = "BCN", name = "Josep Tarradellas Barcelona-El Prat", city = "Barcelona", country = "España", terminal = "T1", gate = "B22", scheduledTime = "15:30", estimatedTime = "15:30", latitude = 41.2974, longitude = 2.0833),
            Airport(iataCode = "SVQ", name = "Sevilla-San Pablo", city = "Sevilla", country = "España", terminal = "T1", gate = "04", scheduledTime = "16:00", estimatedTime = "16:00", latitude = 37.4180, longitude = -5.8931),
            Airport(iataCode = "VLC", name = "Valencia-Manises", city = "Valencia", country = "España", terminal = "T1", gate = "A02", scheduledTime = "17:15", estimatedTime = "17:15", latitude = 39.4893, longitude = -0.4816),
            Airport(iataCode = "AGP", name = "Málaga-Costa del Sol", city = "Málaga", country = "España", terminal = "T3", gate = "C20", scheduledTime = "18:00", estimatedTime = "18:00", latitude = 36.6749, longitude = -4.4991),
            Airport(iataCode = "BIO", name = "Bilbao", city = "Bilbao", country = "España", terminal = "T1", gate = "A05", scheduledTime = "12:30", estimatedTime = "12:30", latitude = 43.3011, longitude = -2.9106),
            Airport(iataCode = "PMI", name = "Palma de Mallorca", city = "Palma de Mallorca", country = "España", terminal = "T1", gate = "C10", scheduledTime = "13:45", estimatedTime = "13:45", latitude = 39.5517, longitude = 2.7388),
            Airport(iataCode = "LHR", name = "London Heathrow", city = "Londres", country = "Reino Unido", terminal = "T5", gate = "A10", scheduledTime = "16:45", estimatedTime = "16:45", latitude = 51.4700, longitude = -0.4543),
            Airport(iataCode = "LGW", name = "London Gatwick", city = "Londres", country = "Reino Unido", terminal = "T1", gate = "12", scheduledTime = "15:10", estimatedTime = "15:10", latitude = 51.1537, longitude = -0.1821),
            Airport(iataCode = "CDG", name = "Paris Charles de Gaulle", city = "París", country = "Francia", terminal = "T2E", gate = "K30", scheduledTime = "13:15", estimatedTime = "13:15", latitude = 49.0097, longitude = 2.5479),
            Airport(iataCode = "ORY", name = "Paris Orly", city = "París", country = "Francia", terminal = "T3", gate = "B08", scheduledTime = "14:20", estimatedTime = "14:20", latitude = 48.7262, longitude = 2.3652),
            Airport(iataCode = "FRA", name = "Frankfurt Airport", city = "Frankfurt", country = "Alemania", terminal = "T1", gate = "Z25", scheduledTime = "12:00", estimatedTime = "12:00", latitude = 50.0379, longitude = 8.5622),
            Airport(iataCode = "MUC", name = "Munich Airport", city = "Múnich", country = "Alemania", terminal = "T2", gate = "G12", scheduledTime = "11:45", estimatedTime = "11:45", latitude = 48.3537, longitude = 11.7861),
            Airport(iataCode = "BER", name = "Berlin Brandenburg", city = "Berlín", country = "Alemania", terminal = "T1", gate = "B04", scheduledTime = "10:30", estimatedTime = "10:30", latitude = 52.3667, longitude = 13.5033),
            Airport(iataCode = "AMS", name = "Amsterdam Schiphol", city = "Ámsterdam", country = "Países Bajos", terminal = "T1", gate = "D18", scheduledTime = "09:50", estimatedTime = "09:50", latitude = 52.3105, longitude = 4.7683),
            Airport(iataCode = "BRU", name = "Brussels Airport", city = "Bruselas", country = "Bélgica", terminal = "T1", gate = "A12", scheduledTime = "14:10", estimatedTime = "14:10", latitude = 50.9010, longitude = 4.4856),
            Airport(iataCode = "ZRH", name = "Zurich Airport", city = "Zúrich", country = "Suiza", terminal = "T1", gate = "A08", scheduledTime = "15:00", estimatedTime = "15:00", latitude = 47.4582, longitude = 8.5555),
            Airport(iataCode = "FCO", name = "Rome Fiumicino", city = "Roma", country = "Italia", terminal = "T3", gate = "C15", scheduledTime = "11:30", estimatedTime = "11:30", latitude = 41.8003, longitude = 12.2389),
            Airport(iataCode = "MXP", name = "Milano Malpensa", city = "Milán", country = "Italia", terminal = "T1", gate = "B02", scheduledTime = "16:20", estimatedTime = "16:20", latitude = 45.6306, longitude = 8.7281),
            Airport(iataCode = "VCE", name = "Venezia Marco Polo", city = "Venecia", country = "Italia", terminal = "T1", gate = "A01", scheduledTime = "17:30", estimatedTime = "17:30", latitude = 45.5053, longitude = 12.3519),
            Airport(iataCode = "LIS", name = "Humberto Delgado", city = "Lisboa", country = "Portugal", terminal = "T1", gate = "42", scheduledTime = "10:15", estimatedTime = "10:15", latitude = 38.7756, longitude = -9.1354),
            Airport(iataCode = "OPO", name = "Francisco Sá Carneiro", city = "Oporto", country = "Portugal", terminal = "T1", gate = "14", scheduledTime = "12:40", estimatedTime = "12:40", latitude = 41.2481, longitude = -8.6814),
            Airport(iataCode = "VIE", name = "Vienna Intl", city = "Viena", country = "Austria", terminal = "T3", gate = "F04", scheduledTime = "13:00", estimatedTime = "13:00", latitude = 48.1103, longitude = 16.5697),
            Airport(iataCode = "PRG", name = "Vaclav Havel", city = "Praga", country = "República Checa", terminal = "T2", gate = "C08", scheduledTime = "14:15", estimatedTime = "14:15", latitude = 50.1008, longitude = 14.2600),
            Airport(iataCode = "ATH", name = "Athens Intl", city = "Atenas", country = "Grecia", terminal = "T1", gate = "A15", scheduledTime = "18:40", estimatedTime = "18:40", latitude = 37.9364, longitude = 23.9472),
            Airport(iataCode = "JFK", name = "John F. Kennedy Intl", city = "Nueva York", country = "EE. UU.", terminal = "T7", gate = "G14", scheduledTime = "15:40", estimatedTime = "15:40", latitude = 40.6413, longitude = -73.7781),
            Airport(iataCode = "MIA", name = "Miami Intl", city = "Miami", country = "EE. UU.", terminal = "T-J", gate = "J07", scheduledTime = "18:55", estimatedTime = "18:55", latitude = 25.7959, longitude = -80.2870),
            Airport(iataCode = "MEX", name = "Benito Juárez Intl", city = "Ciudad de México", country = "México", terminal = "T1", gate = "18", scheduledTime = "14:20", estimatedTime = "14:20", latitude = 19.4363, longitude = -99.0721),
            Airport(iataCode = "CUN", name = "Cancún Intl", city = "Cancún", country = "México", terminal = "T3", gate = "A04", scheduledTime = "16:30", estimatedTime = "16:30", latitude = 21.0365, longitude = -86.8771),
            Airport(iataCode = "BOG", name = "El Dorado Intl", city = "Bogotá", country = "Colombia", terminal = "T1", gate = "22", scheduledTime = "14:10", estimatedTime = "14:10", latitude = 4.7016, longitude = -74.1469),
            Airport(iataCode = "LIM", name = "Jorge Chávez Intl", city = "Lima", country = "Perú", terminal = "T1", gate = "14", scheduledTime = "08:00", estimatedTime = "08:00", latitude = -12.0219, longitude = -77.1143),
            Airport(iataCode = "EZE", name = "Ministro Pistarini", city = "Buenos Aires", country = "Argentina", terminal = "T-A", gate = "G03", scheduledTime = "23:55", estimatedTime = "23:55", latitude = -34.8222, longitude = -58.5358),
            Airport(iataCode = "SCL", name = "Arturo Merino Benítez", city = "Santiago", country = "Chile", terminal = "T2", gate = "E08", scheduledTime = "12:35", estimatedTime = "12:35", latitude = -33.3930, longitude = -70.7858),
            Airport(iataCode = "DXB", name = "Dubai International", city = "Dubái", country = "EAU", terminal = "T3", gate = "B10", scheduledTime = "21:15", estimatedTime = "21:15", latitude = 25.2532, longitude = 55.3657),
            Airport(iataCode = "NRT", name = "Tokyo Narita Intl", city = "Tokio", country = "Japón", terminal = "T2", gate = "82", scheduledTime = "10:30", estimatedTime = "10:30", latitude = 35.7720, longitude = 140.3929)
        )

        // Find nearest airport to current lat, lng
        val dep = airports.minByOrNull { airport ->
            val dLat = airport.latitude - lat
            val dLng = airport.longitude - lng
            dLat * dLat + dLng * dLng
        } ?: airports[0]

        // Find logical destination (different from dep) based on heading or pick Madrid/Barcelona/London
        val availableDestinations = airports.filter { it.iataCode != dep.iataCode }
        val arr = availableDestinations[(callsign.hashCode() and 0x7FFFFFFF) % availableDestinations.size]

        return Pair(dep, arr)
    }
}
