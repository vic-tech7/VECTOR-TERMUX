# RUNTIME-SETUP — VECTOR TERMUX Linux runtime & PTY

This document is honest about what the runtime is, where it comes from, what works, and
what does not. It is the reference for anyone shipping a real build.

## Current state

VECTOR TERMUX ships **without** a Linux userland. On first launch `VectorBootstrap`
lays out an empty skeleton tree (`$filesDir/usr`, `$filesDir/home`) and writes a
"skeleton" marker. Until a real payload is dropped in:

- `ShellExecutor.isReal` returns false.
- The Terminal header reads "Runtime not installed".
- Every command typed returns a single honest line: "runtime not installed — open
  Settings → Runtime to install". **No fake output is produced.**
- The floating pet shows a WARNING mood.

The moment a payload is extracted, the same code path switches to a real shell with no
UI changes.

## Where the payload comes from

A real bootstrap is a large (~30 MB per arch) tarball that is NOT committed to this repo.
Drop it at one of these locations before a shipping build and `VectorBootstrap` picks it
up automatically, in priority order:

1. `app/src/main/jniLibs/<abi>/libvector-bootstrap.so` — **recommended**. The package
   manager copies every `jniLibs/<abi>/*.so` into `$nativeLibraryDir` on install;
   `VectorBootstrap.loadFromNativeLib` finds it there, validates the ZIP magic, and
   extracts it.
2. `app/src/main/assets/vector-bootstrap.zip` — dev fallback.

Supported ABIs (from `app/build.gradle.kts`): `arm64-v8a`, `armeabi-v7a`, `x86_64`.

### IMPORTANT — the `.so` is a transport, not a native library

`libvector-bootstrap.so` is **not** a shared object. It is a ZIP archive renamed so
Android's package manager will copy it into `$nativeLibraryDir` (which only happens for
files matching `lib*.so` in `jniLibs`). VECTOR never `dlopen`s it. `loadFromNativeLib`
validates all four ZIP magic bytes (`PK\x03\x04`) and refuses anything that is actually
an ELF, so a planted real `.so` cannot be mistaken for the payload.

## Building / obtaining a compatible payload

VECTOR's package identity is `com.vectortech.termux`, its prefix is `$filesDir/usr`, and
its home is `$filesDir/home`. A stock bootstrap from another terminal project assumes
*that project's* identity, prefix, environment variables, repository config and
filesystem paths — **do not drop one in blindly and claim compatibility.**

To get a genuinely compatible payload you must build a userland for the VECTOR prefix
and paths. The high-level steps:

1. Cross-compile a minimal Linux userland (coreutils, bash, a package manager) to the
   target ABIs, configured for `PREFIX=/data/data/com.vectortech.termux/files/usr`.
2. Lay it out as `usr/bin/…`, `usr/lib/…`, `usr/etc/…` with exec bits set on
   `usr/bin/*`.
3. ZIP it (store, no compression is fine) and rename to `libvector-bootstrap.so`.
4. Drop it in `jniLibs/<abi>/` for each ABI.

`VectorBootstrap.extractZipTo` restores exec bits on anything under `bin/` and applies
Zip-Slip protection (every entry canonicalized against the prefix).

## Licensing

VECTOR TERMUX's own code is by CHAD FDEV / VECTOR TECH. The runtime payload is a
**separate** work with its **own** license. Do not bundle a runtime whose license
forbids redistribution, and do not strip attribution the runtime's license requires.
This repo ships no runtime, so no third-party licensing obligation is incurred by
building it as-is.

## PTY support — NOT implemented

The current `ShellExecutor` uses `ProcessBuilder` (a non-interactive pipe). This runs
`pkg`, `git`, `nmap`, scripts and one-shot commands for real, but it **cannot** drive
curses programs — `vim`, `top`, `ssh`, `htop`, `nano`, full-screen TUIs will not work
because there is no PTY pair and no termios control.

For this reason:
- The Terminal header never says "live PTY".
- The Command Dock's modifier keys (CTRL/ALT/ESC/TAB) are disabled with an on-screen
  reason.

### PTY roadmap (what a real implementation needs)

1. A native library (`libvectorpty.so`) that opens a pty pair via `openpty()` / `forkpty()`
   and exposes JNI for: create, write stdin, read stdout/stderr, resize (TIOCSWINSZ),
   send signal, close.
2. A Kotlin `PtySession` wrapping it, with per-session process, cwd, env, scrollback,
   and lifecycle tied to the Android Activity.
3. `ShellExecutor` gains a `spawnInteractive()` path that uses the PTY instead of
   `ProcessBuilder`. The Terminal switches to it when the runtime is installed.
4. A `VectorSession` that holds the real per-session process + a scrollback ring buffer.
5. The Command Dock's modifier keys become real: CTRL/ALT/ESC/TAB send the right byte
   sequences to the PTY's stdin.
6. Terminal resize forwards the new cols/rows to the PTY via TIOCSWINSZ.
7. Correct signal handling (SIGINT on Stop, SIGHUP on session close) and Android
   lifecycle (onStop pauses, onDestroy kills the process group).

This is real engineering, not a one-line fix, and is intentionally not faked here.

## Install / upgrade / uninstall behaviour

- **Install:** `VectorBootstrap.ensureInstalled` runs on every app start; if the marker
  is absent or `bin/login` is missing, it extracts the payload (or lays out the
  skeleton). Idempotent and `@Synchronized`.
- **Upgrade:** drop a new payload in, then call `VectorBootstrap.uninstall(context)`
  (Settings → Reset runtime) and relaunch. The next start re-extracts.
- **Uninstall:** `uninstall()` wipes `$filesDir/usr` and the marker. User files in
  `$filesDir/home` are preserved.

## Environment variables set for the shell

When `ShellExecutor.exec` spawns a command it sets:

```
HOME      = $filesDir/home
PREFIX    = $filesDir/usr
PATH      = $filesDir/usr/bin:<system PATH>
LANG      = en_US.UTF-8
TERM      = xterm-256color
VECTOR_VERSION = 1.0.0
```
