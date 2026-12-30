package com.dikshyapaudel.msplayer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.dikshyapaudel.msplayer.ui.MSPlayerApp
import com.dikshyapaudel.msplayer.ui.PlayerViewModel
import com.dikshyapaudel.msplayer.ui.theme.MSPlayerTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PlayerViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* Optional for media controls */ }

    private val audioPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onAudioPermissionResult(granted)
        }

    private val pickAudioFilesLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            viewModel.onAddPickedFiles(uris)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        requestNotificationPermissionIfNeeded()
        syncAudioPermissionState()

        setContent {
            MSPlayerTheme {
                MSPlayerApp(
                    viewModel = viewModel,
                    onRequestScanDevice = ::scanOrRequestAudioPermission,
                    onRequestPickFiles = {
                        pickAudioFilesLauncher.launch(arrayOf("audio/*"))
                    },
                )
            }
        }
    }

    private fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun syncAudioPermissionState() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            requiredAudioPermission(),
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.setHasAudioPermission(granted)
    }

    private fun scanOrRequestAudioPermission() {
        val permission = requiredAudioPermission()
        val granted = ContextCompat.checkSelfPermission(
            this,
            permission,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.scanDeviceMusic()
        } else {
            audioPermissionLauncher.launch(permission)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
