package com.mahirex.app.glass

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** All glass colours for one theme (day or night). Built from the app's existing colour resources. */
@Immutable
class GlassTokens(
    val dark: Boolean,
    // page + aurora
    val background: Color,
    val glowA: Color,
    val glowB: Color,
    val glowC: Color,
    // glass layers
    val surface: Color,        // translucent fill used on top of a real blur
    val surfaceStrong: Color,  // more opaque fill used when blur is off / unsupported
    val surfaceSolid: Color,   // dialogs and sheets (they live in their own window, no blur behind)
    val blurTint: Color,       // tint handed to the blur
    val border: Color,
    val edgeHighlight: Color,  // lit rim (top-left)
    val edgeShade: Color,      // shaded rim (bottom-right)
    val shadow: Color,
    // content
    val textPrimary: Color,
    val textMuted: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val ok: Color,
    val warn: Color,
    val bad: Color
)

val LocalGlass = staticCompositionLocalOf<GlassTokens> { error("GlassTheme is missing") }
