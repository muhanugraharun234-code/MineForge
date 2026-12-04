package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CoverPreset
import com.example.model.ModCategory
import com.example.model.ModFormat
import com.example.model.ModSubCategory
import com.example.model.formatByteSize
import com.example.ui.components.RgbProgressBar
import com.example.ui.components.rgbAnimatedBorder
import com.example.ui.components.springPressScale
import com.example.ui.theme.CardBlueSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedBlueSurface
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.OutlineBlue
import com.example.ui.theme.RgbCyan
import com.example.ui.theme.RgbEmerald
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.UploadStatus
import com.example.ui.viewmodel.UploadViewModel

@Composable
fun UploadScreen(
    viewModel: UploadViewModel,
    onModPublished: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val form by viewModel.form.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { viewModel.onFilePicked(context, it) }
        }
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            viewModel.updateCoverUri(uri)
        }
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RgbCyan,
        unfocusedBorderColor = OutlineBlue,
        focusedLabelColor = RgbCyan,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = RgbCyan
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Studio Kreator CraftVault",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Unggah mod atau addon (.mcaddon, .mcpack, .mcworld, .zip) langsung ke komunitas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Success Banner
        if (status is UploadStatus.Success) {
            val publishedId = (status as UploadStatus.Success).modId
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .rgbAnimatedBorder(borderWidth = 2.dp, cornerRadius = 20.dp, glowAlpha = 0.35f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CardBlueSurface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = RgbEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Berhasil Dipublikasikan!",
                            style = MaterialTheme.typography.titleMedium,
                            color = RgbEmerald
                        )
                    }
                    Text(
                        text = "Mod Anda kini aktif di katalog komunitas CraftVault.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                viewModel.resetStatus()
                                onModPublished(publishedId)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Buka Halaman Mod", color = TextPrimary)
                        }
                        OutlinedButton(onClick = { viewModel.resetStatus() }) {
                            Text("Upload Lagi", color = RgbCyan)
                        }
                    }
                }
            }
        }

        // Step 1: File & Mirror URL
        item {
            SectionCard(title = "1. Berkas Mod / Addon") {
                if (form.selectedFile == null) {
                    OutlinedButton(
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("pick_mod_file_button")
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = RgbCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pilih File (.mcaddon, .mcpack, .zip)", color = RgbCyan)
                    }
                } else {
                    val fileInfo = form.selectedFile!!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ElevatedBlueSurface)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fileInfo.fileName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "${formatByteSize(fileInfo.fileSizeBytes)} • ${fileInfo.estimatedChunks} bagian transfer",
                                style = MaterialTheme.typography.labelSmall,
                                color = RgbCyan
                            )
                        }
                        IconButton(onClick = { viewModel.clearSelectedFile() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus file", tint = TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = form.externalUrl,
                    onValueChange = viewModel::updateExternalUrl,
                    label = { Text("Tautan Mirror Eksternal (Opsional)") },
                    placeholder = { Text("https://...") },
                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = ElectricBlue) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_external_url_input")
                )
            }
        }

        // Step 2: Cover & Metadata
        item {
            SectionCard(title = "2. Sampul & Identitas") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pilih Sampul Preset atau Foto Sendiri", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("pick_cover_image_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = RgbCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Galeri", color = RgbCyan)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                if (form.coverUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .rgbAnimatedBorder(borderWidth = 1.6.dp, cornerRadius = 14.dp)
                    ) {
                        AsyncImage(
                            model = form.coverUri,
                            contentDescription = "Preview sampul",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = { viewModel.updateCoverUri(null) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(CardBlueSurface.copy(alpha = 0.8f), RoundedCornerShape(999.dp))
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Ganti preset", tint = TextPrimary)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(CoverPreset.entries) { preset ->
                            val selected = form.coverPreset == preset
                            val resId = when (preset) {
                                CoverPreset.TECH -> R.drawable.img_cover_mod_tech
                                CoverPreset.COMBAT -> R.drawable.img_cover_addon_combat
                                CoverPreset.WORLD -> R.drawable.img_cover_world_biome
                            }
                            Column(
                                modifier = Modifier
                                    .width(126.dp)
                                    .rgbAnimatedBorder(
                                        borderWidth = 1.8.dp,
                                        cornerRadius = 14.dp,
                                        enabled = selected
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MidnightNavy)
                                    .clickable { viewModel.updateCoverPreset(preset) }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = preset.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(66.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) RgbCyan else TextSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = form.title,
                    onValueChange = viewModel::updateTitle,
                    label = { Text("Judul Mod / Addon") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_title_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = form.summary,
                    onValueChange = viewModel::updateSummary,
                    label = { Text("Ringkasan Singkat (tampil di kartu)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_summary_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = form.description,
                    onValueChange = viewModel::updateDescription,
                    label = { Text("Deskripsi Lengkap & Cara Pasang") },
                    minLines = 3,
                    maxLines = 6,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_description_input")
                )
            }
        }

        // Step 3: Categories & Versions
        item {
            SectionCard(title = "3. Kategori, Format & Versi") {
                Text("Kategori Utama", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ModCategory.entries.filter { it != ModCategory.ALL }) { cat ->
                        val selected = form.category == cat
                        SelectablePill(
                            label = cat.label,
                            selected = selected,
                            onClick = { viewModel.updateCategory(cat) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Topik Sub-Kategori", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ModSubCategory.entries.filter { it != ModSubCategory.ALL }) { sub ->
                        val selected = form.subCategory == sub
                        SelectablePill(
                            label = sub.label,
                            selected = selected,
                            onClick = { viewModel.updateSubCategory(sub) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Format Paket", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ModFormat.entries) { fmt ->
                        SelectablePill(
                            label = fmt.extension,
                            selected = form.format == fmt,
                            onClick = { viewModel.updateFormat(fmt) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = form.modVersion,
                        onValueChange = viewModel::updateModVersion,
                        label = { Text("Versi Mod") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = form.mcVersion,
                        onValueChange = viewModel::updateMcVersion,
                        label = { Text("Versi MC") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = form.tagsText,
                    onValueChange = viewModel::updateTagsText,
                    label = { Text("Tag Pencarian (pisahkan dengan koma)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = form.changelog,
                    onValueChange = viewModel::updateChangelog,
                    label = { Text("Changelog / Catatan Rilis") },
                    minLines = 2,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Error or Upload Progress + Publish CTA
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (status is UploadStatus.Error) {
                    Surface(
                        color = ErrorCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ErrorCrimson.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = (status as UploadStatus.Error).message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (status is UploadStatus.Uploading) {
                    val up = status as UploadStatus.Uploading
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CardBlueSurface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Mengunggah ke CraftVault Cloud (${up.uploadedChunks} / ${up.totalChunks})...",
                            style = MaterialTheme.typography.labelLarge,
                            color = RgbCyan
                        )
                        RgbProgressBar(progress = up.progress)
                    }
                }

                val isBusy = status is UploadStatus.Uploading || status is UploadStatus.InspectingFile
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .springPressScale()
                        .rgbAnimatedBorder(
                            borderWidth = 2.dp,
                            cornerRadius = 18.dp,
                            enabled = !isBusy,
                            glowAlpha = 0.35f
                        )
                ) {
                    Button(
                        onClick = { viewModel.submitUpload(context) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("publish_mod_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = RgbCyan, strokeWidth = 2.5.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Memproses...", color = TextPrimary)
                        } else {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = RgbCyan)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Publikasikan Mod Sekarang",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardBlueSurface)
            .border(1.dp, OutlineBlue.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = RgbCyan)
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) RoyalBlue.copy(alpha = 0.32f) else MidnightNavy)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) RgbCyan else OutlineBlue.copy(alpha = 0.6f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextPrimary else TextSecondary
        )
    }
}
