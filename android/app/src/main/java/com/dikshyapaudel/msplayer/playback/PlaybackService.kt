package com.dikshyapaudel.msplayer.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.dikshyapaudel.msplayer.MainActivity
import com.dikshyapaudel.msplayer.data.AssetBitmapLoader
import com.dikshyapaudel.msplayer.data.SongCatalog

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.repeatMode = Player.REPEAT_MODE_ALL

        val mediaItems = SongCatalog.songs.map { song ->
            val artworkBytes = song.coverAssetPath?.let { path ->
                AssetBitmapLoader.loadArtworkBytesSync(
                    context = this,
                    assetPath = path,
                    maxSizePx = 384,
                )
            }
            val metadataBuilder = MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setDisplayTitle(song.title)
                .setAlbumTitle("P&D mp3 player")
            if (artworkBytes != null) {
                metadataBuilder.setArtworkData(
                    artworkBytes,
                    MediaMetadata.PICTURE_TYPE_FRONT_COVER,
                )
            }
            MediaItem.Builder()
                .setMediaId(song.id)
                .setUri(song.audioUri)
                .setMediaMetadata(metadataBuilder.build())
                .build()
        }
        player.setMediaItems(mediaItems)
        player.prepare()

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
