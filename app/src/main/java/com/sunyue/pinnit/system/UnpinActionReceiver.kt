package com.sunyue.pinnit.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sunyue.pinnit.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UnpinActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_UNPIN) return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (notificationId == -1) return

        PinNotificationHelper(context).unpinNote(notificationId)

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

    companion object {
        const val ACTION_UNPIN = "com.sunyue.pinnit.ACTION_UNPIN"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
