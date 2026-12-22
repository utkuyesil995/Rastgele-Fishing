package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.CatchRepository
import com.example.data.FishAnalyzer
import com.example.data.GeminiFishAnalyzer
import com.example.domain.model.AnalysisUiState
import com.example.domain.model.AppScreen
import com.example.util.ImageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "FishViewModel"

class FishViewModel(
    private val fishAnalyzer: FishAnalyzer = GeminiFishAnalyzer()
) : ViewModel() {

    private val _currentScreen = MutableStateFlow(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _uiState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val uiState: StateFlow<AnalysisUiState> = _uiState.asStateFlow()

    private var activeBitmap: Bitmap? = null
    private var analysisJob: Job? = null

    fun openCatches() {
        _currentScreen.value = AppScreen.Catches
    }

    fun openJournal() {
        _currentScreen.value = AppScreen.Journal
    }

    fun navigateHome() {
        analysisJob?.cancel()
        _currentScreen.value = AppScreen.Home
    }

    fun analyzeCapturedFile(context: Context, file: File) {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            val bitmap = ImageUtils.decodeScaledBitmapFromFile(file)
            file.delete()
            if (bitmap == null) {
                _uiState.value = AnalysisUiState.Error(
                    bitmap = null,
                    message = context.getString(R.string.error_image_load)
                )
                _currentScreen.value = AppScreen.Result
                return@launch
            }
            runAnalysis(context, bitmap)
        }
    }

    fun analyzeSelectedUri(context: Context, uri: Uri) {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            val bitmap = ImageUtils.decodeScaledBitmapFromUri(context, uri)
            if (bitmap == null) {
                _uiState.value = AnalysisUiState.Error(
                    bitmap = null,
                    message = context.getString(R.string.error_image_load)
                )
                _currentScreen.value = AppScreen.Result
                return@launch
            }
            runAnalysis(context, bitmap)
        }
    }

    fun retryLastAnalysis(context: Context) {
        val bitmap = activeBitmap ?: return
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            runAnalysis(context, bitmap)
        }
    }

    private suspend fun runAnalysis(context: Context, bitmap: Bitmap) {
        activeBitmap = bitmap
        _currentScreen.value = AppScreen.Result
        _uiState.value = AnalysisUiState.Analyzing(bitmap)

        try {
            val result = fishAnalyzer.analyzeFish(bitmap)
            _uiState.value = AnalysisUiState.Success(bitmap = bitmap, result = result)

            if (result.isFish) {
                val thumbnailBase64 = ImageUtils.encodeThumbnailBase64(bitmap)
                try {
                    CatchRepository(context.applicationContext)
                        .addCatch(result.speciesName, thumbnailBase64)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to save scanned fish locally", e)
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Fish analysis timed out", e)
            _uiState.value = AnalysisUiState.Error(
                bitmap = bitmap,
                message = context.getString(R.string.error_timeout)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fish analysis failed", e)
            val rawMessage = e.localizedMessage.orEmpty()
            val isHighDemand = rawMessage.contains("high demand", ignoreCase = true) ||
                rawMessage.contains("overloaded", ignoreCase = true) ||
                rawMessage.contains("unavailable", ignoreCase = true) ||
                rawMessage.contains("503") ||
                rawMessage.contains("429")
            val msg = when {
                e.message == "EMPTY_RESPONSE" -> context.getString(R.string.error_empty_response)
                isHighDemand -> context.getString(R.string.error_high_demand)
                rawMessage.isNotBlank() -> rawMessage
                else -> "Analiz sırasında beklenmeyen bir hata oluştu."
            }
            _uiState.value = AnalysisUiState.Error(bitmap = bitmap, message = msg)
        }
    }
}
