package com.vectortech.termux.terminal

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Reserved entry point for the RUN_COMMAND IPC API.
 *
 * STATUS: NOT WIRED. This service is a no-op stub kept only so the manifest entry and the
 * `com.vectortech.termux.RUN_COMMAND` action resolve without crashing. It does NOT:
 *   - run any command,
 *   - become a real foreground service,
 *   - hold a wake lock,
 *   - spawn a shell.
 *
 * Wiring it for real requires the full native runtime + a binder interface that validates the
 * caller's package + signature (Termux's `RUN_COMMAND` permission model) before exec'ing
 * anything. That work is tracked in RUNTIME-SETUP.md and is intentionally not faked here.
 *
 * Because this is a no-op, it starts and immediately stops itself (`START_NOT_STICKY`), so it
 * never lingers as a fake "running" service in the system UI.
 */
class RunCommandService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Stop immediately — we do not pretend to execute anything.
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
