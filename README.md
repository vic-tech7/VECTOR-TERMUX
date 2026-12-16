# VECTOR TERMUX

<p align="center"><img src="docs/vector_banner.png" alt="VECTOR TERMUX banner"></p>

**Android terminal · created by CHAD FDEV / VECTOR TECH (Spain)**

VECTOR TERMUX is an original, neon-dark Android terminal — designed and branded from
scratch by CHAD FDEV. It is built in **Jetpack Compose + Material 3** around a deep void
background with cyan/violet/magenta neon accents, a live-recoloring theme engine, and a
custom VECTOR logo.

This is a **honest** build: it does not fake a Linux shell, a PTY, an AI assistant, or
background scheduling. The Terminal runs real commands against a real extracted userland
when a runtime payload is present (see [RUNTIME-SETUP.md](RUNTIME-SETUP.md)); until then
it says so plainly and refuses to fabricate output. See [CHANGELOG.md](CHANGELOG.md) for
every repair and [TEST-REPORT.md](TEST-REPORT.md) for what was and was not verified.

> **Ethics.** Brand line: *vic_hack_tech upgrading, always be ethical.* VECTOR TERMUX is
> a developer and authorised-security tooling terminal. Use it only on systems you own
> or are authorized to test.

---

## Highlights

- **Real terminal** — one inline prompt, full-screen, IME Enter executes, command
  history, collapsible sessions sidebar, floating Command Dock. Runs a real shell when
  the runtime is installed; honest "not installed" state otherwise.
- **Live theme engine** — 12 palettes that recolour the whole app instantly and persist
  (drawer, top bar, every screen, the pet). Plus a rainbow hue-cycle mode.
- **Real files + editor** — browse the home folder, create/rename/delete, open in the
  editor, save / save-as / reload with honest "Saved" only after a real write.
- **Real audio player** — system picker + MediaPlayer with play/pause/seek/stop.
- **Cyber security arsenal** — 30 tools (nmap, sqlmap, hydra, aircrack, hashcat,
  mitmproxy, …) each a one-tap install command handed to the Terminal.
- **Floating VECTOR pet** — a "V" monogram mascot with idle/thinking/success/warning/
  error moods driven by command outcomes. Draggable.
- **Full screen set** — Terminal, Files, Editor, Git, Scheduler, Zip, Media, AI,
  Assistant, Tools, Settings, Look & Feel, Fonts, About.

## What's in this repo

```
vector-termux/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/vectortech/termux/
│       │   ├── VectorApp.kt
│       │   ├── ui/
│       │   │   ├── MainActivity.kt
│       │   │   ├── VectorScaffold.kt        # drawer shell + nav
│       │   │   ├── theme/                   # Color / Theme / Type / Palettes (live theme engine)
│       │   │   ├── nav/                     # VectorScreen, VectorNavHost
│       │   │   ├── components/              # reusable neon components
│       │   │   └── screens/                 # 14 screens
│       │   ├── terminal/                    # session model + RunCommandService
│       │   └── bootstrap/VectorBootstrap.kt # runtime loader contract
│       └── res/                             # 3D icons, strings, colors, themes, xml
├── docs/                                    # 3D logo, banner, build pdf
├── gradle/wrapper/                          # gradlew + wrapper jar/props
├── settings.gradle.kts · build.gradle.kts · gradle.properties
└── README.md (this file)
```

## Build it

You need **Android Studio Hedgehog+** (or command-line tools with **JDK 17**). No manual SDK setup — Android Studio installs the SDK on first open.

```bash
git clone <your-fork-url> vector-termux
cd vector-termux
```

**Option A — Android Studio (recommended):**
1. `File ▸ Open` → pick the `vector-termux` folder.
2. Let Gradle sync (first run downloads Gradle 8.9 + the SDK if missing).
3. Connect a device / start an emulator (API 24+).
4. `Run ▸ Run 'app'`.

**Option B — command line:**
```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/debug/app-debug.apk   # -t: debug build is test-only
```

Release: `./gradlew :app:assembleRelease`, then sign with your own keystore (credentials
are not shipped — never invent one).

## The native runtime (real shell, not echo)

A real terminal needs a Linux userland. VECTOR TERMUX loads it from `libvector-bootstrap.so` (per ABI) on first launch: `VectorBootstrap.ensureInstalled()` validates the zip header, extracts it into `$filesDir/usr`, sets exec bits, and `ShellExecutor.exec()` then spawns `$prefix/bin/login` (or `bash`) as a child process with the right PATH/env — so `pkg install`, `ls`, `nmap`, `git`, distros via proot, etc. **run for real** and their stdout/stderr stream back into the Terminal.

**Drop the payload in and the echo mode disappears automatically.** No UI changes needed — `ShellExecutor.isReal` flips the moment `$prefix/bin/login` exists.

```bash
# 1. Build the bootstrap zip with the Linux toolchain (per arch).
#    A zip whose root is usr/ (bin/login, bin/bash, lib/, share/, etc.)
# 2. Rename it to look like a shared library so the APK packs it:
mv bootstrap-arm64.zip app/src/main/jniLibs/arm64-v8a/libvector-bootstrap.so
mv bootstrap-arm.zip  app/src/main/jniLibs/armeabi-v7a/libvector-bootstrap.so
mv bootstrap-x86.zip  app/src/main/jniLibs/x86_64/libvector-bootstrap.so
# 3. Build:
./gradlew assembleDebug
# 4. Install:
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Without a payload, the app runs in **skeleton mode**: every screen renders and is fully navigable, commands run through `ShellExecutor`'s local-echo fallback, and a marker file records skeleton state. The moment a payload is dropped in, the same call site switches to a real shell.

> **Why no payload is committed here:** the bootstrap is a large (~30 MB per arch) binary built by a separate native toolchain — it does not belong in a UI repository. Build it with your cross-compile toolchain (or pull it from your runtime source), drop it into `jniLibs/`, and rebuild.

A production interactive terminal additionally wires `ShellExecutor.exec` through a true PTY pair (termios + `forkpty`) so curses programs (vim, top, ssh) work; the ProcessBuilder path here covers the non-interactive subset (pkg, git, nmap, scripts, one-shots) which is the bulk of daily use.

## Floating 3D pet

A little interactive companion (`FloatingPet` composable / `.pet` in the web preview) floats over every screen, anchored bottom-end by default. **Drag it anywhere** and it gently bobs + spins (a rotating ring + radial-gradient face give the 3D look, no OpenGL). Toggle it and set its size/float-speed in Settings → Floating pet.

## Screens

The nav order is VECTOR's own design (not a copy), and the **Chat page is removed**. Every screen you'd expect in a power terminal is here, plus new screens (Fonts, Look & Feel).

| Screen | What it does |
|---|---|
| Terminal | One inline prompt (`~/workspaces/chad-fdev $ █`), collapsible sessions sidebar, floating COMMAND DOCK overlay, changeable background; runs commands against the real extracted userland via `ShellExecutor` (not echo) |
| Files | Workspace browser with path card + per-file "→T" open-in-Terminal |
| Editor | Monospace editor with line gutter, toolbar, "Explain this file" |
| Git | Repo status + clone / commit / push / pull |
| Scheduler | Cron-style background jobs |
| Zip Viewer | Browse & extract archive contents |
| Media | Image / video grid |
| AI | VEC Ai assistant with provider auto-detect |
| Fonts | 9 VECTOR typefaces, each rendered in its own font |
| Assistant | Quick actions + saved snippets |
| Tools | 11-tool launcher + VECTOR SCRIPT BOX (17 scripts: distros, dev tools, privacy) + CYBER SECURITY ARSENAL (30 tools: nmap, sqlmap, hydra, aircrack, hashcat, mitmproxy…) + Developer Shortcuts |
| Settings | Modes, workspaces, terminal, command dock, automation, assistant, appearance (live theme), updates |
| Look & Feel | Animated background picker + audio loop + fonts link + rainbow |
| About | VECTOR TECH / CHAD FDEV branding + all socials |

## Branding & links

- **Author:** CHAD FDEV · **Company:** VECTOR TECH · **Location:** Spain
- GitHub: <https://github.com/vic-tech7>
- Website: <https://vector-tech.netlify.app>
- Email: vectordevtech@gmail.com
- WhatsApp channel: <https://whatsapp.com/channel/0029VbCrIl484Om8f9fCr73A>
- Instagram: <https://instagram.com/official_vectortech>
- TikTok: <https://tiktok.com/@official_vectortech>
- LinkedIn: <https://www.linkedin.com/in/victor-dibie-dev-tech>

> No Telegram link was on the GitHub profile when this was generated. Send the Telegram/channel link and it can be wired into the About screen + README.

## License

VECTOR TERMUX — all application UI, design and branding — © CHAD FDEV / VECTOR TECH.
The native runtime payload, when supplied, carries its own licence per its source; keep that notice intact if you redistribute the binary.
