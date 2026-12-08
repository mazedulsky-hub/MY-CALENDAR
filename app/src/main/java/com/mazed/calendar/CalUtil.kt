package com.mazed.calendar

import java.time.LocalDate
import java.time.Year
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

object CalUtil {
    /** Hijri date adjustment in days (Bangladesh moon sighting is usually 1 day behind Saudi Umm al-Qura). Change to 0 or 1 if needed. */
    const val HIJRI_OFFSET = -1L

    private const val BN = "০১২৩৪৫৬৭৮৯"
    private const val AR = "٠١٢٣٤٥٦٧٨٩"
    private fun conv(n: Int, t: String) = n.toString().map { t[it - '0'] }.joinToString("")
    fun bn(n: Int) = conv(n, BN)
    fun ar(n: Int) = conv(n, AR)

    val bnMonths = listOf("বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন", "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র")
    val seasons = listOf("গ্রীষ্ম", "বর্ষা", "শরৎ", "হেমন্ত", "শীত", "বসন্ত")
    val hijriMonths = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")

    class D(val day: Int, val month: Int, val year: Int)

    /** Bangladesh revised Bangla calendar: new year on 14 April. */
    fun bangla(date: LocalDate): D {
        var y = date.year
        var start = LocalDate.of(y, 4, 14)
        if (date.isBefore(start)) { y -= 1; start = LocalDate.of(y, 4, 14) }
        var rem = ChronoUnit.DAYS.between(start, date).toInt()
        val lens = intArrayOf(31, 31, 31, 31, 31, 30, 30, 30, 30, 30, if (Year.isLeap((y + 1).toLong())) 31 else 30, 30)
        var m = 0
        while (rem >= lens[m]) { rem -= lens[m]; m++ }
        return D(rem + 1, m, y - 593)
    }

    fun hijri(date: LocalDate): D {
        val h = HijrahDate.from(date.plusDays(HIJRI_OFFSET))
        return D(h.get(ChronoField.DAY_OF_MONTH), h.get(ChronoField.MONTH_OF_YEAR) - 1, h.get(ChronoField.YEAR))
    }

    fun banglaText(d: LocalDate) = bangla(d).let { "${bn(it.day)} ${bnMonths[it.month]} ${bn(it.year)}" }
    fun hijriText(d: LocalDate) = hijri(d).let { "${ar(it.day)} ${hijriMonths[it.month]} ${ar(it.year)}" }
    fun season(d: LocalDate) = seasons[bangla(d).month / 2]
    fun short(d: LocalDate) = "${banglaText(d)} • ${hijriText(d)} • ঋতু: ${season(d)}"
}
