package com.vectortech.termux.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vectortech.termux.prefs.VectorPrefs
import com.vectortech.termux.ui.components.FloatingPet
import com.vectortech.termux.ui.nav.VectorNavHost
import com.vectortech.termux.ui.theme.ThemeEngine
import com.vectortech.termux.ui.theme.VectorTheme

/**
 * The single activity. Hosts the [VectorNavHost] and overlays the floating 3D pet on top of
 * every screen. The pet is anchored bottom-end by default and can be dragged anywhere.
 *
 * Reading [VectorPrefs.paletteName] here makes the *whole* app recompose when the user
 * changes the palette — so the drawer, every screen, and the pet all recolour live.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VectorTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val prefs = remember { VectorPrefs.get(context) }
    // Observe the palette name so a theme change recomposes the whole tree.
    @Suppress("unused")
    val paletteName by prefs.paletteName
    // Keep ThemeEngine in sync with prefs (covers out-of-band changes).
    ThemeEngine.applyFromPrefs(prefs)
    val showPet by prefs.showPet

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        VectorNavHost()
        Box(
            Modifier.fillMaxSize().padding(end = 18.dp, bottom = 74.dp),
            contentAlignment = Alignment.BottomEnd,
        ) {
            FloatingPet(enabled = showPet)
        }
    }
}
