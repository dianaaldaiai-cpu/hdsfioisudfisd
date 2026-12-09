package com.saleapp.salah

import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

enum class P(val key: String, val ar: String) {
    FAJR("fajr", "الفجر"), SUNRISE("sunrise", "الشروق"), DHUHR("dhuhr", "الظهر"),
    ASR("asr", "العصر"), MAGHRIB("maghrib", "المغرب"), ISHA("isha", "العشاء");
    val isPrayer: Boolean get() = this != SUNRISE
}

/** isha == null means Isha = Maghrib + 90 minutes (120 in Ramadan). */
enum class M(val key: String, val ar: String, val fajr: Double, val isha: Double?) {
    UQ("uq", "أم القرى", 18.5, null),
    MWL("mwl", "رابطة العالم الإسلامي", 18.0, 17.0),
    KW("kw", "الكويت", 18.0, 17.5),
    EG("eg", "الهيئة المصرية", 19.5, 17.5),
    ISNA("isna", "أمريكا الشمالية (ISNA)", 15.0, 15.0);
}

data class Place(val lat: Double, val lng: Double, val name: String)
data class Ev(val p: P, val at: Long, val id: String)
data class St(val prev: Ev, val cur: Ev?, val next: Ev, val today: List<Ev>)

object Pt {
    private const val R = Math.PI / 180

    private fun sun(ms: Double): Pair<Double, Double> {
        val d = ms / 864e5 + 2440587.5 - 2451545
        val g = (357.529 + 0.98560028 * d) * R
        val q = 280.459 + 0.98564736 * d
        val l = (q + 1.915 * sin(g) + 0.02 * sin(2 * g)) * R
        val e = (23.439 - 36e-8 * d) * R
        val ra = atan2(cos(e) * sin(l), cos(l)) / R
        val eq = (((q - ra) % 360 + 540) % 360 - 180) / 15
        return Pair(asin(sin(e) * sin(l)), eq)
    }

    private fun isRamadan(ms: Long): Boolean = try {
        val ic = android.icu.util.IslamicCalendar()
        ic.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA)
        ic.timeInMillis = ms
        ic.get(android.icu.util.Calendar.MONTH) == android.icu.util.IslamicCalendar.RAMADAN
    } catch (e: Exception) { false }

    fun times(y: Int, m: Int, d: Int, place: Place, method: M, off: Map<String, Int>): Map<P, Long> {
        val utc = GregorianCalendar(TimeZone.getTimeZone("UTC"))
        utc.clear(); utc.set(y, m - 1, d, 12, 0, 0)
        val noonUT = utc.timeInMillis.toDouble() - place.lng / 15 * 36e5
        val (dec, eq) = sun(noonUT)
        val noon = noonUT - eq * 36e5
        val f = place.lat * R
        fun ha(alt: Double): Double {
            val v = (sin(alt * R) - sin(f) * sin(dec)) / (cos(f) * cos(dec))
            return acos(max(-1.0, min(1.0, v))) / R / 15 * 36e5
        }
        val asrAlt = atan(1 / (1 + tan(abs(f - dec)))) / R
        val maghrib = noon + ha(-0.833)
        fun o(p: P) = (off[p.key] ?: 0) * 6e4
        val isha = method.isha?.let { noon + ha(-it) } ?: (maghrib + (if (isRamadan(utc.timeInMillis)) 120 else 90) * 6e4)
        return mapOf(
            P.FAJR to (noon - ha(-method.fajr) + o(P.FAJR)).toLong(),
            P.SUNRISE to (noon - ha(-0.833)).toLong(),
            P.DHUHR to (noon + 6e4 + o(P.DHUHR)).toLong(),
            P.ASR to (noon + ha(asrAlt) + o(P.ASR)).toLong(),
            P.MAGHRIB to (maghrib + o(P.MAGHRIB)).toLong(),
            P.ISHA to (isha + o(P.ISHA)).toLong(),
        )
    }

    fun events(dayOffset: Int, now: Long, place: Place, method: M, off: Map<String, Int>, tz: TimeZone): List<Ev> {
        val c = Calendar.getInstance(tz)
        c.timeInMillis = now
        c.add(Calendar.DAY_OF_YEAR, dayOffset)
        val y = c.get(Calendar.YEAR); val m = c.get(Calendar.MONTH) + 1; val d = c.get(Calendar.DAY_OF_MONTH)
        val t = times(y, m, d, place, method, off)
        val key = "%04d-%02d-%02d".format(y, m, d)
        return P.values().map { Ev(it, t[it]!!, key + "-" + it.key) }
    }
}
