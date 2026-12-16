# CHANGELOG — VECTOR TERMUX

All notable repairs to the existing VECTOR TERMUX project, per the FIX brief. Every entry is
a real change in the source. No fabricated fixes.

## Runtime layer (honesty)

- **ShellExecutor** — removed the `skeletonReply()` fake-output table (it used to print
  fake `pkg update` / `ls -la` / `neofetch` results). When no runtime is installed it now
  returns a single honest "runtime not installed" line. When a runtime IS installed it
  spawns a real child process under the extracted prefix with the correct environment.
  Added `stop()` to kill the running process and `statusLabel()` for an honest header.
- **VectorBootstrap** — fixed the Zip-Slip vulnerability: every entry is canonicalized
  against the destination and any entry escaping it is skipped. Added an `isInstalling`
  flag, an `uninstall()` for Settings → Reset, and tightened the `.so`-as-payload
  validation (now checks all four ZIP magic bytes, so a real shared object can't be
  mistaken for the payload). Documented clearly that the `.so` is a *transport*, not a
  native library.
- **VectorSession / SessionRegistry** — removed the two fake sample sessions ("main" /
  "build"). The app now starts with exactly one honest default session; the user adds
  more from the Terminal toolbar.
- **RunCommandService** — was a stub that pretended to be a foreground service. Now an
  honest no-op that stops itself immediately and documents that the RUN_COMMAND IPC is
  not wired (it needs the runtime + caller validation).

## Persistence (single source of truth)

- **VectorPrefs** (new) — a SharedPreferences-backed singleton holding every user
  preference: palette, terminal background, font family + size, cursor style, all eight
  behaviour toggles, the animated-background kind/dim/blur, and the pet visibility. Every
  screen reads from it; every setter persists AND updates an observable `mutableStateOf`
  so the UI recomposes live. `reset()` restores defaults.
- **ThemeEngine** — now reads the active palette from VectorPrefs via
  `applyFromPrefs()` / `setPalette()`. Removed the old in-memory `background`/`bgDim`/
  `bgBlur`/`music*` fields that were never persisted.
- **VectorApp.onCreate** — loads prefs and applies the theme on startup so choices
  survive restarts.
- **MainActivity** — observes `prefs.paletteName` so a theme change recomposes the whole
  app (drawer + every screen + pet).

## Terminal (rebuilt)

- Fills the screen below the header (`fillMaxSize` + `imePadding`), no longer a fixed
  320 dp card. The keyboard pushes the prompt up instead of covering it.
- **One** inline prompt — no duplicate input bar. The phone keyboard's Enter/Done action
  executes the command (`ImeAction.Go` + `KeyboardActions.onGo`); single-line is enforced.
- Command history per session, navigable with the dock's Up/Down keys and a History
  dialog.
- Honest runtime status in the header: "Runtime ready" / "Runtime not installed" /
  "Installing…" — never "live PTY" (there is no PTY).
- Sessions sidebar is **hidden on first entry**; opened from the ☰ toolbar control.
- Confirm-before-close dialog for sessions with a running process.

## Command Dock (now functional)

- **Paste** reads the clipboard into the input. **Clear** clears the screen.
  **History** opens the command history. **Stop** kills the running process
  (`ShellExecutor.stop()`). **Exit** closes the session (with confirm if running).
- **CTRL/ALT/ESC/TAB** are honestly *disabled* with an on-screen reason — they need a
  PTY, which the non-interactive ProcessBuilder path does not provide.
- **HOME/END/UP/DN/LT/RT/BS/DEL** operate on the input line / history (Up/Down navigate
  history).

## Files (real)

- Was a hardcoded fake tree of 8 entries with dead "→T" pills. Now browses the real
  VECTOR home directory with `File.listFiles()`, navigates into folders and Up, creates
  folders and files, renames, deletes (with confirmation), and opens text files in the
  Editor via `FileBridge`. Empty / error states shown honestly. No fake files.

## Editor (real)

- Was a hardcoded HTML blob with a dead "Save" button. Now opens a real file (from Files
  or fresh), edits it, saves to the SAME path, Save-As into a chosen name, reload, and
  only shows "Saved" after the write actually succeeded. Tracks unsaved state and asks
  before discarding. Refuses files over 2 MB with a clear message.

## Fonts (real)

- Was 9 fonts with no-op click handlers. Now 6 fonts that actually exist on the device
  (only built-in Compose families are listed — no missing-asset fonts shown). Tapping
  persists via VectorPrefs and applies to the Terminal + Editor immediately. Font size
  slider persists.

## Terminal background (real)

- Was 6 dead preset pills. Now 8 curated colour swatches that actually change the
  Terminal viewport (`prefs.termBg`) and persist, independent of the app theme. Reset to
  default included.

## Settings (real + honest)

- Every toggle now persists via VectorPrefs (was 8 local `remember` states that forgot on
  exit). The theme swatches really recolour the whole app and persist. The terminal-
  background swatches and cursor-style pills work. Added a RUNTIME section showing real
  install status with Re-install / Reset-runtime actions. Removed the fake "API key
  ••••" field — the Assistant section now honestly states no AI is wired. "Reset all
  settings" really resets prefs.

## Media (real audio)

- Was a fake 4-item grid with dead Import/Open buttons. Now a real audio player: system
  document picker → `MediaPlayer` with play/pause/resume, seek slider, stop, and a
  position ticker. Released on screen exit. Video and image are honestly labelled "not
  implemented" instead of faked.

## AI / Assistant (honest)

- AI screen was a fake chat that returned a canned response to anything. Now an honest
  placeholder explaining no backend is wired, no key is stored, nothing is uploaded.
- Assistant screen had hardcoded fake "saved snippets" and a dead "Ask VEC Ai" action.
  Removed both; left working shortcuts to real screens + an honest "no AI" panel.

## Git / Scheduler / Zip (honest + real)

- **Git** — was a fake repo with fake staged files and dead buttons. Now shows real
  runtime status, runs `git status` for real when the runtime is present, and hands real
  git commands to the Terminal.
- **Scheduler** — was 3 fake cron jobs with dead buttons. Now an honest "not implemented"
  screen with a one-off "run a command now" list that hands real commands to the Terminal.
- **Zip** — was a fake 5-entry list with dead Extract buttons. Now a real picker +
  `ZipInputStream` listing + extract into the home folder **with Zip-Slip protection**.

## Pet (redesigned)

- Replaced the generic smiley-face orb with a distinctive VECTOR "V" monogram mascot.
  Added five moods (idle / thinking / success / warning / error) driven by app events:
  warning when no runtime, thinking while a command runs, success/error on exit. Mood
  recolours the orb + ring and changes the bob speed. Lightweight pure-Compose, no OpenGL.

## Tools (real)

- The "▶ run in Terminal" buttons now actually pre-fill + navigate with the real command
  (via `FileBridge.pendingCommand`) instead of just navigating.
- USEFUL TOOLS list was 11 decorative rows; now 11 rows each running a real command.
- DEVELOPER SHORTCUTS was 4 dead rows (incl. a fake "Split terminal — planned"); replaced
  with 5 working shortcuts to real screens.

## App-wide

- **VectorScaffold** — was hardcoded to NeonCyan/Violet; now reads `ThemeEngine.palette`
  so the drawer recolours with the theme.
- **Manifest** — removed broad-storage permissions (`MANAGE_EXTERNAL_STORAGE`,
  `WRITE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE`, `SYSTEM_ALERT_WINDOW`,
  `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)
  that the app doesn't use. It works in its sandboxed home + system pickers.
- Removed every "open-source / stands on / reference terminal / mirrored from upstream"
  string from comments and docs (verified 0 hits).
