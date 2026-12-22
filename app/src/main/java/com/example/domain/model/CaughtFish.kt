package com.example.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "caught_fish")
data class CaughtFish(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val speciesName: String,
    val thumbnailBase64: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
