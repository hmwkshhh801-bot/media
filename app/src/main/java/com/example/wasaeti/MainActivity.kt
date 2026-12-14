package com.example.wasaeti

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wasaeti.ui.MediaApp
import com.example.wasaeti.ui.app.AppViewModel
import com.example.wasaeti.ui.theme.MediaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

/**
 * The only activity in the app. It reads the saved appearance preference and hands
 * the whole screen to Compose; every screen lives inside MediaApp.
 */
@AndroidEntryPoint
class MainActivity : androidx.fragment.app.FragmentActivity() {

    /** Set when the floating window sends the person back to the full player. */
    private var pendingPlayerId by mutableStateOf(0L)

    /** Files shared into the app from another app, waiting to go into the vault. */
    private var sharedUris by mutableStateOf<List<android.net.Uri>>(emptyList())

    override fun onDestroy() {
        // The playback session outlives every screen, but not the app: a controller left
        // behind here would be handed to the next screen as a dead connection.
        if (isFinishing) com.example.wasaeti.playback.MediaConnection.release()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        // Back in the app: the small floating window has no place on top of it.
        com.example.wasaeti.playback.FloatingPlayer.hide(this)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingPlayerId = intent.getLongExtra(EXTRA_OPEN_PLAYER, 0L)
        sharedUris = sharedFrom(intent)
    }

    /** The files a share intent carries, single or multiple. */
    private fun sharedFrom(intent: android.content.Intent?): List<android.net.Uri> {
        intent ?: return emptyList()
        return when (intent.action) {
            android.content.Intent.ACTION_SEND ->
                listOfNotNull(
                    @Suppress("DEPRECATION")
                    (intent.getParcelableExtra(android.content.Intent.EXTRA_STREAM) as? android.net.Uri),
                )
            android.content.Intent.ACTION_SEND_MULTIPLE ->
                @Suppress("DEPRECATION")
                (intent.getParcelableArrayListExtra<android.net.Uri>(android.content.Intent.EXTRA_STREAM)
                    ?: arrayListOf()).filterNotNull()
            else -> emptyList()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pendingPlayerId = intent.getLongExtra(EXTRA_OPEN_PLAYER, 0L)
        sharedUris = sharedFrom(intent)

        setContent {
            val appViewModel: AppViewModel = hiltViewModel()
            val appearance by appViewModel.appearance.collectAsStateWithLifecycle()
            val ready by appViewModel.ready.collectAsStateWithLifecycle()

            // A launch that died before its first frame is reported straight away instead
            // of making him open the app a second time to find out what happened.
            // Reading the crash file is disk work, so it happens off the composition
            // instead of on every first frame.
            var crashText by remember { mutableStateOf<String?>(null) }
            var showReport by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    CrashLogger.lastCrash(this@MainActivity)
                }
                crashText = text
                showReport = CrashLogger.lastLaunchFailed && text != null
            }

            LaunchedEffect(ready, showReport) {
                if (ready && !showReport) {
                    delay(3_000)
                    CrashLogger.markLaunched(this@MainActivity)
                }
            }

            MediaTheme(appearance = appearance) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    if (showReport) {
                        CrashReport(
                            text = crashText.orEmpty(),
                            onShare = {
                                val share = android.content.Intent(android.content.Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(android.content.Intent.EXTRA_TEXT, crashText)
                                runCatching {
                                    startActivity(
                                        android.content.Intent.createChooser(
                                            share,
                                            getString(R.string.crash_share),
                                        ),
                                    )
                                }
                            },
                            onContinue = {
                                CrashLogger.clear(this@MainActivity)
                                CrashLogger.markLaunched(this@MainActivity)
                                crashText = null
                                showReport = false
                            },
                        )
                    } else {
                        // The window paints immediately; the screens wait for the saved
                        // theme so nothing is drawn twice in two different colours.
                        if (ready) {
                            MediaApp(
                                startPlayerId = pendingPlayerId,
                                onPlayerOpened = { pendingPlayerId = 0L },
                                sharedUris = sharedUris,
                                onSharedHandled = { sharedUris = emptyList() },
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_PLAYER = "com.example.wasaeti.OPEN_PLAYER"
    }
}

/** A plain, dependency-free report so it can be shown even when the app itself failed. */
@Composable
private fun CrashReport(text: String, onShare: () -> Unit, onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResourceSafe(R.string.crash_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResourceSafe(R.string.crash_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text.take(4000),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Button(onClick = onShare) {
            Text(text = stringResourceSafe(R.string.crash_share))
        }
        TextButton(onClick = onContinue) {
            Text(text = stringResourceSafe(R.string.crash_continue))
        }
    }
}

@Composable
private fun stringResourceSafe(id: Int): String = androidx.compose.ui.res.stringResource(id)
