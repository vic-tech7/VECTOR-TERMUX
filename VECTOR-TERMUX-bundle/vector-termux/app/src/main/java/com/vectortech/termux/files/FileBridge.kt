package com.vectortech.termux.files

import com.vectortech.termux.bootstrap.VectorBootstrap
import java.io.File

/**
 * Shared bridge between Files/Tools and Terminal/Editor: holds state that one screen sets
 * and another reads on entry, without nav arguments.
 *
 * - [pendingOpen]: the file the Editor should open next (set by Files).
 * - [pendingCommand]: a command the Terminal should pre-fill + run on next entry (set by Tools).
 *   The Terminal consumes (clears) it on entry.
 *
 * Also exposes the app's accessible home directory (the VECTOR TERMUX home) as the only
 * root the file browser works in — this respects the app sandbox: we never touch external
 * storage without a system picker, and we never claim root access.
 */
object FileBridge {
    var pendingOpen: File? = null
    var pendingCommand: String? = null

    fun home(context: android.content.Context): File = VectorBootstrap.homeDir(context)
}

