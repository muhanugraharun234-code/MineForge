package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FileTransferManager
import com.example.data.ModRepository
import com.example.model.ModItem
import com.example.model.ModReview
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface DownloadProgressState {
    data object Idle : DownloadProgressState
    data class Downloading(val currentChunk: Int, val totalChunks: Int) : DownloadProgressState {
        val progress: Float get() = if (totalChunks > 0) currentChunk.toFloat() / totalChunks else 0f
    }
    data class Completed(val file: File) : DownloadProgressState
    data class Error(val message: String) : DownloadProgressState
}

class ModDetailViewModel(
    private val repository: ModRepository,
    private val modId: String,
    private val currentUserId: String
) : ViewModel() {

    val modState: StateFlow<UiState<ModItem?>> = repository.observeModDetail(modId)
        .map<ModItem?, UiState<ModItem?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing mod detail", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat detail mod."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val reviewsState: StateFlow<UiState<List<ModReview>>> = repository.observeReviews(modId)
        .map<List<ModReview>, UiState<List<ModReview>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing reviews", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat ulasan."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val isBookmarked: StateFlow<Boolean> = repository.observeBookmarks(currentUserId)
        .map { list -> list.any { it.modId == modId } }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(false)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = false
        )

    private val _downloadState = MutableStateFlow<DownloadProgressState>(DownloadProgressState.Idle)
    val downloadState: StateFlow<DownloadProgressState> = _downloadState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun checkLocalFile(context: Context, fileName: String) {
        if (_downloadState.value is DownloadProgressState.Idle && fileName.isNotBlank()) {
            val existing = FileTransferManager.findLocalFile(context, fileName)
            if (existing != null) {
                _downloadState.value = DownloadProgressState.Completed(existing)
            }
        }
    }

    fun startDownload(context: Context, mod: ModItem) {
        if (_downloadState.value is DownloadProgressState.Downloading) return
        viewModelScope.launch {
            _downloadState.value = DownloadProgressState.Downloading(0, mod.chunkCount.toInt().coerceAtLeast(1))
            val result = repository.downloadModToDevice(context, mod) { cur, total ->
                _downloadState.value = DownloadProgressState.Downloading(cur, total)
            }
            result.onSuccess { file ->
                _downloadState.value = DownloadProgressState.Completed(file)
                _actionMessage.value = "Berhasil diunduh ke folder Downloads/CraftVault!"
            }.onFailure { err ->
                _downloadState.value = DownloadProgressState.Error(
                    err.localizedMessage ?: "Gagal mengunduh file mod."
                )
            }
        }
    }

    fun recordExternalDownload(modId: String) {
        viewModelScope.launch {
            repository.incrementDownloadCount(modId)
        }
    }

    fun toggleBookmark(mod: ModItem) {
        viewModelScope.launch {
            val current = isBookmarked.value
            val result = repository.toggleBookmark(mod, current)
            result.onSuccess {
                _actionMessage.value = if (current) "Dihapus dari favorit" else "Disimpan ke favorit"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Gagal mengubah favorit"
            }
        }
    }

    fun submitReview(mod: ModItem, rating: Int, comment: String) {
        viewModelScope.launch {
            val result = repository.submitReview(mod, rating, comment)
            result.onSuccess {
                _actionMessage.value = "Ulasan Anda telah dipublikasikan!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Gagal mengirim ulasan."
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    private companion object {
        const val TAG = "ModDetailVM"
    }
}
