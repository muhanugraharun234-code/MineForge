package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FileTransferManager
import com.example.data.ModRepository
import com.example.model.BookmarkItem
import com.example.model.LocalDownloadRecord
import com.example.model.ModItem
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

class LibraryViewModel(
    private val repository: ModRepository,
    private val currentUserId: String
) : ViewModel() {

    val myModsState: StateFlow<UiState<List<ModItem>>> = repository.observeMyMods(currentUserId)
        .map<List<ModItem>, UiState<List<ModItem>>> { list ->
            UiState.Success(list.sortedByDescending { it.createdAt?.seconds ?: 0L })
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing my mods", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat daftar unggahan Anda."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val bookmarksState: StateFlow<UiState<List<BookmarkItem>>> = repository.observeBookmarks(currentUserId)
        .map<List<BookmarkItem>, UiState<List<BookmarkItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing bookmarks", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat daftar favorit."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _localDownloads = MutableStateFlow<List<LocalDownloadRecord>>(emptyList())
    val localDownloads: StateFlow<List<LocalDownloadRecord>> = _localDownloads.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun refreshLocalDownloads(context: Context) {
        _localDownloads.value = FileTransferManager.listLocalDownloads(context)
    }

    fun deleteLocalFile(context: Context, filePath: String) {
        val deleted = FileTransferManager.deleteLocalDownload(filePath)
        refreshLocalDownloads(context)
        _message.value = if (deleted) "File unduhan lokal dihapus." else "Gagal menghapus file lokal."
    }

    fun deleteMyMod(modId: String) {
        viewModelScope.launch {
            val result = repository.deleteMyMod(modId)
            result.onSuccess {
                _message.value = "Mod berhasil dihapus dari katalog."
            }.onFailure { err ->
                _message.value = err.localizedMessage ?: "Gagal menghapus mod."
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    private companion object {
        const val TAG = "LibraryVM"
    }
}
