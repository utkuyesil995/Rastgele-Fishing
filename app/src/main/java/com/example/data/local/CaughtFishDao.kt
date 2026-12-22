package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.domain.model.CaughtFish
import kotlinx.coroutines.flow.Flow

@Dao
interface CaughtFishDao {
    @Query("SELECT * FROM caught_fish ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<CaughtFish>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(fish: CaughtFish)
}
