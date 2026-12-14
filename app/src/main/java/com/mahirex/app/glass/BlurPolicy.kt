package com.mahirex.app.glass

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

enum class BlurLevel { OFF, LIGHT, FULL }

val LocalBlurLevel = staticCompositionLocalOf { BlurLevel.OFF }

/** Decides how much real blur is allowed right now. Below Android 12 there is never any blur. */
object BlurPolicy {
    /** RenderEffect (used by Haze) exists from Android 12 (API 31). */
    fun deviceSupportsBlur(): Boolean = Build.VERSION.SDK_INT >= 31

    fun isPowerSave(ctx: Context): Boolean =
        (ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true

    /** "Remove animations" in system settings sets the animator scale to 0 */
    fun animationsOff(ctx: Context): Boolean = try {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    } catch (e: Throwable) {
        false
    }

    fun decide(ctx: Context): BlurLevel {
        if (!deviceSupportsBlur()) return BlurLevel.OFF
        val mode = GlassPrefs.blurMode()
        if (mode == 2) return BlurLevel.OFF
        if (isPowerSave(ctx) || animationsOff(ctx)) return BlurLevel.OFF
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return BlurLevel.LIGHT
        if (am.isLowRamDevice) return BlurLevel.OFF
        if (mode == 1) return BlurLevel.FULL
        // auto: pick by the device's total RAM (a simple, honest proxy for GPU / memory headroom)
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val gb = mi.totalMem / 1_000_000_000.0
        return when {
            gb >= 5.5 -> BlurLevel.FULL
            gb >= 3.0 -> BlurLevel.LIGHT
            else -> BlurLevel.OFF
        }
    }
}

/** Current blur level; re-evaluated when Battery Saver or the system animation scale changes (no polling). */
@Composable
fun rememberBlurLevel(): State<BlurLevel> {
    val ctx = LocalContext.current
    val state = remember { mutableStateOf(BlurPolicy.decide(ctx)) }
    DisposableEffect(ctx) {
        val refresh = { state.value = BlurPolicy.decide(ctx) }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) = refresh()
        }
        ContextCompat.registerReceiver(
            ctx, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        ctx.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer
        )
        refresh()
        onDispose {
            try {
                ctx.unregisterReceiver(receiver)
            } catch (e: Throwable) {
                // already unregistered
            }
            ctx.contentResolver.unregisterContentObserver(observer)
        }
    }
    return state
}
