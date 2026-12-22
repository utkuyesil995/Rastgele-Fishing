package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.domain.model.FishAnalysis
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max

private const val TAG = "GeminiFishAnalyzer"
private const val AI_IMAGE_MAX_DIM = 512
private const val PRIMARY_TIMEOUT_MS = 15_000L
private const val FALLBACK_TIMEOUT_MS = 30_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "try again"
)

interface FishAnalyzer {
    suspend fun analyzeFish(bitmap: Bitmap): FishAnalysis
}

class GeminiFishAnalyzer : FishAnalyzer {

    private val fishAnalysisSchema = Schema.obj(
        properties = mapOf(
            "isFish" to Schema.boolean(
                description = "True if the photo clearly shows a fish or seafood catch, false otherwise."
            ),
            "speciesName" to Schema.string(
                description = "Common Turkish name of the fish species (e.g., Levrek, Çipura, Palamut)."
            ),
            "scientificName" to Schema.string(
                description = "Scientific Latin name (e.g., Dicentrarchus labrax)."
            ),
            "estimatedLengthCm" to Schema.string(
                description = "Estimated length in cm (e.g., '30 - 35 cm (Tahmini)')."
            ),
            "typicalLengthRange" to Schema.string(
                description = "Typical adult length and Turkey legal minimum catch size if known, brief Turkish."
            ),
            "whereToCatch" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 concise Turkish bullet points on seas/waters, habitats, depths, and best seasons/times to catch this fish."
            ),
            "recommendedTackle" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 concise Turkish bullet points on fishing methods, rod/reel specs, line thickness, hooks, lures, and baits."
            ),
            "summaryNote" to Schema.string(
                description = "Short, helpful 1-2 sentence Turkish note about key identifying features or why no fish was detected."
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = fishAnalysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    // Ultra-fast primary model for quick interactive photo scanning
    private val fastPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            requestOptions = RequestOptions(timeoutInMillis = 45_000L)
        )
    }

    // Higher-capacity fallback model if fast primary hits timeout/overload/quota
    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            requestOptions = RequestOptions(timeoutInMillis = 60_000L)
        )
    }

    override suspend fun analyzeFish(bitmap: Bitmap): FishAnalysis {
        val optimizedBitmap = withContext(Dispatchers.IO) {
            downscaleForAi(bitmap, AI_IMAGE_MAX_DIM)
        }

        val promptText = """
            Sen uzman bir deniz biyoloğu ve amatör balıkçılık rehberisin.
            Verilen fotoğrafı analiz et ve tüm yanıtları kısa, net Türkçe ile üret.
            1. Balık varsa isFish = true yap; balığın Türkçe adını ve bilimsel Latince adını yaz.
            2. Görsel oranlara göre tahmini boyunu cm cinsinden belirt, normal boy aralığı ve Türkiye yasal av boyunu (biliniyorsa) ekle.
            3. Nerelerde avlanacağını (deniz/tatlı su, kıyı/açık, derinlik, mevsim/saat) 3-4 kısa maddeyle yaz.
            4. Hangi takımlarla tutulacağını (yöntem, kamış/makine, misina, iğne, sahte veya doğal yem) 3-4 kısa maddeyle yaz.
            5. Fotoğrafta balık yoksa isFish = false yap ve summaryNote alanında kısaca açıkla.
        """.trimIndent()

        val inputContent = content {
            image(optimizedBitmap)
            text(promptText)
        }

        val jsonString = try {
            streamJsonResponse(fastPrimaryModel, inputContent, timeoutMs = PRIMARY_TIMEOUT_MS)
        } catch (primaryError: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Fast primary timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", primaryError)
            streamJsonResponse(fallbackModel, inputContent, timeoutMs = FALLBACK_TIMEOUT_MS)
        } catch (primaryError: CancellationException) {
            throw primaryError
        } catch (primaryError: Exception) {
            if (!isTransientOrFallbackableError(primaryError)) {
                throw primaryError
            }
            Log.w(
                TAG,
                "Fast primary failed transiently (${primaryError.message}); falling back to gemini-4-hydrogen",
                primaryError
            )
            streamJsonResponse(fallbackModel, inputContent, timeoutMs = FALLBACK_TIMEOUT_MS)
        }

        Log.d(TAG, "Received structured fish analysis response.")
        val json = JSONObject(jsonString)

        val whereArray = json.optJSONArray("whereToCatch")
        val whereList = buildList {
            if (whereArray != null) {
                for (i in 0 until whereArray.length()) {
                    val item = whereArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }

        val tackleArray = json.optJSONArray("recommendedTackle")
        val tackleList = buildList {
            if (tackleArray != null) {
                for (i in 0 until tackleArray.length()) {
                    val item = tackleArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }

        return FishAnalysis(
            isFish = json.optBoolean("isFish", false),
            speciesName = json.optString("speciesName", "Bilinmeyen Tür"),
            scientificName = json.optString("scientificName", ""),
            confidenceLabel = "",
            estimatedLengthCm = json.optString("estimatedLengthCm", "Tahmin edilemedi"),
            typicalLengthRange = json.optString("typicalLengthRange", ""),
            whereToCatch = whereList,
            recommendedTackle = tackleList,
            summaryNote = json.optString("summaryNote", "")
        )
    }

    private fun isTransientOrFallbackableError(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is TimeoutCancellationException) return true
            val className = current.javaClass.simpleName
            val message = current.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            if (className.contains("Timeout", ignoreCase = true) ||
                className.contains("ServiceUnavailable", ignoreCase = true) ||
                className.contains("QuotaExceeded", ignoreCase = true) ||
                TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_ERROR_PHRASES.any { phrase -> phrase in message } ||
                current.message == "EMPTY_RESPONSE"
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private suspend fun streamJsonResponse(
        model: com.google.firebase.ai.GenerativeModel,
        inputContent: com.google.firebase.ai.type.Content,
        timeoutMs: Long
    ): String = withContext(Dispatchers.IO) {
        val accumulated = StringBuilder()
        withTimeout(timeoutMs) {
            model.generateContentStream(inputContent).collect { chunk ->
                chunk.text?.let { accumulated.append(it) }
            }
        }
        val result = accumulated.toString().trim()
        if (result.isBlank()) {
            throw IllegalStateException("EMPTY_RESPONSE")
        }
        result
    }

    private fun downscaleForAi(source: Bitmap, maxDim: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDim) return source
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (source.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
