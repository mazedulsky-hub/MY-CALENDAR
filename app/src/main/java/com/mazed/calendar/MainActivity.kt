package com.mazed.calendar

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private var ym = YearMonth.now()
    private var sel: LocalDate? = null
    private lateinit var root: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
        setContentView(root)
    }

    override fun onResume() { super.onResume(); render() }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun tv(t: CharSequence, sz: Float = 14f, col: Int = 0xFF222222.toInt(), bold: Boolean = false) =
        TextView(this).apply { text = t; textSize = sz; setTextColor(col); if (bold) setTypeface(null, Typeface.BOLD) }
    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    private fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; minWidth = 0; isAllCaps = false; textSize = 13f; setOnClickListener { f() } }
    private fun cell(v: View, h: Int): View {
        v.layoutParams = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply { width = 0; height = h; setMargins(1, 1, 1, 1) }
        return v
    }

    private fun render() {
        val events = Store.events(this)
        val colors = Store.lists(this).associate { it.name to it.color }
        val today = LocalDate.now()
        root.removeAllViews()

        // ---- header: month + nav (left), Bangla / Hijri / season (top right)
        val head = row().apply { setPadding(dp(12), dp(14), dp(12), dp(4)) }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        left.addView(UI.dateBar(this))
        left.addView(tv(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")), 22f, bold = true))
        val nav = row()
        nav.addView(btn("‹") { ym = ym.minusMonths(1); sel = null; render() })
        nav.addView(btn("Today") { ym = YearMonth.now(); sel = null; render() })
        nav.addView(btn("›") { ym = ym.plusMonths(1); sel = null; render() })
        left.addView(nav)
        head.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END }
        right.addView(tv(CalUtil.banglaText(today), 14f, bold = true))
        right.addView(tv(CalUtil.hijriText(today), 14f))
        right.addView(tv("ঋতু: " + CalUtil.season(today), 13f, 0xFF2E7D32.toInt()))
        head.addView(right)
        root.addView(head)

        // ---- month grid
        val grid = GridLayout(this).apply { columnCount = 7; setPadding(dp(6), 0, dp(6), 0) }
        listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach {
            grid.addView(cell(tv(it, 12f, if (it == "Fri") Color.RED else Color.GRAY, true).apply { gravity = Gravity.CENTER }, dp(24)))
        }
        repeat(ym.atDay(1).dayOfWeek.value % 7) { grid.addView(cell(View(this), dp(54))) }
        for (d in 1..ym.lengthOfMonth()) {
            val date = ym.atDay(d)
            val dayEvents = events.filter { it.dt.toLocalDate() == date }
            val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
            c.addView(tv(d.toString(), 15f, if (date.dayOfWeek == DayOfWeek.FRIDAY) Color.RED else 0xFF222222.toInt(), true))
            c.addView(tv(CalUtil.bn(CalUtil.bangla(date).day), 10f, Color.GRAY))
            val dots = SpannableStringBuilder()
            dayEvents.map { colors[it.list] ?: Color.DKGRAY }.distinct().take(3).forEach {
                val s = dots.length; dots.append("●"); dots.setSpan(ForegroundColorSpan(it), s, dots.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (dots.isEmpty()) dots.append(" ")
            c.addView(tv(dots, 9f))
            when {
                date == sel -> c.setBackgroundColor(0xFFBBDEFB.toInt())
                date == today -> c.setBackgroundColor(0xFFFFE0B2.toInt())
            }
            c.setOnClickListener { sel = if (sel == date) null else date; render() }
            grid.addView(cell(c, dp(54)))
        }
        root.addView(grid)

        // ---- event list (grouped by list, each list has its own colour)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(8)) }
        val shown = events.filter { val d = it.dt.toLocalDate(); if (sel != null) d == sel else YearMonth.from(d) == ym }.sortedBy { it.time }
        list.addView(tv(if (sel != null) "Events on $sel" else "Events this month", 16f, bold = true))
        if (shown.isEmpty()) list.addView(tv("No events", 14f, Color.GRAY))
        shown.groupBy { it.list }.forEach { (name, es) ->
            val col = colors[name] ?: Color.DKGRAY
            list.addView(tv("● $name", 15f, col, true).apply { setPadding(0, dp(10), 0, dp(2)) })
            es.forEach { e ->
                val r = row().apply { setPadding(0, dp(4), 0, dp(4)) }
                r.addView(View(this).apply { setBackgroundColor(col) }, LinearLayout.LayoutParams(dp(4), LinearLayout.LayoutParams.MATCH_PARENT))
                val col2 = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
                col2.addView(tv(e.title, 15f, bold = true))
                col2.addView(tv(e.dt.format(DateTimeFormatter.ofPattern("dd MMM, HH:mm")) + "  •  " + IMPORTANCE[e.importance], 12f, Color.GRAY))
                r.addView(col2)
                r.setOnClickListener { startActivity(Intent(this, EventActivity::class.java).putExtra("id", e.id)) }
                list.addView(r)
            }
        }
        root.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // ---- bottom bar
        val bar = row().apply { setPadding(dp(8), dp(4), dp(8), dp(8)) }
        bar.addView(btn("+ New event") { startActivity(Intent(this, EventActivity::class.java).putExtra("date", (sel ?: today).toString())) }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(btn("Today's plan") { startActivity(Intent(this, TodoActivity::class.java)) }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(btn("Clock & Namaz") { startActivity(Intent(this, ClockActivity::class.java)) }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(bar)
    }
}
