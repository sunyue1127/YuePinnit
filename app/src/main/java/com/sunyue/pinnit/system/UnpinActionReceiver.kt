package com.sunyue.pinnit.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sunyue.pinnit.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UnpinActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (notificationId == -1) return

        val helper = PinNotificationHelper(context)

        when (intent.action) {
            ACTION_UNPIN -> {
                helper.unpinNote(notificationId)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        AppDatabase.getInstance(context)
                            .pinnedNotificationDao()
                            .updatePinned(notificationId, false)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_SNOOZE -> {
                helper.unpinNote(notificationId)
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                val content = intent.getStringExtra(EXTRA_CONTENT).orEmpty()

                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val triggerAt = System.currentTimeMillis() + 30 * 60 * 1000L // 30 分钟后
                val repinIntent = Intent(context, UnpinActionReceiver::class.java).apply {
                    action = ACTION_REPIN
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_CONTENT, content)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    notificationId + 20000,
                    repinIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }

            ACTION_REPIN -> {
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                val content = intent.getStringExtra(EXTRA_CONTENT).orEmpty()
                helper.pinNote(notificationId, title, content, ongoing = true)
            }

            ACTION_DELETE -> {
                helper.unpinNote(notificationId)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = AppDatabase.getInstance(context).pinnedNotificationDao()
                        dao.getPinned().firstOrNull { it.id == notificationId }?.let {
                            dao.delete(it)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_UNPIN = "com.sunyue.pinnit.ACTION_UNPIN"
        const val ACTION_SNOOZE = "com.sunyue.pinnit.ACTION_SNOOZE"
        const val ACTION_REPIN = "com.sunyue.pinnit.ACTION_REPIN"
        const val ACTION_DELETE = "com.sunyue.pinnit.ACTION_DELETE"

        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_CONTENT = "extra_content"
    }
}
