package com.mazed.calendar

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ClockActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var lat = 23.8103
    private var lon = 90.4125
    private var src = "default (Dhaka)"
    private var shownDate: LocalDate? = null
    private var today: PrayerCalc.Day? = null
    private var tomorrow: PrayerCalc.Day? = null

    private lateinit var dateBar: TextView
    private lateinit var locTv: TextView
    private lateinit var clockTv: TextView
    private lateinit var ampmTv: TextView
    private lateinit var riseTv: TextView
    private lateinit var setTv: TextView
    private lateinit var nextTv: TextView
    private lateinit var countTv: TextView
    private val rows = ArrayList<LinearLayout>()
    private val tags = ArrayList<TextView>()
    private val times = ArrayList<TextView>()

    private val names = listOf("Fajr" to "ফজর", "Dhuhr" to "যোহর", "Asr" to "আসর", "Maghrib" to "মাগরিব", "Isha" to "এশা")
    private val clockFmt = DateTimeFormatter.ofPattern("hh:mm:ss")
    private val ampmFmt = DateTimeFormatter.ofPattern("a")
    private val hmFmt = DateTimeFormatter.ofPattern("hh:mm a")

    private val tick = object : Runnable {
        override fun run() { update(); handler.postDelayed(this, 1000 - System.currentTimeMillis() % 1000) }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun tv(t: String, sz: Float, col: Int = 0xFF222222.toInt(), bold: Boolean = false) =
        TextView(this).apply { text = t; textSize = sz; setTextColor(col); if (bold) setTypeface(null, Typeface.BOLD) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Store.loc(this)?.let { lat = it.first; lon = it.second; src = "saved location" }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16)) }
        setContentView(ScrollView(this).apply { addView(box) })

        dateBar = UI.dateBar(this); box.addView(dateBar)
        box.addView(tv("Clock & Namaz", 22f, bold = true))
        locTv = tv("", 12f, Color.GRAY); box.addView(locTv)
        box.addView(Button(this).apply { text = "Refresh location"; isAllCaps = false; setOnClickListener { askLocation() } })

        // sunrise | clock | sunset
        val mid = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(16), 0, dp(16)) }
        riseTv = tv("--", 15f, 0xFFEF6C00.toInt(), true).apply { gravity = Gravity.CENTER }
        setTv = tv("--", 15f, 0xFF5E35B1.toInt(), true).apply { gravity = Gravity.CENTER }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        left.addView(tv("Sunrise", 12f, Color.GRAY)); left.addView(riseTv)
        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        right.addView(tv("Sunset", 12f, Color.GRAY)); right.addView(setTv)
        val center = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        clockTv = tv("", 34f, bold = true).apply { typeface = Typeface.MONOSPACE; setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER }
        ampmTv = tv("", 14f, Color.GRAY).apply { gravity = Gravity.CENTER }
        center.addView(clockTv); center.addView(ampmTv)
        mid.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        mid.addView(center, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2.2f))
        mid.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(mid)

        // countdown
        box.addView(tv("Prayer times (নামাজের সময়সূচি)", 16f, bold = true))
        nextTv = tv("", 14f, Color.GRAY).apply { setPadding(0, dp(8), 0, 0) }
        countTv = tv("", 28f, 0xFF2E7D32.toInt(), true).apply { typeface = Typeface.MONOSPACE; setTypeface(typeface, Typeface.BOLD) }
        box.addView(nextTv); box.addView(countTv)

        // five prayers
        names.forEach { (en, bn) ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), dp(12), dp(10), dp(12)) }
            r.addView(tv("$en  ·  $bn", 16f, bold = true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val tag = tv("", 12f, 0xFF2E7D32.toInt(), true).apply { setPadding(0, 0, dp(12), 0) }
            val tm = tv("--", 16f)
            r.addView(tag); r.addView(tm)
            box.addView(r); rows.add(r); tags.add(tag); times.add(tm)
        }
        box.addView(tv("Method: Karachi (Fajr/Isha 18°), Asr Hanafi. Times are calculated offline from your location.", 11f, Color.GRAY).apply { setPadding(0, dp(12), 0, 0) })
        askLocation()
    }

    override fun onResume() { super.onResume(); handler.post(tick) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(tick) }

    private fun askLocation() {
        val ok = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (ok) fetchLocation()
        else requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 2)
    }

    override fun onRequestPermissionsResult(rc: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(rc, perms, res)
        if (rc == 2 && res.any { it == PackageManager.PERMISSION_GRANTED }) fetchLocation()
    }

    private fun fetchLocation() {
        val lm = getSystemService(LocationManager::class.java)
        try {
            val best = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                .mapNotNull { try { lm.getLastKnownLocation(it) } catch (e: Exception) { null } }
                .maxByOrNull { it.time }
            if (best != null) useLocation(best)
            else if (Build.VERSION.SDK_INT >= 30) {
                val p = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { lm.isProviderEnabled(it) }
                if (p != null) lm.getCurrentLocation(p, null, mainExecutor) { l -> if (l != null) useLocation(l) }
            }
        } catch (_: SecurityException) { }
    }

    private fun useLocation(l: Location) {
        lat = l.latitude; lon = l.longitude; src = "device location"
        Store.saveLoc(this, lat, lon)
        shownDate = null
        update()
    }

    private fun update() {
        val now = LocalDateTime.now()
        if (shownDate != now.toLocalDate()) recompute(now.toLocalDate())
        dateBar.text = UI.dateText()
        clockTv.text = now.format(clockFmt)
        ampmTv.text = now.format(ampmFmt) + "  •  " + ZoneId.systemDefault().id
        val t = today ?: return
        val ps = t.prayers

        // active = last prayer already started; before Fajr, last night's Isha is still active
        var cur = -1
        ps.forEachIndexed { i, p -> if (p != null && !p.isAfter(now)) cur = i }
        val active = if (cur == -1) 4 else cur
        var nextIdx = ps.indexOfFirst { it != null && it.isAfter(now) }
        val nextTime: LocalDateTime? = if (nextIdx == -1) { nextIdx = 0; tomorrow?.fajr } else ps[nextIdx]

        rows.indices.forEach { i ->
            rows[i].setBackgroundColor(if (i == active) 0xFFC8E6C9.toInt() else Color.TRANSPARENT)
            tags[i].text = if (i == active) "ACTIVE" else ""
            times[i].text = ps[i]?.format(hmFmt) ?: "--"
        }
        if (nextTime != null) {
            val s = Duration.between(now, nextTime).seconds.coerceAtLeast(0)
            nextTv.text = "Next: ${names[nextIdx].first} (${names[nextIdx].second}) in"
            countTv.text = String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
        } else { nextTv.text = ""; countTv.text = "--:--:--" }
    }

    private fun recompute(d: LocalDate) {
        shownDate = d
        today = PrayerCalc.compute(d, lat, lon)
        tomorrow = PrayerCalc.compute(d.plusDays(1), lat, lon)
        riseTv.text = today?.sunrise?.format(hmFmt) ?: "--"
        setTv.text = today?.sunset?.format(hmFmt) ?: "--"
        locTv.text = String.format("Location: %.4f°, %.4f°  (%s)", lat, lon, src)
    }
}
