package com.mazed.calendar

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

data class Event(val id: Long, val title: String, val notes: String, val list: String, val time: Long, val importance: Int)
data class Todo(val id: Long, val text: String, val date: String, val done: Boolean)
data class ListDef(val name: String, val color: Int)

val Event.dt: LocalDateTime get() = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDateTime()
fun LocalDateTime.millis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

val IMPORTANCE = listOf("Low", "Moderate", "High")

object Store {
    val PALETTE = listOf(0xFF1E88E5, 0xFFE53935, 0xFF43A047, 0xFF8E24AA, 0xFFFB8C00, 0xFF00897B, 0xFF6D4C41, 0xFFD81B60).map { it.toInt() }
    private val DEFAULT_LISTS = listOf("Personal", "Work", "Family", "Study", "Other").mapIndexed { i, n -> ListDef(n, PALETTE[i]) }

    private fun p(c: Context) = c.getSharedPreferences("cal", Context.MODE_PRIVATE)

    fun events(c: Context): MutableList<Event> {
        val a = JSONArray(p(c).getString("events", "[]"))
        return MutableList(a.length()) { i ->
            a.getJSONObject(i).let { Event(it.getLong("id"), it.getString("title"), it.optString("notes"), it.getString("list"), it.getLong("time"), it.getInt("imp")) }
        }
    }

    fun saveEvents(c: Context, l: List<Event>) {
        val a = JSONArray()
        l.forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("notes", it.notes).put("list", it.list).put("time", it.time).put("imp", it.importance)) }
        p(c).edit().putString("events", a.toString()).apply()
    }

    fun lists(c: Context): MutableList<ListDef> {
        val s = p(c).getString("lists", null) ?: return DEFAULT_LISTS.toMutableList()
        val a = JSONArray(s)
        return MutableList(a.length()) { i -> a.getJSONObject(i).let { ListDef(it.getString("name"), it.getInt("color")) } }
    }

    fun saveLists(c: Context, l: List<ListDef>) {
        val a = JSONArray()
        l.forEach { a.put(JSONObject().put("name", it.name).put("color", it.color)) }
        p(c).edit().putString("lists", a.toString()).apply()
    }

    fun loc(c: Context): Pair<Double, Double>? {
        val s = p(c).getString("loc", null) ?: return null
        val x = s.split(","); return Pair(x[0].toDouble(), x[1].toDouble())
    }
    fun saveLoc(c: Context, lat: Double, lon: Double) { p(c).edit().putString("loc", "$lat,$lon").apply() }

    fun todos(c: Context): MutableList<Todo> {
        val a = JSONArray(p(c).getString("todos", "[]"))
        return MutableList(a.length()) { i -> a.getJSONObject(i).let { Todo(it.getLong("id"), it.getString("text"), it.getString("date"), it.getBoolean("done")) } }
    }

    fun saveTodos(c: Context, l: List<Todo>) {
        val a = JSONArray()
        l.forEach { a.put(JSONObject().put("id", it.id).put("text", it.text).put("date", it.date).put("done", it.done)) }
        p(c).edit().putString("todos", a.toString()).apply()
    }
}
