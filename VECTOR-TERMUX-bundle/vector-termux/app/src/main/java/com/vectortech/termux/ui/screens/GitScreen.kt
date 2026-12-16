package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CallMerge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.bootstrap.VectorBootstrap
import com.vectortech.termux.files.FileBridge
import com.vectortech.termux.terminal.ShellExecutor
import com.vectortech.termux.ui.components.*
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Git — honest.
 *
 * Without the runtime installed there is no `git`, so this screen says so plainly instead of
 * fabricating a repo, branch, and staged-file list. When the runtime IS installed, it runs
 * `git status` for real in the home folder and shows the output. The action buttons
 * (status / pull / add / commit / push) hand a real command to the Terminal via
 * [FileBridge.pendingCommand] instead of being dead.
 */
@Composable
fun GitScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val accent = ThemeEngine.palette.accent
    val ready = VectorBootstrap.isReal(context)
    val executor = remember { ShellExecutor(context) }
    val scope = rememberCoroutineScope()
    var output by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun runGit(cmd: String) {
        FileBridge.pendingCommand = cmd
    }

    fun runHere(cmd: String) {
        if (!ready) { output = "Runtime not installed — cannot run git."; return }
        loading = true
        scope.launch(Dispatchers.IO) {
            val res = executor.exec(cmd)
            withContext(Dispatchers.Main) {
                output = if (res.output.isBlank()) "(no output)" else res.output
                loading = false
            }
        }
    }

    VectorScreen(title = "Git", subtitle = if (ready) "runtime ready" else "runtime not installed") {
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.1f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.CallMerge, null, tint = accent) }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Git", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text(
                        if (ready) "Runs git in the VECTOR home folder."
                        else "Runtime not installed — git is unavailable. See Settings → Runtime.",
                        style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VectorNeonButton("Status", onClick = { runHere("git status") }, accent = accent)
            VectorNeonButton("Pull", onClick = { runGit("git pull") }, accent = VectorColors.TextSecondary)
            VectorNeonButton("Add all", onClick = { runGit("git add -A") }, accent = ThemeEngine.palette.accent2)
            VectorNeonButton("Commit", onClick = { runGit("git commit -m \"update\"") }, accent = ThemeEngine.palette.accent3)
        }
        Spacer(Modifier.height(8.dp))
        VectorNeonButton("Push (open in Terminal)", onClick = { runGit("git push") }, accent = ThemeEngine.palette.accent3)
        Spacer(Modifier.height(12.dp))

        VectorPanel {
            Text("Output", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            if (loading) Text("Running git…", color = VectorColors.TextSecondary)
            else if (output != null) {
                Text(output ?: "", color = VectorColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()))
            } else {
                Text("Tap Status to run `git status` in the home folder.", color = VectorColors.TextDim, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        VectorNeonButton("Back", onClick = onBack, accent = VectorColors.TextSecondary)
    }
}
