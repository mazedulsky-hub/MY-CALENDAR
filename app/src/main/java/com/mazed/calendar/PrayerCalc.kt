package com.mazed.calendar

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline sunrise / sunset / prayer times.
 * Defaults: Karachi method (Fajr 18°, Isha 18°) and Hanafi Asr (shadow factor 2), commonly used in Bangladesh.
 * Change FAJR / ISHA / ASR_FACTOR below if you follow another method (e.g. Shafi Asr = 1.0).
 */
object PrayerCalc {
    const val FAJR = 18.0
    const val ISHA = 18.0
    const val ASR_FACTOR = 2.0

    class Day(val fajr: LocalDateTime?, val sunrise: LocalDateTime?, val dhuhr: LocalDateTime?,
              val asr: LocalDateTime?, val sunset: LocalDateTime?, val isha: LocalDateTime?) {
        /** Fajr, Dhuhr, Asr, Maghrib (= sunset), Isha */
        val prayers get() = listOf(fajr, dhuhr, asr, sunset, isha)
    }

    private fun fix(a: Double, b: Double) = a - b * floor(a / b)
    private fun ds(x: Double) = sin(Math.toRadians(x))
    private fun dc(x: Double) = cos(Math.toRadians(x))

    private fun julian(y0: Int, m0: Int, d: Int): Double {
        var y = y0; var m = m0
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0); val b = 2 - a + floor(a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    fun compute(date: LocalDate, lat: Double, lon: Double): Day {
        val tz = ZoneId.systemDefault().rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - lon / 360.0

        fun sun(t: Double): DoubleArray {
            val d = jd + t - 2451545.0
            val g = fix(357.529 + 0.98560028 * d, 360.0)
            val q = fix(280.459 + 0.98564736 * d, 360.0)
            val l = fix(q + 1.915 * ds(g) + 0.020 * ds(2 * g), 360.0)
            val e = 23.439 - 0.00000036 * d
            val ra = fix(Math.toDegrees(atan2(dc(e) * ds(l), dc(l))) / 15, 24.0)
            return doubleArrayOf(Math.toDegrees(asin(ds(e) * ds(l))), q / 15 - ra)
        }
        fun mid(t: Double) = fix(12 - sun(t)[1], 24.0)
        fun angleTime(angle: Double, t: Double, ccw: Boolean): Double {
            val dec = sun(t)[0]
            val x = (-ds(angle) - ds(dec) * ds(lat)) / (dc(dec) * dc(lat))
            if (x > 1 || x < -1) return Double.NaN
            val tt = Math.toDegrees(acos(x)) / 15
            return mid(t) + if (ccw) -tt else tt
        }
        fun asr(t: Double): Double {
            val dec = sun(t)[0]
            val ang = -Math.toDegrees(atan(1 / (ASR_FACTOR + tan(Math.toRadians(abs(lat - dec))))))
            return angleTime(ang, t, false)
        }
        val adj = tz - lon / 15
        fun conv(h: Double): LocalDateTime? =
            if (h.isNaN()) null else date.atStartOfDay().plusMinutes((fix(h + adj, 24.0) * 60).roundToLong())

        return Day(
            conv(angleTime(FAJR, 5 / 24.0, true)),
            conv(angleTime(0.833, 6 / 24.0, true)),
            conv(mid(0.5) + 1 / 60.0),            // Dhuhr: solar noon + 1 min
            conv(asr(13 / 24.0)),
            conv(angleTime(0.833, 18 / 24.0, false)),
            conv(angleTime(ISHA, 18 / 24.0, false))
        )
    }
}
