package com.mazed.calendar

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class EventActivity : Activity() {
    private var editing: Event? = null
    private var date: LocalDate = LocalDate.now()
    private var time: LocalTime = LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
    private lateinit var lists: MutableList<ListDef>
    private lateinit var spinner: Spinner

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val id = intent.getLongExtra("id", -1L)
        if (id != -1L) editing = Store.events(this).find { it.id == id }
        editing?.let { date = it.dt.toLocalDate(); time = it.dt.toLocalTime() }
        intent.getStringExtra("date")?.let { date = LocalDate.parse(it) }
        lists = Store.lists(this)

        val p = (16 * resources.displayMetrics.density).toInt()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(p, p, p, p) }
        setContentView(ScrollView(this).apply { addView(box) })

        box.addView(UI.dateBar(this))
        box.addView(TextView(this).apply { text = if (editing == null) "New event" else "Event details"; textSize = 22f })
        val titleEt = EditText(this).apply { hint = "Event title"; setText(editing?.title ?: "") }
        val notesEt = EditText(this).apply { hint = "Details / notes"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE; setText(editing?.notes ?: "") }
        box.addView(titleEt); box.addView(notesEt)

        box.addView(TextView(this).apply { text = "Related to (list)" })
        spinner = Spinner(this)
        box.addView(spinner)
        setAdapter(editing?.list)
        box.addView(Button(this).apply { text = "+ New list"; setOnClickListener { newList() } })

        val dateBtn = Button(this); val timeBtn = Button(this)
        fun refresh() { dateBtn.text = "Date: $date"; timeBtn.text = "Time: $time" }
        refresh()
        dateBtn.setOnClickListener { DatePickerDialog(this, { _, y, m, d -> date = LocalDate.of(y, m + 1, d); refresh() }, date.year, date.monthValue - 1, date.dayOfMonth).show() }
        timeBtn.setOnClickListener { TimePickerDialog(this, { _, h, m -> time = LocalTime.of(h, m); refresh() }, time.hour, time.minute, true).show() }
        box.addView(dateBtn); box.addView(timeBtn)

        box.addView(TextView(this).apply { text = "Importance (decides reminders)" })
        val hints = listOf("Low - alarm 1 hour before", "Moderate - 1 hour + 1 day before", "High - 1 hour + 1 day + 1 week before")
        val rg = RadioGroup(this)
        hints.forEachIndexed { i, h -> rg.addView(RadioButton(this).apply { setId(View.generateViewId()); text = h; isChecked = i == (editing?.importance ?: 1) }) }
        box.addView(rg)

        box.addView(Button(this).apply {
            text = "Save"
            setOnClickListener {
                val title = titleEt.text.toString().trim()
                if (title.isEmpty()) { titleEt.error = "Required"; return@setOnClickListener }
                val imp = rg.indexOfChild(rg.findViewById(rg.checkedRadioButtonId)).coerceAtLeast(0)
                val id = editing?.id ?: System.currentTimeMillis()
                val e = Event(id, title, notesEt.text.toString(), lists[spinner.selectedItemPosition].name, LocalDateTime.of(date, time).millis(), imp)
                val all = Store.events(this@EventActivity)
                Scheduler.cancel(this@EventActivity, id)
                all.removeAll { it.id == id }; all.add(e)
                Store.saveEvents(this@EventActivity, all)
                Scheduler.schedule(this@EventActivity, e)
                Widgets.refresh(this@EventActivity)
                finish()
            }
        })
        if (editing != null) box.addView(Button(this).apply {
            text = "Delete"
            setOnClickListener {
                val id = editing!!.id
                Scheduler.cancel(this@EventActivity, id)
                Store.saveEvents(this@EventActivity, Store.events(this@EventActivity).filter { it.id != id })
                Widgets.refresh(this@EventActivity)
                finish()
            }
        })
    }

    private fun setAdapter(select: String?) {
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, lists.map { it.name })
        val i = lists.indexOfFirst { it.name == select }
        if (i >= 0) spinner.setSelection(i)
    }

    private fun newList() {
        val et = EditText(this).apply { hint = "List name" }
        AlertDialog.Builder(this).setTitle("New list").setView(et)
            .setPositiveButton("Add") { _, _ ->
                val n = et.text.toString().trim()
                if (n.isNotEmpty() && lists.none { it.name == n }) {
                    lists.add(ListDef(n, Store.PALETTE[lists.size % Store.PALETTE.size]))
                    Store.saveLists(this, lists)
                    setAdapter(n)
                }
            }.setNegativeButton("Cancel", null).show()
    }
}
