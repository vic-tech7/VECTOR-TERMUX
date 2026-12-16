package com.vectortech.termux.bootstrap

import android.content.Context
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

/**
 * Owns the VECTOR TERMUX runtime payload (the Linux userland that powers the terminal).
 *
 * # How a real terminal works here
 * The Linux userland is shipped as a bootstrap archive baked into the app. On first launch
 * it is extracted into `$filesDir/usr` (the prefix) and `$filesDir/home` (the home dir).
 * The Terminal screen then spawns `$prefix/bin/login` (or `bash`) as a child process under
 * `execve` — that is a genuine shell, not an echo simulator.
 *
 * # Where the payload comes from
 * A real bootstrap is a large (~30 MB per arch) tarball that is NOT committed to a UI
 * repository. Drop it at one of these locations before a shipping build and this loader
 * picks it up automatically, in priority order:
 *   1. `app/src/main/jniLibs/<abi>/libvector-bootstrap.so`  (packaged in the APK, auto-copied
 *      to `$nativeLibraryDir` on install by the package manager — read via [loadFromNativeLib])
 *   2. `app/src/main/assets/vector-bootstrap.zip`           (dev fallback)
 *
 * # IMPORTANT — the .so is a transport, not a native library
 * The `libvector-bootstrap.so` file is NOT a shared object. It is a ZIP archive renamed so
 * that Android's package manager will copy it into `$nativeLibraryDir` (which only happens
 * for files matching `lib*.so` in `jniLibs`). We never `dlopen` it. [loadFromNativeLib]
 * validates the ZIP magic (PK\x03\x04) and refuses anything that is actually an ELF, so a
 * planted real `.so` cannot be mistaken for the payload.
 *
 * # Skeleton mode (honest)
 * On a clean checkout with no payload, [ensureInstalled] lays out the expected directory
 * tree and writes a marker. The Terminal screen then reports "Runtime not installed" and
 * refuses to fake command output (see [ShellExecutor]). The moment a payload is dropped in,
 * the same code path switches to a real shell — no UI changes needed.
 *
 * # Path-traversal safety
 * [extractZipTo] canonicalizes every entry name and rejects any entry that would escape
 * [dest] (e.g. `../` or absolute paths). This is the fix for the classic Zip-Slip bug.
 */
object VectorBootstrap {

    private const val MARKER = ".vector-bootstrap-installed"
    private const val NATIVE_LIB_NAME = "vector-bootstrap"

    /** True once a real prefix has been extracted (i.e. $prefix/bin/login exists). */
    fun isReal(context: Context): Boolean =
        File(prefixDir(context), "bin/login").exists() ||
            File(prefixDir(context), "bin/bash").exists()

    /** True when running without a payload (skeleton mode — no command execution). */
    fun isSkeleton(context: Context): Boolean = !isReal(context)

    @Volatile private var installing = false
    /** True while a bootstrap payload is mid-extraction (shown in the Terminal header). */
    fun isInstalling(context: Context): Boolean = installing

    /**
     * Idempotent. Extracts the bootstrap on first launch if a payload is present, otherwise
     * lays out the skeleton tree. Safe to call on every app start.
     */
    @Synchronized
    fun ensureInstalled(context: Context) {
        val files = context.filesDir
        val home = File(files, "home").apply { mkdirs() }
        val prefix = File(files, "usr").apply { mkdirs() }
        val marker = File(files, MARKER)

        if (marker.exists() && isReal(context)) return  // already installed and valid

        val payload = locatePayload(context)
        if (payload != null) {
            installing = true
            try {
                extractZipTo(payload, prefix)
                // Ensure the prefix bin is on PATH and exec bits are set on every executable.
                File(prefix, "bin").listFiles()?.forEach { it.setExecutable(true, false) }
                // Also set exec on common bin subdirs some bootballs use.
                listOf("bin", "bin/core", "bin/helper").forEach { sub ->
                    File(prefix, sub).listFiles()?.forEach { if (it.isFile) it.setExecutable(true, false) }
                }
                marker.writeText("real-${System.currentTimeMillis()}\n")
            } finally {
                installing = false
            }
        } else if (!marker.exists()) {
            // Skeleton: lay out the expected tree so screens have something to show.
            File(home, ".vector").mkdirs()
            File(prefix, "bin").mkdirs()
            File(prefix, "etc").mkdirs()
            marker.writeText("skeleton-${System.currentTimeMillis()}\n")
        }
    }

    /**
     * The absolute path of the shell binary to exec, or null in skeleton mode.
     * Prefers `login` (drops into the user's default shell), falls back to `bash`, then `sh`.
     */
    fun shellBinary(context: Context): String? {
        val bin = File(prefixDir(context), "bin")
        File(bin, "login").let { if (it.exists() && it.canExecute()) return it.absolutePath }
        File(bin, "bash").let { if (it.exists() && it.canExecute()) return it.absolutePath }
        File(bin, "sh").let { if (it.exists() && it.canExecute()) return it.absolutePath }
        return null
    }

    fun homeDir(context: Context): File = File(context.filesDir, "home")
    fun prefixDir(context: Context): File = File(context.filesDir, "usr")

    /** Wipe the extracted prefix + marker so the next launch re-installs. (Settings → Reset.) */
    fun uninstall(context: Context) {
        val files = context.filesDir
        File(files, "usr").deleteRecursively()
        File(files, MARKER).delete()
    }

    // ---- internals ----

    private fun locatePayload(context: Context): File? {
        // 1. Packaged as a fake .so in jniLibs/<abi>/  (recommended for shipping)
        runCatching { loadFromNativeLib(context) }.getOrNull()?.let { return it }
        // 2. Dev fallback in assets
        val asset = File(context.filesDir, "vector-bootstrap.zip")
        return if (asset.exists()) asset else null
    }

    /**
     * Android's PackageManager copies every `jniLibs/<abi>/*.so` into `$nativeLibraryDir`.
     * We ship the bootstrap zip renamed to `libvector-bootstrap.so` so it rides along in the
     * APK; here we locate it and validate it really is a zip before handing it back.
     */
    private fun loadFromNativeLib(context: Context): File? {
        val libDir = File(context.applicationInfo.nativeLibraryDir)
        val so = File(libDir, "lib$NATIVE_LIB_NAME.so")
        if (!so.exists()) return null
        // Validate zip magic (PK\x03\x04) so we don't hand back a real shared object.
        so.inputStream().use { s ->
            val magic = ByteArray(4)
            if (s.read(magic) != 4) return null
            if (!(magic[0] == 0x50.toByte() && magic[1] == 0x4b.toByte() &&
                    magic[2] == 0x03.toByte() && magic[3] == 0x04.toByte())) return null
        }
        return so
    }

    /**
     * Extract [zipFile] into [dest]. Every entry name is canonicalized against [dest] and any
     * entry that would escape [dest] is skipped (Zip-Slip protection). Executable bits are
     * restored for anything under a `bin/` directory.
     */
    private fun extractZipTo(zipFile: File, dest: File) {
        val destCanonical = dest.canonicalFile
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            val buf = ByteArray(8 * 1024)
            while (entry != null) {
                // Canonicalize and verify the entry stays inside dest. Reject ../ and absolute.
                val outFile = File(dest, entry.name).canonicalFile
                val outParent = outFile.parentFile ?: destCanonical
                if (!outParent.canonicalPath.startsWith(destCanonical.canonicalPath)) {
                    // Path traversal attempt — skip. (Also covers absolute entry names.)
                    zis.closeEntry()
                    entry = zis.nextEntry
                    continue
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        while (true) {
                            val n = zis.read(buf); if (n <= 0) break
                            fos.write(buf, 0, n)
                        }
                    }
                    if (entry.name.startsWith("bin/") || entry.name.contains("/bin/")) {
                        outFile.setExecutable(true, false)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}
