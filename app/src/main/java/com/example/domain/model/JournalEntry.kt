package com.example.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "journal_entries")
data class JournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaPath: String,
    val thumbnailPath: String? = null,
    val mediaType: String,
    val durationMs: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val isVideo: Boolean
        get() = mediaType == MEDIA_TYPE_VIDEO

    companion object {
        const val MEDIA_TYPE_PHOTO = "PHOTO"
        const val MEDIA_TYPE_VIDEO = "VIDEO"
    }
}
