package com.mahirex.app.glance

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import com.mahirex.app.R
import com.mahirex.app.glass.GlassBackground
import com.mahirex.app.glass.GlassButton
import com.mahirex.app.glass.GlassCard
import com.mahirex.app.glass.GlassTheme
import com.mahirex.app.glass.LocalGlass
import kotlinx.coroutines.launch

/** Shown when a glass widget is added: theme (system / day / night) and whether to show region info. */
class GlassWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        val widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setContent {
            GlassTheme {
                val t = LocalGlass.current
                val scope = rememberCoroutineScope()
                var mode by remember { mutableStateOf(0) }
                var region by remember { mutableStateOf(true) }
                Box(Modifier.fillMaxSize()) {
                    GlassBackground()
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                        GlassCard {
                            Text(stringResource(R.string.gw_cfg_title), color = t.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(12.dp))
                            Text(stringResource(R.string.gw_theme), color = t.textMuted, fontSize = 13.sp)
                            Spacer(Modifier.height(6.dp))
                            val names = listOf(R.string.set_system, R.string.set_light, R.string.set_dark)
                            for (i in 0..2) {
                                GlassButton(stringResource(names[i]), { mode = i }, Modifier.fillMaxWidth().padding(vertical = 3.dp), prominent = mode == i)
                            }
                            Spacer(Modifier.height(10.dp))
                            GlassButton(
                                stringResource(R.string.gw_show_region) + ": " + stringResource(if (region) R.string.pf_yes else R.string.pf_no),
                                { region = !region }, Modifier.fillMaxWidth(), prominent = false
                            )
                            Spacer(Modifier.height(14.dp))
                            GlassButton(stringResource(R.string.gw_save), {
                                scope.launch {
                                    try {
                                        val gid = GlanceAppWidgetManager(this@GlassWidgetConfigActivity).getGlanceIdBy(widgetId)
                                        updateAppWidgetState(this@GlassWidgetConfigActivity, gid) {
                                            it[GlassWidgetKeys.THEME] = mode
                                            it[GlassWidgetKeys.SHOW_REGION] = region
                                        }
                                        GlassSmallWidget().updateAll(this@GlassWidgetConfigActivity)
                                        GlassMediumWidget().updateAll(this@GlassWidgetConfigActivity)
                                        GlassLargeWidget().updateAll(this@GlassWidgetConfigActivity)
                                    } catch (e: Throwable) {
                                        // the widget is still added with its defaults
                                    }
                                    setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                                    finish()
                                }
                            }, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}
