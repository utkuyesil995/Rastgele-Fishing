package com.example.data

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.CaughtFishDao
import com.example.domain.model.CaughtFish
import kotlinx.coroutines.flow.Flow

class CatchRepository(
    private val dao: CaughtFishDao
) {
    constructor(context: Context) : this(
        AppDatabase.getInstance(context.applicationContext).caughtFishDao()
    )

    fun observeCatches(): Flow<List<CaughtFish>> = dao.observeAll()

    suspend fun addCatch(speciesName: String, thumbnailBase64: String) {
        val cleanSpecies = speciesName.trim().ifBlank { "Bilinmeyen Tür" }.take(100)
        if (thumbnailBase64.isBlank()) return
        dao.insert(
            CaughtFish(
                speciesName = cleanSpecies,
                thumbnailBase64 = thumbnailBase64,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }
}
