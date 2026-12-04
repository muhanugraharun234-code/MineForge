package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ModCategory(val label: String, val badge: String) {
    ALL("Semua", "ALL"),
    MOD("Mod", "MOD"),
    ADDON("Addon", "ADDON"),
    BEHAVIOR_PACK("Behavior Pack", "BP"),
    RESOURCE_PACK("Resource Pack", "RP");

    companion object {
        fun fromRaw(raw: String): ModCategory =
            entries.firstOrNull { it.name == raw && it != ALL } ?: ADDON
    }
}

enum class ModSubCategory(val label: String) {
    ALL("Semua Topik"),
    WEAPONS_ARMOR("Senjata & Armor"),
    MOBS_BOSSES("Mob & Boss"),
    TECH_REDSTONE("Teknologi & Redstone"),
    BIOMES_WORLDS("Bioma & Dunia"),
    UTILITY_UI("Utilitas & UI"),
    MAGIC_RPG("Sihir & RPG"),
    SURVIVAL("Survival"),
    FURNITURE("Furnitur & Dekorasi");

    companion object {
        fun fromRaw(raw: String): ModSubCategory =
            entries.firstOrNull { it.name == raw && it != ALL } ?: UTILITY_UI
    }
}

enum class ModFormat(val extension: String, val label: String) {
    MCADDON(".mcaddon", "MCADDON"),
    MCPACK(".mcpack", "MCPACK"),
    MCWORLD(".mcworld", "MCWORLD"),
    ZIP(".zip", "ZIP");

    companion object {
        fun fromRaw(raw: String): ModFormat =
            entries.firstOrNull { it.name == raw } ?: MCADDON

        fun fromFileName(fileName: String): ModFormat {
            val lower = fileName.lowercase()
            return when {
                lower.endsWith(".mcaddon") -> MCADDON
                lower.endsWith(".mcpack") -> MCPACK
                lower.endsWith(".mcworld") -> MCWORLD
                else -> ZIP
            }
        }
    }
}

enum class CoverPreset(val label: String) {
    TECH("Teknologi RGB"),
    COMBAT("Senjata & Boss"),
    WORLD("Bioma & Dunia");

    companion object {
        fun fromRaw(raw: String): CoverPreset =
            entries.firstOrNull { it.name == raw } ?: TECH
    }
}

enum class SortOption(val label: String) {
    POPULAR("Terpopuler"),
    NEWEST("Terbaru"),
    TOP_RATED("Rating Tertinggi")
}

@Keep
@IgnoreExtraProperties
data class ModItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val summary: String = "",
    val description: String = "",
    val category: String = ModCategory.ADDON.name,
    val subCategory: String = ModSubCategory.WEAPONS_ARMOR.name,
    val format: String = ModFormat.MCADDON.name,
    val modVersion: String = "v1.0.0",
    val mcVersion: String = "1.21+",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val chunkCount: Long = 0L,
    val coverPreset: String = CoverPreset.TECH.name,
    val coverBase64: String? = null,
    val externalUrl: String? = null,
    val tags: List<String> = emptyList(),
    val changelog: String = "",
    val status: String = "PUBLISHED",
    val downloadCount: Long = 0L,
    val ratingSum: Double = 0.0,
    val ratingCount: Long = 0L,
    val ratingAvg: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ModCategory = ModCategory.fromRaw(category)
    fun subCategoryEnum(): ModSubCategory = ModSubCategory.fromRaw(subCategory)
    fun formatEnum(): ModFormat = ModFormat.fromRaw(format)
    fun coverPresetEnum(): CoverPreset = CoverPreset.fromRaw(coverPreset)
}

@Keep
@IgnoreExtraProperties
data class ModChunk(
    @DocumentId val id: String = "",
    val modId: String = "",
    val authorId: String = "",
    val chunkIndex: Long = 0L,
    val dataBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModReview(
    @DocumentId val id: String = "",
    val modId: String = "",
    val modStatus: String = "PUBLISHED",
    val userId: String = "",
    val userName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modId: String = "",
    val title: String = "",
    val category: String = ModCategory.ADDON.name,
    val format: String = ModFormat.MCADDON.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class LocalDownloadRecord(
    val modId: String,
    val fileName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val downloadedAtMillis: Long
)

fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return "Link Eksternal"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format("%.2f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}

fun formatCountCompact(count: Long): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
        count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}
