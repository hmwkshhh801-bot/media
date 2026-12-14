package com.example.wasaeti.ui.components

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * One press, one page.
 *
 * A fast double press on back used to pop twice - out of the player and then out of the
 * section under it - so the app looked like it closed itself. The second press inside
 * [WINDOW_MS] is dropped; a deliberate second press after that still works.
 */
@Composable
fun rememberGuardedBack(onBack: () -> Unit): () -> Unit {
    var lastHandled by remember { mutableLongStateOf(0L) }
    val guarded: () -> Unit = remember(onBack) {
        {
            val now = SystemClock.elapsedRealtime()
            if (now - lastHandled > WINDOW_MS) {
                lastHandled = now
                onBack()
            }
        }
    }
    BackHandler(onBack = guarded)
    return guarded
}

private const val WINDOW_MS = 400L
