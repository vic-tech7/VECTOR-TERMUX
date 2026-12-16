package com.vectortech.termux.terminal

import android.content.Context
import com.vectortech.termux.bootstrap.VectorBootstrap
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicReference

/**
 * Runs shell commands against the real VECTOR TERMUX userland — honestly.
 *
 * # Two real states
 * - **Runtime installed** ([VectorBootstrap.isReal] == true): the bootstrap payload has been
 *   extracted into `$filesDir/usr`. Each command is `exec`'d as a child process under that
 *   prefix with the right environment, and its stdout/stderr stream back into the Terminal.
 *   This is a genuine shell — `pkg install`, `ls`, `nmap`, etc. run for real.
 * - **Runtime not installed** ([VectorBootstrap.isReal] == false): there is no payload. We do
 *   NOT fake command output. We return a single honest line telling the user the runtime is
 *   not installed and pointing at the setup flow. The only commands that still work locally
 *   are `clear` (UI-only) and `help`/`status` (printed by the UI layer, not the shell).
 *
 * # What this is NOT
 * This is a non-interactive ProcessBuilder path. It cannot drive curses programs
 * (vim, top, ssh, full-screen TUIs) because there is no PTY pair here. The brief requires
 * that interactive support not be claimed unless a real PTY exists; it does not, so the
 * UI reports the runtime status truthfully and the dock's modifier keys are disabled with
 * a reason. See RUNTIME-SETUP.md for the PTY roadmap.
 *
 * # Concurrency
 * Each [exec] call spawns its own short-lived process. A long-running command can be
 * cancelled via [stop] — the currently-running process is held in [currentProcess] and
 * destroyed on demand.
 */
class ShellExecutor(private val context: Context) {

    private val home: File get() = VectorBootstrap.homeDir(context)
    private val prefix: File get() = VectorBootstrap.prefixDir(context)

    /** True when commands run against the real extracted userland. */
    val isReal: Boolean get() = VectorBootstrap.isReal(context)

    /** Honest, human-readable runtime status for the Terminal header. */
    fun statusLabel(): String = when {
        isReal -> "Runtime ready"
        VectorBootstrap.isInstalling(context) -> "Installing runtime…"
        else -> "Runtime not installed"
    }

    private val currentProcess = AtomicReference<Process?>(null)

    /**
     * Execute [commandLine] and return (stdout+stderr, exitCode). Blocks until the process
     * exits — call from a background thread/coroutine. When no runtime is installed this
     * returns an honest message instead of fake output.
     */
    fun exec(commandLine: String): ExecResult {
        // UI-only commands handled by the screen, never reach the shell.
        val trimmed = commandLine.trim()
        if (trimmed == "clear" || trimmed == "help" || trimmed == "status") {
            return ExecResult("", 0, real = false)
        }

        if (!isReal) {
            // HONEST: no runtime. Do not pretend pkg/ls/neofetch ran.
            return ExecResult(
                "vector: runtime not installed.\n" +
                    "Open Settings → Runtime to install the VECTOR userland, or run the setup flow.\n" +
                    "Until then, real commands cannot execute.",
                -1, real = false
            )
        }

        val bin = File(prefix, "bin")
        val shell = VectorBootstrap.shellBinary(context) ?: "${bin}/sh"
        // Pass the command as a single argv element to the shell's -c. We do NOT concatenate
        // user input into a fixed string with shell metacharacters already in it — the user
        // typed a shell command on purpose, so -c is correct. Paths under $prefix are
        // validated by isReal/shellBinary.
        val pb = ProcessBuilder(listOf(shell, "-c", commandLine))
            .directory(home)
            .redirectErrorStream(true)
        pb.environment().apply {
            put("HOME", home.absolutePath)
            put("PREFIX", prefix.absolutePath)
            put("PATH", "${bin.absolutePath}:${System.getenv("PATH") ?: ""}")
            put("LANG", "en_US.UTF-8")
            put("TERM", "xterm-256color")
            put("VECTOR_VERSION", "1.0.0")
        }
        return try {
            val proc = pb.start()
            currentProcess.set(proc)
            val out = StringBuilder()
            BufferedReader(InputStreamReader(proc.inputStream)).useLines { lines ->
                lines.forEach { out.appendLine(it) }
            }
            val code = proc.waitFor()
            ExecResult(out.toString().trimEnd(), code, real = true)
        } catch (e: IOException) {
            ExecResult("vector: failed to launch shell: ${e.message}", -1, real = true)
        } catch (e: InterruptedException) {
            ExecResult("vector: interrupted", -1, real = true)
        } finally {
            currentProcess.set(null)
        }
    }

    /**
     * Terminate the currently running process, if any. Called by the dock's Stop button.
     * Returns true if a process was killed.
     */
    fun stop(): Boolean {
        val p = currentProcess.getAndSet(null) ?: return false
        return try {
            p.destroyForcibly()
            true
        } catch (_: Exception) {
            false
        }
    }

    data class ExecResult(val output: String, val exitCode: Int, val real: Boolean)
}
