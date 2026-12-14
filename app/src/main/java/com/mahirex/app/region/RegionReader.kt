package com.mahirex.app.region

import android.os.Build
import java.util.Locale

enum class Confidence { HIGH, MEDIUM, LOW }

/** One property that was read. inferred == null means: the raw value is shown but no region is claimed from it. */
class RegionEntry(
    val brand: String,
    val prop: String,
    val raw: String,
    val source: String,
    val inferred: String?,
    val confidence: Confidence,
    val uncertain: Boolean
)

class SoftwareRegion(val family: String, val entries: List<RegionEntry>) {
    /** strongest entry that really names a region; null = "cannot be identified" */
    val best: RegionEntry? = entries
        .filter { it.inferred != null }
        .minWithOrNull(compareBy<RegionEntry> { it.confidence.ordinal }.thenBy { if (it.uncertain) 1 else 0 })
}

/**
 * Reads the software region (CSC / sales code / region mark) from system properties, best effort.
 * Order: SystemProperties via reflection first, then the "getprop" command. Everything is in try/catch.
 *
 * Limits (be honest): since Android 9 reflection on hidden APIs is restricted [uncertain per device/version],
 * and vendor properties can be blocked by SELinux for normal apps. A blocked or empty property simply gives no entry.
 * Blocking call: run it off the main thread.
 */
object RegionReader {
    private const val SRC_REFLECT = "SystemProperties"
    private const val SRC_GETPROP = "getprop"

    private val getter by lazy {
        try {
            Class.forName("android.os.SystemProperties").getMethod("get", String::class.java, String::class.java)
        } catch (e: Throwable) {
            null
        }
    }

    private fun viaReflection(key: String): String? = try {
        (getter?.invoke(null, key, "") as? String)?.trim()?.takeIf { it.isNotEmpty() }
    } catch (e: Throwable) {
        null
    }

    private fun viaGetprop(key: String): String? = try {
        val p = Runtime.getRuntime().exec(arrayOf("getprop", key))
        val v = p.inputStream.bufferedReader().use { it.readLine() }?.trim()
        try {
            p.destroy()
        } catch (e: Throwable) {
            // ignore
        }
        v?.takeIf { it.isNotEmpty() }
    } catch (e: Throwable) {
        null
    }

    /** value + where it came from, or null */
    private fun prop(key: String): Pair<String, String>? {
        viaReflection(key)?.let { return it to SRC_REFLECT }
        viaGetprop(key)?.let { return it to SRC_GETPROP }
        return null
    }

    fun family(): String {
        val s = (Build.MANUFACTURER + " " + Build.BRAND).lowercase(Locale.US)
        return when {
            "samsung" in s -> "Samsung"
            "xiaomi" in s || "redmi" in s || "poco" in s -> "Xiaomi"
            "oppo" in s || "realme" in s || "oneplus" in s -> "Oppo/Realme/OnePlus"
            else -> "Other"
        }
    }

    fun read(): SoftwareRegion {
        val fam = family()
        val out = ArrayList<RegionEntry>()
        fun add(brand: String, key: String, map: (String) -> Triple<String?, Confidence, Boolean>) {
            val p = prop(key) ?: return
            val (inf, conf, unc) = map(p.first)
            out.add(RegionEntry(brand, key, p.first, p.second, inf, conf, unc))
        }
        fun hit(h: RegionHit?, conf: Confidence): Triple<String?, Confidence, Boolean> =
            if (h == null) Triple(null, Confidence.LOW, false)
            else Triple(h.iso ?: h.label, if (h.uncertain) Confidence.LOW else conf, h.uncertain)

        when (fam) {
            "Samsung" -> {
                add("Samsung", "ro.csc.sales_code") { hit(CscMap.samsung(it), Confidence.MEDIUM) }
                add("Samsung", "ro.csc.country_code") { Triple(it, Confidence.MEDIUM, false) }
                add("Samsung", "persist.sys.omc_respath") { path ->
                    val code = Regex("/omc/([A-Za-z0-9]{3})(/|$)").find(path)?.groupValues?.get(1)
                    hit(code?.let { CscMap.samsung(it) }, Confidence.MEDIUM)
                }
            }
            "Xiaomi" -> {
                add("Xiaomi", "ro.miui.region") {
                    if (CscMap.isIso2(it)) Triple(it.uppercase(Locale.US), Confidence.HIGH, false) else Triple(null, Confidence.LOW, false)
                }
                add("Xiaomi", "ro.product.mod_device") { hit(CscMap.xiaomiSuffix(it), Confidence.MEDIUM) }
            }
            "Oppo/Realme/OnePlus" -> {
                add("Oplus", "ro.oplus.regionmark") { hit(CscMap.oplusMark(it), Confidence.MEDIUM) }
                add("Oplus", "persist.sys.oplus.region") {
                    if (CscMap.isIso2(it)) Triple(it.uppercase(Locale.US), Confidence.MEDIUM, false) else Triple(null, Confidence.LOW, false)
                }
            }
        }
        // generic, every brand
        add("Generic", "ro.product.locale.region") {
            if (CscMap.isIso2(it)) Triple(it.uppercase(Locale.US), Confidence.MEDIUM, false) else Triple(null, Confidence.LOW, false)
        }
        add("Generic", "ro.boot.hwc") { Triple(null, Confidence.LOW, false) }   // hardware SKU: shown raw, no region claimed
        add("Generic", "ro.carrier") { Triple(null, Confidence.LOW, false) } // carrier branding, not a region
        // raw build strings: shown for the user, never parsed into a region (no guessing)
        Build.FINGERPRINT?.takeIf { it.isNotBlank() }?.let { out.add(RegionEntry("Generic", "Build.FINGERPRINT", it, "Build", null, Confidence.LOW, false)) }
        Build.DISPLAY?.takeIf { it.isNotBlank() }?.let { out.add(RegionEntry("Generic", "Build.DISPLAY", it, "Build", null, Confidence.LOW, false)) }
        return SoftwareRegion(fam, out)
    }
}
