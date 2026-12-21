package com.sunyue.pinnit.system

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.sunyue.pinnit.R

class PinNotificationHelper(private val context: Context) {

    private val manager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "常驻通知钉",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "用于固定重要便签或匹配关键字的通知"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun pinNote(
        id: Int,
        title: String,
        content: String,
        ongoing: Boolean = true,
        contentIntent: PendingIntent? = null
    ) {
        ensureChannel()
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pin_small) // 纯白透明底图钉，修复状态栏颜色异常
            .setColor(0xFFD95333.toInt())           // Pinnit 暖橘强调色
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setShowWhen(true)

        if (contentIntent != null) {
            builder.setContentIntent(contentIntent)
        }

        // 1. 取消钉选
        val unpinPendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, UnpinActionReceiver::class.java).apply {
                action = UnpinActionReceiver.ACTION_UNPIN
                putExtra(UnpinActionReceiver.EXTRA_NOTIFICATION_ID, id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, "取消钉选", unpinPendingIntent)

        // 2. Snooze 30m
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            id + 10000,
            Intent(context, UnpinActionReceiver::class.java).apply {
                action = UnpinActionReceiver.ACTION_SNOOZE
                putExtra(UnpinActionReceiver.EXTRA_NOTIFICATION_ID, id)
                putExtra(UnpinActionReceiver.EXTRA_TITLE, title)
                putExtra(UnpinActionReceiver.EXTRA_CONTENT, content)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, "Snooze 30m", snoozePendingIntent)

        // 3. 删除
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            id + 30000,
            Intent(context, UnpinActionReceiver::class.java).apply {
                action = UnpinActionReceiver.ACTION_DELETE
                putExtra(UnpinActionReceiver.EXTRA_NOTIFICATION_ID, id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, "删除", deletePendingIntent)

        manager.notify(id, builder.build())
    }

    fun unpinNote(id: Int) {
        manager.cancel(id)
    }

    companion object {
        const val CHANNEL_ID = "yue_pinnit_pinned_channel"

        fun isListenerEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            )
            return flat?.contains(context.packageName) == true
        }

        fun openListenerSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
