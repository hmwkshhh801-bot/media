package com.example.wasaeti.ui.screens.vault

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.wasaeti.R
import kotlinx.coroutines.delay

/** First run: pick a pattern or a number password and set it. */
@Composable
fun LockSetup(
    mode: LockMode,
    error: Boolean,
    onModeChange: (LockMode) -> Unit,
    onCreate: (String, String, LockMode) -> Boolean,
    confirmLabel: Int = R.string.vault_pin_save,
) {
    var firstPattern by remember { mutableStateOf<String?>(null) }
    var confirmPattern by remember { mutableStateOf<String?>(null) }
    var mismatch by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var pinConfirmation by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF0E1522), Color(0xFF1B2334)),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The glass disc with the purple lock, as the reference draws it.
        Box(
            modifier = Modifier
                .size(92.dp)
                .background(Color.White.copy(alpha = 0.06f), androidx.compose.foundation.shape.CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape),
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
            text = stringResource(R.string.vault_pin_create_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = stringResource(R.string.vault_pin_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
        )

        LockModeSwitch(mode = mode, onChange = {
            mismatch = false
            firstPattern = null
            confirmPattern = null
            onModeChange(it)
        })

        if (mode == LockMode.PATTERN) {
            Text(
                text = stringResource(
                    if (firstPattern == null) R.string.lock_draw_new else R.string.lock_draw_again,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 20.dp),
            )
            PatternLock(
                onComplete = { pattern ->
                    val first = firstPattern
                    if (first == null) {
                        firstPattern = pattern
                        mismatch = false
                    } else {
                        confirmPattern = pattern
                        if (first == pattern) {
                            onCreate(first, pattern, LockMode.PATTERN)
                        } else {
                            mismatch = true
                            firstPattern = null
                            confirmPattern = null
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .padding(top = 10.dp),
            )
        } else {
            // One glass card, six dots that fill as he types, and the round keypad from
            // the reference. The first six digits are the code; the next six confirm it.
            var confirming by remember { mutableStateOf(false) }
            val typed = if (confirming) pinConfirmation else pin
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(
                        1.dp,
                        Color.White.copy(alpha = 0.12f),
                        androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                    )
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
                                    if (filled) Color(0xFF8B5CF6) else Color.Transparent,
                                    androidx.compose.foundation.shape.CircleShape,
                                )
                                .border(
                                    1.5.dp,
                                    if (filled) Color(0xFF8B5CF6) else Color.White.copy(alpha = 0.35f),
                                    androidx.compose.foundation.shape.CircleShape,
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
                }
            }

            GlassKeypad(
                onDigit = { digit ->
                    if (confirming) {
                        if (pinConfirmation.length < 6) pinConfirmation += digit
                    } else if (pin.length < 6) {
                        pin += digit
                    }
                },
                onDelete = {
                    if (confirming) {
                        pinConfirmation = pinConfirmation.dropLast(1)
                    } else {
                        pin = pin.dropLast(1)
                    }
                },
                onConfirm = {
                    if (confirming) {
                        if (pinConfirmation.length == 6) {
                            if (pinConfirmation == pin) {
                                onCreate(pin, pinConfirmation, LockMode.PIN)
                            } else {
                                mismatch = true
                                pinConfirmation = ""
                                confirming = false
                                pin = ""
                            }
                        }
                    } else if (pin.length == 6) {
                        confirming = true
                        mismatch = false
                    }
                },
                modifier = Modifier.padding(top = 18.dp),
            )
        }

        if (error) {
            Text(
                text = stringResource(
                    if (mode == LockMode.PATTERN) R.string.lock_pattern_short else R.string.vault_pin_error,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        if (mismatch) {
            Text(
                text = stringResource(R.string.lock_pattern_mismatch),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

/** The lock screen: draw the pattern or type the number password. */
@Composable
fun LockEntry(
    mode: LockMode,
    error: Boolean,
    canRecover: Boolean,
    blockUntilMs: Long,
    unlocking: Boolean,
    onUnlock: (String) -> Unit,
    onForgot: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var secondsLeft by remember { mutableLongStateOf(0L) }
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    // The phone's own "that worked" or "that did not" buzz, once per attempt.
    LaunchedEffect(error, unlocking) {
        if (error && !unlocking) haptics.reject()
    }
    // The moment the code is accepted and the vault starts opening: one short confirming buzz.
    LaunchedEffect(unlocking) {
        if (unlocking && !error) haptics.confirm()
    }

    LaunchedEffect(blockUntilMs) {
        while (true) {
            val left = ((blockUntilMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            secondsLeft = left
            if (left == 0L) break
            delay(500)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp),
        )
        Text(
            text = stringResource(R.string.vault_pin_enter_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 10.dp, bottom = 16.dp),
        )

        if (unlocking) {
            // The status says what is actually being checked, above the input area, and it
            // stops the moment the check ends either way.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
                Text(
                    text = stringResource(
                        if (mode == LockMode.PATTERN) {
                            R.string.lock_checking_pattern
                        } else {
                            R.string.lock_checking_password
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }

        if (mode == LockMode.PATTERN) {
            Text(
                text = stringResource(R.string.lock_draw_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PatternLock(
                onComplete = { pattern -> if (!unlocking) onUnlock(pattern) },
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .padding(top = 8.dp),
            )
        } else {
            PinDots(length = pin.length, modifier = Modifier.padding(bottom = 14.dp))
            NumberPad(
                onDigit = { digit ->
                    if (unlocking) return@NumberPad
                    if (pin.length < 6) pin += digit
                    if (pin.length >= 4) onUnlock(pin)
                },
                onDelete = { pin = pin.dropLast(1) },
                modifier = Modifier.fillMaxWidth(0.8f),
            )
            TextButton(
                onClick = { if (pin.isNotEmpty()) onUnlock(pin) },
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Text(text = stringResource(R.string.vault_pin_unlock))
            }
        }

        if (error && !unlocking) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(
                        if (mode == LockMode.PATTERN) {
                            R.string.lock_pattern_bad
                        } else {
                            R.string.lock_password_bad
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        if (secondsLeft > 0L) {
            Text(
                text = stringResource(R.string.recovery_cooldown, secondsLeft),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (canRecover) {
            TextButton(onClick = onForgot, modifier = Modifier.padding(top = 6.dp)) {
                Text(text = stringResource(R.string.forgot_lock))
            }
        }
    }
}

/** Change the unlock secret, and switch between a pattern and a number password. */
@Composable
fun ChangeLockDialog(
    currentMode: LockMode,
    onChange: (String, String, String, LockMode, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var newMode by remember { mutableStateOf(currentMode) }
    var newSecret by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var patternStage by remember { mutableStateOf(0) }
    // Which of the three boxes the keypad is typing into: current, new, confirm.
    var activeField by remember { mutableStateOf(0) }
    // Saving costs a real derivation, so the dialog says it is working, and it only shows
    // the green confirmation once the change has actually been made.
    var working by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(saved) {
        if (saved) {
            kotlinx.coroutines.delay(900)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.vault_pin_change)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // The current lock is entered the way it was set: a pattern is drawn, a
                // number password is typed on the app's own pad. No system keyboard opens
                // anywhere in this dialog.
                if (currentMode == LockMode.PATTERN) {
                    Text(
                        text = stringResource(R.string.vault_pin_current),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PatternLock(
                        onComplete = { pattern ->
                            current = pattern
                            // The pattern is drawn, not typed, so the pad has nothing to do
                            // with the first box. Without this the digits went into the
                            // finished pattern box and the new password never moved - which
                            // is the "the password does not respond" he reported.
                            activeField = 1
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    PinEntryRow(
                        label = stringResource(R.string.vault_pin_current),
                        value = current,
                        selected = activeField == 0,
                        onClick = { activeField = 0 },
                    )
                }
                LockModeSwitch(mode = newMode, onChange = {
                    newMode = it
                    newSecret = ""
                    confirmation = ""
                    patternStage = 0
                    // Typing goes to the new password as soon as the current lock is settled.
                    activeField = if (currentMode == LockMode.PATTERN) 1 else 0
                })
                if (newMode == LockMode.PATTERN) {
                    Text(
                        text = stringResource(
                            if (patternStage == 0) R.string.lock_draw_new else R.string.lock_draw_again,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PatternLock(
                        onComplete = { pattern ->
                            if (patternStage == 0) {
                                newSecret = pattern
                                patternStage = 1
                            } else {
                                confirmation = pattern
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    PinEntryRow(
                        label = stringResource(R.string.vault_pin_new),
                        value = newSecret,
                        selected = activeField == 1,
                        onClick = { activeField = 1 },
                    )
                    PinEntryRow(
                        label = stringResource(R.string.vault_pin_confirm),
                        value = confirmation,
                        selected = activeField == 2,
                        onClick = { activeField = 2 },
                    )
                    // The app's own keypad, the same one the unlock screen uses.
                    NumberPad(
                        onDigit = { digit ->
                            if (working || saved) return@NumberPad
                            when (activeField) {
                                0 -> if (current.length < 6) current += digit
                                1 -> if (newSecret.length < 6) newSecret += digit
                                else -> if (confirmation.length < 6) confirmation += digit
                            }
                            if (activeField == 1 && newSecret.length >= 4) activeField = 2
                        },
                        onDelete = {
                            if (working || saved) return@NumberPad
                            when (activeField) {
                                0 -> current = current.dropLast(1)
                                1 -> newSecret = newSecret.dropLast(1)
                                else -> confirmation = confirmation.dropLast(1)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                }
                if (working || saved) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (working) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = stringResource(R.string.lock_saving),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color(0xFF1B8A3A),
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
                                color = Color(0xFF1B8A3A),
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
                if (error) {
                    Text(
                        // The message follows the lock being set: a pattern is never told
                        // its digits are wrong.
                        text = stringResource(
                            if (newMode == LockMode.PATTERN) {
                                R.string.vault_pattern_error
                            } else {
                                R.string.vault_pin_error
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !working && !saved,
                onClick = {
                    if (working || saved) return@TextButton
                    working = true
                    error = false
                    onChange(current, newSecret, confirmation, newMode) { ok ->
                        working = false
                        if (ok) saved = true else error = true
                    }
                },
            ) { Text(text = stringResource(R.string.vault_pin_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.delete_cancel)) }
        },
    )
}

/**
 * A numeric password entry that cannot open the phone's keyboard: the same boxes the
 * unlock screen uses, with the app's own pad under them. Used everywhere a numeric lock
 * is entered, so no field in the lock path can raise the system keyboard.
 */
@Composable
fun PinPadField(
    value: String,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PinEntryRow(label = label, value = value, selected = true, onClick = { })
        NumberPad(
            onDigit = { digit -> if (value.length < 6) onChange(value + digit) },
            onDelete = { onChange(value.dropLast(1)) },
        )
    }
}

/** The round glass keypad from the reference: digits, delete, and the confirm tick. */
@Composable
private fun GlassKeypad(
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                row.forEach { digit ->
                    GlassKey(onClick = {
                        haptics.tick()
                        onDigit(digit)
                    }) {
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
            GlassKey(onClick = {
                haptics.tick()
                onDelete()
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
                onDigit('0')
            }) {
                Text(text = "0", color = Color.White, fontSize = 26.sp)
            }
            GlassKey(onClick = {
                haptics.longPress()
                onConfirm()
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

@Composable
private fun GlassKey(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(74.dp)
            .background(Color.White.copy(alpha = 0.06f), androidx.compose.foundation.shape.CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.10f), androidx.compose.foundation.shape.CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** A number password field with an eye that shows or hides the digits. */
@Composable
fun SecretField(
    value: String,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealed by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.length <= 6) onChange(input.filter { it.isDigit() })
        },
        label = { Text(text = label) },
        singleLine = true,
        visualTransformation = if (revealed) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        trailingIcon = {
            IconButton(onClick = { revealed = !revealed }) {
                Icon(
                    imageVector = if (revealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = stringResource(
                        if (revealed) R.string.lock_hide else R.string.lock_reveal,
                    ),
                )
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
}

/** One number box in the change dialog: its label, dots for what is typed, and a tap target. */
@Composable
fun PinEntryRow(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                } else {
                    Color.Transparent
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        PinDots(length = value.length, modifier = Modifier.padding(end = 4.dp))
    }
}
