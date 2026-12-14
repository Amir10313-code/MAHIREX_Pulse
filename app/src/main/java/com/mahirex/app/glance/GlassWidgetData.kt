package com.mahirex.app.glance

import android.content.Context
import android.os.Build
import com.mahirex.app.Dev
import com.mahirex.app.HealthScore
import com.mahirex.app.region.RegionReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Real values for the widgets (same sources as the app screens). Nothing here is estimated. */
class GlassSnapshot(
    val batteryPct: Int,
    val charging: Boolean,
    val ramFreePct: Int,
    val storageFreePct: Int,
    val health: Int,
    val model: String,
    val androidVer: String,
    val sysCountry: String,
    val simCountry: String,
    val csc: String
)

object GlassSnapshotReader {
    // the software region does not change while the process lives: read it once
    private val cscText: String by lazy {
        try {
            RegionReader.read().best?.inferred ?: "-"
        } catch (e: Throwable) {
            "-"
        }
    }

    suspend fun read(ctx: Context): GlassSnapshot = withContext(Dispatchers.IO) {
        val bat = try { Dev.battery(ctx) } catch (e: Throwable) { null }
        val mi = try { Dev.ram(ctx) } catch (e: Throwable) { null }
        val st = try { Dev.storage(ctx) } catch (e: Throwable) { null }
        val health = try { HealthScore.compute(ctx).score } catch (e: Throwable) { 0 }
        val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as? android.telephony.TelephonyManager
        GlassSnapshot(
            batteryPct = bat?.pct ?: 0,
            charging = bat?.charging == true,
            ramFreePct = if (mi != null && mi.totalMem > 0) (mi.availMem * 100 / mi.totalMem).toInt() else 0,
            storageFreePct = st?.freePct?.toInt() ?: 0,
            health = health,
            model = Build.MODEL ?: "",
            androidVer = "Android " + Build.VERSION.RELEASE,
            sysCountry = Locale.getDefault().country.ifBlank { "-" },
            simCountry = (try { tm?.simCountryIso } catch (e: Throwable) { null })?.uppercase(Locale.US)?.ifBlank { null } ?: "-",
            csc = cscText
        )
    }
}
