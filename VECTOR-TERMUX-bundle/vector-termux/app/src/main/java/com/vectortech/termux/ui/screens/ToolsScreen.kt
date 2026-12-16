package com.vectortech.termux.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors

private data class Tool(val name: String, val desc: String, val cmd: String)
// Each tool runs a real command in the Terminal via FileBridge. Descriptions are honest
// about what the command does; none are decorative.
private val tools = listOf(
    Tool("Console", "Open the Terminal.", "help"),
    Tool("Package manager", "Update the package list.", "pkg update"),
    Tool("Git status", "Show working-tree status of the home folder.", "git status"),
    Tool("Disk usage", "List the largest items in the home folder.", "du -sh ~/* 2>/dev/null | sort -h | tail -20"),
    Tool("Processes", "List processes visible to the app.", "ps"),
    Tool("Environment", "Print the shell environment.", "env"),
    Tool("Network check", "Ping a host to test connectivity.", "ping -c 4 1.1.1.1"),
    Tool("Listening ports", "List TCP ports this app can see.", "ss -tlnp 2>/dev/null || netstat -tlnp 2>/dev/null"),
    Tool("Whoami", "Print the current user.", "whoami"),
    Tool("Date/time", "Print the current date.", "date"),
    Tool("Calendar", "Show a text calendar.", "cal"),
)

private data class Script(val title: String, val desc: String, val cmd: String)
private val scripts = listOf(
    Script("System refresh", "Update every package to current versions (do this first).", "pkg update -y && pkg upgrade -y"),
    Script("Storage access", "Let VECTOR read/write your real phone storage (DCIM, Downloads…)", "termux-setup-storage"),
    Script("Network box", "socat + nmap + netcat — the classic network toolkit.", "pkg install socat nmap netcat-openbsd -y"),
    Script("Root shell (tsu)", "su wrapper for rooted devices only — skips the su -c dance.", "pkg install tsu -y && tsu"),
    Script("Proot engine", "Run full Linux distros inside VECTOR, no root needed.", "pkg install proot proot-distro -y"),
    Script("Kali Linux (proot)", "Install the current Kali and drop into it.", "pkg install proot-distro -y && proot-distro install kali && proot-distro login kali"),
    Script("Ubuntu (proot)", "Install current Ubuntu and drop into it.", "pkg install proot-distro -y && proot-distro install ubuntu && proot-distro login ubuntu"),
    Script("Debian (proot)", "Install current Debian and drop into it.", "pkg install proot-distro -y && proot-distro install debian && proot-distro login debian"),
    Script("Arch Linux (proot)", "Install current Arch and drop into it.", "pkg install proot-distro -y && proot-distro install archlinux && proot-distro login archlinux"),
    Script("Alpine (proot)", "Tiny, fast distro — great on low-RAM phones.", "pkg install proot-distro -y && proot-distro install alpine && proot-distro login alpine"),
    Script("Tor privacy", "Run a current Tor client right in the terminal.", "pkg install tor -y"),
    Script("Python lab", "Current Python with pip, ready to go.", "pkg install python -y"),
    Script("Node.js", "Current Node.js for JS projects and servers.", "pkg install nodejs -y"),
    Script("Git + builds", "git, clang and make — clone and compile anything.", "pkg install git clang make -y"),
    Script("Media studio", "ffmpeg + ImageMagick — convert/cut/resize any media.", "pkg install ffmpeg imagemagick -y"),
    Script("SSH server", "Turn VECTOR into an SSH server on port 8022.", "pkg install openssh -y && sshd"),
    Script("Web server (8080)", "Serve the current folder over HTTP instantly.", "python -m http.server 8080"),
)

// Cyber security arsenal — 30 offensive/defensive tools, each a one-tap install.
private val secScripts = listOf(
    Script("nmap", "Network mapper — port & service scanning.", "pkg install nmap -y"),
    Script("masscan", "Fastest port scanner on the planet.", "pkg install masscan -y"),
    Script("netcat", "TCP/UDP swiss-army knife.", "pkg install netcat-openbsd -y"),
    Script("socat", "Bidirectional data relay.", "pkg install socat -y"),
    Script("sqlmap", "Automatic SQL injection & takeover.", "pkg install sqlmap -y"),
    Script("hydra", "Brute-force logins for 50+ protocols.", "pkg install hydra -y"),
    Script("nikto", "Web server vulnerability scanner.", "pkg install nikto -y"),
    Script("nuclei", "Template-based vuln scanner.", "pkg install nuclei -y"),
    Script("gobuster", "Dir / DNS / vhost brute-forcer.", "pkg install gobuster -y"),
    Script("wpscan", "WordPress security scanner.", "pkg install wpscan -y"),
    Script("dirb", "Common web-content scanner.", "pkg install dirb -y"),
    Script("metasploit-lite", "Exploitation framework (cli).", "pkg install metasploit-framework -y"),
    Script("aircrack-ng", "WiFi WEP/WPA cracking suite.", "pkg install aircrack-ng -y"),
    Script("reaver", "WPS brute-force attack.", "pkg install reaver -y"),
    Script("hashcat", "GPU/CPU password cracker.", "pkg install hashcat -y"),
    Script("john", "John the Ripper password cracker.", "pkg install john -y"),
    Script("mitmproxy", "HTTPS man-in-the-middle proxy.", "pkg install mitmproxy -y"),
    Script("tshark", "Packet capture & analysis.", "pkg install tshark -y"),
    Script("tcpdump", "Lightweight packet sniffer.", "pkg install tcpdump -y"),
    Script("ettercap", "ARP poisoning / MITM.", "pkg install ettercap -y"),
    Script("macchanger", "Spoof your MAC address.", "pkg install macchanger -y"),
    Script("responder", "LLMNR/NBT-NS poisoner.", "pkg install responder -y"),
    Script("enum4linux", "SMB/NetBIOS enumerator.", "pkg install enum4linux -y"),
    Script("smbclient", "SMB share access.", "pkg install samba -y"),
    Script("radare2", "Reverse-engineering framework.", "pkg install radare2 -y"),
    Script("ghidra-headless", "Decompiler & RE (headless).", "pkg install ghidra -y"),
    Script("binwalk", "Firmware analysis & extraction.", "pkg install binwalk -y"),
    Script("stunnel", "TLS tunnel wrapper.", "pkg install stunnel -y"),
    Script("tor + proxychains", "Anonymize any tool's traffic.", "pkg install tor proxychains-ng -y"),
    Script("msfvenom payloads", "Generate payloads with msfvenom.", "pkg install metasploit-framework -y"),
)

/** Tools — the 11-tool launcher plus the VECTOR SCRIPT BOX of runnable commands. */
@Composable
fun ToolsScreen(onNavigate: (String) -> Unit) {
    val accent = ThemeEngine.palette.accent
    VectorScreen(title = "Tools", subtitle = "Build, connect, and manage your workspace.") {
        Text("USEFUL TOOLS", style = MaterialTheme.typography.labelSmall, color = accent,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        tools.forEach { t ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        com.vectortech.termux.files.FileBridge.pendingCommand = t.cmd
                        onNavigate("terminal")
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.1f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Build, null, tint = accent) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.name, style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text(t.desc, style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
                }
                Text("›", color = accent, style = MaterialTheme.typography.titleMedium)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("VECTOR SCRIPT BOX", style = MaterialTheme.typography.labelSmall, color = ThemeEngine.palette.accent2,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        scripts.forEach { s ->
            VectorPanel {
                Text(s.title, style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                Text(s.desc, style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                        .background(Color.Black)
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                        .padding(8.dp)
                ) { Text(s.cmd, color = accent, fontFamily = FontFamily.Monospace, fontSize = 11.sp) }
                Spacer(Modifier.height(8.dp))
                VectorNeonButton("▶ run in Terminal", onClick = {
                    com.vectortech.termux.files.FileBridge.pendingCommand = s.cmd
                    onNavigate("terminal")
                })
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("CYBER SECURITY ARSENAL", style = MaterialTheme.typography.labelSmall, color = ThemeEngine.palette.accent2,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        secScripts.forEach { s ->
            VectorPanel {
                Text(s.title, style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                Text(s.desc, style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                        .background(Color.Black)
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                        .padding(8.dp)
                ) { Text(s.cmd, color = accent, fontFamily = FontFamily.Monospace, fontSize = 11.sp) }
                Spacer(Modifier.height(8.dp))
                VectorNeonButton("▶ run in Terminal", onClick = {
                    com.vectortech.termux.files.FileBridge.pendingCommand = s.cmd
                    onNavigate("terminal")
                })
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("SHORTCUTS", style = MaterialTheme.typography.labelSmall, color = accent,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        // Each shortcut goes somewhere real. No "planned" dead rows.
        val shortcuts = listOf(
            Triple("Open Terminal", "Jump to the shell.", "▶") { onNavigate("terminal") },
            Triple("Open Files", "Browse the home folder.", "▤") { onNavigate("files") },
            Triple("Open Editor", "Edit a file.", "✎") { onNavigate("editor") },
            Triple("Font picker", "Change the VECTOR typeface.", "🔤") { onNavigate("fonts") },
            Triple("Settings", "Theme, terminal background, behaviour.", "⚙") { onNavigate("settings") },
        )
        shortcuts.forEach { (t, d, ic, action) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp)).clickable { action() }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.1f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) { Text(ic, color = accent) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t, style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
                    Text(d, style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
                }
                Text("›", color = accent, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
