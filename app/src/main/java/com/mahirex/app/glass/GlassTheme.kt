package com.mahirex.app.glass

import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.LayoutDirection
import com.mahirex.app.R

/**
 * Glass theme for the Compose screens. It EXTENDS the existing theme instead of replacing it:
 *  - colours come from the app's own @color resources (day / night variants already exist),
 *  - day / night follows the app's current setting (Settings > Appearance, AppCompatDelegate),
 *  - direction follows the language really shown (same rule as Ui.rtl),
 *  - Dynamic Color is optional (Android 12+, off by default).
 */
@Composable
fun GlassTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val dark = (cfg.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val dynamic = GlassPrefs.dynamicColor() && Build.VERSION.SDK_INT >= 31
    val dynScheme: ColorScheme? = if (dynamic) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else null

    val bg = colorResource(R.color.bg)
    val g1 = colorResource(R.color.glow1)
    val g2 = colorResource(R.color.glow2)
    val g3 = colorResource(R.color.glow3)
    val text = colorResource(R.color.text_primary)
    val muted = colorResource(R.color.text_muted)
    val accent = colorResource(R.color.accent)
    val accent2 = colorResource(R.color.accent2)
    val onAccent = colorResource(R.color.on_accent)
    val ok = colorResource(R.color.ok)
    val warn = colorResource(R.color.warn)
    val bad = colorResource(R.color.bad)

    val tokens = remember(dark, dynScheme, bg, accent) {
        val a = dynScheme?.primary ?: accent
        val a2 = dynScheme?.tertiary ?: accent2
        val onA = dynScheme?.onPrimary ?: onAccent
        if (dark) {
            GlassTokens(
                dark = true, background = bg,
                glowA = dynScheme?.primaryContainer ?: g1, glowB = dynScheme?.secondaryContainer ?: g2, glowC = dynScheme?.tertiaryContainer ?: g3,
                surface = Color(0xFF9FB4FF).copy(alpha = 0.10f),
                surfaceStrong = Color(0xFF0C1230).copy(alpha = 0.88f),
                surfaceSolid = Color(0xFF0C1230),
                blurTint = Color(0xFF0C1230).copy(alpha = 0.40f),
                border = Color.White.copy(alpha = 0.16f),
                edgeHighlight = Color.White.copy(alpha = 0.38f),
                edgeShade = Color.Black.copy(alpha = 0.35f),
                shadow = Color.Black.copy(alpha = 0.55f),
                textPrimary = text, textMuted = muted, accent = a, accent2 = a2, onAccent = onA, ok = ok, warn = warn, bad = bad
            )
        } else {
            GlassTokens(
                dark = false, background = bg,
                glowA = dynScheme?.primaryContainer ?: g1, glowB = dynScheme?.secondaryContainer ?: g2, glowC = dynScheme?.tertiaryContainer ?: g3,
                surface = Color.White.copy(alpha = 0.50f),
                surfaceStrong = Color.White.copy(alpha = 0.86f),
                surfaceSolid = Color(0xFFF8F7FF),
                blurTint = Color.White.copy(alpha = 0.42f),
                border = Color.White.copy(alpha = 0.70f),
                edgeHighlight = Color.White.copy(alpha = 0.95f),
                edgeShade = a.copy(alpha = 0.20f),
                shadow = a.copy(alpha = 0.30f),
                textPrimary = text, textMuted = muted, accent = a, accent2 = a2, onAccent = onA, ok = ok, warn = warn, bad = bad
            )
        }
    }

    val scheme = dynScheme ?: if (dark) {
        darkColorScheme(primary = accent, onPrimary = onAccent, secondary = accent2, background = bg, surface = tokens.surfaceSolid, onSurface = text, onBackground = text, error = bad)
    } else {
        lightColorScheme(primary = accent, onPrimary = onAccent, secondary = accent2, background = bg, surface = tokens.surfaceSolid, onSurface = text, onBackground = text, error = bad)
    }

    val rtl = ctx.getString(R.string.lang_code).let { it == "fa" || it == "ar" || it == "ur" }
    val level = rememberBlurLevel()

    CompositionLocalProvider(
        LocalGlass provides tokens,
        LocalBlurLevel provides level.value,
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/**
 * Soft static aurora (no animation = no running cost). Put the blur source on this: glass drawn above it
 * blurs these colours. Pass a modifier from glassSource(...) to turn it into the blur source.
 */
@Composable
fun GlassBackground(modifier: Modifier = Modifier) {
    val t = LocalGlass.current
    val a = if (t.dark) 0.45f else 0.55f
    Box(modifier.fillMaxSize().background(t.background)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun blob(c: Color, cx: Float, cy: Float, r: Float) = drawCircle(
                brush = Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), center = Offset(cx, cy), radius = r),
                radius = r, center = Offset(cx, cy)
            )
            blob(t.glowA, w * 0.05f, h * 0.05f, w * 0.85f)
            blob(t.glowB, w * 0.95f, h * 0.40f, w * 0.80f)
            blob(t.glowC, w * 0.25f, h * 0.95f, w * 0.85f)
        }
    }
}
