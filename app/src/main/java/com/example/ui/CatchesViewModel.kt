package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatchRepository
import com.example.domain.model.CaughtFish
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private const val TAG = "CatchesViewModel"

sealed interface CatchesUiState {
    data object Loading : CatchesUiState
    data class Success(val catches: List<CaughtFish>) : CatchesUiState
    data class Error(val message: String) : CatchesUiState
}

class CatchesViewModel(
    repository: CatchRepository
) : ViewModel() {

    val uiState: StateFlow<CatchesUiState> = repository.observeCatches()
        .map<List<CaughtFish>, CatchesUiState> { list -> CatchesUiState.Success(list) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.e(TAG, "Failed to load local catches", error)
            emit(CatchesUiState.Error("Balık listesi yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CatchesUiState.Loading
        )
}
