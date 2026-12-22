package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.JournalRepository
import com.example.domain.model.JournalEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "JournalViewModel"

sealed interface JournalUiState {
    data object Loading : JournalUiState
    data class Success(val entries: List<JournalEntry>) : JournalUiState
    data class Error(val message: String) : JournalUiState
}

class JournalViewModel(
    private val repository: JournalRepository
) : ViewModel() {

    val uiState: StateFlow<JournalUiState> = repository.observeEntries()
        .map<List<JournalEntry>, JournalUiState> { list -> JournalUiState.Success(list) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.e(TAG, "Failed to load journal entries", error)
            emit(JournalUiState.Error("Günlük yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = JournalUiState.Loading
        )

    fun createCaptureFile(isVideo: Boolean): File = repository.createCaptureFile(isVideo)

    fun saveCapturedFile(file: File, isVideo: Boolean) {
        viewModelScope.launch {
            try {
                repository.saveCapturedFile(file, isVideo)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save captured journal media", e)
            }
        }
    }

    fun savePickedUri(uri: Uri) {
        viewModelScope.launch {
            try {
                repository.savePickedUri(uri)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save picked journal media", e)
            }
        }
    }

    fun deleteEntry(entry: JournalEntry) {
        viewModelScope.launch {
            try {
                repository.deleteEntry(entry)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to delete journal entry", e)
            }
        }
    }
}
