package com.vectortech.termux.terminal

/**
 * A single terminal session. Holds only UI-level metadata here; the real per-session process,
 * cwd, environment and scrollback live in the runtime layer (see [ShellExecutor] /
 * the PTY roadmap in RUNTIME-SETUP.md).
 *
 * There are NO fake sample sessions. The app starts with exactly one honest default session
 * named "main" and the user adds more from the Terminal toolbar.
 */
data class VectorSession(
    val id: Int,
    val name: String,
    val cwd: String,
    val isRunning: Boolean,
    val lastLine: String,
)

/**
 * In-memory session registry for the UI. Starts with a single honest "main" session — no
 * decorative "build" / "recon" sessions that pretend to be running shells. Add via
 * [add], remove via [remove]; the UI is responsible for confirming close on running sessions.
 */
object SessionRegistry {
    private var nextId = 1
    val sessions = mutableListOf<VectorSession>(defaultSession())

    private fun defaultSession(): VectorSession =
        VectorSession(id = nextId, name = "main", cwd = "~", isRunning = false, lastLine = "")

    fun add(): VectorSession {
        nextId += 1
        val s = VectorSession(id = nextId, name = "sh$nextId", cwd = "~", isRunning = false, lastLine = "")
        sessions.add(s)
        return s
    }

    fun remove(id: Int) {
        sessions.removeAll { it.id == id }
        if (sessions.isEmpty()) sessions.add(defaultSession())
    }
}
