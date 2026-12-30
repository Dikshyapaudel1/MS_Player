package com.dikshyapaudel.msplayer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dikshyapaudel.msplayer.R
import com.dikshyapaudel.msplayer.data.LibraryFilter
import com.dikshyapaudel.msplayer.ui.components.AssetArtwork
import com.dikshyapaudel.msplayer.ui.components.MiniPlayerBar
import com.dikshyapaudel.msplayer.ui.components.NowPlayingSheet
import com.dikshyapaudel.msplayer.ui.components.SongRow
import com.dikshyapaudel.msplayer.ui.theme.ElevatedSurface
import com.dikshyapaudel.msplayer.ui.theme.EmeraldAccent
import com.dikshyapaudel.msplayer.ui.theme.ObsidianBackground
import com.dikshyapaudel.msplayer.ui.theme.SubtleBorder
import com.dikshyapaudel.msplayer.ui.theme.SurfaceVariantDark
import com.dikshyapaudel.msplayer.ui.theme.TextPrimary
import com.dikshyapaudel.msplayer.ui.theme.TextSecondary

@Composable
fun MSPlayerApp(
    viewModel: PlayerViewModel,
    onRequestScanDevice: () -> Unit,
    onRequestPickFiles: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredSongs = uiState.filteredSongs
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeStatusMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with cartoonized P&D logo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.pd_logo),
                    contentDescription = "P&D mp3 player logo",
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${uiState.bundledSongs.size} built-in • ${uiState.localSongs.size} local",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = onRequestPickFiles) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add local music files",
                        tint = EmeraldAccent,
                    )
                }
                IconButton(onClick = { viewModel.setAboutDialogVisible(true) }) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About",
                        tint = TextSecondary,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 112.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "hero") {
                    HeroBanner(
                        songCount = uiState.allSongs.size,
                        localCount = uiState.localSongs.size,
                        onPlayAllClick = viewModel::onPlayAllClick,
                        onShuffleClick = viewModel::onShufflePlayClick,
                    )
                }

                item(key = "filters") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LibraryTabChip(
                            label = "All (${uiState.allSongs.size})",
                            selected = uiState.libraryFilter == LibraryFilter.ALL,
                            onClick = { viewModel.onLibraryFilterChange(LibraryFilter.ALL) },
                        )
                        LibraryTabChip(
                            label = "Built-in (${uiState.bundledSongs.size})",
                            selected = uiState.libraryFilter == LibraryFilter.BUILT_IN,
                            onClick = { viewModel.onLibraryFilterChange(LibraryFilter.BUILT_IN) },
                        )
                        LibraryTabChip(
                            label = "Local (${uiState.localSongs.size})",
                            selected = uiState.libraryFilter == LibraryFilter.LOCAL,
                            onClick = { viewModel.onLibraryFilterChange(LibraryFilter.LOCAL) },
                        )
                    }
                }

                item(key = "local_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRequestScanDevice,
                            enabled = !uiState.isScanningLocal,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SubtleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ElevatedSurface,
                                contentColor = TextPrimary,
                            ),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            if (uiState.isScanningLocal) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = EmeraldAccent,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.scan_device), maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = onRequestPickFiles,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SubtleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ElevatedSurface,
                                contentColor = TextPrimary,
                            ),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.pick_files), maxLines = 1)
                        }
                    }
                }

                item(key = "search") {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                color = TextSecondary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = TextSecondary,
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = TextSecondary,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ElevatedSurface,
                            unfocusedContainerColor = ElevatedSurface,
                            focusedBorderColor = EmeraldAccent,
                            unfocusedBorderColor = SubtleBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = EmeraldAccent,
                        ),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                if (filteredSongs.isEmpty()) {
                    item(key = "empty") {
                        if (uiState.libraryFilter == LibraryFilter.LOCAL && uiState.localSongs.isEmpty()) {
                            EmptyLocalCard(
                                onScanDevice = onRequestScanDevice,
                                onPickFiles = onRequestPickFiles,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.no_results),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(items = filteredSongs, key = { it.id }) { song ->
                        SongRow(
                            song = song,
                            durationMs = uiState.durationsMs[song.id] ?: song.durationMs,
                            isCurrent = uiState.currentSong.id == song.id,
                            isPlaying = uiState.isPlaying && uiState.currentSong.id == song.id,
                            onClick = { viewModel.onSongClick(song.id) },
                            onRemoveClick = { viewModel.onRemovePickedSong(song.id) },
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp),
        )

        MiniPlayerBar(
            song = uiState.currentSong,
            isPlaying = uiState.isPlaying,
            progressFraction = uiState.progressFraction,
            onExpandClick = { viewModel.setNowPlayingVisible(true) },
            onPlayPauseClick = viewModel::onPlayPauseClick,
            onNextClick = viewModel::onNextClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }

    if (uiState.isNowPlayingVisible) {
        NowPlayingSheet(
            uiState = uiState,
            onDismiss = { viewModel.setNowPlayingVisible(false) },
            onPlayPauseClick = viewModel::onPlayPauseClick,
            onNextClick = viewModel::onNextClick,
            onPreviousClick = viewModel::onPreviousClick,
            onSeekToFraction = viewModel::onSeekToFraction,
            onToggleShuffle = viewModel::onToggleShuffle,
            onCycleRepeatMode = viewModel::onCycleRepeatMode,
        )
    }

    if (uiState.isAboutDialogVisible) {
        AlertDialog(
            onDismissRequest = { viewModel.setAboutDialogVisible(false) },
            containerColor = SurfaceVariantDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            icon = {
                Image(
                    painter = painterResource(R.drawable.pd_logo),
                    contentDescription = "P&D mp3 player logo",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            },
            title = { Text(stringResource(R.string.about_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.about_body))
                    Text(
                        text = "Version 1.1.0",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldAccent,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.setAboutDialogVisible(false) }) {
                    Text(stringResource(R.string.close), color = EmeraldAccent)
                }
            },
        )
    }
}

@Composable
private fun LibraryTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ElevatedSurface,
            labelColor = TextSecondary,
            selectedContainerColor = EmeraldAccent,
            selectedLabelColor = Color(0xFF06160C),
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = SubtleBorder,
            selectedBorderColor = EmeraldAccent,
        ),
    )
}

@Composable
private fun EmptyLocalCard(
    onScanDevice: () -> Unit,
    onPickFiles: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedSurface,
        border = BorderStroke(1.dp, SubtleBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = EmeraldAccent,
                modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.empty_local_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_local_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onScanDevice,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = Color(0xFF06160C),
                    ),
                ) {
                    Text(stringResource(R.string.scan_device), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onPickFiles,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, SubtleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                ) {
                    Text(stringResource(R.string.pick_files))
                }
            }
        }
    }
}

@Composable
private fun HeroBanner(
    songCount: Int,
    localCount: Int,
    onPlayAllClick: () -> Unit,
    onShuffleClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, SubtleBorder),
        color = ElevatedSurface,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AssetArtwork(
                assetPath = "background.png",
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                targetSizePx = 960,
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEC0D0F12),
                                Color(0xB80D0F12),
                                Color(0x330D0F12),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "P&D MP3 PLAYER",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldAccent,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.collection_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (localCount > 0) {
                            "$songCount songs • $localCount from device"
                        } else {
                            "$songCount songs • Add local files anytime"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onPlayAllClick,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldAccent,
                            contentColor = Color(0xFF06160C),
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.play_all),
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    OutlinedButton(
                        onClick = onShuffleClick,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TextPrimary.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.35f),
                            contentColor = TextPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.shuffle))
                    }
                }
            }
        }
    }
}
