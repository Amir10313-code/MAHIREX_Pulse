package com.mahirex.app.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

/**
 * The ONLY file that touches the Haze library (0.7.x API: haze / hazeChild).
 * If you move to another Haze version, this is the single place to adapt.
 */
@Stable
class GlassBackdrop internal constructor(internal val state: HazeState)

@Composable
fun rememberGlassBackdrop(): GlassBackdrop = remember { GlassBackdrop(HazeState()) }

/** Marks the content that glass surfaces blur (put it behind the glass, as a sibling - not a parent). */
fun Modifier.glassSource(backdrop: GlassBackdrop, level: BlurLevel): Modifier =
    if (level == BlurLevel.OFF) this else this.haze(state = backdrop.state)

/** Real backdrop blur for one glass surface. Does nothing when the level is OFF (the caller draws the fallback). */
fun Modifier.glassBlur(backdrop: GlassBackdrop, level: BlurLevel, shape: Shape, tint: Color): Modifier {
    if (level == BlurLevel.OFF) return this
    val radius = if (level == BlurLevel.FULL) 24.dp else 12.dp
    return this.hazeChild(
        state = backdrop.state,
        shape = shape,
        style = HazeStyle(tint = tint, blurRadius = radius, noiseFactor = 0.04f)
    )
}
