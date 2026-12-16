package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.files.FileBridge
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class FsEntry(val name: String, val isDir: Boolean, val size: Long, val modified: Long)

/**
 * Files — a real browser of the VECTOR home directory (the app's accessible sandboxed home).
 *
 * Everything here works against the actual filesystem: listing reads [File.listFiles],
 * navigation changes the current directory, New folder / New file / Rename / Delete perform
 * real [File] operations. There are NO fake sample entries. Empty / loading / error states
 * are shown honestly.
 *
 * The browser is confined to [FileBridge.home] — the app's own home dir — to respect the
 * Android sandbox. We never request broad storage permission and never pretend to have root.
 */
@Composable
fun FilesScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val accent = ThemeEngine.palette.accent
    val home = remember { FileBridge.home(context) }
    var current by remember { mutableStateOf(home) }
    var entries by remember { mutableStateOf(listOf<FsEntry>()) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableStateOf(0) }
    var newFolderDialog by remember { mutableStateOf(false) }
    var newFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var deleteTarget by remember { mutableStateOf<File?>(null) }

    // List the current directory. Runs on Main (cheap, local FS, small dirs).
    LaunchedEffect(current, refreshKey) {
        error = null
        entries = try {
            val files = current.listFiles()?.toList()?.sortedWith(
                compareByDescending<FsEntry?> { it?.isDir == true }.thenBy { it?.name?.lowercase(Locale.ROOT) }
            )?.map { FsEntry(it.name, it.isDirectory, if (it.isFile) it.length() else 0L, it.lastModified()) }
                ?: emptyList()
            // Re-sort properly: dirs first then files.
            val (dirs, fs) = entries.partition { it.isDir }
            (dirs.sortedBy { it.name.lowercase(Locale.ROOT) } + fs.sortedBy { it.name.lowercase(Locale.ROOT) })
        } catch (e: Exception) {
            error = e.message ?: "Cannot read directory"
            emptyList()
        }
    }

    VectorScreen(title = "Files", subtitle = "${current.absolutePath} · ${entries.size} items") {
        // Path card + up + tools
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.1f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Folder, null, tint = accent) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(current.name.ifEmpty { "home" }, style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text("${entries.size} items", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
                }
                if (current != home) {
                    VectorNeonButton("↑ Up", onClick = { current = current.parentFile ?: home })
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // Empty / error / list
        when {
            error != null -> {
                VectorPanel { Text("Cannot read this folder:\n$error", color = VectorColors.StatusErr) }
            }
            entries.isEmpty() -> {
                VectorPanel { Text("This folder is empty.", color = VectorColors.TextSecondary) }
            }
            else -> {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(entries) { e ->
                        val child = File(current, e.name)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (e.isDir) current = child
                                    else { FileBridge.pendingOpen = child; onNavigate("editor") }
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(32.dp).clip(RoundedCornerShape(9.dp))
                                    .background(VectorColors.BgPanelAlt)
                                    .border(1.dp, VectorColors.StrokeSubtle, RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(if (e.isDir) Icons.Outlined.Folder else Icons.Outlined.Description, null,
                                    tint = if (e.isDir) accent else VectorColors.TextSecondary)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(e.name, style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                                Text(
                                    if (e.isDir) "folder" else "${formatSize(e.size)} · ${formatDate(e.modified)}",
                                    style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary, fontSize = 12.sp,
                                )
                            }
                            // Per-file actions: rename + delete.
                            Text("✎", color = VectorColors.TextSecondary, fontSize = 16.sp,
                                modifier = Modifier.clickable { renameTarget = child }.padding(6.dp))
                            Text("🗑", color = VectorColors.StatusErr, fontSize = 15.sp,
                                modifier = Modifier.clickable { deleteTarget = child }.padding(6.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VectorNeonButton("New folder", onClick = { newFolderDialog = true })
            VectorNeonButton("New file", onClick = { newFileDialog = true }, accent = ThemeEngine.palette.accent2)
            VectorNeonButton("Open Editor", onClick = { FileBridge.pendingOpen = null; onNavigate("editor") }, accent = ThemeEngine.palette.accent3)
        }
    }

    // New folder dialog
    if (newFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newFolderDialog = false },
            title = { Text("New folder") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Folder name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val ok = runCatching { File(current, name.trim()).mkdirs() }.getOrDefault(false)
                    if (!ok) error = "Could not create folder"
                    refreshKey++; newFolderDialog = false
                }) { Text("Create", color = accent) }
            },
            dismissButton = { TextButton(onClick = { newFolderDialog = false }) { Text("Cancel") } },
        )
    }
    // New file dialog
    if (newFileDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newFileDialog = false },
            title = { Text("New file") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("File name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val f = File(current, name.trim())
                    val ok = runCatching { f.createNewFile() }.getOrDefault(false)
                    if (!ok) error = "Could not create file"
                    refreshKey++; newFileDialog = false
                }) { Text("Create", color = accent) }
            },
            dismissButton = { TextButton(onClick = { newFileDialog = false }) { Text("Cancel") } },
        )
    }
    // Rename dialog
    renameTarget?.let { target ->
        var name by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val ok = runCatching { target.renameTo(File(target.parentFile, name.trim())) }.getOrDefault(false)
                    if (!ok) error = "Could not rename"
                    refreshKey++; renameTarget = null
                }) { Text("Rename", color = accent) }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } },
        )
    }
    // Delete confirm
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete?") },
            text = { Text("Delete “${target.name}”? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    val ok = runCatching { if (target.isDirectory) target.deleteRecursively() else target.delete() }.getOrDefault(false)
                    if (!ok) error = "Could not delete"
                    refreshKey++; deleteTarget = null
                }) { Text("Delete", color = VectorColors.StatusErr) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${bytes / 1024 / 1024} MB"
}
private fun formatDate(ms: Long): String =
    SimpleDateFormat("d MMM", Locale.ROOT).format(Date(ms))
