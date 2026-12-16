package com.vectortech.termux.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color

/**
 * The single source of truth for user preferences: theme palette, terminal background,
 * font, font size, cursor style, and all behaviour toggles. Backed by SharedPreferences so
 * choices persist across app restarts.
 *
 * Every screen reads from [VectorPrefs] (never from hardcoded values or local state), and
 * every setting write goes through the `set*` methods here so the change is persisted AND
 * the relevant [mutableStateOf] is updated, which recomposes any screen observing it.
 *
 * Lifecycle: obtain via [get] (application-context-scoped). Do not hold a long-lived
 * Activity context here — only the Application context is kept.
 */
object VectorPrefs {

    private lateinit var sp: SharedPreferences
    private const val NAME = "vector_prefs"

    // ---- observable state (read these in composables) ----
    /** Name of the active palette (see Palettes). */
    val paletteName = mutableStateOf("Cyan")
    /** Terminal background ARGB as a Long (use [toColor]). */
    val termBg = mutableStateOf(0xFF05050A)
    /** Terminal font size in sp. */
    val termFontSize = mutableStateOf(13)
    /** Terminal font family key: "mono" | "sans" | "serif" | "system". */
    val termFontFamily = mutableStateOf("mono")
    /** Cursor style: "Block" | "Bar" | "Underline". */
    val cursorStyle = mutableStateOf("Block")
    /** Show the floating pet. */
    val showPet = mutableStateOf(true)

    // ---- behaviour toggles ----
    val terminalBell = mutableStateOf(true)
    val vibration = mutableStateOf(false)
    val keepAwake = mutableStateOf(true)
    val bootToTerminal = mutableStateOf(false)
    val confirmExit = mutableStateOf(true)
    val keyRepeat = mutableStateOf(true)
    val immersiveFullscreen = mutableStateOf(false)
    val softBootOnCrash = mutableStateOf(true)

    // ---- animated background (Look & Feel) ----
    val backgroundKind = mutableStateOf("particles")
    val bgDim = mutableStateOf(55)
    val bgBlur = mutableStateOf(8)

    fun get(context: Context): VectorPrefs {
        if (!::sp.isInitialized) {
            sp = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            load()
        }
        return this
    }

    private fun load() {
        paletteName.value = sp.getString(K_PALETTE, "Cyan") ?: "Cyan"
        termBg.value = sp.getLong(K_TERM_BG, 0xFF05050A)
        termFontSize.value = sp.getInt(K_TERM_FONT_SIZE, 13)
        termFontFamily.value = sp.getString(K_TERM_FONT, "mono") ?: "mono"
        cursorStyle.value = sp.getString(K_CURSOR, "Block") ?: "Block"
        showPet.value = sp.getBoolean(K_SHOW_PET, true)
        terminalBell.value = sp.getBoolean(K_BELL, true)
        vibration.value = sp.getBoolean(K_VIBRATION, false)
        keepAwake.value = sp.getBoolean(K_KEEP_AWAKE, true)
        bootToTerminal.value = sp.getBoolean(K_BOOT_TO_TERM, false)
        confirmExit.value = sp.getBoolean(K_CONFIRM_EXIT, true)
        keyRepeat.value = sp.getBoolean(K_KEY_REPEAT, true)
        immersiveFullscreen.value = sp.getBoolean(K_IMMERSIVE, false)
        softBootOnCrash.value = sp.getBoolean(K_SOFT_BOOT, true)
        backgroundKind.value = sp.getString(K_BG_KIND, "particles") ?: "particles"
        bgDim.value = sp.getInt(K_BG_DIM, 55)
        bgBlur.value = sp.getInt(K_BG_BLUR, 8)
    }

    // ---- writers (persist + update observable) ----
    fun setPalette(name: String) { paletteName.value = name; sp.edit().putString(K_PALETTE, name).apply() }
    fun setTermBg(argb: Long) { termBg.value = argb; sp.edit().putLong(K_TERM_BG, argb).apply() }
    fun setTermFontSize(sp_: Int) { termFontSize.value = sp_; sp.edit().putInt(K_TERM_FONT_SIZE, sp_).apply() }
    fun setTermFontFamily(f: String) { termFontFamily.value = f; sp.edit().putString(K_TERM_FONT, f).apply() }
    fun setCursor(s: String) { cursorStyle.value = s; sp.edit().putString(K_CURSOR, s).apply() }
    fun setShowPet(b: Boolean) { showPet.value = b; sp.edit().putBoolean(K_SHOW_PET, b).apply() }
    fun setBell(b: Boolean) { terminalBell.value = b; sp.edit().putBoolean(K_BELL, b).apply() }
    fun setVibration(b: Boolean) { vibration.value = b; sp.edit().putBoolean(K_VIBRATION, b).apply() }
    fun setKeepAwake(b: Boolean) { keepAwake.value = b; sp.edit().putBoolean(K_KEEP_AWAKE, b).apply() }
    fun setBootToTerminal(b: Boolean) { bootToTerminal.value = b; sp.edit().putBoolean(K_BOOT_TO_TERM, b).apply() }
    fun setConfirmExit(b: Boolean) { confirmExit.value = b; sp.edit().putBoolean(K_CONFIRM_EXIT, b).apply() }
    fun setKeyRepeat(b: Boolean) { keyRepeat.value = b; sp.edit().putBoolean(K_KEY_REPEAT, b).apply() }
    fun setImmersive(b: Boolean) { immersiveFullscreen.value = b; sp.edit().putBoolean(K_IMMERSIVE, b).apply() }
    fun setSoftBoot(b: Boolean) { softBootOnCrash.value = b; sp.edit().putBoolean(K_SOFT_BOOT, b).apply() }
    fun setBackgroundKind(k: String) { backgroundKind.value = k; sp.edit().putString(K_BG_KIND, k).apply() }
    fun setBgDim(v: Int) { bgDim.value = v; sp.edit().putInt(K_BG_DIM, v).apply() }
    fun setBgBlur(v: Int) { bgBlur.value = v; sp.edit().putInt(K_BG_BLUR, v).apply() }

    /** Reset everything to defaults (Settings → Reset). */
    fun reset() {
        sp.edit().clear().apply()
        load()
    }

    private companion object {
        const val K_PALETTE = "palette"
        const val K_TERM_BG = "term_bg"
        const val K_TERM_FONT_SIZE = "term_font_size"
        const val K_TERM_FONT = "term_font"
        const val K_CURSOR = "cursor"
        const val K_SHOW_PET = "show_pet"
        const val K_BELL = "bell"
        const val K_VIBRATION = "vibration"
        const val K_KEEP_AWAKE = "keep_awake"
        const val K_BOOT_TO_TERM = "boot_to_term"
        const val K_CONFIRM_EXIT = "confirm_exit"
        const val K_KEY_REPEAT = "key_repeat"
        const val K_IMMERSIVE = "immersive"
        const val K_SOFT_BOOT = "soft_boot"
        const val K_BG_KIND = "bg_kind"
        const val K_BG_DIM = "bg_dim"
        const val K_BG_BLUR = "bg_blur"
    }
}

/** Helper: convert a Long ARGB to a Compose [Color]. */
fun Long.toColor(): Color = Color(this.toInt())
