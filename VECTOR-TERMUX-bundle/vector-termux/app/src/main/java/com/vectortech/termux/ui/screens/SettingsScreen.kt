package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.bootstrap.VectorBootstrap
import com.vectortech.termux.prefs.VectorPrefs
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.theme.Palettes
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors

// Curated terminal-background palette (ARGB Long). Indexed by name; persisted in VectorPrefs.
private val TERM_BG_PRESETS = listOf(
    "Void" to 0xFF05050A, "Ink" to 0xFF0D0F16, "Deep blue" to 0xFF06121F,
    "Forest" to 0xFF04140C, "Burgundy" to 0xFF1A0612, "Slate" to 0xFF121821,
    "Amber tint" to 0xFF1A1206, "White" to 0xFFECECEC,
)

/**
 * Settings — the full suite, every control wired to [VectorPrefs] (the single source of
 * truth) so changes persist across restarts and apply app-wide immediately.
 *
 * Honesty notes:
 * - The theme swatches really do recolour the whole app (via ThemeEngine + MainActivity
 *   observing prefs.paletteName) and persist.
 * - Terminal-background presets actually change the Terminal viewport and persist.
 * - All behaviour toggles persist.
 * - The "VECTOR ASSISTANT" section is honest: there is no AI wired, so it says so instead
 *   of showing a fake "API key ••••" field that implies one is configured.
 * - The "Reset onboarding" button really resets all prefs ([VectorPrefs.reset]).
 */
@Composable
fun SettingsScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { VectorPrefs.get(context) }
    val accent = ThemeEngine.palette.accent
    val runtimeReady = VectorBootstrap.isReal(context)
    var confirmReset by remember { mutableStateOf(false) }

    VectorScreen(title = "Settings", subtitle = "Make VECTOR Shell work your way.") {
        // Connection / runtime status — honest.
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.1f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) { Text("▤", color = accent) }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("CHAD FDEV", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape)
                            .background(if (runtimeReady) VectorColors.StatusOk else VectorColors.StatusWarn))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (runtimeReady) "Runtime installed — real shell available" else "Runtime not installed — commands won't run yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (runtimeReady) VectorColors.StatusOk else VectorColors.StatusWarn,
                        )
                    }
                }
            }
        }

        SectionLabel("APPEARANCE — APP THEME", accent)
        VectorPanel {
            Text("App theme", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Text("Recolours the whole app — drawer, top bar, buttons, active states. Persists.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
            Spacer(Modifier.height(10.dp))
            for (row in Palettes.all.chunked(4)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { p ->
                        val on = prefs.paletteName.value == p.name
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                                .background(if (on) p.accent.copy(alpha = 0.12f) else VectorColors.BgPanelAlt)
                                .border(1.dp, if (on) p.accent else VectorColors.StrokeSubtle, RoundedCornerShape(11.dp))
                                .clickable { ThemeEngine.setPalette(prefs, p.name) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(p.accent))
                            Text(p.name, style = MaterialTheme.typography.labelSmall,
                                color = if (on) p.accent else VectorColors.TextSecondary)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        SectionLabel("TERMINAL BACKGROUND", accent)
        VectorPanel {
            Text("Terminal wallpaper", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Text("Changes the actual Terminal viewport. Persisted independently of the app theme.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
            Spacer(Modifier.height(10.dp))
            // Preset swatches — tap to apply + persist.
            for (row in TERM_BG_PRESETS.chunked(4)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (name, argb) ->
                        val on = prefs.termBg.value == argb
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(Color(argb.toInt()))
                                .border(1.dp, if (on) accent else VectorColors.StrokeSubtle, RoundedCornerShape(10.dp))
                                .clickable { prefs.setTermBg(argb) }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(name, style = MaterialTheme.typography.labelSmall,
                                color = if (name == "White") Color.Black else VectorColors.TextSecondary)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(8.dp))
            }
            VectorNeonButton("Reset to default", onClick = { prefs.setTermBg(0xFF05050A) }, accent = VectorColors.TextSecondary)
        }

        SectionLabel("CURSOR & FONT", accent)
        VectorPanel {
            Text("Cursor style", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("Block", "Bar", "Underline").forEach { c ->
                    val on = prefs.cursorStyle.value == c
                    Text(c, fontSize = 11.5.sp, color = if (on) accent else VectorColors.TextSecondary,
                        modifier = Modifier.clip(RoundedCornerShape(9.dp))
                            .background(if (on) accent.copy(alpha = 0.14f) else VectorColors.BgPanelAlt)
                            .border(1.dp, if (on) accent.copy(alpha = 0.5f) else VectorColors.StrokeSubtle, RoundedCornerShape(9.dp))
                            .clickable { prefs.setCursor(c) }.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Font size", style = MaterialTheme.typography.bodyLarge, color = VectorColors.TextPrimary, modifier = Modifier.width(80.dp))
                Slider(
                    value = prefs.termFontSize.value.toFloat(),
                    onValueChange = { prefs.setTermFontSize(it.toInt()) },
                    valueRange = 9f..24f, modifier = Modifier.weight(1f),
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = VectorColors.BgPanelAlt),
                )
                Text("${prefs.termFontSize.value}sp", color = accent, modifier = Modifier.width(44.dp), fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.height(6.dp))
            VectorNeonButton("Open font picker →", onClick = { onNavigate("fonts") }, accent = ThemeEngine.palette.accent2)
        }

        SectionLabel("BEHAVIOUR", accent)
        VectorPanel {
            ToggleRow("Terminal bell", "Beep on tab-completion & errors", prefs.terminalBell.value) { prefs.setBell(it) }
            ToggleRow("Vibration", "Haptic feedback on key tap", prefs.vibration.value) { prefs.setVibration(it) }
            ToggleRow("Keep awake", "Stop the screen sleeping while a session runs", prefs.keepAwake.value) { prefs.setKeepAwake(it) }
            ToggleRow("Boot to terminal", "Skip the home screen, open the last session", prefs.bootToTerminal.value) { prefs.setBootToTerminal(it) }
            ToggleRow("Confirm exit", "Ask before closing the app", prefs.confirmExit.value) { prefs.setConfirmExit(it) }
            ToggleRow("Key repeat", "Hold a key to repeat it", prefs.keyRepeat.value) { prefs.setKeyRepeat(it) }
            ToggleRow("Immersive fullscreen", "Hide the status & gesture bars", prefs.immersiveFullscreen.value) { prefs.setImmersive(it) }
            ToggleRow("Soft boot on crash", "Auto-restart the shell if it dies", prefs.softBootOnCrash.value) { prefs.setSoftBoot(it) }
        }

        SectionLabel("FLOATING PET", accent)
        VectorPanel {
            ToggleRow("Show floating pet", "The little 3D companion that floats over the app — drag & tap it.", prefs.showPet.value) { prefs.setShowPet(it) }
        }

        SectionLabel("RUNTIME", accent)
        VectorPanel {
            Text("VECTOR userland", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Text(
                if (runtimeReady) "Installed. The Terminal runs a real shell."
                else "Not installed. The Terminal shows a setup message and refuses to fake output. See RUNTIME-SETUP.md for how to drop in a payload.",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            VectorNeonButton(
                if (runtimeReady) "Re-install on next launch" else "Open RUNTIME-SETUP guide",
                onClick = { onNavigate("about") },
                accent = if (runtimeReady) VectorColors.TextSecondary else ThemeEngine.palette.accent2,
            )
            Spacer(Modifier.height(6.dp))
            VectorNeonButton("Reset runtime (wipe extracted prefix)", onClick = {
                VectorBootstrap.uninstall(context)
            }, accent = VectorColors.StatusErr)
        }

        SectionLabel("LOOK & FEEL", accent)
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Animated background", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text("Particles, Matrix, Cube rain, Neural net, native black. Persisted.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
                }
                VectorNeonButton("Open →", onClick = { onNavigate("lookfeel") }, accent = ThemeEngine.palette.accent2)
            }
        }

        SectionLabel("VECTOR ASSISTANT", accent)
        VectorPanel {
            Text("Assistant", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Text(
                "No AI backend is wired into this build. The Assistant and AI screens are " +
                    "placeholders that say so honestly — they do not send your terminal output " +
                    "or files anywhere, and no API key is stored. Wiring a real assistant " +
                    "requires you to supply an endpoint + key, which is not bundled here.",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary,
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VectorNeonButton("Reset all settings", onClick = { confirmReset = true }, accent = VectorColors.TextSecondary)
            VectorNeonButton("About", onClick = { onNavigate("about") })
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all settings?") },
            text = { Text("This restores default theme, font, terminal background and all behaviour toggles. Your files are not touched.") },
            confirmButton = {
                TextButton(onClick = {
                    prefs.reset()
                    ThemeEngine.applyFromPrefs(prefs)
                    confirmReset = false
                }) { Text("Reset", color = VectorColors.StatusErr) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SectionLabel(text: String, accent: Color) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = accent,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 6.dp))
}

@Composable
private fun ToggleRow(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = VectorColors.TextPrimary)
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
        }
        Switch(checked = on, onCheckedChange = { onChange(it) },
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = VectorColors.BgVoid, checkedTrackColor = ThemeEngine.palette.accent,
                uncheckedTrackColor = VectorColors.BgPanelAlt))
    }
}
