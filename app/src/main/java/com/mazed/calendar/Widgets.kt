package com.mazed.calendar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

object Widgets {
    fun refresh(c: Context) {
        val am = AppWidgetManager.getInstance(c)
        listOf(MonthWidget::class.java, TodoWidget::class.java).forEach { cls ->
            val ids = am.getAppWidgetIds(ComponentName(c, cls))
            if (ids.isNotEmpty()) c.sendBroadcast(Intent(c, cls).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids))
        }
    }

    fun open(c: Context, cls: Class<*>, code: Int): PendingIntent =
        PendingIntent.getActivity(c, code, Intent(c, cls), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

/** Month widget: running month's events (scrollable) + short Bangla/Hijri/season details. */
class MonthWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        val today = LocalDate.now()
        ids.forEach { id ->
            val rv = RemoteViews(c.packageName, R.layout.widget_month)
            rv.setTextViewText(R.id.w_title, today.format(DateTimeFormatter.ofPattern("MMMM yyyy")))
            rv.setTextViewText(R.id.w_sub, CalUtil.short(today))
            rv.setRemoteAdapter(R.id.w_list, Intent(c, MonthListService::class.java))
            rv.setEmptyView(R.id.w_list, R.id.w_empty)
            rv.setOnClickPendingIntent(R.id.w_root, Widgets.open(c, MainActivity::class.java, 10))
            m.updateAppWidget(id, rv)
            m.notifyAppWidgetViewDataChanged(id, R.id.w_list)
        }
    }
}

class MonthListService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Factory(applicationContext)

    class Factory(private val c: Context) : RemoteViewsFactory {
        private var items = listOf<Event>()
        private var colors = mapOf<String, Int>()
        override fun onCreate() {}
        override fun onDataSetChanged() {
            val ym = YearMonth.now()
            colors = Store.lists(c).associate { it.name to it.color }
            items = Store.events(c).filter { YearMonth.from(it.dt) == ym }.sortedBy { it.time }
        }
        override fun onDestroy() {}
        override fun getCount() = items.size
        override fun getViewAt(p: Int): RemoteViews {
            val e = items[p]
            return RemoteViews(c.packageName, R.layout.widget_item).apply {
                setTextViewText(R.id.i_text, e.dt.format(DateTimeFormatter.ofPattern("dd MMM HH:mm")) + "  " + e.title)
                setTextColor(R.id.i_text, colors[e.list] ?: Color.DKGRAY)
            }
        }
        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount() = 1
        override fun getItemId(p: Int) = items[p].id
        override fun hasStableIds() = true
    }
}

/** Daily plan widget: tap to open today's plan screen. */
class TodoWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        val today = LocalDate.now()
        val colors = Store.lists(c).associate { it.name to it.color }
        val sb = SpannableStringBuilder()
        fun line(t: String, col: Int) { val s = sb.length; sb.append(t).append('\n'); sb.setSpan(ForegroundColorSpan(col), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        Store.events(c).filter { it.dt.toLocalDate() == today }.sortedBy { it.time }
            .forEach { line("• ${it.dt.toLocalTime()}  ${it.title}", colors[it.list] ?: Color.DKGRAY) }
        Store.todos(c).filter { it.date == today.toString() }
            .forEach { line((if (it.done) "☑ " else "☐ ") + it.text, 0xFF222222.toInt()) }
        if (sb.isEmpty()) sb.append("আজ কোনো পরিকল্পনা নেই")
        ids.forEach { id ->
            val rv = RemoteViews(c.packageName, R.layout.widget_todo)
            rv.setTextViewText(R.id.t_title, "আজকের পরিকল্পনা")
            rv.setTextViewText(R.id.t_date, CalUtil.short(today))
            rv.setTextViewText(R.id.t_body, sb)
            rv.setOnClickPendingIntent(R.id.t_root, Widgets.open(c, TodoActivity::class.java, 11))
            m.updateAppWidget(id, rv)
        }
    }
}
