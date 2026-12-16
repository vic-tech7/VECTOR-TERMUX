package com.vectortech.termux.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * VECTOR TECH neon-dark palette.
 * The whole product is built around a deep void background with cyan / violet / magenta
 * neon accents.
 */
object VectorColors {
    val BgVoid = Color(0xFF05060A)
    val BgPanel = Color(0xFF0D0F16)
    val BgPanelAlt = Color(0xFF12151F)
    val StrokeSubtle = Color(0xFF1E2230)
    val TermBg = Color(0xFF05050A)   // changeable terminal background (Settings → Terminal background)

    val NeonCyan = Color(0xFF19F0D8)
    val NeonViolet = Color(0xFF8A5BFF)
    val NeonMagenta = Color(0xFFFF3DA8)
    val NeonLime = Color(0xFFB6FF3D)

    val TextPrimary = Color(0xFFECF1FF)
    val TextSecondary = Color(0xFF93A0BD)
    val TextDim = Color(0xFF5C6788)

    val StatusOk = Color(0xFF19F0D8)
    val StatusWarn = Color(0xFFFFC53D)
    val StatusErr = Color(0xFFFF5C7A)
}
