package com.example.wasaeti

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A guard on the one rule the stability stage turns on: the app has one player, and the
 * vault plays through it. Two players were alive whenever a vault film was open while
 * anything else played, and no green build said so. This test reads the source the way the
 * build does, so a second player cannot come back in quietly.
 */
class SingleSessionGuardTest {

    private fun mainSources(): List<File> {
        val root = listOf(File("src/main/java"), File("app/src/main/java"))
            .firstOrNull { it.isDirectory }
            ?: error("the main sources are not where this test expects them")
        return root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    @Test
    fun `the app builds exactly one player`() {
        val builders = mainSources().flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if (line.contains("ExoPlayer.Builder(")) "${file.name}:${index + 1}" else null
            }
        }
        assertEquals(
            "only the playback service may build a player, found: $builders",
            1,
            builders.size,
        )
        assertTrue(
            "the one player belongs to the playback service, found: $builders",
            builders.single().startsWith("PlaybackService.kt"),
        )
    }

    @Test
    fun `the vault plays through the shared session`() {
        val vault = mainSources().firstOrNull { it.name == "VaultPlaybackController.kt" }
            ?: error("VaultPlaybackController.kt is missing")
        val text = vault.readText()
        assertTrue("the vault must hand its file to the shared session", text.contains("MediaConnection.connect"))
        assertFalse("the vault must not build a player of its own", text.contains("ExoPlayer.Builder("))
        assertTrue("the vault must take only its own item off the session", text.contains("clearMediaItems"))
    }
}
