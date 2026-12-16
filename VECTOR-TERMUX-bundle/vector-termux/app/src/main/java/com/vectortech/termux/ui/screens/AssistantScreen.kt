package com.vectortech.termux.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vectortech.termux.ui.components.*
import com.vectortech.termux.ui.nav.VectorScreen
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors

private data class QuickAction(val title: String, val desc: String, val route: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val actions = listOf(
    QuickAction("Open Terminal", "Jump straight to a shell", VectorScreen.Terminal.route, Icons.Outlined.Terminal),
    QuickAction("Open Files", "Browse and edit files", VectorScreen.Files.route, Icons.Outlined.Folder),
    QuickAction("Open Editor", "Edit a script", VectorScreen.Editor.route, Icons.Outlined.EditNote),
    QuickAction("Tools", "Scripts + cyber security arsenal", VectorScreen.Tools.route, Icons.Outlined.Build),
)

/**
 * Assistant — quick actions hub.
 *
 * The "saved snippets" section that used to show hardcoded fake commands has been removed:
 * there was no snippet store behind it. The "Ask VEC Ai" action has been removed too, since
 * the AI screen is an honest placeholder with no backend. What remains is a set of working
 * shortcuts to real screens.
 */
@Composable
fun AssistantScreen(onNavigate: (String) -> Unit) {
    val accent = ThemeEngine.palette.accent
    VectorScreen(title = "Assistant", subtitle = "Quick actions") {
        Text("Quick actions", style = MaterialTheme.typography.titleMedium, color = accent)
        Spacer(Modifier.height(6.dp))
        actions.forEach { a ->
            VectorListItem(
                icon = { Icon(a.icon, contentDescription = a.title, tint = accent) },
                title = a.title,
                subtitle = a.desc,
                onClick = { onNavigate(a.route) },
            )
        }
        Spacer(Modifier.height(16.dp))
        VectorPanel {
            Text("No AI assistant is connected", style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text("This build does not bundle an AI backend, so there is no chat or tool-calling " +
                "here. The AI screen explains how to wire one honestly. Your terminal output " +
                "and files are never sent anywhere without your action.",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
        }
    }
}
