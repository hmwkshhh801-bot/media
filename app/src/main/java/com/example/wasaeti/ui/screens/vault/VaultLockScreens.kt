package com.example.wasaeti.ui.screens.vault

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
    // The numeric screen has its own file and its own look; the pattern screen below is
    // unchanged.
    if (mode == LockMode.PIN) {
        CreateVaultPinScreen(
            mode = mode,
            onModeChange = onModeChange,
            onCreate = onCreate,
        )
        return
    }

    var firstPattern by remember { mutableStateOf<String?>(null) }
    var confirmPattern by remember { mutableStateOf<String?>(null) }
    var mismatch by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var pinConfirmation by remember { mutableStateOf("") }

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
            var activeField by remember { mutableStateOf(0) }
            PinEntryRow(
                label = stringResource(R.string.vault_pin),
                value = pin,
                selected = activeField == 0,
                onClick = { activeField = 0 },
            )
            PinEntryRow(
                label = stringResource(R.string.vault_pin_confirm),
                value = pinConfirmation,
                selected = activeField == 1,
                onClick = { activeField = 1 },
            )
            NumberPad(
                onDigit = { digit ->
                    if (activeField == 0) {
                        if (pin.length < 6) pin += digit
                    } else if (pinConfirmation.length < 6) {
                        pinConfirmation += digit
                    }
                },
                onDelete = {
                    if (activeField == 0) pin = pin.dropLast(1) else pinConfirmation = pinConfirmation.dropLast(1)
                },
                modifier = Modifier.padding(top = 12.dp),
            )
            Button(
                onClick = { onCreate(pin, pinConfirmation, LockMode.PIN) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
            ) {
                Text(text = stringResource(confirmLabel))
            }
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
