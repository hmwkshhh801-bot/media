package com.example.wasaeti.data.vault

import java.text.Normalizer

/**
 * The security question that stands in for a forgotten pattern. There is no account and
 * no server, so this answer is the only way back into the vault: it is stored as a salted
 * hash, and the answer text is normalised first so spacing and letter variants still match.
 */
object VaultRecovery {

    /** The questions offered on the setup screen, in the order they are shown. */
    val questions = listOf(
        "first_pet",
        "birth_city",
        "primary_school",
        "childhood_nickname",
        "first_job",
        "favourite_teacher",
    )

    fun isValidQuestion(id: String?): Boolean = id != null && questions.contains(id)

    /**
     * Makes an answer comparable: trims it, folds the Arabic letter variants that people
     * type interchangeably, drops diacritics, turns Arabic-Indic digits into plain ones,
     * and collapses runs of spaces. A correct answer typed with different spacing matches.
     */
    fun normalize(answer: String): String {
        var text = Normalizer.normalize(answer.trim(), Normalizer.Form.NFKC)
        text = buildString {
            for (character in text) {
                when (character) {
                    in '\u064B'..'\u0652', '\u0640' -> Unit
                    '\u0623', '\u0625', '\u0622' -> append('\u0627')
                    '\u0649' -> append('\u064A')
                    '\u0629' -> append('\u0647')
                    in '\u0660'..'\u0669' -> append(('0' + (character - '\u0660')))
                    in '\u06F0'..'\u06F9' -> append(('0' + (character - '\u06F0')))
                    else -> append(character)
                }
            }
        }
        text = text.replace(Regex("\\s+"), " ").lowercase()
        return text.trim()
    }

    /** How long the answer field stays disabled after this many wrong answers. */
    fun cooldownMsFor(failures: Int): Long = when {
        failures < 5 -> 0L
        failures < 8 -> 30_000L
        failures < 11 -> 120_000L
        else -> 600_000L
    }
}

/** What the recovery screen needs to know after a wrong answer. */
data class RecoveryStatus(
    val failures: Int = 0,
    val blockUntilMs: Long = 0L,
)
