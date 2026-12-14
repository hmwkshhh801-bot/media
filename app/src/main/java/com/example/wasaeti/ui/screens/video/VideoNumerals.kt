package com.example.wasaeti.ui.screens.video

/**
 * The video page writes its numbers the way the reference image does: Arabic-Indic
 * digits in Arabic (٢٨ فيديو, ٢٠٢٦-١٢-١٣) and ordinary digits in English, where they
 * read as Latin. Durations stay Latin in both, as the image shows.
 */
fun arabicIndic(text: String, arabic: Boolean): String {
    if (!arabic) return text
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString(text.length) {
        text.forEach { char ->
            if (char in '0'..'9') append(digits[char - '0']) else append(char)
        }
    }
}
