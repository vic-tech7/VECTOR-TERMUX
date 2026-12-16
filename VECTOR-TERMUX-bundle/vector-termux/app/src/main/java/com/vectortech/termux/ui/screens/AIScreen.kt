package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors

/**
 * AI — HONEST placeholder.
 *
 * No AI backend is wired into this build. This screen does NOT:
 *   - fabricate assistant responses,
 *   - send your terminal output or files to any server,
 *   - store or hardcode any API key.
 *
 * To make it real you would: (1) choose a provider, (2) let the user enter an endpoint + key
 * (stored encrypted, never in the APK), (3) wire the call through a repository that streams
 * the response, with loading / error / empty states. Until then, this screen says so plainly
 * instead of pretending to be an assistant.
 */
@Composable
fun AIScreen(onBack: () -> Unit) {
    val accent = ThemeEngine.palette.accent
    VectorScreen(title = "AI", subtitle = "Assistant — not connected") {
        VectorPanel {
            Text("No AI backend is connected", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                "This screen is a placeholder. In this build there is no model endpoint, no API key, " +
                    "and no chat history. Nothing you type here is sent anywhere, and no canned " +
                    "response is shown as if it came from an assistant.",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary,
            )
        }
        Spacer(Modifier.height(10.dp))
        VectorPanel {
            Text("To enable a real assistant", style = MaterialTheme.typography.titleMedium, color = accent)
            Spacer(Modifier.height(6.dp))
            Text(
                "1. Pick a provider and an endpoint you control.\n" +
                    "2. Add a Settings screen where the user pastes their own API key (store it " +
                    "encrypted in DataStore; never ship one in the APK).\n" +
                    "3. Wire the request through a repository with loading / error / empty states " +
                    "and streaming.\n" +
                    "4. Never auto-upload terminal output or local files — ask first.",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary,
            )
        }
        Spacer(Modifier.height(12.dp))
        VectorNeonButton("Back", onClick = onBack, accent = VectorColors.TextSecondary)
    }
}
