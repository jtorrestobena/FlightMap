package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_flights")
data class FavoriteFlightEntity(
    @PrimaryKey val flightIata: String,
    val flightIcao: String,
    val flightNumber: String,
    val airlineName: String,
    val airlineIata: String,
    val airlineIcao: String,
    val depIata: String,
    val depName: String,
    val depCity: String,
    val depCountry: String,
    val depTerminal: String?,
    val depGate: String?,
    val depScheduledTime: String,
    val arrIata: String,
    val arrName: String,
    val arrCity: String,
    val arrCountry: String,
    val arrTerminal: String?,
    val arrGate: String?,
    val arrScheduledTime: String,
    val status: String,
    val aircraftModel: String?,
    val durationMinutes: Int,
    val savedAtTimestamp: Long = System.currentTimeMillis()
)
