package com.mazed.calendar

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class TodoActivity : Activity() {
    private lateinit var box: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = (16 * resources.displayMetrics.density).toInt()
        box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(p, p, p, p) }
        setContentView(ScrollView(this).apply { addView(box) })
        render()
    }

    private fun tv(t: String, sz: Float, col: Int = 0xFF222222.toInt()) = TextView(this).apply { text = t; textSize = sz; setTextColor(col) }

    private fun render() {
        box.removeAllViews()
        val today = LocalDate.now()
        val colors = Store.lists(this).associate { it.name to it.color }
        box.addView(UI.dateBar(this))
        box.addView(tv("আজকের পরিকল্পনা", 24f))
        box.addView(tv(CalUtil.short(today), 13f, Color.GRAY))

        box.addView(tv("Events", 18f).apply { setPadding(0, 24, 0, 6) })
        val evs = Store.events(this).filter { it.dt.toLocalDate() == today }.sortedBy { it.time }
        if (evs.isEmpty()) box.addView(tv("No events today", 14f, Color.GRAY))
        evs.forEach { box.addView(tv("${it.dt.toLocalTime()}  ${it.title}", 15f, colors[it.list] ?: Color.DKGRAY)) }

        box.addView(tv("To-do", 18f).apply { setPadding(0, 24, 0, 6) })
        val all = Store.todos(this)
        all.filter { it.date == today.toString() }.forEach { t ->
            box.addView(CheckBox(this).apply {
                text = t.text; isChecked = t.done
                setOnCheckedChangeListener { _, v -> save(all.map { if (it.id == t.id) it.copy(done = v) else it }) }
                setOnLongClickListener { save(all.filter { it.id != t.id }); true }
            })
        }
        val et = EditText(this).apply { hint = "Add a task for today" }
        box.addView(et)
        box.addView(Button(this).apply {
            text = "Add"
            setOnClickListener {
                val s = et.text.toString().trim()
                if (s.isNotEmpty()) save(all + Todo(System.currentTimeMillis(), s, today.toString(), false))
            }
        })
        box.addView(tv("Tip: long-press a task to delete it", 12f, Color.GRAY))
    }

    private fun save(l: List<Todo>) { Store.saveTodos(this, l); Widgets.refresh(this); render() }
}
