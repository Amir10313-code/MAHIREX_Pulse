package com.mahirex.app.region

/**
 * code -> region tables for the software region (CSC / sales code / region mark).
 * These tables come from public knowledge of vendor codes, NOT from an official Android API.
 * Every entry that is not certain has uncertain = true and is shown as "[uncertain]" in the UI.
 * A multi-country code has iso = null and only a label.
 */
class RegionHit(val iso: String?, val label: String?, val uncertain: Boolean)

object CscMap {
    private fun c(iso: String, uncertain: Boolean = false) = RegionHit(iso, null, uncertain)
    private fun multi(label: String) = RegionHit(null, label, true)

    /** Samsung ro.csc.sales_code (also the folder name in persist.sys.omc_respath) */
    private val samsung: Map<String, RegionHit> = mapOf(
        "BTU" to c("GB"), "DBT" to c("DE"), "XEF" to c("FR"), "ITV" to c("IT"), "PHE" to c("ES"),
        "XEO" to c("PL"), "AUT" to c("AT", true), "TUR" to c("TR"), "SER" to c("RU"), "SEK" to c("UA", true),
        "KSA" to c("SA"), "ILO" to c("IL"), "THR" to c("IR"), "EGY" to c("EG"), "MWD" to c("MA", true),
        "INS" to c("IN"), "INU" to c("IN"), "XSA" to c("AU"), "XNZ" to c("NZ"), "THL" to c("TH"),
        "XXV" to c("VN"), "XID" to c("ID"), "PAK" to c("PK"), "XAA" to c("US"), "XAC" to c("CA"),
        "ZTO" to c("BR"), "CHC" to c("CN"), "TGY" to c("HK"), "BRI" to c("TW", true), "KOO" to c("KR", true),
        "XEU" to multi("Europe (multi-CSC)"), "OXM" to multi("Europe (multi-CSC)"), "XSG" to multi("Middle East (multi-CSC)"),
        "XSP" to multi("South-East Asia (multi-CSC)")
    )

    fun samsung(code: String): RegionHit? = samsung[code.trim().uppercase()]

    /** Xiaomi ro.product.mod_device suffix, e.g. "sweet_in_global" -> India */
    fun xiaomiSuffix(modDevice: String): RegionHit? {
        val s = modDevice.trim().lowercase()
        return when {
            s.endsWith("_in_global") -> c("IN", true)
            s.endsWith("_ru_global") -> c("RU", true)
            s.endsWith("_id_global") -> c("ID", true)
            s.endsWith("_tr_global") -> c("TR", true)
            s.endsWith("_tw_global") -> c("TW", true)
            s.endsWith("_eea_global") -> multi("EEA (Europe)")
            s.endsWith("_global") -> multi("Global")
            else -> null // no suffix: not enough to say anything
        }
    }

    /** OPPO / Realme / OnePlus region mark (ro.oplus.regionmark) */
    fun oplusMark(mark: String): RegionHit? {
        val m = mark.trim().uppercase()
        return when {
            m.length == 2 && m.all { it in 'A'..'Z' } -> c(m, true)
            m == "EUEX" -> multi("Europe (EU export)")
            m == "OVERSEA" -> multi("Overseas (outside China)")
            else -> null
        }
    }

    /** Two-letter ISO country codes are the only values read directly as a country */
    fun isIso2(v: String): Boolean = v.length == 2 && v.all { it in 'A'..'Z' || it in 'a'..'z' }
}
