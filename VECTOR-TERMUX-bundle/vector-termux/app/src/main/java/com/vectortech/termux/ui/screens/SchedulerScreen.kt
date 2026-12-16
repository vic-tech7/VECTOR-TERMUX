package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.vectortech.termux.files.FileBridge
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors

/**
 * Scheduler — honest.
 *
 * Background cron-style scheduling is NOT implemented in this build (it needs a real
 * foreground service + a job store + the runtime). The previous hardcoded "nightly backup /
 * nmap sweep / git auto-pull" jobs were fake — there was nothing behind them. This screen
 * says so plainly and offers a single honest action: run a one-off command now in the
 * Terminal. Wiring real scheduling is described but not faked.
 */
@Composable
fun SchedulerScreen(onBack: () -> Unit) {
    val accent = ThemeEngine.palette.accent
    VectorScreen(title = "Scheduler", subtitle = "Background jobs") {
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.1f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Schedule, null, tint = accent) }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Scheduler", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text("Not implemented in this build.", style = MaterialTheme.typography.bodyMedium, color = VectorColors.StatusWarn)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "There is no background job engine here. Real scheduling needs a foreground " +
                    "service, a persisted job store, and the runtime installed — none of which are " +
                    "bundled. The previous job list was decorative and has been removed rather than " +
                    "left looking functional.",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary,
            )
        }
        Spacer(Modifier.height(12.dp))
        VectorPanel {
            Text("Run a command now", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Text("One-off only — opens the Terminal with the command pre-filled. No repeat, no background.",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
            Spacer(Modifier.height(8.dp))
            val oneOffs = listOf(
                "pkg update" to "Update package list",
                "git pull" to "Pull latest",
                "df -h" to "Show disk usage",
            )
            oneOffs.forEach { (cmd, label) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp))
                        .background(VectorColors.BgPanelAlt).clickable {
                            FileBridge.pendingCommand = cmd
                            onBack()  // pop back to the host so the user lands on Terminal
                        }.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, color = VectorColors.TextPrimary, modifier = Modifier.weight(1f))
                    Text(cmd, color = accent, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        VectorNeonButton("Back", onClick = onBack, accent = VectorColors.TextSecondary)
    }
}
