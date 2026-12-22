package com.example.domain.model

import android.graphics.Bitmap

data class FishAnalysis(
    val isFish: Boolean,
    val speciesName: String,
    val scientificName: String,
    val confidenceLabel: String,
    val estimatedLengthCm: String,
    val typicalLengthRange: String,
    val whereToCatch: List<String>,
    val recommendedTackle: List<String>,
    val summaryNote: String
)

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data class Analyzing(val bitmap: Bitmap) : AnalysisUiState
    data class Success(val bitmap: Bitmap, val result: FishAnalysis) : AnalysisUiState
    data class Error(val bitmap: Bitmap?, val message: String) : AnalysisUiState
}

enum class AppScreen {
    Home,
    Result,
    Catches,
    Journal
}
