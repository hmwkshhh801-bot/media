package com.reda.media

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
            val appViewModel: AppViewModel = hiltViewModel()
            val appearance by appViewModel.appearance.collectAsStateWithLifecycle()
            val ready by appViewModel.ready.collectAsStateWithLifecycle()

            var lastCrash by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(CrashLogger.lastCrash(this@MainActivity))
            }
            if (lastCrash != null) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = {
                        CrashLogger.clear(this@MainActivity)
                        lastCrash = null
                    },
                    title = { androidx.compose.material3.Text(text = getString(R.string.crash_title)) },
                    text = {
                        androidx.compose.foundation.layout.Column(
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            androidx.compose.material3.Text(
                                text = getString(R.string.crash_body),
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            )
                            androidx.compose.material3.Text(
                                text = lastCrash.orEmpty().take(1200),
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            )
                        }
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            val share = android.content.Intent(android.content.Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(android.content.Intent.EXTRA_TEXT, lastCrash)
                            runCatching {
                                startActivity(
                                    android.content.Intent.createChooser(
                                        share,
                                        getString(R.string.crash_share),
                                    ),
                                )
                            }
                        }) { androidx.compose.material3.Text(text = getString(R.string.crash_share)) }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            CrashLogger.clear(this@MainActivity)
                            lastCrash = null
                        }) { androidx.compose.material3.Text(text = getString(R.string.close)) }
                    },
                )
            }

            MediaTheme(appearance = appearance) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    // The window paints immediately; the screens wait for the saved
                    // theme so nothing is drawn twice in two different colours.
                    if (ready) MediaApp()
                }
            }
        }
    }
}
