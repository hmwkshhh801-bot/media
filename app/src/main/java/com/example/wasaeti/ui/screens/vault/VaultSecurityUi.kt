package com.example.wasaeti.ui.screens.vault

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.wasaeti.R
import com.example.wasaeti.data.vault.VaultRecovery
import kotlinx.coroutines.delay

/** The readable text of a stored question id. */
@Composable
fun securityQuestionText(id: String?): String = stringResource(
    when (id) {
        "first_pet" -> R.string.security_q_first_pet
        "birth_city" -> R.string.security_q_birth_city
        "primary_school" -> R.string.security_q_primary_school
        "childhood_nickname" -> R.string.security_q_nickname
        "first_job" -> R.string.security_q_first_job
        "favourite_teacher" -> R.string.security_q_teacher
        else -> R.string.security_question_pick
    },
)

/**
 * The one-time screen that follows the first lock: pick a question, write the answer,
 * confirm it. Skipping is allowed, and the screen says plainly what skipping costs.
 */
@Composable
fun SecurityQuestionScreen(
    initialQuestion: String?,
    onSave: (String, String, (Boolean) -> Unit) -> Unit,
    onSkip: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var question by remember { mutableStateOf(initialQuestion ?: VaultRecovery.questions.first()) }
    var answer by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    if (saved) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = stringResource(R.string.security_saved),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
            Button(onClick = onDone, modifier = Modifier.padding(top = 18.dp)) {
                Text(text = stringResource(R.string.security_continue))
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Filled.HelpOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp),
        )
        Text(
            text = stringResource(R.string.security_question_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = stringResource(R.string.security_question_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 18.dp),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuestionPicker(selected = question, onSelect = { question = it })
                AnswerField(
                    value = answer,
                    label = stringResource(R.string.security_answer),
                    onChange = { answer = it },
                )
                AnswerField(
                    value = confirmation,
                    label = stringResource(R.string.security_answer_confirm),
                    onChange = { confirmation = it },
                )
                if (error || saveFailed) {
                    Text(
                        text = stringResource(
                            when {
                                saveFailed -> R.string.security_save_failed
                                answer.isBlank() -> R.string.security_error
                                else -> R.string.security_mismatch
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Button(
                    onClick = {
                        if (answer != confirmation) {
                            error = true
                            saveFailed = false
                            saved = false
                        } else {
                            onSave(question, answer) { ok ->
                                saveFailed = !ok
                                error = false
                                saved = ok
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.security_save))
                }
            }
        }

        Text(
            text = stringResource(R.string.security_no_recovery_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp),
        )
        TextButton(onClick = onSkip) {
            Text(text = stringResource(R.string.security_skip))
        }
    }
}

/** An answer field with an eye that shows or hides what was typed. */
@Composable
private fun AnswerField(
    value: String,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealed by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(text = label) },
        singleLine = true,
        visualTransformation = if (revealed) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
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

/**
 * Changing the question from settings: the current lock is asked for first, and the form
 * only opens once it is correct.
 */
@Composable
fun VaultSecuritySettingsDialog(
    mode: LockMode,
    initialQuestion: String?,
    onVerify: (String, (Boolean) -> Unit) -> Unit,
    onSave: (String, String, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var verified by remember { mutableStateOf(false) }
    var verifyError by remember { mutableStateOf(false) }
    // The check runs off the touch path, so the dialog says it is working and only turns
    // green once the real check has come back.
    var verifying by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }

    if (!verified) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(text = stringResource(R.string.security_verify_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.security_verify_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (mode == LockMode.PIN) {
                        PinPadField(
                            value = pin,
                            label = stringResource(R.string.vault_pin),
                            onChange = { pin = it },
                        )
                    } else {
                        PatternLock(
                            onComplete = { pattern ->
                                verifying = true
                                onVerify(pattern) { ok ->
                                    verifying = false
                                    verified = ok
                                    verifyError = !ok
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (verifying) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = stringResource(R.string.lock_saving),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    if (verified) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color(0xFF1B8A3A),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (mode == LockMode.PATTERN) {
                                        R.string.lock_pattern_ok
                                    } else {
                                        R.string.lock_password_ok
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = androidx.compose.ui.graphics.Color(0xFF1B8A3A),
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                    if (verifyError) {
                        Text(
                            // A drawn pattern never gets the number message: each lock
                            // says what actually went wrong with it.
                            text = stringResource(
                                if (mode == LockMode.PATTERN) {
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
                if (mode == LockMode.PIN) {
                    TextButton(onClick = {
                        verifying = true
                        onVerify(pin) { ok ->
                            verifying = false
                            verified = ok
                            verifyError = !ok
                        }
                    }) { Text(text = stringResource(R.string.recovery_continue)) }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.delete_cancel))
                }
            },
        )
        return
    }

    SecurityQuestionDialog(
        initialQuestion = initialQuestion,
        onSave = onSave,
        onDismiss = onDismiss,
    )
}

/** The form in a dialog, shown once the current lock has been confirmed. */
@Composable
fun SecurityQuestionDialog(
    initialQuestion: String?,
    onSave: (String, String, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var question by remember { mutableStateOf(initialQuestion ?: VaultRecovery.questions.first()) }
    var answer by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.security_question_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                QuestionPicker(selected = question, onSelect = { question = it })
                AnswerField(
                    value = answer,
                    label = stringResource(R.string.security_answer),
                    onChange = { answer = it },
                )
                AnswerField(
                    value = confirmation,
                    label = stringResource(R.string.security_answer_confirm),
                    onChange = { confirmation = it },
                )
                Text(
                    text = stringResource(R.string.security_no_recovery_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (error || saveFailed) {
                    Text(
                        text = stringResource(
                            if (saveFailed) R.string.security_save_failed else R.string.security_mismatch,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (answer != confirmation) {
                    error = true
                    saveFailed = false
                } else {
                    onSave(question, answer) { ok ->
                        saveFailed = !ok
                        error = false
                        if (ok) onDismiss()
                    }
                }
            }) {
                Text(text = stringResource(R.string.security_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.delete_cancel))
            }
        },
    )
}

/** Picks one of the questions. A simple list in a dialog, so it reads the same everywhere. */
@Composable
fun QuestionPicker(selected: String?, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }

    // The field is only a label: the tap has to reach the box around it, because a
    // read-only text field keeps the touch and the list never opened.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { open = true },
    ) {
        OutlinedTextField(
            value = securityQuestionText(selected),
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(text = stringResource(R.string.security_question_pick)) },
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(text = stringResource(R.string.security_question_pick)) },
            text = {
                Column {
                    VaultRecovery.questions.forEach { id ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(id)
                                    open = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = id == selected, onClick = {
                                onSelect(id)
                                open = false
                            })
                            Text(
                                text = securityQuestionText(id),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text(text = stringResource(R.string.delete_cancel))
                }
            },
        )
    }
}

/**
 * Shown when he taps «نسيت النمط؟»: the question he chose, an answer field, and the
 * cooldown that follows a wrong answer.
 */
@Composable
fun RecoveryAnswerScreen(
    questionId: String?,
    error: Boolean,
    blockUntilMs: Long,
    stale: Boolean,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var answer by remember { mutableStateOf("") }
    var secondsLeft by remember { mutableLongStateOf(0L) }

    LaunchedEffect(blockUntilMs) {
        while (true) {
            val left = ((blockUntilMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            secondsLeft = left
            if (left == 0L) break
            delay(500)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.recovery_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = securityQuestionText(questionId),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
        )
        OutlinedTextField(
            value = answer,
            onValueChange = { answer = it },
            label = { Text(text = stringResource(R.string.security_answer)) },
            singleLine = true,
            enabled = secondsLeft == 0L,
            modifier = Modifier.fillMaxWidth(),
        )
        if (stale) {
            Text(
                text = stringResource(R.string.recovery_stale),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (error) {
            Text(
                text = stringResource(R.string.recovery_wrong),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (secondsLeft > 0L) {
            Text(
                text = stringResource(R.string.recovery_cooldown, secondsLeft),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Button(
            onClick = { onSubmit(answer) },
            enabled = secondsLeft == 0L && answer.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
        ) {
            Text(text = stringResource(R.string.recovery_continue))
        }
        TextButton(onClick = onCancel) {
            Text(text = stringResource(R.string.delete_cancel))
        }
    }
}

/**
 * Changing the vault lock from settings: the current lock is checked first, then the new
 * one is drawn or typed twice.
 */
@Composable
fun VaultLockChangeDialog(
    mode: LockMode,
    onVerify: (String, (Boolean) -> Unit) -> Unit,
    onChange: (String, String, String, LockMode, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var verified by remember { mutableStateOf(false) }
    var verifyError by remember { mutableStateOf(false) }
    // The check runs off the touch path, so the dialog says it is working and only turns
    // green once the real check has come back.
    var verifying by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    // Writing the new lock costs a real derivation, so the screen says it is working
    // instead of looking frozen for the few seconds it takes.
    var working by remember { mutableStateOf(false) }

    if (!verified) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(text = stringResource(R.string.security_verify_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.security_verify_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (mode == LockMode.PIN) {
                        PinPadField(
                            value = pin,
                            label = stringResource(R.string.vault_pin),
                            onChange = { pin = it },
                        )
                    } else {
                        PatternLock(
                            onComplete = { pattern ->
                                current = pattern
                                verifying = true
                                onVerify(pattern) { ok ->
                                    verifying = false
                                    verified = ok
                                    verifyError = !ok
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (verifying) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = stringResource(R.string.lock_saving),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    if (verified) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color(0xFF1B8A3A),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (mode == LockMode.PATTERN) {
                                        R.string.lock_pattern_ok
                                    } else {
                                        R.string.lock_password_ok
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = androidx.compose.ui.graphics.Color(0xFF1B8A3A),
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                    if (verifyError) {
                        Text(
                            // A drawn pattern never gets the number message: each lock
                            // says what actually went wrong with it.
                            text = stringResource(
                                if (mode == LockMode.PATTERN) {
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
                if (mode == LockMode.PIN) {
                    TextButton(onClick = {
                        current = pin
                        verifying = true
                        onVerify(pin) { ok ->
                            verifying = false
                            verified = ok
                            verifyError = !ok
                        }
                    }) { Text(text = stringResource(R.string.recovery_continue)) }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.delete_cancel))
                }
            },
        )
        return
    }

    // The switch has to change the panel. This dialog passed an empty lambda, so pressing
    // أرقام flipped only the chip and the pattern stayed on the screen: the pad never
    // appeared and nothing on the page changed, which is exactly what he reported.
    var chosenMode by remember(mode) { mutableStateOf(mode) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(verticalArrangement = Arrangement.SpaceBetween) {
                Box(modifier = Modifier.weight(1f)) {
                    LockSetup(
                        mode = chosenMode,
                        onModeChange = { chosenMode = it },
                        onCreate = { secret, confirmation, newMode ->
                            working = true
                            onChange(current, secret, confirmation, newMode) { ok ->
                                working = false
                                if (ok) onDismiss()
                            }
                            true
                        },
                    )
                    if (working) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = stringResource(R.string.vault_lock_changing),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.padding(16.dp),
                ) { Text(text = stringResource(R.string.delete_cancel)) }
            }
        }
    }
}
