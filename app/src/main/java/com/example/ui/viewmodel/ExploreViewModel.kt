package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ModRepository
import com.example.model.ModCategory
import com.example.model.ModFormat
import com.example.model.ModItem
import com.example.model.ModSubCategory
import com.example.model.SortOption
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ExploreFilterState(
    val searchQuery: String = "",
    val category: ModCategory = ModCategory.ALL,
    val subCategory: ModSubCategory = ModSubCategory.ALL,
    val format: ModFormat? = null,
    val mcVersion: String = "Semua",
    val sortOption: SortOption = SortOption.POPULAR,
    val recentSearches: List<String> = emptyList()
)

data class ExploreData(
    val allCount: Int,
    val featuredMods: List<ModItem>,
    val filteredMods: List<ModItem>,
    val categoryCounts: Map<ModCategory, Int>
)

class ExploreViewModel(
    private val repository: ModRepository,
    @Suppress("unused") private val currentUserId: String
) : ViewModel() {

    private val _filters = MutableStateFlow(ExploreFilterState())
    val filters: StateFlow<ExploreFilterState> = _filters.asStateFlow()

    private val rawModsState: StateFlow<UiState<List<ModItem>>> = repository.observePublicMods()
        .map<List<ModItem>, UiState<List<ModItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing public mods", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat katalog mod."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val exploreState: StateFlow<UiState<ExploreData>> = combine(rawModsState, _filters) { rawState, filter ->
        when (rawState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(rawState.message)
            is UiState.Success -> {
                val allMods = rawState.data
                val counts = ModCategory.entries.associateWith { cat ->
                    if (cat == ModCategory.ALL) allMods.size
                    else allMods.count { it.category == cat.name }
                }
                val featured = allMods
                    .sortedByDescending { it.downloadCount * 2 + (it.ratingAvg * 10).toLong() }
                    .take(5)

                val query = filter.searchQuery.trim().lowercase()
                val filtered = allMods.filter { mod ->
                    val matchesCategory = filter.category == ModCategory.ALL || mod.category == filter.category.name
                    val matchesSub = filter.subCategory == ModSubCategory.ALL || mod.subCategory == filter.subCategory.name
                    val matchesFormat = filter.format == null || mod.format == filter.format.name
                    val matchesMc = filter.mcVersion == "Semua" ||
                        mod.mcVersion.contains(filter.mcVersion.removeSuffix("+"), ignoreCase = true)
                    val matchesQuery = query.isEmpty() ||
                        mod.title.lowercase().contains(query) ||
                        mod.summary.lowercase().contains(query) ||
                        mod.authorName.lowercase().contains(query) ||
                        mod.tags.any { it.lowercase().contains(query) }
                    matchesCategory && matchesSub && matchesFormat && matchesMc && matchesQuery
                }.let { list ->
                    when (filter.sortOption) {
                        SortOption.POPULAR -> list.sortedByDescending { it.downloadCount }
                        SortOption.NEWEST -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                        SortOption.TOP_RATED -> list.sortedByDescending { it.ratingAvg }
                    }
                }

                UiState.Success(
                    ExploreData(
                        allCount = allMods.size,
                        featuredMods = featured,
                        filteredMods = filtered,
                        categoryCounts = counts
                    )
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun onSearchQueryChange(query: String) {
        _filters.update { it.copy(searchQuery = query) }
    }

    fun commitSearchToHistory(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        _filters.update { state ->
            val updated = (listOf(clean) + state.recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(6)
            state.copy(recentSearches = updated)
        }
    }

    fun selectCategory(category: ModCategory) {
        _filters.update { it.copy(category = category) }
    }

    fun selectSubCategory(subCategory: ModSubCategory) {
        _filters.update { it.copy(subCategory = subCategory) }
    }

    fun selectFormat(format: ModFormat?) {
        _filters.update { it.copy(format = format) }
    }

    fun selectMcVersion(version: String) {
        _filters.update { it.copy(mcVersion = version) }
    }

    fun selectSortOption(sortOption: SortOption) {
        _filters.update { it.copy(sortOption = sortOption) }
    }

    fun clearFilters() {
        _filters.update {
            ExploreFilterState(recentSearches = it.recentSearches)
        }
    }

    private companion object {
        const val TAG = "ExploreVM"
    }
}
