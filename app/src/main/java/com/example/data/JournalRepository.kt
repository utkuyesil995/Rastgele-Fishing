package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.data.local.AppDatabase
import com.example.data.local.JournalDao
import com.example.domain.model.JournalEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

private const val VIDEO_THUMB_MAX_DIM = 480

class JournalRepository(
    private val context: Context,
    private val dao: JournalDao
) {
    constructor(context: Context) : this(
        context.applicationContext,
        AppDatabase.getInstance(context.applicationContext).journalDao()
    )

    private val mediaDir: File
        get() = File(context.filesDir, "journal_media").apply { mkdirs() }

    private val thumbsDir: File
        get() = File(context.filesDir, "journal_thumbs").apply { mkdirs() }

    fun observeEntries(): Flow<List<JournalEntry>> = dao.observeAll()

    fun createCaptureFile(isVideo: Boolean): File {
        val ext = if (isVideo) "mp4" else "jpg"
        val prefix = if (isVideo) "journal_vid_" else "journal_img_"
        return File(mediaDir, "$prefix${UUID.randomUUID()}.$ext")
    }

    suspend fun saveCapturedFile(file: File, isVideo: Boolean) = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) {
            file.delete()
            return@withContext
        }
        val (thumbPath, durationMs) = if (isVideo) {
            extractVideoMetadata(file)
        } else {
            null to 0L
        }
        dao.insert(
            JournalEntry(
                mediaPath = file.absolutePath,
                thumbnailPath = thumbPath,
                mediaType = if (isVideo) JournalEntry.MEDIA_TYPE_VIDEO else JournalEntry.MEDIA_TYPE_PHOTO,
                durationMs = durationMs,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun savePickedUri(uri: Uri) = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri).orEmpty().lowercase()
        val isVideo = mimeType.startsWith("video/")
        val detectedExt = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        val ext = when {
            !detectedExt.isNullOrBlank() -> detectedExt
            isVideo -> "mp4"
            else -> "jpg"
        }
        val destFile = File(mediaDir, "journal_${UUID.randomUUID()}.$ext")

        val copied = resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
            true
        } ?: false

        if (!copied || destFile.length() == 0L) {
            destFile.delete()
            return@withContext
        }

        val (thumbPath, durationMs) = if (isVideo) {
            extractVideoMetadata(destFile)
        } else {
            null to 0L
        }

        dao.insert(
            JournalEntry(
                mediaPath = destFile.absolutePath,
                thumbnailPath = thumbPath,
                mediaType = if (isVideo) JournalEntry.MEDIA_TYPE_VIDEO else JournalEntry.MEDIA_TYPE_PHOTO,
                durationMs = durationMs,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteEntry(entry: JournalEntry) = withContext(Dispatchers.IO) {
        dao.delete(entry)
        runCatching { File(entry.mediaPath).delete() }
        entry.thumbnailPath?.let { path -> runCatching { File(path).delete() } }
    }

    private fun extractVideoMetadata(videoFile: File): Pair<String?, Long> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val rawFrame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            val thumbPath = rawFrame?.let { frame ->
                val scaled = scaleDown(frame, VIDEO_THUMB_MAX_DIM)
                val thumbFile = File(thumbsDir, "thumb_${UUID.randomUUID()}.jpg")
                FileOutputStream(thumbFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                }
                if (scaled !== frame) scaled.recycle()
                frame.recycle()
                thumbFile.absolutePath
            }
            thumbPath to durationMs
        } catch (_: Exception) {
            null to 0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
