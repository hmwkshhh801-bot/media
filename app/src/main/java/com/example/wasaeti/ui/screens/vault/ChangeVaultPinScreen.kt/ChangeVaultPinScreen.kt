package com.example.wasaeti.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wasaeti.R
import com.example.wasaeti.ui.feedback.rememberHaptics
import kotlinx.coroutines.delay

/**
 * Changing the vault's own passcode, on the same screen he specified for creating it:
 * the dark glass backdrop, the purple lock disc, six dots, the round keypad, the
 * digits/pattern switch, auto-advance at six and a real confirm step.
 *
 * It used to be a dialog with the keypad inside it, which a phone cannot lay out: the pad
 * was clipped away, so there was nothing to type on and the passcode never changed. This is
 * a screen, so the pad is always on it.
 *
 * Three steps: the current passcode, the new one, then the new one again. The current one
 * is asked for first and is only accepted once the vault key has been rebuilt from it.
 */
@Composable
fun ChangeVaultPinScreen(
    currentMode: LockMode,
    onChange: (String, String, String, LockMode, (Boolean) -> Unit) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    var stage by remember { mutableStateOf(ChangeStage.CURRENT) }
    var newMode by remember { mutableStateOf(currentMode) }
    var current by remember { mutableStateOf("") }
    var newSecret by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var mismatch by remember { mutableStateOf(false) }
    var wrongCurrent by remember { mutableStateOf(false) }
    var full by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    val usingPattern = if (stage == ChangeStage.CURRENT) {
        currentMode == LockMode.PATTERN
    } else {
        newMode == LockMode.PATTERN
    }

    val typed = when (stage) {
        ChangeStage.CURRENT -> current
        ChangeStage.NEW -> newSecret
        ChangeStage.CONFIRM -> confirmation
    }

    LaunchedEffect(saved) {
        if (saved) {
            delay(900)
            onClose()
        }
    }

    fun finishIfReady() {
        if (working || saved) return
        val valid = VaultViewModel.VALID_PIN.matches(newSecret)
        if (!valid) {
            haptics.longPress()
            mismatch = true
            return
        }
        if (newSecret != confirmation) {
            haptics.longPress()
            mismatch = true
            confirmation = ""
            stage = ChangeStage.CONFIRM
            return
        }
        working = true
        onChange(current, newSecret, confirmation, newMode) { ok ->
            working = false
            if (ok) {
                saved = true
            } else {
                // The current passcode was not accepted: the vault key was never rebuilt,
                // so nothing changed. Start again from the current one.
                haptics.longPress()
                wrongCurrent = true
                current = ""
                newSecret = ""
                confirmation = ""
                stage = ChangeStage.CURRENT
            }
        }
    }

    fun onPattern(pattern: String) {
        if (working || saved) return
        haptics.tick()
        when (stage) {
            ChangeStage.CURRENT -> {
                current = pattern
                wrongCurrent = false
                stage = ChangeStage.NEW
            }
            ChangeStage.NEW -> {
                newSecret = pattern
                mismatch = false
                stage = ChangeStage.CONFIRM
            }
            ChangeStage.CONFIRM -> {
                confirmation = pattern
                val valid = VaultViewModel.VALID_PATTERN.matches(newSecret)
                if (!valid) {
                    haptics.longPress()
                    mismatch = true
                    stage = ChangeStage.NEW
                    return
                }
                if (newSecret != confirmation) {
                    haptics.longPress()
                    mismatch = true
                    confirmation = ""
                    return
                }
                working = true
                onChange(current, newSecret, confirmation, newMode) { ok ->
                    working = false
                    if (ok) {
                        saved = true
                    } else {
                        haptics.longPress()
                        wrongCurrent = true
                        current = ""
                        newSecret = ""
                        confirmation = ""
                        stage = ChangeStage.CURRENT
                    }
                }
            }
        }
    }

    fun onDigit(digit: Char) {
        if (working || saved) return
        haptics.tick()
        full = false
        when (stage) {
            ChangeStage.CURRENT -> if (current.length < 6) current += digit else full = true
            ChangeStage.NEW -> if (newSecret.length < 6) newSecret += digit else full = true
            ChangeStage.CONFIRM -> if (confirmation.length < 6) confirmation += digit else full = true
        }
        // Six digits is the whole passcode: the screen moves on by itself.
        if (stage == ChangeStage.CURRENT && current.length == 6) {
            wrongCurrent = false
            stage = ChangeStage.NEW
        } else if (stage == ChangeStage.NEW && newSecret.length == 6) {
            mismatch = false
            stage = ChangeStage.CONFIRM
        } else if (stage == ChangeStage.CONFIRM && confirmation.length == 6) {
            finishIfReady()
        }
    }

    fun onDelete() {
        if (working || saved) return
        haptics.tick()
        full = false
        when (stage) {
            ChangeStage.CURRENT -> current = current.dropLast(1)
            ChangeStage.NEW -> newSecret = newSecret.dropLast(1)
            ChangeStage.CONFIRM -> confirmation = confirmation.dropLast(1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // Swallows a tap on the empty parts of the screen, so nothing in the vault
            // behind it can be opened while this screen is up.
            .pointerInput(Unit) { detectTapGestures { } }
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1522), Color(0xFF1B2334))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = Color.White,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(92.dp)
                .background(Color.White.copy(alpha = 0.06f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = Color(0xFF8B5CF6),
                modifier = Modifier.size(40.dp),
            )
        }
        Text(
            text = stringResource(R.string.vault_pin_change),
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            text = stringResource(
                when (stage) {
                    ChangeStage.CURRENT -> R.string.vault_pin_current
                    ChangeStage.NEW -> R.string.vault_pin_new
                    ChangeStage.CONFIRM -> R.string.vault_pin_confirm
                },
            ),
            color = Color.White.copy(alpha = 0.65f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )

        // The switch only appears once the current passcode has been given, so he can turn
        // a number password into a pattern or the other way round.
        if (stage != ChangeStage.CURRENT) {
            LockModeSwitch(
                mode = newMode,
                onChange = { next ->
                    if (working || saved) return@LockModeSwitch
                    newMode = next
                    newSecret = ""
                    confirmation = ""
                    mismatch = false
                    stage = ChangeStage.NEW
                },
            )
        }

        if (usingPattern) {
            Text(
                text = stringResource(
                    when (stage) {
                        ChangeStage.CURRENT -> R.string.vault_pin_current
                        ChangeStage.NEW -> R.string.lock_draw_new
                        ChangeStage.CONFIRM -> R.string.lock_draw_again
                    },
                ),
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 18.dp),
            )
            PatternLock(
                onComplete = { pattern -> onPattern(pattern) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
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
                        if (stage == ChangeStage.CONFIRM) {
                            R.string.lock_confirm_six
                        } else {
                            R.string.lock_enter_six
                        },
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
                                    if (filled) Color(0xFF8B5CF6) else Color.Transparent,
                                    CircleShape,
                                )
                                .border(
                                    1.5.dp,
                                    if (filled) {
                                        Color(0xFF8B5CF6)
                                    } else {
                                        Color.White.copy(alpha = 0.35f)
                                    },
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
                modifier = Modifier.padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
                    .forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                            row.forEach { digit ->
                                ChangeGlassKey(onClick = { onDigit(digit) }) {
                                    Text(
                                        text = digit.toString(),
                                        color = Color.White,
                                        fontSize = 26.sp,
                                    )
                                }
                            }
                        }
                    }
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    ChangeGlassKey(onClick = { onDelete() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = stringResource(R.string.lock_delete),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    ChangeGlassKey(onClick = { onDigit('0') }) {
                        Text(text = "0", color = Color.White, fontSize = 26.sp)
                    }
                    ChangeGlassKey(onClick = {
                        // A four or five digit passcode cannot advance by itself, so the
                        // tick moves the screen on for it.
                        haptics.longPress()
                        when (stage) {
                            ChangeStage.CURRENT -> if (current.length >= 4) {
                                wrongCurrent = false
                                stage = ChangeStage.NEW
                            }
                            ChangeStage.NEW -> if (newSecret.length >= 4) {
                                mismatch = false
                                stage = ChangeStage.CONFIRM
                            }
                            ChangeStage.CONFIRM -> finishIfReady()
                        }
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

        if (wrongCurrent) {
            Text(
                text = stringResource(
                    if (currentMode == LockMode.PATTERN) {
                        R.string.lock_pattern_bad
                    } else {
                        R.string.lock_password_bad
                    },
                ),
                color = Color(0xFFFF6B6B),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 14.dp),
            )
        }

        if (working || saved) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                if (working) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.lock_saving),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color(0xFF3DDC84),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(
                            if (newMode == LockMode.PATTERN) {
                                R.string.lock_saved_pattern
                            } else {
                                R.string.lock_saved_password
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF3DDC84),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}

private enum class ChangeStage { CURRENT, NEW, CONFIRM }

/** One round glass key, the same shape the create screen uses. */
@Composable
private fun ChangeGlassKey(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(74.dp)
            .background(Color.White.copy(alpha = 0.06f), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
