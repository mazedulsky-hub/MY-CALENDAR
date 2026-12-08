package com.mazed.calendar

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.TextView
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object UI {
    private val fmt = DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")

    fun dateText(): String = LocalDate.now().format(fmt)

    /** Current day + date, shown at the upper-left corner of every page. */
    fun dateBar(c: Context): TextView = TextView(c).apply {
        text = dateText(); textSize = 13f; gravity = Gravity.START
        setTypeface(null, Typeface.BOLD); setTextColor(0xFF1565C0.toInt())
    }
}
