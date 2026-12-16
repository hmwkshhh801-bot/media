package com.example.wasaeti.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpRect
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Measures the chrome instead of looking at it: every control the player draws is found by
 * its content description, its bounds are read from the layout, and every pair is checked for
 * an intersection. His rule is that nothing may sit on top of anything else, so this test
 * fails when two controls share a pixel.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PlayerOverlapTest {

    @get:Rule
    val compose = createComposeRule()

    private val ids = listOf(
        com.example.wasaeti.R.string.action_back,
        com.example.wasaeti.R.string.player_queue,
        com.example.wasaeti.R.string.player_menu,
        com.example.wasaeti.R.string.player_aspect,
        com.example.wasaeti.R.string.player_volume,
        com.example.wasaeti.R.string.player_brightness,
        com.example.wasaeti.R.string.player_rotate,
        com.example.wasaeti.R.string.player_lock,
        com.example.wasaeti.R.string.player_back_10,
        com.example.wasaeti.R.string.player_previous,
        com.example.wasaeti.R.string.player_forward_10,
        com.example.wasaeti.R.string.player_next,
        com.example.wasaeti.R.string.player_fullscreen,
        com.example.wasaeti.R.string.player_speed,
    )

    private fun descriptions(): List<String> {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        return ids.map { context.getString(it) }
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun landscapeNothingOverlaps() = measure("landscape")

    @Test
    @Config(qualifiers = "w360dp-h800dp-port-xhdpi")
    fun portraitNothingOverlaps() = measure("portrait")

    // He reads the app in Arabic, so the Arabic layout is measured too: it is the only one
    // where the side buttons and the rails can swap edges and land on each other.
    @Test
    @Config(qualifiers = "ar-rSA-ldrtl-w800dp-h360dp-land-xhdpi")
    fun landscapeArabicNothingOverlaps() = measure("landscape-arabic")

    @Test
    @Config(qualifiers = "ar-rSA-ldrtl-w360dp-h800dp-port-xhdpi")
    fun portraitArabicNothingOverlaps() = measure("portrait-arabic")

    private fun measure(name: String) {
        compose.setContent {
            MaterialTheme {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    ProPlayerControls(
                        title = "Khamsen.E14.mp4",
                        resolutionLabel = "1080p",
                        onQuality = {}, isPlaying = true, locked = false,
                        positionMs = 185_000L, durationMs = 1_832_000L,
                        scrubPreview = null, dragging = false, speed = 1.0f,
                        aspect = PlayerAspect.FIT_H, fullscreen = true, subtitleTracks = 0,
                        hasPrevious = true, hasNext = true, sleepLabel = null,
                        onBack = {}, onTogglePlay = {}, onBack10 = {}, onForward10 = {},
                        onPrevious = {}, onNext = {}, onSpeed = {}, onLock = {}, onUnlock = {},
                        onAspect = {}, onMenu = {}, onQueue = {}, onSubtitles = {},
                        onRotate = {}, onFullscreen = {}, onFloat = {},
                        brightness = 0.6f, volume = 0.45f,
                        onBrightness = {}, onVolume = {},
                        onSeekStart = {}, onSeek = {}, onSeekFinished = {},
                        // The rails only exist while he drags that side, so the table asks
                        // for the brightness rail explicitly. The volume rail is its mirror.
                        activeRail = 1,
                    )
                }
            }
        }
        compose.waitForIdle()

        val root: DpRect = compose.onRoot().getUnclippedBoundsInRoot()
        val found = mutableMapOf<String, DpRect>()
        // The merged tree: the node that carries a control's description is the button he
        // actually taps, so the size measured is the touch target and not the 22dp glyph
        // inside it. The unmerged tree reported every icon as a squeezed control.
        val seen = mutableSetOf<String>()
        for (description in descriptions()) {
            val all = compose.onAllNodesWithContentDescription(description)
            val nodes: List<SemanticsNodeInteraction> =
                all.fetchSemanticsNodes().indices.map { all[it] }
            nodes.forEachIndexed { index, node ->
                val rect = node.getUnclippedBoundsInRoot()
                val stamp = "%.1f,%.1f,%.1f,%.1f".format(
                    rect.left.value, rect.top.value, rect.right.value, rect.bottom.value,
                )
                if (!seen.add(stamp)) return@forEachIndexed
                val key = if (nodes.size > 1) "$description#$index" else description
                found[key] = rect
            }
        }
        // A table that measures fewer controls than the player draws is not evidence: a
        // control that dropped out of the tree reads exactly like one that is fine.
        // His mockup moved rotate, aspect and subtitles into the top bar and removed the
        // two side columns, so the chrome draws fewer controls than it did. The floor is
        // what the player draws now, and it exists so a table that cannot see a control
        // fails instead of reading zero.
        assertTrue(
            "only ${found.size} controls were found in $name, the player draws at least 12:" +
                " the measurement itself is broken\n$found",
            found.size >= 12,
        )

        val report = StringBuilder()
        report.appendLine("=== $name: ${root.right.value - root.left.value} x ${root.bottom.value - root.top.value} dp ===")
        found.toSortedMap().forEach { (key, r) ->
            report.appendLine(
                "%-22s left=%6.1f top=%6.1f right=%6.1f bottom=%6.1f".format(
                    key, r.left.value, r.top.value, r.right.value, r.bottom.value,
                ),
            )
        }
        val keys = found.keys.toList()
        var collisions = 0
        for (i in keys.indices) {
            for (j in i + 1 until keys.size) {
                val a = found.getValue(keys[i])
                val b = found.getValue(keys[j])
                val overlapX = minOf(a.right.value, b.right.value) - maxOf(a.left.value, b.left.value)
                val overlapY = minOf(a.bottom.value, b.bottom.value) - maxOf(a.top.value, b.top.value)
                if (overlapX > 0.5f && overlapY > 0.5f) {
                    collisions++
                    report.appendLine(
                        "COLLISION %s with %s: %.1f x %.1f dp".format(keys[i], keys[j], overlapX, overlapY),
                    )
                }
            }
        }
        // A control that was squeezed to nothing is as wrong as one drawn on top of another,
        // so a control smaller than 28dp in either direction fails the test too.
        var squeezed = 0
        found.forEach { (key, r) ->
            val width = r.right.value - r.left.value
            val height = r.bottom.value - r.top.value
            // A glyph drawn inside a larger measured control is that control's picture, not
            // a squeezed button: it is only a fault when the thing he taps is small.
            val insideSomethingBigger = found.any { (otherKey, other) ->
                otherKey != key &&
                    other.left.value <= r.left.value + 0.5f &&
                    other.top.value <= r.top.value + 0.5f &&
                    other.right.value >= r.right.value - 0.5f &&
                    other.bottom.value >= r.bottom.value - 0.5f &&
                    (other.right.value - other.left.value) > width + 0.5f
            }
            if (!insideSomethingBigger && (width < 28f || height < 28f)) {
                squeezed++
                report.appendLine("SQUEEZED %s: %.1f x %.1f dp".format(key, width, height))
            }
        }
        report.appendLine("controls measured: ${keys.size}, pairs checked: ${keys.size * (keys.size - 1) / 2}, collisions: $collisions, squeezed: $squeezed")
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "overlaps-$name.txt").writeText(report.toString())
        assertTrue("controls overlap or are squeezed in $name:\n$report", collisions == 0 && squeezed == 0)
    }
}
