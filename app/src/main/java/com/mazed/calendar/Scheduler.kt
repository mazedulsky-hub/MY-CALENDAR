package com.mazed.calendar

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager

/**
 * Reminder rules by importance (k = 0,1,2):
 *  Low      -> alarm 1 hour before
 *  Moderate -> alarm 1 hour before + notification 1 day before
 *  High     -> alarm 1 hour before + 1 day before + 1 week before
 */
object Scheduler {
    const val HOUR = 3_600_000L
    val OFFS = listOf(HOUR, 24 * HOUR, 7 * 24 * HOUR)

    private fun pi(c: Context, id: Long, title: String, time: Long, k: Int): PendingIntent {
        val i = Intent(c, AlarmReceiver::class.java).putExtra("id", id).putExtra("title", title).putExtra("time", time).putExtra("k", k)
        return PendingIntent.getBroadcast(c, (id % 100000).toInt() * 3 + k, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun cancel(c: Context, id: Long) {
        val am = c.getSystemService(AlarmManager::class.java)
        OFFS.indices.forEach { am.cancel(pi(c, id, "", 0, it)) }
    }

    fun schedule(c: Context, e: Event) {
        val am = c.getSystemService(AlarmManager::class.java)
        for (k in 0..e.importance) {
            val t = e.time - OFFS[k]
            if (t <= System.currentTimeMillis()) continue
            val p = pi(c, e.id, e.title, e.time, k)
            try {
                if (k == 0) am.setAlarmClock(AlarmManager.AlarmClockInfo(t, p), p)
                else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p)
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p)
            }
        }
    }

    fun rescheduleAll(c: Context) = Store.events(c).forEach { cancel(c, it.id); schedule(c, it) }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val title = i.getStringExtra("title") ?: return
        val id = i.getLongExtra("id", 0)
        val k = i.getIntExtra("k", 0)
        val nm = c.getSystemService(NotificationManager::class.java)
        val alarm = k == 0
        if (alarm) {
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            nm.createNotificationChannel(NotificationChannel("alarm", "Event alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), attrs); enableVibration(true)
            })
        } else {
            nm.createNotificationChannel(NotificationChannel("reminder", "Event reminders", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val whenText = listOf("১ ঘণ্টা পরে শুরু", "আগামীকাল", "এক সপ্তাহ পরে")[k]
        val open = PendingIntent.getActivity(c, id.toInt(), Intent(c, EventActivity::class.java).putExtra("id", id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(c, if (alarm) "alarm" else "reminder")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title).setContentText(whenText)
            .setContentIntent(open).setAutoCancel(true)
            .setCategory(if (alarm) Notification.CATEGORY_ALARM else Notification.CATEGORY_REMINDER)
            .build()
        if (alarm) n.flags = n.flags or Notification.FLAG_INSISTENT
        nm.notify((id * 3 + k).toInt(), n)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Scheduler.rescheduleAll(c)
        Widgets.refresh(c)
    }
}
