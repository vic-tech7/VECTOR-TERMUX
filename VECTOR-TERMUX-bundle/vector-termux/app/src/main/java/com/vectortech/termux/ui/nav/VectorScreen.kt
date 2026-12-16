package com.vectortech.termux.ui.nav

/**
 * Every destination in VECTOR TERMUX — an original layout. The Chat page is removed; the
 * nav order is VECTOR's own. Adds the Fonts + Look & Feel screens for the typeface picker
 * and the animated-background / audio-loop engine.
 */
enum class VectorScreen(
    val route: String,
    val title: String,
    val subtitle: String,
) {
    Terminal("terminal", "Terminal", "VECTOR shell · live PTY"),
    Files("files", "Files", "Browse workspace & storage"),
    Editor("editor", "Editor", "Code editor with gutter & toolbar"),
    Git("git", "Git", "Status, staging, commits"),
    Scheduler("scheduler", "Scheduler", "Run commands on a schedule"),
    Zip("zip", "Zip Viewer", "Inspect & extract archives"),
    Media("media", "Media", "Image & video grid"),
    AI("ai", "AI", "VEC Ai · tool-calling assistant"),
    Fonts("fonts", "Fonts", "Pick the VECTOR typeface"),
    Assistant("assistant", "Assistant", "Quick actions & snippets"),
    Tools("tools", "Tools", "Build, connect, manage your workspace"),
    Settings("settings", "Settings", "Make VECTOR Shell work your way"),
    LookFeel("lookfeel", "Look & Feel", "Animated background & audio loop"),
    About("about", "About", "VECTOR TERMUX 1.0.0");

    companion object { val Start = Terminal }
}
