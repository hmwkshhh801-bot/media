package com.example.wasaeti.domain.models

import androidx.annotation.StringRes
import com.example.wasaeti.R

/**
 * Everything that decides how the app looks: the light/dark mode, one ready-made
 * palette, an optional button colour and an optional background tone. Only ids are
 * stored, so a saved choice survives a restart and stays valid when colours change.
 */
data class AppAppearance(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val palette: ThemePalette = ThemePalette.DEFAULT,
    val accent: AccentTone = AccentTone.DEFAULT,
    val background: BackgroundTone = BackgroundTone.DEFAULT,
) {
    companion object {
        val Default = AppAppearance()
    }
}

/** Ready-made palettes: each one carries a light and a dark set of base colours. */
enum class ThemePalette(
    val id: String,
    @param:StringRes val labelRes: Int,
) {
    DEFAULT("default", R.string.palette_default),
    OCEAN("ocean", R.string.palette_ocean),
    FOREST("forest", R.string.palette_forest),
    SUNSET("sunset", R.string.palette_sunset),
    ROSE("rose", R.string.palette_rose),
    SLATE("slate", R.string.palette_slate),
    ;

    companion object {
        fun fromId(id: String?): ThemePalette = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** Button and highlight colour. DEFAULT means "use the palette's own accent". */
enum class AccentTone(
    val id: String,
    val light: Long,
    val dark: Long,
    @param:StringRes val labelRes: Int,
) {
    DEFAULT("default", 0L, 0L, R.string.tone_default),
    BLUE("blue", 0xFF1F6FEB, 0xFF6EA8FF, R.string.tone_blue),
    GREEN("green", 0xFF1B7F45, 0xFF4ADE80, R.string.tone_green),
    PURPLE("purple", 0xFF5B4BE0, 0xFF9C8BFF, R.string.tone_purple),
    ORANGE("orange", 0xFFB45309, 0xFFFFB26B, R.string.tone_orange),
    PINK("pink", 0xFFB0288C, 0xFFFF8AD8, R.string.tone_pink),
    TEAL("teal", 0xFF0F766E, 0xFF4FD1C5, R.string.tone_teal),
    RED("red", 0xFFB91C1C, 0xFFFF8A8A, R.string.tone_red),
    ;

    companion object {
        fun fromId(id: String?): AccentTone = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** Background tone, with a light and a dark value so it works in both modes. */
enum class BackgroundTone(
    val id: String,
    val light: Long,
    val dark: Long,
    @param:StringRes val labelRes: Int,
) {
    DEFAULT("default", 0L, 0L, R.string.tone_default),
    SOFT("soft", 0xFFF4F6FB, 0xFF11141B, R.string.tone_soft),
    WARM("warm", 0xFFFBF6F1, 0xFF171310, R.string.tone_warm),
    COOL("cool", 0xFFF1F7F7, 0xFF0D1516, R.string.tone_cool),
    GRAY("gray", 0xFFF2F2F4, 0xFF121214, R.string.tone_gray),
    ;

    companion object {
        fun fromId(id: String?): BackgroundTone = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
