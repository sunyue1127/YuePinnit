package com.sunyue.pinnit.system

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat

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
            .setSmallIcon(android.R.drawable.ic_menu_edit) // 先用系统内置单色图标，后续可换成自定义去遮罩图钉图标
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (contentIntent != null) {
            builder.setContentIntent(contentIntent)
        }

        // 添加一个“取消固定”按钮
        val unpinIntent = Intent(context, UnpinActionReceiver::class.java).apply {
            action = UnpinActionReceiver.ACTION_UNPIN
            putExtra(UnpinActionReceiver.EXTRA_NOTIFICATION_ID, id)
        }
        val unpinPendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            unpinIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, "取消固定", unpinPendingIntent)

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
