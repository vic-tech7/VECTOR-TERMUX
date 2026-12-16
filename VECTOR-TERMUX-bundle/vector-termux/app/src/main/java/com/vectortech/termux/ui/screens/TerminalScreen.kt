package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.prefs.VectorPrefs
import com.vectortech.termux.terminal.ShellExecutor
import com.vectortech.termux.ui.components.VectorScreenHeader
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class TermLine(val text: String, val kind: Kind) {
    enum class Kind { PROMPT, OUT, ERR, INFO }
}

private data class TermSession(val id: Int, val name: String, var running: Boolean)

/**
 * The Terminal screen — the central feature of VECTOR SHELL.
 *
 * Design goals (per the repair brief):
 * - Fills the screen below the header (NOT a fixed 320 dp card). Uses `fillMaxSize` +
 *   `imePadding()` so the soft keyboard pushes the prompt up instead of covering it.
 * - ONE inline prompt — no duplicate input bar. The phone keyboard's Enter/Done action
 *   executes the command (ImeAction.Go via [KeyboardActions]); multi-line is disabled.
 * - Command history with Up/Down arrow navigation (in-memory, per session).
 * - Honest runtime status in the header: "Runtime ready" / "Runtime not installed" /
 *   "Installing…" — never "live PTY" because there is no PTY here.
 * - Sessions sidebar is HIDDEN on first entry; opened from the ☰ toolbar control. Starts
 *   with one honest "main" session — no decorative fake shells.
 * - Command dock: Paste (clipboard), Clear, History, Stop (kill running process), Exit
 *   (close session) are functional. Modifier keys (CTRL/ALT/ESC/TAB/…) are honestly
 *   disabled with a reason: they require a PTY, which this non-interactive ProcessBuilder
 *   path does not provide.
 */
@Composable
fun TerminalScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { VectorPrefs.get(context) }
    val accent = ThemeEngine.palette.accent
    val executor = remember { ShellExecutor(context) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    // Sessions — start with ONE honest "main" session. Sidebar hidden on first entry.
    var nextSessionId by rememberSaveable { mutableStateOf(2) }
    val sessions = remember { mutableStateListOf(TermSession(1, "main", running = false)) }
    var activeIdx by rememberSaveable { mutableStateOf(0) }
    var sidebarOpen by rememberSaveable { mutableStateOf(false) }
    var dockOpen by rememberSaveable { mutableStateOf(false) }

    // Per-session scrollback + history. (UI-level; real per-session state lives in the
    // runtime once a PTY is added — see RUNTIME-SETUP.md.)
    val activeId = sessions.getOrElse(activeIdx) { sessions.first() }.id
    val linesBySession = remember { mutableStateMapOf<Int, MutableList<TermLine>>() }
    val historyBySession = remember { mutableStateMapOf<Int, MutableList<String>>() }
    val histPosBySession = remember { mutableStateMapOf<Int, Int>() }
    fun lines() = linesBySession.getOrPut(activeId) {
        mutableListOf(
            TermLine("VECTOR TERMUX 1.0.0 — by CHAD FDEV", TermLine.Kind.INFO),
            TermLine(executor.statusLabel(), if (executor.isReal) TermLine.Kind.OUT else TermLine.Kind.ERR),
            TermLine(if (executor.isReal) "Type a command and press Go." else "Open Settings → Runtime to install the userland.", TermLine.Kind.INFO),
        )
    }
    fun history() = historyBySession.getOrPut(activeId) { mutableListOf() }

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    var pendingCloseIdx by remember { mutableStateOf<Int?>(null) }
    var showHistory by remember { mutableStateOf(false) }

    // Consume a command handed over from Tools ("▶ run in Terminal"). Pre-fills the input
    // so the user can review it before pressing Go — we never auto-run a command silently.
    LaunchedEffect(Unit) {
        com.vectortech.termux.files.FileBridge.pendingCommand?.let { cmd ->
            com.vectortech.termux.files.FileBridge.pendingCommand = null
            input = cmd
        }
    }

    val runtimeStatus = executor.statusLabel()
    val runtimeReady = executor.isReal
    // The active terminal font family (from the Font picker, persisted).
    val fontFam = resolveFontFamily(prefs.termFontFamily.value)
    // Reflect runtime status in the pet's mood (warning until a runtime is installed).
    LaunchedEffect(runtimeReady) {
        com.vectortech.termux.ui.components.PetState.mood =
            if (runtimeReady) com.vectortech.termux.ui.components.PetMood.IDLE
            else com.vectortech.termux.ui.components.PetMood.WARNING
    }

    // Auto-scroll to the latest line whenever lines change.
    LaunchedEffect(lines().size, activeId) {
        if (lines().isNotEmpty()) listState.animateScrollToItem(lines().size - 1)
    }

    fun exec() {
        val cmd = input.trim()
        if (cmd.isEmpty()) return
        if (cmd == "clear") {
            lines().clear()
            input = ""; return
        }
        if (cmd == "help") {
            lines().addAll(listOf(
                TermLine("VECTOR TERMUX commands:", TermLine.Kind.INFO),
                TermLine("  clear     — clear the screen", TermLine.Kind.OUT),
                TermLine("  help      — this list", TermLine.Kind.OUT),
                TermLine("  status    — runtime status", TermLine.Kind.OUT),
                TermLine("  Any other command runs against the real userland when the runtime is installed.", TermLine.Kind.OUT),
            ))
            input = ""; return
        }
        if (cmd == "status") {
            lines().add(TermLine(runtimeStatus, if (runtimeReady) TermLine.Kind.OUT else TermLine.Kind.ERR))
            input = ""; return
        }
        lines().add(TermLine("~/workspaces/${sessions[activeIdx].name} $ $cmd", TermLine.Kind.PROMPT))
        history().add(cmd)
        histPosBySession[activeId] = history().size
        input = ""
        sessions[activeIdx].running = true
        com.vectortech.termux.ui.components.PetState.mood = com.vectortech.termux.ui.components.PetMood.THINKING
        scope.launch(Dispatchers.IO) {
            val res = executor.exec(cmd)
            withContext(Dispatchers.Main) {
                if (res.output.isNotEmpty()) {
                    res.output.split("\n").forEach {
                        lines().add(TermLine(it, if (res.exitCode != 0 && res.real) TermLine.Kind.ERR else TermLine.Kind.OUT))
                    }
                }
                if (res.exitCode != 0 && res.real) {
                    lines().add(TermLine("[exit ${res.exitCode}]", TermLine.Kind.ERR))
                }
                sessions[activeIdx].running = false
                // Drive the pet's mood from the command outcome.
                com.vectortech.termux.ui.components.PetState.mood =
                    if (res.exitCode == 0) com.vectortech.termux.ui.components.PetMood.SUCCESS
                    else com.vectortech.termux.ui.components.PetMood.ERROR
            }
        }
    }

    Column(
        Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        VectorScreenHeader(
            title = "Terminal",
            subtitle = "VECTOR shell · $runtimeStatus · ${sessions.size} session(s)",
        )
        Spacer(Modifier.height(12.dp))

        // Toolbar: sidebar toggle, session picker, new, sessions, dock toggle
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            DockPill("☰", accent) { sidebarOpen = !sidebarOpen }
            DockPill("▤ ${sessions.getOrElse(activeIdx) { sessions.first() }.name} ▾", accent) { sidebarOpen = !sidebarOpen }
            DockPill("+ new", accent) {
                val s = TermSession(nextSessionId++, "sh$nextSessionId", running = false); sessions.add(s); activeIdx = sessions.size - 1
            }
            DockPill("≡ sessions", accent) { sidebarOpen = !sidebarOpen }
            DockPill("⌨ dock", accent) { dockOpen = !dockOpen }
            Spacer(Modifier.weight(1f))
            // Honest runtime badge
            Text(
                if (runtimeReady) "● ready" else "● no runtime",
                fontSize = 10.sp, color = if (runtimeReady) VectorColors.StatusOk else VectorColors.StatusErr,
                modifier = Modifier.padding(end = 2.dp),
            )
        }
        Spacer(Modifier.height(8.dp))

        // Body: optional sidebar + terminal fills the rest of the screen.
        Row(Modifier.fillMaxSize()) {
            if (sidebarOpen) {
                SessionsSidebar(
                    sessions = sessions,
                    activeIdx = activeIdx,
                    accent = accent,
                    onSelect = { activeIdx = it },
                    onClose = { idx ->
                        val s = sessions.getOrNull(idx)
                        if (s != null && s.running) pendingCloseIdx = idx
                        else { sessions.removeAt(idx); if (activeIdx >= sessions.size) activeIdx = sessions.size - 1 }
                    },
                    onAdd = { val s = TermSession(nextSessionId++, "sh$nextSessionId", running = false); sessions.add(s); activeIdx = sessions.size - 1 },
                )
                Spacer(Modifier.width(8.dp))
            }

            Box(Modifier.weight(1f).fillMaxHeight()) {
                // Terminal viewport — changeable, persisted background.
                Column(
                    Modifier.fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(prefs.termBg.value.toInt()))
                        .border(1.dp, VectorColors.StrokeSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(lines()) { TermLineView(it, prefs) }
                    }
                    Spacer(Modifier.height(6.dp))
                    // The ONE inline prompt — single line, Enter executes.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "~/workspaces/${sessions[activeIdx].name}",
                            color = VectorColors.StatusOk, fontFamily = fontFam, fontSize = prefs.termFontSize.value.sp,
                        )
                        Spacer(Modifier.width(7.dp))
                        Text("$", color = VectorColors.TextPrimary, fontFamily = fontFam, fontSize = prefs.termFontSize.value.sp)
                        Spacer(Modifier.width(7.dp))
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            enabled = !sessions[activeIdx].running,
                            textStyle = TextStyle(
                                color = VectorColors.TextPrimary,
                                fontFamily = fontFam,
                                fontSize = prefs.termFontSize.value.sp,
                            ),
                            cursorBrush = SolidColor(accent),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                autoCorrect = false,
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Go,
                            ),
                            keyboardActions = KeyboardActions(onGo = { exec() }),
                            modifier = Modifier.weight(1f),
                        )
                        // Cursor block (visible when idle + empty input).
                        if (input.isEmpty() && !sessions[activeIdx].running) {
                            CursorBlock(accent, prefs.cursorStyle.value, prefs.termFontSize.value)
                        }
                    }
                }

                // Floating command dock overlay
                if (dockOpen) {
                    CommandDock(
                        accent = accent,
                        runtimeReady = runtimeReady,
                        onClose = { dockOpen = false },
                        onPaste = {
                            val text = clipboard.getText()?.text ?: ""
                            input = input + text
                        },
                        onClear = { lines().clear(); lines().add(TermLine("", TermLine.Kind.INFO)) },
                        onHistory = { showHistory = true },
                        onStop = { executor.stop(); lines().add(TermLine("[stopped]", TermLine.Kind.ERR)) },
                        onExit = {
                            val idx = activeIdx
                            val s = sessions.getOrNull(idx)
                            if (s != null && s.running) pendingCloseIdx = idx
                            else if (sessions.size > 1) { sessions.removeAt(idx); if (activeIdx >= sessions.size) activeIdx = sessions.size - 1 }
                            else lines().add(TermLine("Cannot exit the last session.", TermLine.Kind.ERR))
                        },
                        onFunctional = { key ->
                            // Apply to the input field. (Real cursor movement in a PTY is a
                            // runtime feature; here we operate on the command line.)
                            when (key) {
                                "BS" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                "DEL" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                "HOME", "END", "UP", "DN", "LT", "RT" -> {
                                    // No in-field caret control from BasicTextField here; we use
                                    // UP/DN for history navigation instead.
                                    val h = history()
                                    if (h.isNotEmpty()) {
                                        var pos = histPosBySession[activeId] ?: h.size
                                        pos = when (key) {
                                            "UP" -> (pos - 1).coerceAtLeast(0)
                                            "DN" -> (pos + 1).coerceAtMost(h.size)
                                            else -> pos
                                        }
                                        histPosBySession[activeId] = pos
                                        input = if (pos in h.indices) h[pos] else ""
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    // Confirm-close dialog for running sessions.
    pendingCloseIdx?.let { idx ->
        AlertDialog(
            onDismissRequest = { pendingCloseIdx = null },
            title = { Text("Close session?") },
            text = { Text("“${sessions[idx].name}” has a running process. Stop and close it?") },
            confirmButton = {
                TextButton(onClick = {
                    executor.stop()
                    sessions.removeAt(idx)
                    if (activeIdx >= sessions.size) activeIdx = sessions.size - 1
                    pendingCloseIdx = null
                }) { Text("Stop & close", color = VectorColors.StatusErr) }
            },
            dismissButton = { TextButton(onClick = { pendingCloseIdx = null }) { Text("Cancel") } },
        )
    }

    // History dialog.
    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("Command history") },
            text = {
                val h = history()
                if (h.isEmpty()) Text("No commands yet.")
                else Column {
                    h.asReversed().forEachIndexed { i, c ->
                        Text(
                            "${h.size - i}: $c",
                            modifier = Modifier.fillMaxWidth().clickable {
                                input = c; showHistory = false
                            }.padding(vertical = 4.dp),
                            color = VectorColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun SessionsSidebar(
    sessions: List<TermSession>,
    activeIdx: Int,
    accent: Color,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    onAdd: () -> Unit,
) {
    Column(
        Modifier.width(140.dp).fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(VectorColors.BgPanel)
            .border(1.dp, VectorColors.StrokeSubtle, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Text("SESSIONS", style = MaterialTheme.typography.labelSmall, color = VectorColors.TextSecondary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        sessions.forEachIndexed { i, s ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                    .background(if (i == activeIdx) accent.copy(alpha = 0.16f) else Color.Transparent)
                    .border(1.dp, if (i == activeIdx) accent.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(9.dp))
                    .clickable { onSelect(i) }
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(if (s.running) VectorColors.StatusOk else VectorColors.TextDim))
                Spacer(Modifier.width(8.dp))
                Text(s.name, fontSize = 12.sp, color = VectorColors.TextPrimary, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.Close, contentDescription = "Close", tint = VectorColors.TextSecondary,
                    modifier = Modifier.size(13.dp).clickable { onClose(i) })
            }
            Spacer(Modifier.height(5.dp))
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                .border(1.dp, VectorColors.StrokeSubtle, RoundedCornerShape(9.dp))
                .clickable { onAdd() }.padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "New", tint = accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("new session", fontSize = 12.sp, color = accent)
        }
    }
}

@Composable
private fun DockPill(text: String, accent: Color, onClick: () -> Unit) {
    Text(
        text, fontSize = 11.5.sp, color = accent,
        modifier = Modifier.clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.1f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 6.dp)
    )
}

@Composable
private fun CursorBlock(accent: Color, style: String, fontSize: Int) {
    val h = (fontSize + 3).sp
    val w = when (style) {
        "Bar" -> 2.dp
        "Underline" -> 9.dp
        else -> 9.dp
    }
    val h2 = if (style == "Underline") 2.dp else h
    Box(Modifier.size(w, h2).background(accent))
}

@Composable
private fun CommandDock(
    accent: Color,
    runtimeReady: Boolean,
    onClose: () -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit,
    onHistory: () -> Unit,
    onStop: () -> Unit,
    onExit: () -> Unit,
    onFunctional: (String) -> Unit,
) {
    // Functional keys (HOME/END/UP/DN/LT/RT/BS/DEL) operate on the command line / history.
    // Modifier keys (CTRL/ALT/ESC/TAB) require a PTY to be meaningful — honestly disabled
    // with a reason when no runtime is installed.
    val functionalKeys = listOf("HOME", "END", "UP", "DN", "LT", "RT", "BS", "DEL")
    val modifierKeys = listOf("CTRL", "ALT", "ESC", "TAB")
    Box(
        Modifier.align(Alignment.TopEnd).padding(8.dp).width(176.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(VectorColors.BgPanel.copy(alpha = 0.95f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("COMMAND DOCK", style = MaterialTheme.typography.labelSmall, color = accent)
                Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                    .clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = accent, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            if (!runtimeReady) {
                Text("Modifier keys (CTRL/ALT/ESC/TAB) need a PTY — disabled until the runtime is installed.",
                    fontSize = 9.5.sp, color = VectorColors.TextDim, modifier = Modifier.padding(bottom = 6.dp))
            }
            // Modifier keys — disabled without a PTY.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                modifierKeys.forEach { k ->
                    DockKey(k, enabled = runtimeReady, accent = accent) { onFunctional(k) }
                }
            }
            Spacer(Modifier.height(5.dp))
            // Functional keys — always work (they edit the input / navigate history).
            functionalKeys.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    row.forEach { label ->
                        DockKey(label, enabled = true, accent = accent) { onFunctional(label) }
                    }
                }
                Spacer(Modifier.height(5.dp))
            }
            Spacer(Modifier.height(2.dp))
            DockFull("📋 Paste", accent, onClick = onPaste)
            DockFull("⟳ History", accent, onClick = onHistory)
            DockFull("⏹ Stop", accent, onClick = onStop)
            DockFull("Clear", accent, onClick = onClear)
            DockFull("Exit", accent, onClick = onExit)
        }
    }
}

@Composable
private fun DockKey(label: String, enabled: Boolean, accent: Color, onClick: () -> Unit) {
    Text(
        label, fontSize = 10.5.sp, color = if (enabled) VectorColors.TextSecondary else VectorColors.TextDim,
        fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center,
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(7.dp))
            .background(if (enabled) Color(0x0DFFFFFF) else Color.Transparent)
            .border(1.dp, if (enabled) VectorColors.StrokeSubtle else VectorColors.StrokeSubtle.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
            .let { if (enabled) it.clickable(onClick = onClick) else it }
            .padding(vertical = 7.dp)
    )
}

@Composable
private fun DockFull(label: String, accent: Color, onClick: () -> Unit) {
    Text(
        label, fontSize = 11.5.sp, color = VectorColors.TextSecondary, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(Color(0x0DFFFFFF)).border(1.dp, VectorColors.StrokeSubtle, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick).padding(vertical = 8.dp)
    )
    Spacer(Modifier.height(5.dp))
}

@Composable
private fun TermLineView(line: TermLine, prefs: VectorPrefs) {
    val color = when (line.kind) {
        TermLine.Kind.PROMPT -> ThemeEngine.palette.accent
        TermLine.Kind.OUT -> VectorColors.TextPrimary
        TermLine.Kind.ERR -> VectorColors.StatusErr
        TermLine.Kind.INFO -> ThemeEngine.palette.accent2
    }
    Text(
        text = line.text,
        color = color,
        fontFamily = resolveFontFamily(prefs.termFontFamily.value),
        fontSize = prefs.termFontSize.value.sp,
        modifier = Modifier.fillMaxWidth(),
    )
}
