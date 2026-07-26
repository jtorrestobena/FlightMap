package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteFlightDao {
    @Query("SELECT * FROM favorite_flights ORDER BY savedAtTimestamp DESC")
    fun getAllFavorites(): Flow<List<FavoriteFlightEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_flights WHERE flightIata = :flightIata)")
    fun isFavorite(flightIata: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_flights WHERE flightIata = :flightIata)")
    suspend fun isFavoriteDirect(flightIata: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteFlightEntity)

    @Query("DELETE FROM favorite_flights WHERE flightIata = :flightIata")
    suspend fun deleteFavorite(flightIata: String)
}
