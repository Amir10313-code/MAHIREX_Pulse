package com.mahirex.app.glance

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.mahirex.app.HomeWidgets
import com.mahirex.app.MainActivity
import com.mahirex.app.R

/*
 * Glass widgets (Jetpack Glance).
 * HONEST LIMIT: a home-screen widget is drawn by the launcher process, so real backdrop blur is impossible.
 * The glass look is simulated: semi-transparent gradient, system corner radius, 1dp rim and a soft sheen
 * (see res/drawable/glass_widget_bg*.xml). What is behind the widget is NOT blurred.
 */

enum class GlassSize { SMALL, MEDIUM, LARGE }

abstract class BaseGlassWidget(private val size: GlassSize) : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = GlassSnapshotReader.read(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val mode = prefs[GlassWidgetKeys.THEME] ?: 0
            val showRegion = prefs[GlassWidgetKeys.SHOW_REGION] ?: true
            GlanceTheme(colors = GlassGlanceColors.providers(mode)) {
                Root(mode) {
                    when (size) {
                        GlassSize.SMALL -> SmallContent(snap)
                        GlassSize.MEDIUM -> MediumContent(snap)
                        GlassSize.LARGE -> LargeContent(snap, showRegion)
                    }
                }
            }
        }
    }
}

class GlassSmallWidget : BaseGlassWidget(GlassSize.SMALL)

class GlassMediumWidget : BaseGlassWidget(GlassSize.MEDIUM)

class GlassLargeWidget : BaseGlassWidget(GlassSize.LARGE)

// receivers (the manifest points at these); WorkManager scheduling follows the widgets' presence
abstract class GlassReceiver : GlanceAppWidgetReceiver() {
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        GlassWidgetScheduler.sync(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        GlassWidgetScheduler.sync(context)
    }
}

class GlassSmallReceiver : GlassReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GlassSmallWidget()
}

class GlassMediumReceiver : GlassReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GlassMediumWidget()
}

class GlassLargeReceiver : GlassReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GlassLargeWidget()
}

// ------------------------------------------------------------------ UI
@Composable
private fun Root(mode: Int, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    // tapping a widget opens the Phone profile page (same "open a page" intent the app already uses)
    val open = Intent(ctx, MainActivity::class.java).apply {
        action = HomeWidgets.ACTION_OPEN
        putExtra(HomeWidgets.EXTRA_DEST, "profile")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    val bg = when (mode) {
        1 -> R.drawable.glass_widget_bg_day
        2 -> R.drawable.glass_widget_bg_night
        else -> R.drawable.glass_widget_bg // follows the system day / night through resource qualifiers
    }
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(bg))
            .cornerRadius(R.dimen.gw_radius)
            .clickable(actionStartActivity(open))
            .padding(14.dp)
    ) { content() }
}

@Composable
private fun style(size: Int, bold: Boolean = false, muted: Boolean = false) = TextStyle(
    color = if (muted) GlanceTheme.colors.onSurfaceVariant else GlanceTheme.colors.onSurface,
    fontSize = size.sp,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
)

@Composable
private fun Bar(label: String, pct: Int) {
    Column(GlanceModifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(GlanceModifier.fillMaxWidth()) {
            Text(label, style = style(12, muted = true), modifier = GlanceModifier.defaultWeight())
            Text("$pct%", style = style(12, bold = true))
        }
        Spacer(GlanceModifier.height(3.dp))
        LinearProgressIndicator(progress = pct.coerceIn(0, 100) / 100f, modifier = GlanceModifier.fillMaxWidth().height(6.dp))
    }
}

@Composable
private fun SmallContent(s: GlassSnapshot) {
    val ctx = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("${s.batteryPct}%", style = style(30, bold = true))
        Text(ctx.getString(if (s.charging) R.string.gw_charging else R.string.gw_battery), style = style(12, muted = true))
        Spacer(GlanceModifier.height(8.dp))
        LinearProgressIndicator(progress = s.batteryPct.coerceIn(0, 100) / 100f, modifier = GlanceModifier.fillMaxWidth().height(6.dp))
    }
}

@Composable
private fun MediumContent(s: GlassSnapshot) {
    val ctx = LocalContext.current
    Column(GlanceModifier.fillMaxSize()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(ctx.getString(R.string.gw_health), style = style(14, bold = true), modifier = GlanceModifier.defaultWeight())
            Text("${s.health}", style = style(22, bold = true))
        }
        Bar(ctx.getString(R.string.gw_battery), s.batteryPct)
        Bar(ctx.getString(R.string.gw_ram), s.ramFreePct)
        Bar(ctx.getString(R.string.gw_storage), s.storageFreePct)
    }
}

@Composable
private fun LargeContent(s: GlassSnapshot, showRegion: Boolean) {
    val ctx = LocalContext.current
    Column(GlanceModifier.fillMaxSize()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                Text(s.model, style = style(15, bold = true), maxLines = 1)
                Text(s.androidVer, style = style(12, muted = true))
            }
            Text("${s.health}", style = style(28, bold = true))
        }
        Bar(ctx.getString(R.string.gw_battery), s.batteryPct)
        Bar(ctx.getString(R.string.gw_ram), s.ramFreePct)
        Bar(ctx.getString(R.string.gw_storage), s.storageFreePct)
        if (showRegion) {
            Spacer(GlanceModifier.height(12.dp))
            Text(ctx.getString(R.string.pf_sec_region), style = style(13, bold = true))
            Spacer(GlanceModifier.height(4.dp))
            Line(ctx.getString(R.string.pf_sys_country), s.sysCountry)
            Line(ctx.getString(R.string.pf_sim_country), s.simCountry)
            Line(ctx.getString(R.string.pf_sec_csc), s.csc)
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(GlanceModifier.fillMaxWidth().padding(top = 3.dp)) {
        Text(label, style = style(12, muted = true), modifier = GlanceModifier.defaultWeight(), maxLines = 1)
        Text(value, style = style(12, bold = true), maxLines = 1)
    }
}
