package com.mahirex.app.region

import android.app.UiModeManager
import android.content.ComponentCallbacks2
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.telephony.TelephonyManager
import android.text.TextUtils
import android.text.format.DateFormat
import android.view.Display
import android.view.RoundedCorner
import android.view.View
import android.view.WindowManager
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.mahirex.app.R
import com.mahirex.app.glass.BlurPolicy
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Immutable
class ProfileRow(val label: String, val value: String)

@Immutable
class ProfileSection(val id: String, val title: String, val rows: List<ProfileRow>)

/** Real values read from the OS. Nothing is estimated; what cannot be read is shown as "not available". */
object ProfileBuilder {

    private fun hex(c: Color): String = String.format(Locale.US, "#%06X", 0xFFFFFF and c.toArgb())

    private fun country(ctx: Context, iso: String?): String {
        val v = iso?.trim().orEmpty()
        if (v.isEmpty()) return ctx.getString(R.string.pf_na)
        val up = v.uppercase(Locale.US)
        val name = try {
            Locale("", up).getDisplayCountry(ctx.resources.configuration.locales.get(0))
        } catch (e: Throwable) {
            ""
        }
        return if (name.isNotBlank() && name != up) "$up - $name" else up
    }

    private fun yn(ctx: Context, b: Boolean) = ctx.getString(if (b) R.string.pf_yes else R.string.pf_no)

    /** The three things people mix up, kept apart: system language region, SIM country, software region (CSC). */
    fun summary(ctx: Context, region: SoftwareRegion?): List<ProfileRow> {
        val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val sim = try { tm?.simCountryIso } catch (e: Throwable) { null }
        val b = region?.best
        return listOf(
            ProfileRow(ctx.getString(R.string.pf_sys_country), country(ctx, Locale.getDefault().country)),
            ProfileRow(ctx.getString(R.string.pf_sim_country), country(ctx, sim)),
            ProfileRow(ctx.getString(R.string.pf_sec_csc), when {
                region == null -> ctx.getString(R.string.pf_loading)
                b == null -> ctx.getString(R.string.pf_csc_none)
                else -> (b.inferred ?: "") + " (" + conf(ctx, b.confidence) + ")" + (if (b.uncertain) " [uncertain]" else "")
            })
        )
    }

    fun build(ctx: Context, view: View?, region: SoftwareRegion?): List<ProfileSection> =
        listOf(regionLanguage(ctx), display(ctx, view), software(ctx, region))

    // ------------------------------------------------------------------ region + language
    private fun regionLanguage(ctx: Context): ProfileSection {
        val rows = ArrayList<ProfileRow>()
        fun add(res: Int, v: String) = rows.add(ProfileRow(ctx.getString(res), v))
        val locales = ctx.resources.configuration.locales
        val tags = (0 until locales.size()).joinToString("\n") { locales.get(it).toLanguageTag() }
        add(R.string.pf_locales, tags.ifBlank { ctx.getString(R.string.pf_na) })
        add(R.string.pf_sys_country, country(ctx, Locale.getDefault().country))
        val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        add(R.string.pf_sim_country, country(ctx, try { tm?.simCountryIso } catch (e: Throwable) { null }))
        add(R.string.pf_net_country, country(ctx, try { tm?.networkCountryIso } catch (e: Throwable) { null }))
        val tz = TimeZone.getDefault()
        val offMin = tz.getOffset(System.currentTimeMillis()) / 60000
        add(R.string.pf_tz, String.format(Locale.US, "%s (UTC%+d:%02d)", tz.id, offMin / 60, Math.abs(offMin % 60)))
        // calendar type for the current locale (ICU, API 24+): gregorian / persian / islamic ...
        add(R.string.pf_calendar, try { android.icu.util.Calendar.getInstance().type } catch (e: Throwable) { ctx.getString(R.string.pf_na) })
        add(R.string.pf_first_day, try {
            java.text.DateFormatSymbols.getInstance().weekdays[Calendar.getInstance().firstDayOfWeek]
        } catch (e: Throwable) { ctx.getString(R.string.pf_na) })
        add(R.string.pf_hour_fmt, ctx.getString(if (DateFormat.is24HourFormat(ctx)) R.string.pf_h24 else R.string.pf_h12))
        add(R.string.pf_measure, try {
            android.icu.util.LocaleData.getMeasurementSystem(android.icu.util.ULocale.forLocale(Locale.getDefault())).toString()
        } catch (e: Throwable) { ctx.getString(R.string.pf_na) })
        val rtl = TextUtils.getLayoutDirectionFromLocale(Locale.getDefault()) == View.LAYOUT_DIRECTION_RTL
        add(R.string.pf_dir, if (rtl) "RTL" else "LTR")
        return ProfileSection("region", ctx.getString(R.string.pf_sec_region), rows)
    }

    // ------------------------------------------------------------------ display + appearance
    private fun display(ctx: Context, view: View?): ProfileSection {
        val rows = ArrayList<ProfileRow>()
        fun add(res: Int, v: String) = rows.add(ProfileRow(ctx.getString(res), v))
        val res = ctx.resources
        val cfg = res.configuration
        val dm = res.displayMetrics
        add(R.string.pf_size_dp, "${cfg.screenWidthDp} x ${cfg.screenHeightDp}")
        add(R.string.pf_size_px, "${dm.widthPixels} x ${dm.heightPixels}")
        add(R.string.pf_dpi, dm.densityDpi.toString())
        add(R.string.pf_density, String.format(Locale.US, "%.2f", dm.density))
        add(R.string.pf_font_scale, String.format(Locale.US, "%.2f", cfg.fontScale))
        add(R.string.pf_orient, ctx.getString(if (cfg.orientation == Configuration.ORIENTATION_LANDSCAPE) R.string.pf_landscape else R.string.pf_portrait))
        add(R.string.pf_wsc, windowSizeClass(cfg.screenWidthDp, cfg.screenHeightDp))

        val display: Display? = try {
            if (Build.VERSION.SDK_INT >= 30) ctx.display else (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay
        } catch (e: Throwable) {
            null
        }
        add(R.string.pf_refresh, display?.let { String.format(Locale.US, "%.0f Hz", it.refreshRate) } ?: ctx.getString(R.string.pf_na))
        add(R.string.pf_hdr, if (Build.VERSION.SDK_INT >= 26 && display != null) yn(ctx, display.isHdr) else ctx.getString(R.string.pf_na))

        if (Build.VERSION.SDK_INT >= 31 && display != null) {
            val pos = intArrayOf(RoundedCorner.POSITION_TOP_LEFT, RoundedCorner.POSITION_TOP_RIGHT, RoundedCorner.POSITION_BOTTOM_RIGHT, RoundedCorner.POSITION_BOTTOM_LEFT)
            val r = pos.map { display.getRoundedCorner(it)?.radius ?: 0 }
            add(R.string.pf_corners, if (r.all { it == 0 }) ctx.getString(R.string.pf_no) else r.joinToString(" / "))
        } else add(R.string.pf_corners, ctx.getString(R.string.pf_unsupported))

        val ins = view?.rootWindowInsets
        if (Build.VERSION.SDK_INT >= 28 && ins != null) {
            val cut = ins.displayCutout
            add(R.string.pf_cutout, if (cut == null) ctx.getString(R.string.pf_no)
            else "T${cut.safeInsetTop} B${cut.safeInsetBottom} L${cut.safeInsetLeft} R${cut.safeInsetRight}")
        } else add(R.string.pf_cutout, ctx.getString(R.string.pf_na))
        if (ins != null) {
            @Suppress("DEPRECATION")
            add(R.string.pf_insets, "T${ins.systemWindowInsetTop} B${ins.systemWindowInsetBottom} L${ins.systemWindowInsetLeft} R${ins.systemWindowInsetRight}")
        } else add(R.string.pf_insets, ctx.getString(R.string.pf_na))

        // [uncertain] "navigation_mode" is a system setting key that is not part of the public SDK
        val nav = if (Build.VERSION.SDK_INT >= 29) try {
            when (Settings.Secure.getInt(ctx.contentResolver, "navigation_mode")) {
                0 -> ctx.getString(R.string.pf_nav_3)
                1 -> ctx.getString(R.string.pf_nav_2)
                2 -> ctx.getString(R.string.pf_nav_gesture)
                else -> ctx.getString(R.string.pf_na)
            }
        } catch (e: Throwable) { ctx.getString(R.string.pf_na) } else ctx.getString(R.string.pf_unsupported)
        add(R.string.pf_nav_mode, nav)

        val night = (cfg.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        add(R.string.pf_theme, ctx.getString(if (night) R.string.pf_night else R.string.pf_day))
        add(R.string.pf_contrast, if (Build.VERSION.SDK_INT >= 34) try {
            String.format(Locale.US, "%.2f", (ctx.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager).contrast)
        } catch (e: Throwable) { ctx.getString(R.string.pf_na) } else ctx.getString(R.string.pf_unsupported))
        add(R.string.pf_battery_saver, yn(ctx, BlurPolicy.isPowerSave(ctx)))

        if (Build.VERSION.SDK_INT >= 31) {
            try {
                val s = if (night) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
                add(R.string.pf_dyn_palette, "primary ${hex(s.primary)}\nsecondary ${hex(s.secondary)}\ntertiary ${hex(s.tertiary)}\nsurface ${hex(s.surface)}\nbackground ${hex(s.background)}")
            } catch (e: Throwable) {
                add(R.string.pf_dyn_palette, ctx.getString(R.string.pf_na))
            }
        } else add(R.string.pf_dyn_palette, ctx.getString(R.string.pf_unsupported))

        add(R.string.pf_blur_device, yn(ctx, BlurPolicy.deviceSupportsBlur()))
        add(R.string.pf_blur_now, BlurPolicy.decide(ctx).name)
        add(R.string.pf_blur_window, if (Build.VERSION.SDK_INT >= 31) try {
            yn(ctx, (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).isCrossWindowBlurEnabled)
        } catch (e: Throwable) { ctx.getString(R.string.pf_na) } else ctx.getString(R.string.pf_unsupported))
        return ProfileSection("display", ctx.getString(R.string.pf_sec_display), rows)
    }

    /** official Material window size classes: width < 600 / < 840, height < 480 / < 900 (dp) */
    fun windowSizeClass(wDp: Int, hDp: Int): String {
        val w = if (wDp < 600) "Compact" else if (wDp < 840) "Medium" else "Expanded"
        val h = if (hDp < 480) "Compact" else if (hDp < 900) "Medium" else "Expanded"
        return "$w x $h"
    }

    // ------------------------------------------------------------------ software region (CSC)
    private fun software(ctx: Context, region: SoftwareRegion?): ProfileSection {
        val rows = ArrayList<ProfileRow>()
        if (region == null) {
            rows.add(ProfileRow(ctx.getString(R.string.pf_csc_best), ctx.getString(R.string.pf_loading)))
        } else {
            rows.add(ProfileRow(ctx.getString(R.string.pf_csc_brand), region.family))
            val b = region.best
            rows.add(ProfileRow(ctx.getString(R.string.pf_csc_best), if (b == null) ctx.getString(R.string.pf_csc_none) else describe(ctx, b)))
            for (e in region.entries) {
                rows.add(ProfileRow(e.prop, ctx.getString(R.string.pf_csc_raw) + ": " + e.raw + "\n" + ctx.getString(R.string.pf_csc_source) + ": " + e.source +
                    (e.inferred?.let { "\n" + ctx.getString(R.string.pf_csc_region) + ": " + it + " (" + conf(ctx, e.confidence) + ")" + (if (e.uncertain) " [uncertain]" else "") } ?: "")))
            }
        }
        rows.add(ProfileRow("", ctx.getString(R.string.pf_csc_note)))
        return ProfileSection("csc", ctx.getString(R.string.pf_sec_csc), rows)
    }

    fun describe(ctx: Context, e: RegionEntry): String =
        (e.inferred ?: "") + " - " + conf(ctx, e.confidence) + (if (e.uncertain) " [uncertain]" else "") + "\n" + e.prop + " = " + e.raw + " (" + e.source + ")"

    private fun conf(ctx: Context, c: Confidence) = ctx.getString(when (c) {
        Confidence.HIGH -> R.string.pf_conf_high
        Confidence.MEDIUM -> R.string.pf_conf_med
        Confidence.LOW -> R.string.pf_conf_low
    })

    fun toText(sections: List<ProfileSection>): String = buildString {
        for (s in sections) {
            append("== ").append(s.title).append(" ==\n")
            for (r in s.rows) {
                if (r.label.isEmpty()) append(r.value).append('\n') else append(r.label).append(": ").append(r.value.replace("\n", " | ")).append('\n')
            }
            append('\n')
        }
    }.trim()
}

/** Emits when something this page shows may have changed. Event driven - there is no polling. */
object ProfileEvents {
    fun changes(ctx: Context): Flow<Unit> = callbackFlow {
        val app = ctx.applicationContext
        fun ping() { trySend(Unit) }

        val callbacks = object : ComponentCallbacks2 {
            override fun onConfigurationChanged(newConfig: Configuration) = ping()
            override fun onLowMemory() {}
            override fun onTrimMemory(level: Int) {}
        }
        app.registerComponentCallbacks(callbacks)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) = ping()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_LOCALE_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        ContextCompat.registerReceiver(app, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        val dm = app.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val dl = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = ping()
            override fun onDisplayRemoved(displayId: Int) = ping()
            override fun onDisplayChanged(displayId: Int) = ping()
        }
        dm.registerDisplayListener(dl, Handler(Looper.getMainLooper()))

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = ping()
        }
        app.contentResolver.registerContentObserver(Settings.System.getUriFor(Settings.System.TIME_12_24), false, observer)

        ping()
        awaitClose {
            app.unregisterComponentCallbacks(callbacks)
            try {
                app.unregisterReceiver(receiver)
            } catch (e: Throwable) {
                // already gone
            }
            dm.unregisterDisplayListener(dl)
            app.contentResolver.unregisterContentObserver(observer)
        }
    }.conflate()
}
