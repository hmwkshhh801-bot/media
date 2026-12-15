package com.example.wasaeti.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wasaeti.R
import com.example.wasaeti.ui.feedback.rememberHaptics

/** The purple the reference uses for the lock, the dots and the keypad. */
internal val VaultLockAccent = Color(0xFF8B5CF6)
/** The dot and line colour that reads on the dark glass. */
internal val VaultLockIdle = Color.White.copy(alpha = 0.55f)
/** The two dark tones of the reference backdrop. */
internal val VaultLockTop = Color(0xFF0E1522)
internal val VaultLockBottom = Color(0xFF1B2334)

/**
 * The create-a-lock screen from his reference, in both of its states: the dark glass
 * backdrop, the purple lock disc, the title and its warning, the digits/pattern switch,
 * and then either the six dots and the round keypad or the nine-dot pattern grid drawn in
 * the same language. Switching between them redraws the inside of one page, so there is no
 * reload and no flash of another theme.
 *
 * Everything on it does real work - the dots fill as he types, delete removes one digit,
 * the tick only accepts six, and the second entry has to match the first.
 */
@Composable
fun CreateVaultPinScreen(
    mode: LockMode,
    onModeChange: (LockMode) -> Unit,
    onCreate: (String, String, LockMode) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    var first by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var confirming by remember { mutableStateOf(false) }
    var mismatch by remember { mutableStateOf(false) }
    var full by remember { mutableStateOf(false) }

    val typed = if (confirming) confirmation else first

    fun finish(second: String) {
        if (second == first && first.isNotEmpty()) {
            onCreate(first, second, mode)
        } else {
            haptics.longPress()
            mismatch = true
            first = ""
            confirmation = ""
            confirming = false
        }
    }

    fun submit() {
        if (confirming) {
            if (confirmation.isNotEmpty()) finish(confirmation)
        } else if (first.isNotEmpty()) {
            confirming = true
            mismatch = false
        }
    }

    fun reset() {
        first = ""
        confirmation = ""
        confirming = false
        mismatch = false
        full = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VaultLockTop, VaultLockBottom)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            // Tight enough that nothing has to be scrolled to reach a digit, a delete or the
            // confirm button; the scroll stays only as a safety net on a very small screen.
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(Color.White.copy(alpha = 0.06f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = VaultLockAccent,
                modifier = Modifier.size(40.dp),
            )
        }
        Text(
            text = stringResource(R.string.vault_pin_create_title),
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = stringResource(R.string.vault_pin_warning),
            color = Color.White.copy(alpha = 0.65f),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )

        LockModeSwitch(
            mode = mode,
            onChange = { next ->
                reset()
                onModeChange(next)
            },
        )

        if (mode == LockMode.PATTERN) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
                    .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                    .padding(vertical = 18.dp, horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(
                        if (confirming) R.string.lock_draw_again else R.string.lock_draw_new,
                    ),
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                PatternLock(
                    onComplete = { pattern ->
                        if (confirming) {
                            confirmation = pattern
                            finish(pattern)
                        } else {
                            first = pattern
                            confirming = true
                            mismatch = false
                        }
                    },
                    accentColor = VaultLockAccent,
                    idleColor = VaultLockIdle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                )
                if (mismatch) {
                    Text(
                        text = stringResource(R.string.lock_pin_mismatch),
                        color = Color(0xFFFF6B6B),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
                    .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                    .padding(vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(
                        if (confirming) R.string.lock_confirm_six else R.string.lock_enter_six,
                    ),
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(
                    modifier = Modifier.padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(6) { index ->
                        val filled = index < typed.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(
                                    if (filled) VaultLockAccent else Color.Transparent,
                                    CircleShape,
                                )
                                .border(
                                    1.5.dp,
                                    if (filled) VaultLockAccent else Color.White.copy(alpha = 0.35f),
                                    CircleShape,
                                ),
                        )
                    }
                }
                if (mismatch) {
                    Text(
                        text = stringResource(R.string.lock_pin_mismatch),
                        color = Color(0xFFFF6B6B),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                } else if (full) {
                    Text(
                        text = stringResource(R.string.lock_six_only),
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
                    .forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { digit ->
                                GlassKey(onClick = {
                                    haptics.tick()
                                    full = false
                                    if (confirming) {
                                        if (confirmation.length < 6) {
                                            confirmation += digit
                                        } else {
                                            full = true
                                        }
                                    } else if (first.length < 6) {
                                        first += digit
                                    } else {
                                        full = true
                                    }
                                    // Six digits is the whole code: the screen moves on by itself.
                                    if (!confirming && first.length == 6) {
                                        confirming = true
                                        mismatch = false
                                    }
                                }) {
                                    Text(
                                        text = digit.toString(),
                                        color = Color.White,
                                        fontSize = 22.sp,
                                    )
                                }
                            }
                        }
                    }
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    GlassKey(onClick = {
                        haptics.tick()
                        full = false
                        if (confirming) {
                            confirmation = confirmation.dropLast(1)
                        } else {
                            first = first.dropLast(1)
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = stringResource(R.string.lock_delete),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    GlassKey(onClick = {
                        haptics.tick()
                        full = false
                        if (confirming) {
                            if (confirmation.length < 6) confirmation += '0' else full = true
                        } else if (first.length < 6) {
                            first += '0'
                        } else {
                            full = true
                        }
                    }) {
                        Text(text = "0", color = Color.White, fontSize = 26.sp)
                    }
                    GlassKey(onClick = {
                        haptics.longPress()
                        submit()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.vault_pin_save),
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}

/** One round glass key from the reference. */
@Composable
internal fun GlassKey(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .background(Color.White.copy(alpha = 0.06f), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
