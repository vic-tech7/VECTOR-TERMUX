package com.vectortech.termux.ui.nav

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vectortech.termux.ui.VectorScaffold
import com.vectortech.termux.ui.screens.*
import com.vectortech.termux.ui.theme.VectorColors

/**
 * Single-activity navigation host. Each screen is a self-contained composable. The whole
 * graph is wrapped in the [VectorScaffold] so the drawer is always available.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VectorNavHost() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: VectorScreen.Start.route

    VectorScaffold(nav = nav, currentRoute = currentRoute) { openDrawer ->
        Scaffold(
            containerColor = VectorColors.BgVoid,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            currentRoute.replaceFirstChar { it.uppercase() },
                            color = VectorColors.TextPrimary,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = openDrawer) {
                            Icon(Icons.Outlined.Menu, contentDescription = "Menu",
                                tint = VectorColors.NeonCyan)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = VectorColors.BgPanel,
                        titleContentColor = VectorColors.TextPrimary,
                        navigationIconContentColor = VectorColors.NeonCyan,
                    ),
                )
            }
        ) { inner ->
            NavHost(
                navController = nav,
                startDestination = VectorScreen.Start.route,
                modifier = Modifier.padding(inner),
                enterTransition = { slideInHorizontally(tween(220)) { it / 6 } + fadeIn(tween(180)) },
                exitTransition = { fadeOut(tween(140)) },
                popEnterTransition = { slideInHorizontally(tween(220)) { -it / 6 } + fadeIn(tween(180)) },
                popExitTransition = { slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(140)) },
            ) {
                composable(VectorScreen.Terminal.route)   { TerminalScreen(onNavigate = { nav.navigate(it) }) }
                composable(VectorScreen.Files.route)     { FilesScreen(onNavigate = { nav.navigate(it) }) }
                composable(VectorScreen.Editor.route)    { EditorScreen(onBack = { nav.popBackStack() }) }
                composable(VectorScreen.Git.route)       { GitScreen(onBack = { nav.popBackStack() }) }
                composable(VectorScreen.Tools.route)     { ToolsScreen(onNavigate = { nav.navigate(it) }) }
                composable(VectorScreen.Scheduler.route) { SchedulerScreen(onBack = { nav.popBackStack() }) }
                composable(VectorScreen.Zip.route)       { ZipScreen(onBack = { nav.popBackStack() }) }
                composable(VectorScreen.Media.route)     { MediaScreen(onBack = { nav.popBackStack() }) }
                composable(VectorScreen.AI.route)        { AIScreen(onBack = { nav.popBackStack() }) }
                composable(VectorScreen.Fonts.route)      { FontPickerScreen(onBack = { nav.popBackStack() }) }
                composable(VectorScreen.Assistant.route) { AssistantScreen(onNavigate = { nav.navigate(it) }) }
                composable(VectorScreen.Settings.route)  { SettingsScreen(onNavigate = { nav.navigate(it) }) }
                composable(VectorScreen.LookFeel.route)  { LookFeelScreen(onBack = { nav.popBackStack() }) }
                composable(VectorScreen.About.route)     { AboutScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }
}
