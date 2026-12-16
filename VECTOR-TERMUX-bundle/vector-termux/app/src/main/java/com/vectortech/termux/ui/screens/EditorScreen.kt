package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.files.FileBridge
import com.vectortech.termux.prefs.VectorPrefs
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_BYTES = 2 * 1024 * 1024  // 2 MB editor cap — large files crash the field.

/**
 * Editor — a real text editor. Opens a file passed via [FileBridge] (from Files), lets you
 * edit it, and saves back to the SAME path. Save As picks a new name in the current folder.
 *
 * Honesty rules:
 * - "Saved" is only shown after the write actually succeeded. On failure the error is shown.
 * - Unsaved changes are tracked; backing out asks for confirmation before discarding.
 * - Reopen reads the file fresh from disk so the round-trip is verifiable.
 * - Files over [MAX_BYTES] are refused with a clear message instead of loading half a file.
 */
@Composable
fun EditorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { VectorPrefs.get(context) }
    val accent = ThemeEngine.palette.accent
    val scope = rememberCoroutineScope()

    var currentFile by remember { mutableStateOf<File?>(FileBridge.pendingOpen) }
    FileBridge.pendingOpen = null  // consume
    var text by remember { mutableStateOf("") }
    var originalText by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    var saveAsDialog by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }

    // Load the file (or start empty) on entry + whenever currentFile changes.
    LaunchedEffect(currentFile) {
        val f = currentFile
        if (f == null) {
            text = ""; originalText = ""; loaded = true
        } else {
            loaded = false
            scope.launch(Dispatchers.IO) {
                val (t, err) = try {
                    if (!f.exists()) Pair("", "File does not exist: ${f.name}")
                    else if (f.length() > MAX_BYTES) Pair("", "File too large (${f.length() / 1024} KB). Cap is ${MAX_BYTES / 1024} KB.")
                    else Pair(f.readText(), null as String?)
                } catch (e: Exception) {
                    Pair("", e.message ?: "Could not read file")
                }
                withContext(Dispatchers.Main) {
                    text = t; originalText = t; statusMsg = err; isError = err != null; loaded = true
                }
            }
        }
    }

    val dirty = text != originalText

    fun save(target: File) {
        scope.launch(Dispatchers.IO) {
            val err: String? = try {
                target.writeText(text); null
            } catch (e: Exception) {
                e.message ?: "Could not save"
            }
            withContext(Dispatchers.Main) {
                if (err == null) {
                    originalText = text
                    currentFile = target
                    statusMsg = "Saved to ${target.name}"; isError = false
                } else {
                    statusMsg = err; isError = true
                }
            }
        }
    }

    val back: () -> Unit = {
        if (dirty) confirmDiscard = true else onBack()
    }

    VectorScreen(title = "Editor", subtitle = (currentFile?.name ?: "untitled") + if (dirty) " · unsaved" else "") {
        // Toolbar
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VectorNeonButton("Files", onClick = { back() }, accent = VectorColors.TextSecondary)
            VectorNeonButton("Save", onClick = {
                val f = currentFile
                if (f == null) saveAsDialog = true else save(f)
            }, accent = accent)
            VectorNeonButton("Save As…", onClick = { saveAsDialog = true }, accent = ThemeEngine.palette.accent2)
            VectorNeonButton("Reload", onClick = {
                val f = currentFile ?: return@VectorNeonButton
                scope.launch(Dispatchers.IO) {
                    val t = runCatching { f.readText() }.getOrNull()
                    withContext(Dispatchers.Main) {
                        if (t != null) { text = t; originalText = t; statusMsg = "Reloaded"; isError = false }
                        else { statusMsg = "Reload failed"; isError = true }
                    }
                }
            }, accent = ThemeEngine.palette.accent3)
        }
        Spacer(Modifier.height(10.dp))

        // File name + dirty indicator
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(currentFile?.absolutePath ?: "(unsaved)", style = MaterialTheme.typography.titleMedium,
                color = accent, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            if (dirty) Text("● unsaved", color = VectorColors.StatusWarn, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(8.dp))

        // Editor body — line-number gutter + editable text.
        Box(
            Modifier.fillMaxWidth().height(380.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(VectorColors.BgPanel.copy(alpha = 0.7f))
                .border(1.dp, VectorColors.StrokeSubtle, RoundedCornerShape(12.dp))
        ) {
            if (!loaded) {
                Text("Loading…", color = VectorColors.TextSecondary, modifier = Modifier.padding(16.dp))
            } else {
                val lineCount = text.count { it == '\n' } + 1
                Row(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.width(40.dp).background(VectorColors.BgPanelAlt).padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text((1..lineCount).joinToString("\n") { it.toString() },
                            color = VectorColors.TextDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp))
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it; statusMsg = null },
                        textStyle = TextStyle(
                            color = VectorColors.TextPrimary,
                            fontFamily = resolveFontFamily(prefs.termFontFamily.value),
                            fontSize = prefs.termFontSize.value.sp,
                            lineHeight = (prefs.termFontSize.value + 3).sp,
                        ),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(10.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // Status line — honest. Only "Saved" after a real successful write.
        statusMsg?.let {
            Text(it, color = if (isError) VectorColors.StatusErr else VectorColors.StatusOk,
                style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }
        Spacer(Modifier.height(8.dp))
        VectorNeonButton("Back", onClick = { back() }, accent = VectorColors.TextSecondary)
    }

    // Save As dialog
    if (saveAsDialog) {
        var name by remember { mutableStateOf(currentFile?.name ?: "untitled.txt") }
        AlertDialog(
            onDismissRequest = { saveAsDialog = false },
            title = { Text("Save As") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("File name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val dir = currentFile?.parentFile ?: FileBridge.home(context)
                    save(File(dir, name.trim()))
                    saveAsDialog = false
                }) { Text("Save", color = accent) }
            },
            dismissButton = { TextButton(onClick = { saveAsDialog = false }) { Text("Cancel") } },
        )
    }
    // Confirm discard
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. Leave without saving?") },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; onBack() }) { Text("Discard", color = VectorColors.StatusErr) }
            },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Stay") } },
        )
    }
}
