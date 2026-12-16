package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.vectortech.termux.prefs.VectorPrefs
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.theme.Palettes
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors

private val bgs = listOf("particles" to "Particles", "matrix" to "Matrix",
    "cube" to "Cube rain", "neural" to "Neural net", "black" to "Native black")

/**
 * Look & Feel — the animated-background engine + rainbow theme cycle.
 *
 * Picks write into [VectorPrefs] (persisted) and the live canvas behind every screen reads
 * from there. The "Background music" loop control has been removed: there was no real
 * playback behind it (the Play/Choose-track buttons were dead). Real audio lives on the
 * Media screen, which uses MediaPlayer. That keeps this screen honest.
 */
@Composable
fun LookFeelScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { VectorPrefs.get(context) }
    // Make sure ThemeEngine reflects the persisted palette (it may have been changed elsewhere).
    LaunchedEffect(Unit) { ThemeEngine.applyFromPrefs(prefs) }
    val accent = ThemeEngine.palette.accent

    val bg by prefs.backgroundKind
    val dim by prefs.bgDim
    val blur by prefs.bgBlur
    var rainbow by remember { mutableStateOf(ThemeEngine.rainbow) }

    VectorScreen(title = "Look & Feel", subtitle = "Animated background & rainbow theme") {
        VectorPanel {
            Text("Animated background", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Text("Live canvas behind every screen. Persisted across restarts.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
            Spacer(Modifier.height(10.dp))
            bgs.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    row.forEach { (k, n) ->
                        MiniChoice(n, selected = bg == k, accent = accent, modifier = Modifier.weight(1f)) {
                            prefs.setBackgroundKind(k)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(9.dp))
            }
            SliderRow("Dim", dim, "${dim}%") { prefs.setBgDim(it) }
            SliderRow("Blur", blur, "${blur}px") { prefs.setBgBlur(it) }
        }

        Spacer(Modifier.height(8.dp))
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Rainbow colors", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text("Cycle the theme hue continuously while the app is open.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
                }
                Switch(
                    checked = rainbow,
                    onCheckedChange = { rainbow = it; ThemeEngine.rainbow = it },
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = VectorColors.BgVoid, checkedTrackColor = accent,
                        uncheckedTrackColor = VectorColors.BgPanelAlt,
                    ),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        VectorPanel {
            Text("Palette", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Text("Tapping a swatch recolours the whole app immediately and persists.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
            Spacer(Modifier.height(10.dp))
            // 2-col grid; tapping persists and updates ThemeEngine live.
            Palettes.all.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    row.forEach { p ->
                        MiniChoice(p.name, selected = prefs.paletteName.value == p.name, accent = p.accent, modifier = Modifier.weight(1f)) {
                            ThemeEngine.setPalette(prefs, p.name)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(9.dp))
            }
        }

        Spacer(Modifier.height(12.dp))
        VectorNeonButton("Back", onClick = onBack, accent = VectorColors.TextSecondary)
    }
}

@Composable
private fun MiniChoice(label: String, selected: Boolean, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.10f) else VectorColors.BgPanelAlt)
            .border(1.dp, if (selected) accent.copy(alpha = 0.55f) else VectorColors.StrokeSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium,
            color = if (selected) accent else VectorColors.TextPrimary)
    }
}

@Composable
private fun SliderRow(label: String, value: Int, suffix: String, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = VectorColors.TextPrimary, modifier = Modifier.width(70.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..100f,
            modifier = Modifier.weight(1f),
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = ThemeEngine.palette.accent,
                activeTrackColor = ThemeEngine.palette.accent,
                inactiveTrackColor = VectorColors.BgPanelAlt,
            ),
        )
        Text(suffix, style = MaterialTheme.typography.labelMedium, color = ThemeEngine.palette.accent,
            modifier = Modifier.width(48.dp), fontFamily = FontFamily.Monospace)
    }
}
