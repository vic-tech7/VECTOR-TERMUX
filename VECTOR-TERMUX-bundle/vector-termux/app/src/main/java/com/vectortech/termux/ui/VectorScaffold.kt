package com.vectortech.termux.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vectortech.termux.ui.components.VectorTag
import com.vectortech.termux.ui.nav.VectorScreen
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorColors
import kotlinx.coroutines.launch

/** Icon mapping for each destination. */
fun iconFor(s: VectorScreen): ImageVector = when (s) {
    VectorScreen.Terminal   -> Icons.Outlined.Terminal
    VectorScreen.Files     -> Icons.Outlined.Folder
    VectorScreen.Editor    -> Icons.Outlined.EditNote
    VectorScreen.Git       -> Icons.Outlined.CallMerge
    VectorScreen.Tools     -> Icons.Outlined.Build
    VectorScreen.Scheduler -> Icons.Outlined.Schedule
    VectorScreen.Zip       -> Icons.Outlined.FolderZip
    VectorScreen.Media     -> Icons.Outlined.PhotoLibrary
    VectorScreen.AI        -> Icons.Outlined.SmartToy
    VectorScreen.Fonts     -> Icons.Outlined.TextFields
    VectorScreen.Assistant -> Icons.Outlined.AutoAwesome
    VectorScreen.Settings  -> Icons.Outlined.Settings
    VectorScreen.LookFeel  -> Icons.Outlined.Palette
    VectorScreen.About     -> Icons.Outlined.Info
}

/**
 * The app shell: a ModalNavigationDrawer with the VECTOR brand header and one item per
 * destination. [content] is invoked with a lambda that opens the drawer (used by the
 * top app bar's menu button).
 */
@Composable
fun VectorScaffold(
    nav: NavController,
    currentRoute: String,
    content: @Composable (openDrawer: () -> Unit) -> Unit,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    // Whole-app theming: read the live palette so the drawer recolours with the theme.
    val accent = ThemeEngine.palette.accent
    val accent2 = ThemeEngine.palette.accent2

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = VectorColors.BgPanel,
                drawerContentColor = VectorColors.TextPrimary,
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("VECTOR", style = MaterialTheme.typography.headlineMedium,
                        color = accent, fontWeight = FontWeight.Bold)
                    Text("TERMUX", style = MaterialTheme.typography.headlineMedium,
                        color = accent2, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("by CHAD FDEV", style = MaterialTheme.typography.labelSmall,
                        color = VectorColors.TextSecondary)
                    Spacer(Modifier.height(10.dp))
                    VectorTag("v1.0.0", accent)
                }
                HorizontalDivider(color = VectorColors.StrokeSubtle)
                Spacer(Modifier.height(8.dp))

                VectorScreen.entries.forEach { screen ->
                    NavigationDrawerItem(
                        label = { Text(screen.title, color = VectorColors.TextPrimary) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            if (currentRoute != screen.route) {
                                nav.navigate(screen.route) {
                                    launchSingleTop = true
                                    restoreState = true
                                    popUpTo(VectorScreen.Start.route) { saveState = true }
                                }
                            }
                        },
                        icon = { Icon(iconFor(screen), contentDescription = screen.title,
                            tint = accent) },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = Color.Transparent,
                            selectedContainerColor = accent.copy(alpha = 0.16f),
                            selectedTextColor = accent,
                            selectedIconColor = accent,
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    )
                }
            }
        }
    ) {
        Box(Modifier.fillMaxSize().background(VectorColors.BgVoid)) {
            content(openDrawer)
        }
    }
}
