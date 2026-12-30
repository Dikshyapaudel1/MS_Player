package com.dikshyapaudel.msplayer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PauseCircleFilled
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dikshyapaudel.msplayer.data.Song
import com.dikshyapaudel.msplayer.data.SongCatalog
import com.dikshyapaudel.msplayer.data.SongSource
import com.dikshyapaudel.msplayer.ui.theme.ActiveTrackSurface
import com.dikshyapaudel.msplayer.ui.theme.ElevatedSurface
import com.dikshyapaudel.msplayer.ui.theme.EmeraldAccent
import com.dikshyapaudel.msplayer.ui.theme.SubtleBorder
import com.dikshyapaudel.msplayer.ui.theme.TextPrimary
import com.dikshyapaudel.msplayer.ui.theme.TextSecondary

@Composable
fun SongRow(
    song: Song,
    durationMs: Long?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onRemoveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isCurrent) ActiveTrackSurface else ElevatedSurface
    val borderColor = if (isCurrent) EmeraldAccent.copy(alpha = 0.45f) else SubtleBorder.copy(alpha = 0.5f)
    val durationText = (durationMs ?: song.durationMs)?.let(SongCatalog::formatDuration)
        ?: song.fallbackDurationText

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                SongArtwork(
                    song = song,
                    contentDescription = song.title,
                    modifier = Modifier.fillMaxSize(),
                    targetSizePx = 180,
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.48f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        EqualizerBars(isPlaying = isPlaying, maxHeight = 18.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) EmeraldAccent else TextPrimary,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (song.isLocal) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = EmeraldAccent.copy(alpha = 0.16f),
                            modifier = Modifier.padding(end = 6.dp),
                        ) {
                            Text(
                                text = if (song.source == SongSource.PICKED) "ADDED" else "LOCAL",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldAccent,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = durationText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrent) EmeraldAccent.copy(alpha = 0.9f) else TextSecondary,
            )

            if (onRemoveClick != null && song.source == SongSource.PICKED) {
                IconButton(
                    onClick = onRemoveClick,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove file",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            IconButton(onClick = onClick) {
                Icon(
                    imageVector = if (isCurrent && isPlaying) {
                        Icons.Rounded.PauseCircleFilled
                    } else {
                        Icons.Rounded.PlayCircleFilled
                    },
                    contentDescription = if (isCurrent && isPlaying) "Pause" else "Play",
                    tint = if (isCurrent) EmeraldAccent else TextPrimary.copy(alpha = 0.85f),
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}
