package com.mahirex.app.glass

import com.mahirex.app.Prefs

/**
 * Glass-only settings. They reuse the app's existing SharedPreferences (Prefs) - no new storage.
 * The day / night / system switch is NOT duplicated here: it is Prefs.nightMode() (already in Settings).
 */
object GlassPrefs {
    private const val K_DYNAMIC = "glass_dynamic"
    private const val K_BLUR = "glass_blur"

    /** Dynamic Color (Material You) for the Compose glass screens, Android 12+ only. Default: off. */
    fun dynamicColor(): Boolean = Prefs.getStr(K_DYNAMIC) == "1"

    fun setDynamicColor(on: Boolean) = Prefs.putStr(K_DYNAMIC, if (on) "1" else "0")

    /** 0 = auto (by device power), 1 = always full blur (still off in Battery Saver), 2 = never blur */
    fun blurMode(): Int = Prefs.getStr(K_BLUR)?.toIntOrNull()?.coerceIn(0, 2) ?: 0

    fun setBlurMode(mode: Int) = Prefs.putStr(K_BLUR, mode.coerceIn(0, 2).toString())
}
