package com.mahirex.app.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/**
 * Core glass look: shadow, (optional) real blur, fill, lit rim.
 * - backdrop != null and blur allowed -> real blur + light fill
 * - otherwise                         -> semi-transparent gradient + border + highlight (no blur cost)
 */
@Composable
internal fun Modifier.glassSurface(shape: Shape, backdrop: GlassBackdrop?, solid: Boolean = false): Modifier {
    val t = LocalGlass.current
    val level = LocalBlurLevel.current
    val blurred = backdrop != null && level != BlurLevel.OFF && !solid
    val fill = when {
        solid -> Brush.verticalGradient(listOf(t.surfaceSolid, t.surfaceSolid))
        blurred -> Brush.verticalGradient(listOf(t.surface, t.surface.copy(alpha = t.surface.alpha * 0.7f)))
        else -> Brush.verticalGradient(listOf(t.surfaceStrong, t.surfaceStrong.copy(alpha = t.surfaceStrong.alpha * 0.9f)))
    }
    val rim = Brush.linearGradient(listOf(t.edgeHighlight, t.border, t.edgeShade))
    var m = this.shadow(elevation = if (t.dark) 10.dp else 8.dp, shape = shape, clip = false, ambientColor = t.shadow, spotColor = t.shadow)
    if (blurred && backdrop != null) m = m.glassBlur(backdrop, level, shape, t.blurTint)
    return m.background(fill, shape).border(1.dp, rim, shape).clip(shape)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    backdrop: GlassBackdrop? = null,
    shape: Shape = RoundedCornerShape(22.dp),
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .glassSurface(shape, backdrop)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    backdrop: GlassBackdrop? = null,
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val t = LocalGlass.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp), backdrop)
            .height(56.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (navigation != null) {
            navigation()
            Spacer(Modifier.width(8.dp))
        }
        Text(title, color = t.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
fun GlassBottomBar(
    modifier: Modifier = Modifier,
    backdrop: GlassBackdrop? = null,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), backdrop)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prominent: Boolean = true,
    enabled: Boolean = true,
    backdrop: GlassBackdrop? = null
) {
    val t = LocalGlass.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)
    val base = if (prominent) {
        modifier.clip(shape).background(Brush.horizontalGradient(listOf(t.accent, t.accent2)), shape)
            .border(BorderStroke(1.dp, t.edgeHighlight.copy(alpha = 0.5f)), shape)
    } else {
        modifier.glassSurface(shape, backdrop)
    }
    Row(
        modifier = base
            .defaultMinSize(minHeight = 48.dp) // touch target
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val c = if (prominent) t.onAccent else t.accent
        Text(text, color = if (enabled) c else c.copy(alpha = 0.45f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

/** Dialogs are separate windows: nothing of the page is behind them to blur, so they use the solid glass look. */
@Composable
fun GlassDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String? = null
) {
    val t = LocalGlass.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.glassSurface(RoundedCornerShape(28.dp), null, solid = true).padding(20.dp)
        ) {
            Text(title, color = t.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(text, color = t.textMuted, fontSize = 14.sp)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (dismissText != null) {
                    GlassButton(dismissText, onDismiss, Modifier.weight(1f), prominent = false)
                }
                GlassButton(confirmText, onConfirm, Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val t = LocalGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = t.surfaceSolid,
        contentColor = t.textPrimary,
        scrimColor = Color.Black.copy(alpha = 0.40f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = t.textMuted.copy(alpha = 0.6f)) },
        content = content
    )
}
