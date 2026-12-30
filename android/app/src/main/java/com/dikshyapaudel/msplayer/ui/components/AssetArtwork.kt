package com.dikshyapaudel.msplayer.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.dikshyapaudel.msplayer.R
import com.dikshyapaudel.msplayer.data.AssetBitmapLoader
import com.dikshyapaudel.msplayer.data.Song
import com.dikshyapaudel.msplayer.ui.theme.SurfaceVariantDark

@Composable
fun SongArtwork(
    song: Song,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    targetSizePx: Int = 256,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    var bitmap by remember(song.id, targetSizePx) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(song.id, targetSizePx) {
        bitmap = AssetBitmapLoader.loadSongArtwork(context, song, targetSizePx)
    }

    Box(
        modifier = modifier.background(SurfaceVariantDark),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        } else {
            Image(
                painter = painterResource(R.drawable.pd_logo),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        }
    }
}

@Composable
fun AssetArtwork(
    assetPath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    targetSizePx: Int = 256,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    var bitmap by remember(assetPath, targetSizePx) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(assetPath, targetSizePx) {
        bitmap = AssetBitmapLoader.loadBitmap(context, assetPath, targetSizePx)
    }

    Box(
        modifier = modifier.background(SurfaceVariantDark),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        } else {
            Image(
                painter = painterResource(R.drawable.pd_logo),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        }
    }
}
