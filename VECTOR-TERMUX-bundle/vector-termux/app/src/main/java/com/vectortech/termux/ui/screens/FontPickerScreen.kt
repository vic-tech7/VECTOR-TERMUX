package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.prefs.VectorPrefs
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors

private data class VectorFont(
    val key: String,            // persisted key
    val name: String,
    val sample: String,
    val family: FontFamily,
    val weight: FontWeight,
    val style: FontStyle,
    val monospace: Boolean,     // available as a terminal font
)

// Only fonts actually available on the device are listed. Compose's built-in families
// (Default/SansSerif/Serif/Monospace/Cursive) are always present; we never show a font
// whose asset is missing.
private val FONTS = listOf(
    VectorFont("system",  "System",        "The quick brown fox 0123456789", FontFamily.Default,    FontWeight.Normal, FontStyle.Normal, monospace = false),
    VectorFont("sans",    "VECTOR BLOCK",  "THE QUICK BROWN FOX 0123456789", FontFamily.SansSerif,  FontWeight.Black,  FontStyle.Normal, monospace = false),
    VectorFont("serif",   "Vector Bubbly", "The quick brown fox 0123456789", FontFamily.Serif,      FontWeight.Black,  FontStyle.Normal, monospace = false),
    VectorFont("mono",    "Vector Techno", "The quick brown fox 0123456789", FontFamily.Monospace, FontWeight.Bold,   FontStyle.Normal, monospace = true),
    VectorFont("mono2",   "Vector Neon",   "The quick brown fox 0123456789", FontFamily.Monospace, FontWeight.Bold,   FontStyle.Normal, monospace = true),
    VectorFont("cursive", "Vector Script", "The quick brown fox 0123456789", FontFamily.Cursive,   FontWeight.Medium, FontStyle.Italic, monospace = false),
)

/** Resolve the persisted font key to a Compose [FontFamily]. Used by Terminal + Editor. */
fun resolveFontFamily(key: String): FontFamily =
    FONTS.firstOrNull { it.key == key }?.family ?: FontFamily.Monospace

/**
 * Fonts — the VECTOR typeface picker. Tapping a font persists it ([VectorPrefs.setTermFontFamily])
 * and it applies to the Terminal + Editor immediately. Font size + line spacing also persist.
 */
@Composable
fun FontPickerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { VectorPrefs.get(context) }
    val accent = ThemeEngine.palette.accent
    val selectedKey by prefs.termFontFamily
    val fontSize by prefs.termFontSize

    VectorScreen(title = "Fonts", subtitle = "Pick the VECTOR typeface") {
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.1f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) { Text("🔤", color = accent) }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("VECTOR Font", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text("Applies to the Terminal and Editor. Persisted across restarts.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        FONTS.forEach { f ->
            val on = selectedKey == f.key
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (on) accent.copy(alpha = 0.1f) else VectorColors.BgPanelAlt)
                        .border(1.dp, if (on) accent.copy(alpha = 0.4f) else VectorColors.StrokeSubtle, RoundedCornerShape(10.dp))
                        .clickable { prefs.setTermFontFamily(f.key) },
                    contentAlignment = Alignment.Center
                ) { Text(if (on) "✓" else "A", color = accent) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.name, style = MaterialTheme.typography.titleMedium,
                        color = VectorColors.TextPrimary, fontFamily = f.family,
                        fontWeight = f.weight, fontStyle = f.style)
                    Text(f.sample, style = MaterialTheme.typography.bodyMedium,
                        color = VectorColors.TextSecondary, fontFamily = f.family,
                        fontWeight = f.weight, fontStyle = f.style, fontSize = 13.sp)
                    if (!f.monospace) Text("Not monospace — editor alignment may shift.", style = MaterialTheme.typography.labelSmall, color = VectorColors.TextDim)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        VectorPanel {
            Text("Font size", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = fontSize.toFloat(), onValueChange = { prefs.setTermFontSize(it.toInt()) },
                    valueRange = 9f..24f, modifier = Modifier.weight(1f),
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = VectorColors.BgPanelAlt),
                )
                Text("${fontSize}sp", color = accent, modifier = Modifier.width(44.dp), fontFamily = FontFamily.Monospace)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VectorNeonButton("Reset", onClick = { prefs.setTermFontFamily("mono"); prefs.setTermFontSize(13) }, accent = VectorColors.TextSecondary)
            VectorNeonButton("Back", onClick = onBack, accent = VectorColors.TextSecondary)
        }
    }
}
