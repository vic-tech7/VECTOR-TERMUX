package com.vectortech.termux.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.files.FileBridge
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.components.VectorTag
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

private data class ZipRow(val name: String, val isDir: Boolean, val size: Long)

/**
 * Zip Viewer — real. Pick an archive with the system document picker, list its entries with
 * [ZipInputStream], and extract it into the home folder with Zip-Slip protection (every
 * entry canonicalized against the destination). Honesty: before a file is picked, the screen
 * says so — no fake "payload.zip" with fake entries.
 */
@Composable
fun ZipScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val accent = ThemeEngine.palette.accent
    val scope = rememberCoroutineScope()
    var zipUri by remember { mutableStateOf<Uri?>(null) }
    var zipName by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf<List<ZipRow>>(emptyList()) }
    var status by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmExtract by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        error = null; status = null
        zipUri = uri
        zipName = uri.lastPathSegment?.substringAfterLast('/') ?: "archive.zip"
        scope.launch(Dispatchers.IO) {
            val (rows, err) = try {
                val r = mutableListOf<ZipRow>()
                context.contentResolver.openInputStream(uri).use { input ->
                    ZipInputStream(input!!.buffered()).use { zis ->
                        var e: ZipEntry? = zis.nextEntry
                        while (e != null) {
                            r.add(ZipRow(e.name, e.isDirectory, if (e.isDirectory) 0 else e.size))
                            zis.closeEntry(); e = zis.nextEntry
                        }
                    }
                }
                Pair(r, null as String?)
            } catch (e: Exception) {
                Pair(emptyList<ZipRow>(), e.message ?: "Could not read archive")
            }
            withContext(Dispatchers.Main) { entries = rows; error = err }
        }
    }

    fun extract() {
        val uri = zipUri ?: return
        val name = zipName ?: "archive.zip"
        val dest = File(FileBridge.home(context), name.substringBeforeLast('.').ifEmpty { "extracted" })
        status = "Extracting to home/${dest.name}…"
        scope.launch(Dispatchers.IO) {
            var count = 0
            var skipped = 0
            val err = try {
                val destCanonical = dest.canonicalFile
                context.contentResolver.openInputStream(uri).use { input ->
                    ZipInputStream(input!!.buffered()).use { zis ->
                        val buf = ByteArray(8 * 1024)
                        var e: ZipEntry? = zis.nextEntry
                        while (e != null) {
                            // Zip-Slip protection: canonicalize and reject entries escaping dest.
                            val outFile = File(dest, e.name).canonicalFile
                            val parent = outFile.parentFile ?: destCanonical
                            if (!parent.canonicalPath.startsWith(destCanonical.canonicalPath)) {
                                skipped++; zis.closeEntry(); e = zis.nextEntry; continue
                            }
                            if (e.isDirectory) outFile.mkdirs()
                            else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    while (true) { val n = zis.read(buf); if (n <= 0) break; fos.write(buf, 0, n) }
                                }
                            }
                            count++; zis.closeEntry(); e = zis.nextEntry
                        }
                    }
                }
                null
            } catch (e: Exception) {
                e.message ?: "Extraction failed"
            }
            withContext(Dispatchers.Main) {
                status = if (err == null)
                    "Extracted $count entries to home/${dest.name}" + if (skipped > 0) " ($skipped skipped — path traversal)" else ""
                else "Error: $err"
            }
        }
    }

    VectorScreen(title = "Zip Viewer", subtitle = zipName ?: "no archive selected") {
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.1f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.FolderZip, null, tint = accent) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(zipName ?: "Pick an archive", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text(if (entries.isNotEmpty()) "${entries.size} entries" else "—", style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
                }
                if (zipName != null) VectorTag("zip", accent)
            }
        }
        Spacer(Modifier.height(10.dp))
        VectorNeonButton("＋ Choose zip file", onClick = { picker.launch(arrayOf("application/zip", "application/octet-stream")) }, accent = accent)

        error?.let {
            Spacer(Modifier.height(8.dp))
            VectorPanel { Text(it, color = VectorColors.StatusErr) }
        }

        if (entries.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            entries.forEach { e ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp))
                        .background(VectorColors.BgPanelAlt).padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(VectorColors.BgPanel),
                        contentAlignment = Alignment.Center) {
                        Icon(if (e.isDir) Icons.Outlined.Folder else Icons.Outlined.Description, null,
                            tint = if (e.isDir) accent else VectorColors.TextSecondary)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(e.name, Modifier.weight(1f), color = VectorColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    Text(if (e.isDir) "dir" else formatSize(e.size), color = VectorColors.TextSecondary, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            VectorNeonButton("Extract to home folder", onClick = { confirmExtract = true }, accent = ThemeEngine.palette.accent3)
        }

        status?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = VectorColors.StatusOk, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.height(12.dp))
        VectorNeonButton("Back", onClick = onBack, accent = VectorColors.TextSecondary)
    }

    if (confirmExtract) {
        AlertDialog(
            onDismissRequest = { confirmExtract = false },
            title = { Text("Extract?") },
            text = { Text("Extract all entries into your home folder? Path-traversal entries are skipped.") },
            confirmButton = { TextButton(onClick = { confirmExtract = false; extract() }) { Text("Extract", color = accent) } },
            dismissButton = { TextButton(onClick = { confirmExtract = false }) { Text("Cancel") } },
        )
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${bytes / 1024 / 1024} MB"
}
