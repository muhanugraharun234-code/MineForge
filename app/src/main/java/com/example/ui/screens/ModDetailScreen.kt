package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FileTransferManager
import com.example.model.ModItem
import com.example.model.ModReview
import com.example.model.formatByteSize
import com.example.model.formatCountCompact
import com.example.ui.components.FormatBadge
import com.example.ui.components.ModCoverArtwork
import com.example.ui.components.RgbProgressBar
import com.example.ui.components.rgbAnimatedBorder
import com.example.ui.components.springPressScale
import com.example.ui.theme.CardBlueSurface
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedBlueSurface
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.OutlineBlue
import com.example.ui.theme.RgbAmber
import com.example.ui.theme.RgbCyan
import com.example.ui.theme.RgbEmerald
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.DownloadProgressState
import com.example.ui.viewmodel.ModDetailViewModel
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModDetailScreen(
    viewModel: ModDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val modState by viewModel.modState.collectAsStateWithLifecycle()
    val reviewsState by viewModel.reviewsState.collectAsStateWithLifecycle()
    val isBookmarked by viewModel.isBookmarked.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var userRating by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }

    when (val state = modState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RgbCyan)
            }
        }

        is UiState.Error -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.message, color = ErrorCrimson, style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Kembali") }
            }
        }

        is UiState.Success -> {
            val mod = state.data
            if (mod == null) {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Mod tidak ditemukan atau sudah dihapus.", color = TextSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onBack) { Text("Kembali") }
                }
                return
            }

            LaunchedEffect(mod.id, mod.fileName) {
                viewModel.checkLocalFile(context, mod.fileName)
            }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Cover Header
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    ) {
                        ModCoverArtwork(
                            coverBase64 = mod.coverBase64,
                            coverPreset = mod.coverPreset,
                            contentDescription = "Sampul ${mod.title}",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            DeepObsidian.copy(alpha = 0.45f),
                                            DeepObsidian.copy(alpha = 0.25f),
                                            DeepObsidian
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(DeepObsidian.copy(alpha = 0.72f))
                                    .testTag("detail_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Kembali",
                                    tint = TextPrimary
                                )
                            }

                            IconButton(
                                onClick = { viewModel.toggleBookmark(mod) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(DeepObsidian.copy(alpha = 0.72f))
                                    .testTag("bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Favorit",
                                    tint = if (isBookmarked) RgbCyan else TextPrimary
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FormatBadge(label = mod.categoryEnum().label, accentColor = ElectricBlue)
                                FormatBadge(label = mod.formatEnum().extension, accentColor = RgbCyan)
                                FormatBadge(label = "MC ${mod.mcVersion}", accentColor = RgbAmber)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = mod.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = RgbCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Oleh ${mod.authorName} • ${mod.modVersion}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Stats Bar
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(CardBlueSurface)
                            .border(1.dp, OutlineBlue.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatBadge("Unduhan", formatCountCompact(mod.downloadCount), RgbCyan)
                        StatBadge(
                            "Rating",
                            if (mod.ratingCount > 0) String.format("%.1f (%d)", mod.ratingAvg, mod.ratingCount) else "Baru",
                            RgbAmber
                        )
                        StatBadge("Ukuran", formatByteSize(mod.fileSizeBytes), ElectricBlue)
                    }
                }

                // Download Action Panel with RGB Animated Border
                item {
                    DownloadActionPanel(
                        mod = mod,
                        downloadState = downloadState,
                        onStartDownload = { viewModel.startDownload(context, mod) },
                        onOpenLocalFile = { file ->
                            val intent = FileTransferManager.openOrShareModFile(context, file)
                            runCatching { context.startActivity(intent) }
                                .onFailure {
                                    Toast.makeText(context, "File tersimpan di Downloads/CraftVault.", Toast.LENGTH_SHORT).show()
                                }
                        },
                        onOpenExternalUrl = { url ->
                            viewModel.recordExternalDownload(mod.id)
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }.onFailure {
                                Toast.makeText(context, "Tautan eksternal tidak valid.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // Content Tabs
                item {
                    val tabs = listOf("Deskripsi", "Changelog & File", "Ulasan")
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MidnightNavy,
                        contentColor = RgbCyan,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = RgbCyan
                            )
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        tabs.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selectedTab == idx) RgbCyan else TextSecondary
                                    )
                                }
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(CardBlueSurface)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Topik: ${mod.subCategoryEnum().label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricBlue
                                )
                                Text(
                                    text = mod.summary,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = mod.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                if (mod.tags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        mod.tags.forEach { tag ->
                                            FormatBadge(label = "#$tag", accentColor = ElectricBlue)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(CardBlueSurface)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Catatan Rilis (${mod.modVersion})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = mod.changelog.ifBlank { "Tidak ada catatan perubahan tambahan." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Informasi Berkas", style = MaterialTheme.typography.titleSmall, color = RgbCyan)
                                InfoRow("Nama File", mod.fileName)
                                InfoRow("Format", mod.formatEnum().extension)
                                InfoRow("Ukuran", formatByteSize(mod.fileSizeBytes))
                                InfoRow("Versi Minecraft", mod.mcVersion)
                                InfoRow("Paket Cloud", if (mod.chunkCount > 0) "${mod.chunkCount} bagian" else "Mirror Eksternal")
                            }
                        }
                    }

                    else -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(CardBlueSurface)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Beri Rating & Ulasan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (1..5).forEach { star ->
                                        IconButton(
                                            onClick = { userRating = star },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (star <= userRating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                contentDescription = "Bintang $star",
                                                tint = RgbAmber,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = reviewComment,
                                    onValueChange = { reviewComment = it },
                                    label = { Text("Tulis ulasan Anda") },
                                    minLines = 2,
                                    maxLines = 4,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = RgbCyan,
                                        unfocusedBorderColor = OutlineBlue,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("review_comment_input")
                                )
                                Button(
                                    onClick = {
                                        viewModel.submitReview(mod, userRating, reviewComment)
                                        reviewComment = ""
                                    },
                                    enabled = reviewComment.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("submit_review_button")
                                ) {
                                    Icon(Icons.Rounded.Send, contentDescription = null, tint = RgbCyan)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Kirim Ulasan", color = TextPrimary)
                                }
                            }
                        }

                        when (val rState = reviewsState) {
                            is UiState.Success -> {
                                if (rState.data.isEmpty()) {
                                    item {
                                        Text(
                                            text = "Belum ada ulasan. Jadilah yang pertama mengulas mod ini!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                } else {
                                    items(rState.data, key = { it.id }) { rev ->
                                        ReviewCard(
                                            review = rev,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                }
                            }
                            is UiState.Loading -> {
                                item {
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = ElectricBlue)
                                    }
                                }
                            }
                            is UiState.Error -> {
                                item {
                                    Text(
                                        text = rState.message,
                                        color = ErrorCrimson,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadActionPanel(
    mod: ModItem,
    downloadState: DownloadProgressState,
    onStartDownload: () -> Unit,
    onOpenLocalFile: (java.io.File) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .rgbAnimatedBorder(borderWidth = 2.dp, cornerRadius = 20.dp, glowAlpha = 0.34f)
            .clip(shape)
            .background(CardBlueSurface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (downloadState) {
            is DownloadProgressState.Idle -> {
                if (mod.chunkCount > 0L) {
                    Button(
                        onClick = onStartDownload,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .springPressScale()
                            .testTag("download_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = RgbCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Download (${formatByteSize(mod.fileSizeBytes)})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }

            is DownloadProgressState.Downloading -> {
                Text(
                    text = "Mengunduh paket (${downloadState.currentChunk} / ${downloadState.totalChunks} bagian)...",
                    style = MaterialTheme.typography.labelLarge,
                    color = RgbCyan
                )
                RgbProgressBar(progress = downloadState.progress)
            }

            is DownloadProgressState.Completed -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = RgbEmerald)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tersimpan di Downloads/CraftVault/${downloadState.file.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RgbEmerald
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onOpenLocalFile(downloadState.file) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("open_downloaded_button")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = RgbCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Impor ke Minecraft", color = TextPrimary)
                    }
                    if (mod.chunkCount > 0L) {
                        OutlinedButton(
                            onClick = onStartDownload,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Unduh ulang", tint = RgbCyan)
                        }
                    }
                }
            }

            is DownloadProgressState.Error -> {
                Text(downloadState.message, color = ErrorCrimson, style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = onStartDownload,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Coba Unduh Lagi", color = TextPrimary)
                }
            }
        }

        val mirror = mod.externalUrl
        if (!mirror.isNullOrBlank()) {
            OutlinedButton(
                onClick = { onOpenExternalUrl(mirror) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("external_mirror_button")
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = ElectricBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download via Tautan Mirror Eksternal", color = ElectricBlue)
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, accent: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Text(text = value, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
}

@Composable
private fun ReviewCard(review: ModReview, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedBlueSurface.copy(alpha = 0.7f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, OutlineBlue.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = review.userName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = RgbAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(text = "${review.rating}/5", style = MaterialTheme.typography.labelSmall, color = RgbAmber)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = review.comment, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}
