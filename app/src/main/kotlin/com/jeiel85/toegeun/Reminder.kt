package com.jeiel85.toegeun

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** The one notice the game sends, some time after it was left: the express is back, or no more fares fit. */
class Reminder : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val words = intent.getStringExtra("words"); if (words.isNullOrEmpty()) return; set(context, 0, ""); val m = context.getSystemService(NotificationManager::class.java)
        m.createNotificationChannel(NotificationChannel("train", context.getString(R.string.notice_channel), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        m.notify(1, Notification.Builder(context, "train").setSmallIcon(R.drawable.ic_notice).setContentTitle(context.getString(R.string.app_name)).setContentText(words).setStyle(Notification.BigTextStyle().bigText(words)).setContentIntent(open).setAutoCancel(true).build())
    }
    companion object {
        /**
         * Sends a notice about then, instead of the one before. 0: none. (To the minute would need a permission of its own.)
         * Two alarms stand for it. The first comes within ten minutes, the narrowest there is without that permission, but not while the device sleeps deeply; the second comes then too, only it may be late.
         * Whichever rings first takes the other away.
         */
        fun set(context: Context, at: Long, words: String) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val (soon, asleep) = List(2) { PendingIntent.getBroadcast(context, it, Intent(context, Reminder::class.java).putExtra("words", words), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
            if (at <= 0) { alarms.cancel(soon); alarms.cancel(asleep); return }
            alarms.setWindow(AlarmManager.RTC_WAKEUP, at * 1000, 10 * 60_000L, soon); alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at * 1000, asleep)
        }
    }
}
