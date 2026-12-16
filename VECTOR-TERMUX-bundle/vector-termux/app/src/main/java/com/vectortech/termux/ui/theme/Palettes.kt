package com.vectortech.termux.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * A full app theme palette. The [ThemeEngine] holds the active one and every screen reads
 * accent colours from it, so changing the active palette recolours the whole app live —
 * the VECTOR live theme picker.
 */
@Immutable
data class VectorPalette(
    val name: String,
    val accent: Color,
    val accent2: Color,
    val accent3: Color,
    val lime: Color,
)

object Palettes {
    val Cyan    = VectorPalette("Cyan",    Color(0xFF19F0D8), Color(0xFF8A5BFF), Color(0xFFFF3DA8), Color(0xFFB6FF3D))
    val Violet  = VectorPalette("Violet",  Color(0xFF8A5BFF), Color(0xFF19F0D8), Color(0xFFFF3DA8), Color(0xFFB6FF3D))
    val Magenta = VectorPalette("Magenta", Color(0xFFFF3DA8), Color(0xFF8A5BFF), Color(0xFF19F0D8), Color(0xFFB6FF3D))
    val Lime    = VectorPalette("Lime",    Color(0xFFB6FF3D), Color(0xFF19F0D8), Color(0xFF8A5BFF), Color(0xFFFF3DA8))
    val Amber   = VectorPalette("Amber",   Color(0xFFFFC53D), Color(0xFFFF7A1A), Color(0xFFFF3DA8), Color(0xFF19F0D8))
    val Red     = VectorPalette("Red",     Color(0xFFFF5C7A), Color(0xFFFF3DA8), Color(0xFFFFC53D), Color(0xFF19F0D8))
    val Blue    = VectorPalette("Blue",    Color(0xFF4A9EFF), Color(0xFF19F0D8), Color(0xFFFF3DA8), Color(0xFFB6FF3D))
    val Teal    = VectorPalette("Teal",    Color(0xFF2DE3C9), Color(0xFF19F0D8), Color(0xFF8A5BFF), Color(0xFFB6FF3D))
    val Indigo  = VectorPalette("Indigo",  Color(0xFF6C8EFF), Color(0xFF8A5BFF), Color(0xFFFF3DA8), Color(0xFFB6FF3D))
    val Orange  = VectorPalette("Orange",  Color(0xFFFF8A3D), Color(0xFFFFC53D), Color(0xFFFF3DA8), Color(0xFF19F0D8))
    val Pink    = VectorPalette("Pink",    Color(0xFFFF6FB5), Color(0xFFFF3DA8), Color(0xFF8A5BFF), Color(0xFF19F0D8))
    val Black   = VectorPalette("Black",   Color(0xFF93A0BD), Color(0xFF5C6788), Color(0xFFECF1FF), Color(0xFFB6FF3D))
    val all = listOf(Cyan, Violet, Magenta, Lime, Amber, Red, Blue, Teal, Indigo, Orange, Pink, Black)
}

/**
 * Holds the live active palette + the animated-background kind + audio-loop settings.
 *
 * The active palette is driven by [VectorPrefs] (the single source of truth) — call
 * [applyFromPrefs] on app start and after any palette change. Reading [palette] in a
 * composable recomposes when it changes because [VectorPrefs.paletteName] is observable.
 */
object ThemeEngine {
    var palette: VectorPalette = Palettes.Cyan
        private set
    var rainbow: Boolean = false

    /** Re-read the active palette name from prefs and look it up. Safe to call any time. */
    fun applyFromPrefs(prefs: com.vectortech.termux.prefs.VectorPrefs) {
        palette = Palettes.all.firstOrNull { it.name.equals(prefs.paletteName.value, ignoreCase = true) }
            ?: Palettes.Cyan
    }

    /** Switch the active palette and persist it. */
    fun setPalette(prefs: com.vectortech.termux.prefs.VectorPrefs, name: String) {
        prefs.setPalette(name)
        applyFromPrefs(prefs)
    }
}
