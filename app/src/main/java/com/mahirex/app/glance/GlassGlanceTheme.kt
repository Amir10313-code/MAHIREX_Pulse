package com.mahirex.app.glance

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.material3.ColorProviders

/** Per-widget settings, saved in the widget's own Glance state (set in GlassWidgetConfigActivity). */
object GlassWidgetKeys {
    /** 0 = follow system, 1 = day, 2 = night */
    val THEME = intPreferencesKey("gw_theme")
    val SHOW_REGION = booleanPreferencesKey("gw_region")
}

/** Day and night colours taken from the app's own palette (see res/values/colors.xml and values-night). */
object GlassGlanceColors {
    private val light = lightColorScheme(
        primary = Color(0xFF2563EB), onPrimary = Color.White, secondary = Color(0xFF9333EA),
        background = Color(0xFFF3F2FF), onBackground = Color(0xFF12183A),
        surface = Color.White, onSurface = Color(0xFF12183A), onSurfaceVariant = Color(0xFF5B6591),
        secondaryContainer = Color(0x332563EB)
    )
    private val dark = darkColorScheme(
        primary = Color(0xFF3FA9FF), onPrimary = Color(0xFF05091A), secondary = Color(0xFFB45CFF),
        background = Color(0xFF03050F), onBackground = Color(0xFFEEF2FF),
        surface = Color(0xFF0C1230), onSurface = Color(0xFFEEF2FF), onSurfaceVariant = Color(0xFF93A0CC),
        secondaryContainer = Color(0x333FA9FF)
    )

    /** forcing day or night = giving both slots the same scheme */
    fun providers(mode: Int) = when (mode) {
        1 -> ColorProviders(light = light, dark = light)
        2 -> ColorProviders(light = dark, dark = dark)
        else -> ColorProviders(light = light, dark = dark)
    }
}
