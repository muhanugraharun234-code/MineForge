package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ModCategory
import com.example.model.ModFormat
import com.example.model.ModSubCategory
import com.example.model.SortOption
import com.example.ui.components.FeaturedModCard
import com.example.ui.components.ModCatalogCard
import com.example.ui.components.RgbShimmerCard
import com.example.ui.components.rgbAnimatedBorder
import com.example.ui.components.springPressScale
import com.example.ui.theme.CardBlueSurface
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedBlueSurface
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.OutlineBlue
import com.example.ui.theme.RgbCyan
import com.example.ui.theme.RgbMagenta
import com.example.ui.theme.RgbViolet
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ExploreViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    onModClick: (String) -> Unit,
    onNavigateToUpload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val exploreState by viewModel.exploreState.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    var isSearchFocused by remember { mutableStateOf(false) }
    var showAdvancedFilters by remember { mutableStateOf(false) }

    val quickKeywords = remember { listOf("Senjata", "Tech", "Boss", "UI", "Furniture", "RPG") }
    val mcVersions = remember { listOf("Semua", "1.21+", "1.20", "1.19") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Cyber Brand Header + Upload CTA
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(RgbCyan)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CRAFTVAULT",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Hub Mod & Addon Minecraft RGB",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .springPressScale()
                            .rgbAnimatedBorder(borderWidth = 1.6.dp, cornerRadius = 14.dp, glowAlpha = 0.3f)
                    ) {
                        Button(
                            onClick = onNavigateToUpload,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalBlue,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("header_upload_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = "Upload Mod",
                                tint = RgbCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 2. Real-time Search Bar with Animated RGB Focus Ring
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .rgbAnimatedBorder(
                            borderWidth = if (isSearchFocused || filters.searchQuery.isNotEmpty()) 2.dp else 1.2.dp,
                            cornerRadius = 18.dp,
                            enabled = true,
                            glowAlpha = if (isSearchFocused) 0.38f else 0.16f
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(CardBlueSurface)
                ) {
                    OutlinedTextField(
                        value = filters.searchQuery,
                        onValueChange = { viewModel.onSearchQueryChange(it) },
                        placeholder = {
                            Text(
                                text = "Cari mod, addon, kreator, atau tag...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Cari",
                                tint = if (isSearchFocused) RgbCyan else ElectricBlue
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (filters.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.onSearchQueryChange("") },
                                        modifier = Modifier.testTag("clear_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Hapus pencarian",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showAdvancedFilters = !showAdvancedFilters },
                                    modifier = Modifier.testTag("toggle_filters_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Filter lanjutan",
                                        tint = if (showAdvancedFilters) RgbCyan else TextSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                viewModel.commitSearchToHistory(filters.searchQuery)
                                focusManager.clearFocus()
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                            unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = RgbCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .testTag("search_input")
                    )
                }

                // Quick suggestions & recent searches
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (filters.recentSearches.isNotEmpty()) {
                        items(filters.recentSearches) { history ->
                            SuggestionPill(
                                label = history,
                                icon = Icons.Rounded.History,
                                isHighlight = false,
                                onClick = { viewModel.onSearchQueryChange(history) }
                            )
                        }
                    }
                    items(quickKeywords) { kw ->
                        SuggestionPill(
                            label = kw,
                            icon = Icons.Rounded.AutoAwesome,
                            isHighlight = filters.searchQuery.equals(kw, ignoreCase = true),
                            onClick = {
                                viewModel.onSearchQueryChange(kw)
                                viewModel.commitSearchToHistory(kw)
                            }
                        )
                    }
                }
            }
        }

        // 3. Category System (Main Category Cards/Chips with Live Counts)
        item {
            val counts = (exploreState as? UiState.Success)?.data?.categoryCounts ?: emptyMap()
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Category,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Kategori Utama",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    if (filters.category != ModCategory.ALL ||
                        filters.subCategory != ModSubCategory.ALL ||
                        filters.format != null ||
                        filters.mcVersion != "Semua" ||
                        filters.searchQuery.isNotBlank()
                    ) {
                        TextButton(
                            onClick = { viewModel.clearFilters() },
                            modifier = Modifier.testTag("reset_filters_button")
                        ) {
                            Text("Reset Filter", color = RgbCyan)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ModCategory.entries) { category ->
                        val selected = filters.category == category
                        val count = counts[category] ?: 0
                        CategoryCardChip(
                            category = category,
                            count = count,
                            selected = selected,
                            onClick = { viewModel.selectCategory(category) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Sub-category topic chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ModSubCategory.entries) { sub ->
                        val selected = filters.subCategory == sub
                        FilterChipPill(
                            label = sub.label,
                            selected = selected,
                            onClick = { viewModel.selectSubCategory(sub) },
                            testTag = "subcategory_chip_${sub.name}"
                        )
                    }
                }
            }
        }

        // 4. Sort Options (Tanggal Unggah / Jumlah Unduhan / Rating) + Advanced Format/Version Filters
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = null,
                        tint = RgbCyan,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Urutkan:",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SortOption.entries) { sort ->
                            val icon = when (sort) {
                                SortOption.POPULAR -> Icons.Rounded.TrendingUp
                                SortOption.NEWEST -> Icons.Rounded.Schedule
                                SortOption.TOP_RATED -> Icons.Rounded.Star
                            }
                            SortChipPill(
                                label = sort.label,
                                icon = icon,
                                selected = filters.sortOption == sort,
                                onClick = { viewModel.selectSortOption(sort) },
                                testTag = "sort_chip_${sort.name}"
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showAdvancedFilters) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        Text(
                            text = "Format File:",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChipPill(
                                    label = "Semua Format",
                                    selected = filters.format == null,
                                    onClick = { viewModel.selectFormat(null) },
                                    testTag = "format_chip_ALL"
                                )
                            }
                            items(ModFormat.entries) { fmt ->
                                FilterChipPill(
                                    label = fmt.extension,
                                    selected = filters.format == fmt,
                                    onClick = { viewModel.selectFormat(fmt) },
                                    testTag = "format_chip_${fmt.name}"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Versi Minecraft:",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(mcVersions) { ver ->
                                FilterChipPill(
                                    label = ver,
                                    selected = filters.mcVersion == ver,
                                    onClick = { viewModel.selectMcVersion(ver) },
                                    testTag = "version_chip_$ver"
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. State-driven Content (Loading, Error, Featured Carousel, Filtered List)
        when (val state = exploreState) {
            is UiState.Loading -> {
                items(4) {
                    RgbShimmerCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(112.dp)
                    )
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        color = ErrorCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .border(1.dp, ErrorCrimson.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Gagal Memuat Katalog",
                                style = MaterialTheme.typography.titleMedium,
                                color = ErrorCrimson
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                val data = state.data

                // Featured Carousel (only when no active text query narrows the list)
                if (data.featuredMods.isNotEmpty() && filters.searchQuery.isBlank() && filters.category == ModCategory.ALL) {
                    item {
                        Column {
                            Text(
                                text = "Sorotan Populer",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(data.featuredMods, key = { "feat_${it.id}" }) { mod ->
                                    FeaturedModCard(
                                        mod = mod,
                                        onClick = { onModClick(mod.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Result Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (filters.searchQuery.isNotBlank()) {
                                "Hasil untuk \"${filters.searchQuery.trim()}\""
                            } else {
                                "Katalog ${filters.category.label}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${data.filteredMods.size} item",
                            style = MaterialTheme.typography.labelSmall,
                            color = RgbCyan
                        )
                    }
                }

                if (data.filteredMods.isEmpty()) {
                    item {
                        EmptyCatalogState(
                            hasModsInCloud = data.allCount > 0,
                            onResetFilters = { viewModel.clearFilters() },
                            onUploadClick = onNavigateToUpload,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    itemsIndexed(
                        items = data.filteredMods,
                        key = { _, item -> item.id }
                    ) { index, mod ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + slideInVertically { (index.coerceAtMost(5) + 1) * 16 }
                        ) {
                            ModCatalogCard(
                                mod = mod,
                                onClick = { onModClick(mod.id) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCardChip(
    category: ModCategory,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (category) {
        ModCategory.ALL -> Icons.Rounded.AutoAwesome
        ModCategory.MOD -> Icons.Rounded.Extension
        ModCategory.ADDON -> Icons.Rounded.Layers
        ModCategory.BEHAVIOR_PACK -> Icons.Rounded.Tune
        ModCategory.RESOURCE_PACK -> Icons.Rounded.Palette
    }
    val accent = when (category) {
        ModCategory.ALL -> RgbCyan
        ModCategory.MOD -> ElectricBlue
        ModCategory.ADDON -> RgbCyan
        ModCategory.BEHAVIOR_PACK -> RgbViolet
        ModCategory.RESOURCE_PACK -> RgbMagenta
    }
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .springPressScale()
            .rgbAnimatedBorder(
                borderWidth = 1.8.dp,
                cornerRadius = 16.dp,
                enabled = selected,
                glowAlpha = 0.35f
            )
            .clip(shape)
            .background(if (selected) ElevatedBlueSurface else CardBlueSurface)
            .then(
                if (!selected) Modifier.border(1.dp, OutlineBlue.copy(alpha = 0.6f), shape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("category_chip_${category.name}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = category.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary
            )
            Text(
                text = "$count tersedia",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else TextMuted
            )
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) RoyalBlue.copy(alpha = 0.28f) else MidnightNavy)
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) ElectricBlue else OutlineBlue.copy(alpha = 0.55f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) RgbCyan else TextSecondary
        )
    }
}

@Composable
private fun SortChipPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) ElectricBlue.copy(alpha = 0.2f) else MidnightNavy)
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = if (selected) RgbCyan else OutlineBlue.copy(alpha = 0.5f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) RgbCyan else TextMuted,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextPrimary else TextSecondary
        )
    }
}

@Composable
private fun SuggestionPill(
    label: String,
    icon: ImageVector,
    isHighlight: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (isHighlight) ElectricBlue.copy(alpha = 0.22f) else CardBlueSurface)
            .border(1.dp, if (isHighlight) RgbCyan else OutlineBlue.copy(alpha = 0.5f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isHighlight) RgbCyan else ElectricBlue,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (isHighlight) TextPrimary else TextSecondary
        )
    }
}

@Composable
private fun EmptyCatalogState(
    hasModsInCloud: Boolean,
    onResetFilters: () -> Unit,
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .rgbAnimatedBorder(borderWidth = 1.6.dp, cornerRadius = 22.dp, glowAlpha = 0.24f)
            .clip(shape)
            .background(CardBlueSurface)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!hasModsInCloud) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_craftvault),
                contentDescription = "Belum ada mod di katalog",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Katalog Masih Kosong",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Jadilah kreator pertama yang membagikan mod atau addon (.mcaddon, .mcpack) di CraftVault!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onUploadClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier.testTag("empty_upload_cta")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = RgbCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Upload Mod Pertama", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.SearchOff,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Tidak Ada Mod yang Cocok",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Coba ubah kata kunci pencarian atau atur ulang filter kategori dan versi.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onResetFilters,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElevatedBlueSurface),
                modifier = Modifier.testTag("empty_reset_filter_button")
            ) {
                Text("Tampilkan Semua Mod", color = RgbCyan)
            }
        }
    }
}
