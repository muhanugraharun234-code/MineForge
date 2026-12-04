package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.model.BookmarkItem
import com.example.model.ModCategory
import com.example.model.ModFormat
import com.example.model.ModItem
import com.example.model.ModReview
import com.example.model.ModSubCategory
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

class ModRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    fun observePublicMods(): Flow<List<ModItem>> = flow {
        requireUserId()
        val path = "mods"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyMods(userId: String): Flow<List<ModItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID pengguna tidak cocok." }
        val path = "mods"
        emitAll(
            db.collection(path)
                .whereEqualTo("authorId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeModDetail(modId: String): Flow<ModItem?> = flow {
        requireUserId()
        require(modId.isNotBlank()) { "ID mod tidak valid" }
        val path = "mods/$modId"
        emitAll(
            db.collection("mods").document(modId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        ModItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeReviews(modId: String): Flow<List<ModReview>> = flow {
        requireUserId()
        require(modId.isNotBlank()) { "ID mod tidak valid" }
        val path = "mods/$modId/reviews"
        emitAll(
            db.collection("mods").document(modId)
                .collection("reviews")
                .whereEqualTo("modStatus", "PUBLISHED")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID pengguna tidak cocok." }
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid)
                .collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookmarkItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun uploadMod(
        context: Context,
        title: String,
        summary: String,
        description: String,
        category: ModCategory,
        subCategory: ModSubCategory,
        format: ModFormat,
        modVersion: String,
        mcVersion: String,
        changelog: String,
        tags: List<String>,
        coverPreset: String,
        coverUri: Uri?,
        selectedFile: SelectedFileInfo?,
        externalUrl: String?,
        onProgress: (uploadedChunks: Int, totalChunks: Int) -> Unit
    ): Result<String> {
        var modDocPath = "mods"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Pengguna belum masuk.")
            val uid = user.uid
            val authorName = (user.displayName?.takeIf { it.isNotBlank() } ?: "CraftCreator").take(80)

            val cleanTitle = title.trim()
            val cleanSummary = summary.trim()
            val cleanDesc = description.trim()
            val cleanModVer = modVersion.trim().ifBlank { "v1.0.0" }.take(30)
            val cleanMcVer = mcVersion.trim().ifBlank { "1.21+" }.take(30)
            val cleanChangelog = changelog.trim().take(2000)
            val cleanExternalUrl = externalUrl?.trim()?.takeIf { it.isNotBlank() }?.take(500)
            val cleanTags = tags.map { it.trim().take(24) }.filter { it.isNotBlank() }.distinct().take(8)

            require(cleanTitle.length in 3..80) { "Judul harus 3–80 karakter." }
            require(cleanSummary.length in 5..160) { "Ringkasan harus 5–160 karakter." }
            require(cleanDesc.length in 10..4000) { "Deskripsi minimal 10 karakter." }
            require(selectedFile != null || cleanExternalUrl != null) {
                "Pilih file mod/addon atau masukkan tautan download eksternal."
            }

            val coverBase64 = if (coverUri != null) {
                FileTransferManager.compressCoverToBase64(context, coverUri)
            } else {
                null
            }

            val modRef = db.collection("mods").document()
            val modId = modRef.id
            modDocPath = modRef.path

            val totalChunks = selectedFile?.estimatedChunks ?: 0
            val fileName = (selectedFile?.fileName ?: "${cleanTitle.lowercase().replace(" ", "_")}${format.extension}")
                .take(160)
            val fileSize = selectedFile?.fileSizeBytes ?: 0L

            val initialStatus = if (totalChunks > 0) "UPLOADING" else "PUBLISHED"

            val createPayload = mutableMapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to authorName,
                "title" to cleanTitle,
                "summary" to cleanSummary,
                "description" to cleanDesc,
                "category" to category.name,
                "subCategory" to subCategory.name,
                "format" to format.name,
                "modVersion" to cleanModVer,
                "mcVersion" to cleanMcVer,
                "fileName" to fileName,
                "fileSizeBytes" to fileSize,
                "chunkCount" to totalChunks.toLong(),
                "coverPreset" to coverPreset,
                "coverBase64" to coverBase64,
                "externalUrl" to cleanExternalUrl,
                "tags" to cleanTags,
                "changelog" to cleanChangelog,
                "status" to initialStatus,
                "downloadCount" to 0L,
                "ratingSum" to 0.0,
                "ratingCount" to 0L,
                "ratingAvg" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.mapValues { it.value!! }

            modRef.set(createPayload).await()

            if (selectedFile != null && totalChunks > 0) {
                var uploadedCount = 0
                val readResult = FileTransferManager.readChunksFromUri(context, selectedFile.uri) { index, base64 ->
                    val chunkRef = modRef.collection("chunks").document("chunk_$index")
                    val chunkPayload = mapOf(
                        "modId" to modId,
                        "authorId" to uid,
                        "chunkIndex" to index.toLong(),
                        "dataBase64" to base64,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    chunkRef.set(chunkPayload).await()
                    uploadedCount++
                    onProgress(uploadedCount, totalChunks)
                }

                if (readResult.isFailure) {
                    runCatching { modRef.delete().await() }
                    val err = readResult.exceptionOrNull() ?: IllegalStateException("Gagal membaca chunk file.")
                    handleFirestoreError(err, OperationType.CREATE, modDocPath)
                    return Result.failure(err)
                }

                val actualChunks = readResult.getOrDefault(totalChunks)
                modRef.update(
                    mapOf(
                        "chunkCount" to actualChunks.toLong(),
                        "status" to "PUBLISHED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(modId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, modDocPath)
            Result.failure(e)
        }
    }

    suspend fun downloadModToDevice(
        context: Context,
        mod: ModItem,
        onProgress: (downloadedChunks: Int, totalChunks: Int) -> Unit
    ): Result<File> {
        val modPath = "mods/${mod.id}"
        return try {
            requireUserId()
            val totalChunks = mod.chunkCount.toInt()
            require(totalChunks > 0) { "Mod ini hanya tersedia lewat tautan eksternal." }

            val safeName = FileTransferManager.sanitizeFileName(mod.fileName)
            val targetFile = File(FileTransferManager.getAppDownloadsDir(context), safeName)
            val tempFile = File(context.cacheDir, "dl_${mod.id}_$safeName")

            withContext(Dispatchers.IO) {
                if (tempFile.exists()) tempFile.delete()
            }

            for (index in 0 until totalChunks) {
                val chunkPath = "mods/${mod.id}/chunks/chunk_$index"
                val snapshot = db.collection("mods").document(mod.id)
                    .collection("chunks").document("chunk_$index")
                    .get()
                    .await()

                val base64 = snapshot.getString("dataBase64")
                    ?: throw IllegalStateException("Bagian file ($index) tidak ditemukan di server ($chunkPath).")

                withContext(Dispatchers.IO) {
                    FileTransferManager.writeChunkStream(tempFile, append = index > 0, dataBase64 = base64)
                }
                onProgress(index + 1, totalChunks)
            }

            withContext(Dispatchers.IO) {
                if (targetFile.exists()) targetFile.delete()
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            FileTransferManager.exportToPublicDownloads(context, targetFile, safeName)

            // Increment download counter safely
            incrementDownloadCount(mod.id)

            Result.success(targetFile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, modPath)
            Result.failure(e)
        }
    }

    suspend fun incrementDownloadCount(modId: String): Result<Unit> {
        val path = "mods/$modId"
        return try {
            requireUserId()
            db.collection("mods").document(modId)
                .update("downloadCount", FieldValue.increment(1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReview(mod: ModItem, rating: Int, comment: String): Result<Unit> {
        val path = "mods/${mod.id}/reviews"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Pengguna harus masuk.")
            val uid = user.uid
            val userName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Crafter").take(80)
            val cleanComment = comment.trim().take(600)
            require(rating in 1..5) { "Rating harus 1–5 bintang." }
            require(cleanComment.isNotEmpty()) { "Komentar ulasan tidak boleh kosong." }

            val reviewRef = db.collection("mods").document(mod.id)
                .collection("reviews").document(uid)
            val existingReview = reviewRef.get().await()

            val oldRating = if (existingReview.exists()) {
                (existingReview.getLong("rating") ?: 0L).toInt()
            } else {
                0
            }

            if (existingReview.exists()) {
                reviewRef.update(
                    mapOf(
                        "rating" to rating.toLong(),
                        "comment" to cleanComment,
                        "userName" to userName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                reviewRef.set(
                    mapOf(
                        "modId" to mod.id,
                        "modStatus" to "PUBLISHED",
                        "userId" to uid,
                        "userName" to userName,
                        "rating" to rating.toLong(),
                        "comment" to cleanComment,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Recompute aggregates cleanly from mod + delta
            val modSnap = db.collection("mods").document(mod.id).get().await()
            val curSum = (modSnap.get("ratingSum") as? Number)?.toDouble() ?: mod.ratingSum
            val curCount = (modSnap.get("ratingCount") as? Number)?.toLong() ?: mod.ratingCount

            val newCount = if (existingReview.exists()) curCount.coerceAtLeast(1L) else curCount + 1L
            val newSum = (curSum - oldRating + rating).coerceAtLeast(0.0)
            val newAvg = if (newCount > 0L) (newSum / newCount).coerceIn(0.0, 5.0) else 0.0

            db.collection("mods").document(mod.id)
                .update(
                    mapOf(
                        "ratingSum" to newSum,
                        "ratingCount" to newCount,
                        "ratingAvg" to newAvg
                    )
                ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(mod: ModItem, currentlyBookmarked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login."))
        val path = "users/$uid/bookmarks/${mod.id}"
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("bookmarks").document(mod.id)
            if (currentlyBookmarked) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "modId" to mod.id,
                        "title" to mod.title.take(80),
                        "category" to mod.category,
                        "format" to mod.format,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMyMod(modId: String): Result<Unit> {
        val path = "mods/$modId"
        return try {
            val uid = requireUserId()
            val modRef = db.collection("mods").document(modId)
            val chunksSnap = modRef.collection("chunks")
                .whereEqualTo("authorId", uid)
                .get()
                .await()

            for (doc in chunksSnap.documents) {
                doc.reference.delete().await()
            }
            modRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
