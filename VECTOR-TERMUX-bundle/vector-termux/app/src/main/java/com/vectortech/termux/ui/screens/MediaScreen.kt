package com.vectortech.termux.ui.screens

import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors
import kotlinx.coroutines.delay

/**
 * Media — real audio playback using Android's [MediaPlayer].
 *
 * The user picks a file via the system document picker (OpenableDocument). We play it with
 * MediaPlayer, with play/pause/resume, seek, and stop, plus a position slider that updates
 * while playing. Audio focus + lifecycle are handled by MediaPlayer itself; we release it on
 * stop and on leaving the screen.
 *
 * Honesty: we only claim to play the formats MediaPlayer supports on the device (typically
 * mp3, m4a, aac, wav, ogg, flac, mid). Video playback is NOT implemented — the video tile is
 * shown only as a label, never as a fake preview.
 */
@Composable
fun MediaScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val accent = ThemeEngine.palette.accent
    var uri by remember { mutableStateOf<Uri?>(null) }
    var displayName by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableStateOf(0) }
    var positionMs by remember { mutableStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            // Release any previous player before loading a new track.
            player?.release(); player = null; isPlaying = false
            uri = picked
            displayName = picked.lastPathSegment?.substringAfterLast('/') ?: "audio track"
            errorMsg = null
            try {
                val mp = MediaPlayer.create(context, picked)
                if (mp == null) {
                    errorMsg = "Could not open this file. MediaPlayer doesn't support it on this device."
                } else {
                    mp.isLooping = false
                    mp.setOnCompletionListener { isPlaying = false; positionMs = mp.duration }
                    durationMs = mp.duration
                    player = mp
                }
            } catch (e: Exception) {
                errorMsg = e.message ?: "Failed to open audio"
            }
        }
    }

    // Position ticker while playing.
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            player?.let { if (it.isPlaying) positionMs = it.currentPosition }
            delay(250)
        }
    }

    // Release the player when leaving the screen.
    DisposableEffect(Unit) {
        onDispose { player?.release(); player = null }
    }

    VectorScreen(title = "Media", subtitle = "Audio player · pick a file from your device") {
        VectorPanel {
            Text("Audio", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Text("Pick an audio file with the system picker. VECTOR plays it with Android's MediaPlayer — no file is copied or uploaded anywhere.",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
            Spacer(Modifier.height(10.dp))
            VectorNeonButton("＋ Choose audio file", onClick = { picker.launch(arrayOf("audio/*")) }, accent = accent)
        }

        Spacer(Modifier.height(10.dp))
        // Now-playing card
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.1f)).border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Audiotrack, null, tint = accent) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(displayName ?: "No track selected", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text(if (uri != null) "ready" else "—", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            errorMsg?.let {
                Text(it, color = VectorColors.StatusErr, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
            }
            if (player != null) {
                // Position slider
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(fmt(positionMs), color = VectorColors.TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(44.dp))
                    Slider(
                        value = positionMs.toFloat(),
                        onValueChange = { player?.seekTo(it.toInt()); positionMs = it.toInt() },
                        valueRange = 0f..(durationMs.coerceAtLeast(1)).toFloat(),
                        modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.SliderDefaults.colors(
                            thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = VectorColors.BgPanelAlt),
                    )
                    Text(fmt(durationMs), color = VectorColors.TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(44.dp))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VectorNeonButton(if (isPlaying) "⏸ Pause" else "▶ Play", onClick = {
                        val p = player ?: return@VectorNeonButton
                        try {
                            if (isPlaying) { p.pause(); isPlaying = false } else { p.start(); isPlaying = true }
                        } catch (e: Exception) { errorMsg = e.message }
                    }, accent = accent)
                    VectorNeonButton("⏹ Stop", onClick = {
                        val p = player ?: return@VectorNeonButton
                        try { p.pause(); p.seekTo(0); isPlaying = false; positionMs = 0 } catch (_: Exception) {}
                    }, accent = VectorColors.TextSecondary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).background(VectorColors.BgPanelAlt), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Videocam, null, tint = VectorColors.TextDim)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Video", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text("Not implemented in this build. No fake preview shown.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextDim, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).background(VectorColors.BgPanelAlt), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Image, null, tint = VectorColors.TextDim)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Image preview", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text("Not implemented in this build. Open images from Files instead.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextDim, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        VectorNeonButton("Back", onClick = onBack, accent = VectorColors.TextSecondary)
    }
}

private fun fmt(ms: Int): String {
    val s = ms / 1000
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
