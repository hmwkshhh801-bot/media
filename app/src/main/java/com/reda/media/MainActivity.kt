package com.reda.media

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reda.media.ui.MediaApp
import com.reda.media.ui.app.AppViewModel
import com.reda.media.ui.theme.MediaTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * The only activity in the app. It reads the saved appearance preference and hands
 * the whole screen to Compose; every screen lives inside MediaApp.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            // The media notification needs this on Android 13 and later, otherwise
            // playback continues but its controls stay hidden.
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                ) { }
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        android.Manifest.permission.POST_NOTIFICATIONS,
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            val appViewModel: AppViewModel = hiltViewModel()
            val appearance by appViewModel.appearance.collectAsStateWithLifecycle()

            MediaTheme(appearance = appearance) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    MediaApp()
                }
            }
        }
    }
}
