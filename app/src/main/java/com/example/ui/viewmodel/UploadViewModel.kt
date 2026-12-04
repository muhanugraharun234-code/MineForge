package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FileTransferManager
import com.example.data.ModRepository
import com.example.data.SelectedFileInfo
import com.example.model.CoverPreset
import com.example.model.ModCategory
import com.example.model.ModFormat
import com.example.model.ModSubCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UploadStatus {
    data object Idle : UploadStatus
    data object InspectingFile : UploadStatus
    data class Uploading(val uploadedChunks: Int, val totalChunks: Int) : UploadStatus {
        val progress: Float get() = if (totalChunks > 0) uploadedChunks.toFloat() / totalChunks else 0.5f
    }
    data class Success(val modId: String) : UploadStatus
    data class Error(val message: String) : UploadStatus
}

data class UploadFormState(
    val title: String = "",
    val summary: String = "",
    val description: String = "",
    val category: ModCategory = ModCategory.ADDON,
    val subCategory: ModSubCategory = ModSubCategory.WEAPONS_ARMOR,
    val format: ModFormat = ModFormat.MCADDON,
    val modVersion: String = "v1.0.0",
    val mcVersion: String = "1.21+",
    val changelog: String = "Rilis perdana dengan fitur lengkap.",
    val tagsText: String = "bedrock, addon, survival",
    val coverPreset: CoverPreset = CoverPreset.TECH,
    val coverUri: Uri? = null,
    val selectedFile: SelectedFileInfo? = null,
    val externalUrl: String = ""
)

class UploadViewModel(
    private val repository: ModRepository,
    @Suppress("unused") private val currentUserId: String
) : ViewModel() {

    private val _form = MutableStateFlow(UploadFormState())
    val form: StateFlow<UploadFormState> = _form.asStateFlow()

    private val _status = MutableStateFlow<UploadStatus>(UploadStatus.Idle)
    val status: StateFlow<UploadStatus> = _status.asStateFlow()

    fun updateTitle(value: String) = _form.update { it.copy(title = value) }
    fun updateSummary(value: String) = _form.update { it.copy(summary = value) }
    fun updateDescription(value: String) = _form.update { it.copy(description = value) }
    fun updateCategory(value: ModCategory) = _form.update { it.copy(category = value) }
    fun updateSubCategory(value: ModSubCategory) = _form.update { it.copy(subCategory = value) }
    fun updateFormat(value: ModFormat) = _form.update { it.copy(format = value) }
    fun updateModVersion(value: String) = _form.update { it.copy(modVersion = value) }
    fun updateMcVersion(value: String) = _form.update { it.copy(mcVersion = value) }
    fun updateChangelog(value: String) = _form.update { it.copy(changelog = value) }
    fun updateTagsText(value: String) = _form.update { it.copy(tagsText = value) }
    fun updateCoverPreset(value: CoverPreset) = _form.update { it.copy(coverPreset = value) }
    fun updateExternalUrl(value: String) = _form.update { it.copy(externalUrl = value) }
    fun updateCoverUri(uri: Uri?) = _form.update { it.copy(coverUri = uri) }

    fun onFilePicked(context: Context, uri: Uri) {
        viewModelScope.launch {
            _status.value = UploadStatus.InspectingFile
            val result = FileTransferManager.inspectSelectedFile(context, uri)
            result.onSuccess { info ->
                val detectedFormat = ModFormat.fromFileName(info.fileName)
                _form.update {
                    it.copy(
                        selectedFile = info,
                        format = detectedFormat
                    )
                }
                _status.value = UploadStatus.Idle
            }.onFailure { err ->
                _status.value = UploadStatus.Error(err.localizedMessage ?: "Gagal membaca file terpilih.")
            }
        }
    }

    fun clearSelectedFile() {
        _form.update { it.copy(selectedFile = null) }
    }

    fun submitUpload(context: Context) {
        val current = _form.value
        val titleTrim = current.title.trim()
        val summaryTrim = current.summary.trim()
        val descTrim = current.description.trim()
        val urlTrim = current.externalUrl.trim()

        if (titleTrim.length < 3) {
            _status.value = UploadStatus.Error("Nama mod minimal 3 karakter.")
            return
        }
        if (summaryTrim.length < 5) {
            _status.value = UploadStatus.Error("Ringkasan singkat minimal 5 karakter.")
            return
        }
        if (descTrim.length < 10) {
            _status.value = UploadStatus.Error("Deskripsi lengkap minimal 10 karakter.")
            return
        }
        if (current.selectedFile == null && urlTrim.isBlank()) {
            _status.value = UploadStatus.Error("Pilih file .mcaddon/.mcpack/.zip atau isi tautan eksternal.")
            return
        }
        if (urlTrim.isNotBlank() && !urlTrim.startsWith("http://") && !urlTrim.startsWith("https://")) {
            _status.value = UploadStatus.Error("Tautan eksternal harus diawali http:// atau https://.")
            return
        }

        val totalChunks = current.selectedFile?.estimatedChunks ?: 1
        val tagsList = current.tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }

        viewModelScope.launch {
            _status.value = UploadStatus.Uploading(0, totalChunks)
            val result = repository.uploadMod(
                context = context,
                title = titleTrim,
                summary = summaryTrim,
                description = descTrim,
                category = current.category,
                subCategory = current.subCategory,
                format = current.format,
                modVersion = current.modVersion,
                mcVersion = current.mcVersion,
                changelog = current.changelog,
                tags = tagsList,
                coverPreset = current.coverPreset.name,
                coverUri = current.coverUri,
                selectedFile = current.selectedFile,
                externalUrl = urlTrim.ifBlank { null },
                onProgress = { uploaded, total ->
                    _status.value = UploadStatus.Uploading(uploaded, total)
                }
            )
            result.onSuccess { modId ->
                _status.value = UploadStatus.Success(modId)
                _form.value = UploadFormState()
            }.onFailure { err ->
                _status.value = UploadStatus.Error(err.localizedMessage ?: "Gagal mengunggah mod ke cloud.")
            }
        }
    }

    fun resetStatus() {
        _status.value = UploadStatus.Idle
    }
}
