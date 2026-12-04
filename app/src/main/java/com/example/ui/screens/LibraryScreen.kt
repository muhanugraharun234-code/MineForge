package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FileTransferManager
import com.example.data.signOut
import com.example.model.ModItem
import com.example.model.formatByteSize
import com.example.ui.components.FormatBadge
import com.example.ui.components.ModCatalogCard
import com.example.ui.components.rgbAnimatedBorder
import com.example.ui.theme.CardBlueSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.OutlineBlue
import com.example.ui.theme.RgbCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.io.File

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onModClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val user = Firebase.auth.currentUser
    val myModsState by viewModel.myModsState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val localDownloads by viewModel.localDownloads.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var modToDelete by remember { mutableStateOf<ModItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshLocalDownloads(context)
    }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }

    if (modToDelete != null) {
        val target = modToDelete!!
        AlertDialog(
            onDismissRequest = { modToDelete = null },
            containerColor = CardBlueSurface,
            title = { Text("Hapus Mod?", color = TextPrimary) },
            text = {
                Text(
                    "Mod \"${target.title}\" beserta seluruh paket file-nya akan dihapus dari katalog CraftVault.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteMyMod(target.id)
                        modToDelete = null
                    }
                ) {
                    Text("Hapus", color = ErrorCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { modToDelete = null }) {
                    Text("Batal", color = RgbCyan)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // User Profile Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .rgbAnimatedBorder(borderWidth = 1.6.dp, cornerRadius = 20.dp, glowAlpha = 0.25f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardBlueSurface)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = RgbCyan)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = user?.displayName?.ifBlank { "Crafter" } ?: "Crafter",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = user?.email ?: "Akun Google Aktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                OutlinedButton(
                    onClick = { signOut(credentialManager, scope) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Keluar",
                        tint = ErrorCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Keluar", color = ErrorCrimson)
                }
            }
        }

        // Library Tabs
        item {
            val tabs = listOf("Unduhan", "Karya Saya", "Favorit")
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MidnightNavy,
                contentColor = RgbCyan,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = RgbCyan
                    )
                }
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
                if (localDownloads.isEmpty()) {
                    item {
                        EmptyLibraryBox(
                            title = "Belum Ada Unduhan di Perangkat",
                            subtitle = "Unduh mod atau addon dari tab Jelajah untuk menyimpannya di sini dan membukanya ke Minecraft."
                        )
                    }
                } else {
                    items(localDownloads, key = { it.filePath }) { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CardBlueSurface)
                                .border(1.dp, OutlineBlue.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = RgbCyan)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.fileName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    text = formatByteSize(rec.fileSizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            IconButton(
                                onClick = {
                                    val intent = FileTransferManager.openOrShareModFile(context, File(rec.filePath))
                                    runCatching { context.startActivity(intent) }
                                }
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = "Impor", tint = RgbCyan)
                            }
                            IconButton(
                                onClick = { viewModel.deleteLocalFile(context, rec.filePath) }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus file", tint = ErrorCrimson)
                            }
                        }
                    }
                }
            }

            1 -> {
                when (val s = myModsState) {
                    is UiState.Loading -> item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = RgbCyan)
                        }
                    }
                    is UiState.Error -> item {
                        Text(s.message, color = ErrorCrimson)
                    }
                    is UiState.Success -> {
                        if (s.data.isEmpty()) {
                            item {
                                EmptyLibraryBox(
                                    title = "Belum Ada Karya Diunggah",
                                    subtitle = "Buka tab Upload untuk membagikan mod atau addon Minecraft buatan Anda."
                                )
                            }
                        } else {
                            items(s.data, key = { it.id }) { mod ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ModCatalogCard(mod = mod, onClick = { onModClick(mod.id) })
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = { modToDelete = mod }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Hapus dari Katalog", color = ErrorCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                when (val b = bookmarksState) {
                    is UiState.Loading -> item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = RgbCyan)
                        }
                    }
                    is UiState.Error -> item {
                        Text(b.message, color = ErrorCrimson)
                    }
                    is UiState.Success -> {
                        if (b.data.isEmpty()) {
                            item {
                                EmptyLibraryBox(
                                    title = "Belum Ada Mod Favorit",
                                    subtitle = "Ketuk ikon bookmark di halaman detail mod untuk menyimpannya ke daftar favorit."
                                )
                            }
                        } else {
                            items(b.data, key = { it.modId }) { bm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(CardBlueSurface)
                                        .border(1.dp, OutlineBlue.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                        .clickable { onModClick(bm.modId) }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = RgbCyan)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(bm.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    }
                                    FormatBadge(label = bm.format, accentColor = ElectricBlue)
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
private fun EmptyLibraryBox(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardBlueSurface)
            .border(1.dp, OutlineBlue.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(40.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
