package com.mahirex.app.glance

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Refreshes the glass widgets. It only exists while at least one glass widget is on a home screen. */
class GlassWidgetWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        GlassSmallWidget().updateAll(applicationContext)
        GlassMediumWidget().updateAll(applicationContext)
        GlassLargeWidget().updateAll(applicationContext)
        Result.success()
    } catch (e: Throwable) {
        Result.retry()
    }
}

object GlassWidgetScheduler {
    private const val NAME = "mahirex_glass_widgets"

    /** schedule when a glass widget exists, cancel when the last one is removed (15 min is WorkManager's minimum) */
    fun sync(ctx: Context) {
        val app = ctx.applicationContext
        val awm = AppWidgetManager.getInstance(app)
        val any = listOf(GlassSmallReceiver::class.java, GlassMediumReceiver::class.java, GlassLargeReceiver::class.java)
            .any { awm.getAppWidgetIds(ComponentName(app, it)).isNotEmpty() }
        val wm = WorkManager.getInstance(app)
        if (!any) {
            wm.cancelUniqueWork(NAME)
            return
        }
        val req = PeriodicWorkRequestBuilder<GlassWidgetWorker>(30, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
    }
}
