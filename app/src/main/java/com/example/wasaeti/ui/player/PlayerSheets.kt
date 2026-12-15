package com.example.wasaeti.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wasaeti.R

/** The aspect ratio sheet: every ratio, then the decoder choice, exactly as in the reference. */
@Composable
fun AspectSheet(
    selected: PlayerAspect,
    softwareDecoder: Boolean,
    showDecoder: Boolean = true,
    onSelect: (PlayerAspect) -> Unit,
    onDecoder: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerSheet(title = stringResource(R.string.player_aspect_title), onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            PlayerAspect.entries.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    row.forEach { aspect ->
                        SheetOption(
                            label = aspect.label(),
                            selected = aspect == selected,
                            onClick = { onSelect(aspect) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(4 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
            if (!showDecoder) return@Column
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.25f),
                modifier = Modifier.padding(vertical = 14.dp),
            )
            Text(
                text = stringResource(R.string.player_decoder),
                color = Color.White.copy(alpha = 0.75f),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                SheetOption(
                    label = stringResource(R.string.player_decoder_hw),
                    selected = !softwareDecoder,
                    onClick = { onDecoder(false) },
                )
                SheetOption(
                    label = stringResource(R.string.player_decoder_sw),
                    selected = softwareDecoder,
                    onClick = { onDecoder(true) },
                )
            }
        }
    }
}

/** Sleep timer with the volume and brightness sliders under it, as in the reference. */
@Composable
fun SleepSheet(
    sleepMinutes: Int?,
    volume: Float,
    brightness: Float,
    onSleep: (Int?) -> Unit,
    onCustom: () -> Unit,
    onVolume: (Float) -> Unit,
    onBrightness: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerSheet(title = stringResource(R.string.player_sleep_title), onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                SheetOption(
                    label = stringResource(R.string.player_sleep_off),
                    selected = sleepMinutes == null,
                    onClick = { onSleep(null) },
                )
                SheetOption(
                    label = stringResource(R.string.player_sleep_10),
                    selected = sleepMinutes == 10,
                    onClick = { onSleep(10) },
                )
                SheetOption(
                    label = stringResource(R.string.player_sleep_60),
                    selected = sleepMinutes == 60,
                    onClick = { onSleep(60) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                SheetOption(
                    label = stringResource(R.string.player_sleep_30),
                    selected = sleepMinutes == 30,
                    onClick = { onSleep(30) },
                )
                SheetOption(
                    label = stringResource(R.string.player_sleep_end),
                    selected = sleepMinutes == SLEEP_END_OF_VIDEO,
                    onClick = { onSleep(SLEEP_END_OF_VIDEO) },
                )
                SheetOption(
                    label = stringResource(R.string.player_sleep_custom),
                    selected = sleepMinutes != null &&
                        sleepMinutes > 0 &&
                        sleepMinutes != SLEEP_END_OF_VIDEO &&
                        sleepMinutes !in setOf(10, 30, 60),
                    onClick = onCustom,
                )
            }
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.25f),
                modifier = Modifier.padding(vertical = 16.dp),
            )
            LevelSlider(
                value = volume,
                icon = PlayerMenuIcons.volume,
                description = stringResource(R.string.player_volume),
                accent = PlayerAccent,
                onChange = onVolume,
            )
            LevelSlider(
                value = brightness,
                icon = PlayerMenuIcons.brightness,
                description = stringResource(R.string.player_brightness),
                accent = PlayerAccent,
                onChange = onBrightness,
                modifier = Modifier.padding(top = 14.dp),
            )
        }
    }
}

/** The smart enhancer: upscaling presets and colour presets. */
@Composable
fun EnhancerSheet(
    preset: String,
    applyToAll: Boolean,
    onPreset: (String) -> Unit,
    onApplyToAll: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val presets = listOf(
        ENHANCER_OFF to stringResource(R.string.player_enhancer_original),
        ENHANCER_4K to "4K",
        ENHANCER_2K to "2K",
        ENHANCER_1080 to "1080p",
        ENHANCER_VIVID to "Vivid",
        ENHANCER_WARM to "Warm",
        ENHANCER_COOL to "Cool",
    )
    PlayerSheet(title = stringResource(R.string.player_enhancer), onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            presets.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { (key, label) ->
                        SheetOption(
                            label = label,
                            selected = preset == key,
                            onClick = { onPreset(key) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.25f),
                modifier = Modifier.padding(vertical = 14.dp),
            )
            SheetOption(
                label = stringResource(R.string.player_enhancer_all),
                selected = applyToAll,
                onClick = { onApplyToAll(!applyToAll) },
            )
        }
    }
}

/** The extra menu behind the three dots. */
@Composable
fun MoreSheet(
    isFavourite: Boolean,
    hasSubtitles: Boolean,
    autoRotate: Boolean,
    onAutoRotate: () -> Unit,
    background: Boolean,
    onBackground: () -> Unit,
    onFavourite: (() -> Unit)?,
    onSubtitles: () -> Unit,
    onQueue: (() -> Unit)?,
    onFloat: (() -> Unit)?,
    onSleep: (() -> Unit)? = null,
    onEnhancer: (() -> Unit)? = null,
    onPip: (() -> Unit)? = null,
    onRepeat: (() -> Unit)? = null,
    repeatOn: Boolean = false,
    onScreenshot: (() -> Unit)? = null,
    onAudioTracks: (() -> Unit)? = null,
    mirror: Boolean = false,
    onMirror: (() -> Unit)? = null,
    abRepeat: Boolean = false,
    onAbRepeat: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    PlayerSheet(title = stringResource(R.string.player_menu), onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // These two were passed in and then never drawn, so the screen kept a state
            // nothing could change: two settings he could not reach. They are rows now.
            MenuRow(
                icon = PlayerMenuIcons.rotateScreen,
                label = stringResource(R.string.player_auto_rotate),
                onClick = onAutoRotate,
                selected = autoRotate,
            )
            MenuRow(
                icon = PlayerMenuIcons.background,
                label = stringResource(R.string.player_background),
                onClick = onBackground,
                selected = background,
            )
            // Only shown when the screen actually saves a favourite: a row that closes the
            // sheet and does nothing is the fake control he keeps rejecting.
            if (onFavourite != null) {
                MenuRow(
                    icon = if (isFavourite) PlayerMenuIcons.favourite else PlayerMenuIcons.notFavourite,
                    label = stringResource(R.string.cd_favourite),
                    onClick = onFavourite,
                    selected = isFavourite,
                )
            }
            if (onAudioTracks != null) {
                MenuRow(
                    icon = PlayerMenuIcons.volume,
                    label = stringResource(R.string.player_audio_track),
                    onClick = onAudioTracks,
                )
            }
            if (hasSubtitles) {
                MenuRow(
                    icon = PlayerMenuIcons.subtitles,
                    label = stringResource(R.string.player_subtitles),
                    onClick = onSubtitles,
                )
            }
            if (onQueue != null) {
                MenuRow(
                    icon = PlayerMenuIcons.queue,
                    label = stringResource(R.string.player_queue),
                    onClick = onQueue,
                )
            }
            if (onSleep != null) {
                MenuRow(
                    icon = PlayerMenuIcons.sleep,
                    label = stringResource(R.string.player_sleep),
                    onClick = onSleep,
                )
            }
            if (onEnhancer != null) {
                MenuRow(
                    icon = PlayerMenuIcons.enhancer,
                    label = stringResource(R.string.player_enhancer),
                    onClick = onEnhancer,
                )
            }
            if (onPip != null) {
                MenuRow(
                    icon = PlayerMenuIcons.pip,
                    label = stringResource(R.string.player_pip),
                    onClick = onPip,
                )
            }
            // Repeat and screenshot used to live only on the portrait page that opened
            // before the player. They belong to the player itself, so they are here now.
            if (onAbRepeat != null) {
                MenuRow(
                    icon = PlayerMenuIcons.repeat,
                    label = stringResource(R.string.player_ab_repeat),
                    onClick = onAbRepeat,
                    selected = abRepeat,
                )
            }
            if (onMirror != null) {
                MenuRow(
                    icon = PlayerMenuIcons.rotateScreen,
                    label = stringResource(R.string.player_mirror),
                    onClick = onMirror,
                    selected = mirror,
                )
            }
            if (onRepeat != null) {
                MenuRow(
                    icon = PlayerMenuIcons.repeat,
                    label = stringResource(R.string.player_repeat_one),
                    onClick = onRepeat,
                    selected = repeatOn,
                )
            }
            if (onScreenshot != null) {
                MenuRow(
                    icon = PlayerMenuIcons.screenshot,
                    label = stringResource(R.string.player_screenshot),
                    onClick = onScreenshot,
                )
            }
            if (onFloat != null) {
                MenuRow(
                    icon = PlayerMenuIcons.float,
                    label = stringResource(R.string.player_float),
                    onClick = onFloat,
                )
            }
        }
    }
}

/** One audio track the file really carries, with the group needed to select it. */
data class AudioTrackOption(
    val group: androidx.media3.common.Tracks.Group,
    val index: Int,
    val label: String,
)

/** The file's own audio tracks. An empty or single-entry list means there is nothing to choose. */
fun readAudioTracks(tracks: androidx.media3.common.Tracks): List<AudioTrackOption> {
    val result = mutableListOf<AudioTrackOption>()
    tracks.groups.forEach { group ->
        if (group.type == androidx.media3.common.C.TRACK_TYPE_AUDIO) {
            for (index in 0 until group.length) {
                val format = group.getTrackFormat(index)
                val label = format.label ?: format.language ?: "Audio ${index + 1}"
                result.add(AudioTrackOption(group = group, index = index, label = label))
            }
        }
    }
    return result
}

/** The audio tracks of this file, listed only when it really has more than one. */
@Composable
fun AudioTrackSheet(
    tracks: List<AudioTrackOption>,
    selected: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerSheet(title = stringResource(R.string.player_audio_track), onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            tracks.forEachIndexed { index, track ->
                MenuRow(
                    icon = PlayerMenuIcons.volume,
                    label = track.label,
                    onClick = { onPick(index) },
                    selected = index == selected,
                )
            }
        }
    }
}

const val ENHANCER_OFF = "off"
const val ENHANCER_4K = "4k"
const val ENHANCER_2K = "2k"
const val ENHANCER_1080 = "1080"
const val ENHANCER_VIVID = "vivid"
const val ENHANCER_WARM = "warm"
const val ENHANCER_COOL = "cool"

/** Sleep timer value that means "stop when the film ends". */
const val SLEEP_END_OF_VIDEO = -1
