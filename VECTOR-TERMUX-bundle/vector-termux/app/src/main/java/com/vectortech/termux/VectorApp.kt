package com.vectortech.termux

import android.app.Application
import android.util.Log
import com.vectortech.termux.bootstrap.VectorBootstrap
import com.vectortech.termux.prefs.VectorPrefs
import com.vectortech.termux.ui.theme.ThemeEngine

/**
 * Application entry point. Performs first-run bootstrap extraction if needed and loads the
 * persisted user preferences (theme, font, terminal background, behaviour toggles) so every
 * screen starts from the saved state instead of defaults.
 */
class VectorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        try {
            VectorPrefs.get(this).also { ThemeEngine.applyFromPrefs(it) }
        } catch (t: Throwable) {
            Log.w(TAG, "Prefs not loaded: ${t.message}")
        }
        try {
            VectorBootstrap.ensureInstalled(this)
        } catch (t: Throwable) {
            Log.w(TAG, "Bootstrap not yet available: ${t.message}")
        }
    }

    companion object {
        private const val TAG = "VectorApp"
        lateinit var instance: VectorApp
            private set
    }
}
