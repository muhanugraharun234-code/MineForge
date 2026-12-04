package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.model.LocalDownloadRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class SelectedFileInfo(
    val uri: Uri,
    val fileName: String,
    val fileSizeBytes: Long,
    val estimatedChunks: Int
)

object FileTransferManager {
    const val CHUNK_RAW_BYTES = 500_000 // ~667 KB Base64, safely under Firestore 1 MB limit

    suspend fun inspectSelectedFile(context: Context, uri: Uri): Result<SelectedFileInfo> =
        withContext(Dispatchers.IO) {
            try {
                var displayName = "addon_package.mcaddon"
                var fileSize = -1L

                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIndex >= 0) {
                            cursor.getString(nameIndex)?.let { if (it.isNotBlank()) displayName = it }
                        }
                        if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                            fileSize = cursor.getLong(sizeIndex)
                        }
                    }
                }

                if (fileSize <= 0L) {
                    var counted = 0L
                    val buf = ByteArray(16 * 1024)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            counted += read
                        }
                    }
                    fileSize = counted
                }

                if (fileSize <= 0L) {
                    return@withContext Result.failure(IllegalArgumentException("File kosong atau tidak dapat dibaca."))
                }

                val chunks = ((fileSize + CHUNK_RAW_BYTES - 1) / CHUNK_RAW_BYTES).toInt().coerceAtLeast(1)
                if (chunks > 500) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Ukuran file melebihi batas transfer langsung (250 MB). Gunakan tautan mirror eksternal untuk file ini.")
                    )
                }

                Result.success(
                    SelectedFileInfo(
                        uri = uri,
                        fileName = displayName,
                        fileSizeBytes = fileSize,
                        estimatedChunks = chunks
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun readChunksFromUri(
        context: Context,
        uri: Uri,
        onChunkReady: suspend (index: Int, base64: String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Gagal membuka file dari penyimpanan."))
            var chunkIndex = 0
            stream.use { input ->
                val buffer = ByteArray(CHUNK_RAW_BYTES)
                while (true) {
                    var offset = 0
                    while (offset < CHUNK_RAW_BYTES) {
                        val read = input.read(buffer, offset, CHUNK_RAW_BYTES - offset)
                        if (read == -1) break
                        offset += read
                    }
                    if (offset == 0) break
                    val encoded = Base64.encodeToString(buffer, 0, offset, Base64.NO_WRAP)
                    onChunkReady(chunkIndex, encoded)
                    chunkIndex++
                }
            }
            Result.success(chunkIndex)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun compressCoverToBase64(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
                val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return@withContext null
                val maxWidth = 720
                val ratio = if (original.width > maxWidth) maxWidth.toFloat() / original.width else 1f
                val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
                val scaled = if (ratio < 1f) {
                    Bitmap.createScaledBitmap(original, targetW, targetH, true)
                } else {
                    original
                }
                val out = ByteArrayOutputStream()
                var quality = 80
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                while (out.size() > 110_000 && quality > 35) {
                    out.reset()
                    quality -= 15
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                }
                if (scaled !== original) scaled.recycle()
                original.recycle()
                val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (base64.length <= 175_000) base64 else null
            } catch (_: Exception) {
                null
            }
        }

    fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun getAppDownloadsDir(context: Context): File {
        val dir = File(context.filesDir, "downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        return if (cleaned.isBlank()) "craftvault_mod.mcaddon" else cleaned
    }

    suspend fun exportToPublicDownloads(context: Context, sourceFile: File, displayName: String) {
        withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                        put(MediaStore.Downloads.MIME_TYPE, guessMimeType(displayName))
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/CraftVault")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (itemUri != null) {
                        resolver.openOutputStream(itemUri)?.use { out ->
                            sourceFile.inputStream().use { input ->
                                input.copyTo(out)
                            }
                        }
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(itemUri, values, null, null)
                    }
                }
            } catch (_: Exception) {
                // App-private downloads directory remains accessible even if MediaStore copy fails
            }
        }
    }

    fun listLocalDownloads(context: Context): List<LocalDownloadRecord> {
        val dir = getAppDownloadsDir(context)
        val files = dir.listFiles()?.filter { it.isFile } ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }.map { file ->
            LocalDownloadRecord(
                modId = file.nameWithoutExtension,
                fileName = file.name,
                filePath = file.absolutePath,
                fileSizeBytes = file.length(),
                downloadedAtMillis = file.lastModified()
            )
        }
    }

    fun findLocalFile(context: Context, fileName: String): File? {
        val safe = sanitizeFileName(fileName)
        val file = File(getAppDownloadsDir(context), safe)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun deleteLocalDownload(filePath: String): Boolean {
        return try {
            File(filePath).delete()
        } catch (_: Exception) {
            false
        }
    }

    fun openOrShareModFile(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val mime = guessMimeType(file.name)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return if (viewIntent.resolveActivity(context.packageManager) != null) {
            Intent.createChooser(viewIntent, "Buka ${file.name} dengan Minecraft / Aplikasi")
        } else {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(sendIntent, "Bagikan / Impor ${file.name}")
        }
    }

    private fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext == "zip") return "application/zip"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    fun writeChunkStream(targetFile: File, append: Boolean, dataBase64: String) {
        val bytes = Base64.decode(dataBase64, Base64.DEFAULT)
        FileOutputStream(targetFile, append).use { fos ->
            fos.write(bytes)
        }
    }
}
