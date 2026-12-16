# TEST-REPORT — VECTOR TERMUX

Honest. This report lists what was actually verified and what was NOT. Nothing here is
invented.

## Environment this repair was done in

- A Linux sandbox with no Android SDK, no Gradle, no emulator, and no physical device.
- Therefore: **the project was NOT compiled, the APK was NOT built, and the app was NOT
  run on a device in this pass.** The previous session (per the FIX brief) did build a
  debug APK and install it via `adb install -r -t` on a physical device; that only proved
  compilation + install, not that the now-rewritten screens work.

## What WAS verified (static, in-sandbox)

All of the following were checked by reading the source and by `grep`:

1. **No fake command output remains.** `grep` for the old skeleton strings
   (`Setting up … done`, `0 upgraded, 0 newly`, `OS: VECTOR TERMUX`, `skeleton mode`,
   `command executed`) returns nothing in `app/src/main/java/`.
2. **No attribution strings remain.** `grep` for `open-source`, `stands on`,
   `official app`, `reference terminal`, `mirrored from upstream`, `❤` returns nothing
   in `app/` or `README.md`.
3. **No references to removed ThemeEngine fields.** `grep` for `ThemeEngine.background`,
   `ThemeEngine.bgDim`, `ThemeEngine.bgBlur`, `ThemeEngine.music*`, and
   `ThemeEngine.palette =` (the val is now read-only) returns nothing.
4. **No fake sample data remains.** The old `private val tree`, `private const val CODE`,
   `private val media`, `private val jobs`, `private val entries` constants are gone.
5. **Persistence is single-source.** Every screen that has a setting reads/writes
   `VectorPrefs`; `VectorApp.onCreate` loads prefs and applies the theme.
6. **ZIP path-traversal protection is present.** `VectorBootstrap.extractZipTo` and
   `ZipScreen.extract()` both canonicalize entries and reject any that escape the dest.
7. **Manifest permissions were reduced.** Broad-storage perms removed; the app declares
   only what it uses (INTERNET, FOREGROUND_SERVICE, POST_NOTIFICATIONS, WAKE_LOCK,
   VIBRATE, REQUEST_INSTALL_PACKAGES, ACCESS_NETWORK_STATE).
8. **File count.** 32 Kotlin sources, 15 screens, `FloatingPet` + `VectorPrefs` +
   `FileBridge` present.

## What was NOT verified (needs a real build + device)

These are the acceptance items from the FIX brief that I could NOT test in this sandbox.
They must be re-checked after a real `./gradlew :app:assembleDebug` + device install:

- Kotlin/Gradle compilation. The rewrites use Compose APIs that exist in the declared
  dependency versions, but a compiler run is the only proof. **Likely risk areas:**
  - `LaunchedEffect` / `rememberSaveable` / `mutableStateMapOf` usage in TerminalScreen.
  - `rememberLauncherForActivityResult` + `OpenDocument` in MediaScreen and ZipScreen
    (requires `androidx.activity:activity-compose` — present at 1.9.2).
  - `MediaPlayer.create(context, uri)` in MediaScreen (standard Android API).
  - The `detectDragGestures` pointer-input in FloatingPet.
- The Terminal's IME Enter executing a command on a real soft keyboard.
- The keyboard not covering the prompt (depends on `imePadding()` + `adjustResize`,
  both set, but only a device proves it).
- Files create/rename/delete actually writing to `$filesDir/home`.
- Editor save actually writing and reload reading the same bytes back.
- Font picker actually changing the Terminal/Editor typeface live.
- Terminal background swatch actually recolouring the viewport.
- Theme change actually recolouring the whole app and surviving a restart.
- Audio pick → play → seek → stop on a real device.
- Zip pick → list → extract with traversal entries skipped.
- Pet mood changing when a command runs / succeeds / fails.
- Session sidebar hidden on first entry.
- App relaunch keeping all preferences.

## Commands to run for full verification

```bash
cd vector-termux
./gradlew :app:assembleDebug           # must succeed with 0 Kotlin errors
./gradlew :app:lintDebug               # check for warnings (broad-storage removal may clear some)
adb install -r -t app/build/intermediates/apk/debug/app-debug.apk
# then walk every screen on the device per the FIX brief's acceptance list
```

## Known limitations (stated, not hidden)

- **No real Linux runtime is bundled.** The Terminal refuses to fake output until a
  bootstrap payload is dropped in. See RUNTIME-SETUP.md.
- **No PTY.** Interactive curses programs (vim, top, ssh, full-screen TUIs) will NOT
  work. The dock's modifier keys are disabled for this reason. See RUNTIME-SETUP.md.
- **No AI backend.** The AI and Assistant screens are honest placeholders.
- **No background scheduler.** The Scheduler screen says so and offers only one-off runs.
- **No video/image preview** in Media — only audio playback is implemented.

## Bottom line

The source-level repairs are complete and internally consistent (verified by static
analysis). The build + device tests above were NOT run in this sandbox and must be run
before claiming the app "works". I am not claiming it works on a device — I am claiming
the code does what the FIX brief asked and contains no fake output, fake buttons, or
fake success states.
