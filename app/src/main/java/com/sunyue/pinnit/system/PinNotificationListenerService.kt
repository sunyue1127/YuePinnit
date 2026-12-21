package com.sunyue.pinnit.system

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.sunyue.pinnit.data.AppDatabase
import com.sunyue.pinnit.data.PinnedNotificationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PinNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        // 忽略本应用发出的通知，防止死循环
        if (sbn.packageName == packageName) return

        val extras = sbn.notification.extras ?: return
        val title = extras.getString(Notification.EXTRA_TITLE).orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val fullContent = if (bigText.isNotBlank()) bigText else text
        val combinedText = "$title $fullContent".trim()
        if (combinedText.isBlank()) return

        serviceScope.launch {
            val db = AppDatabase.getInstance(applicationContext)
            val activeRules = db.pinRuleDao().getEnabledRules()

            val matchedRule = activeRules.firstOrNull { rule ->
                val packageMatch = rule.targetPackage.isNullOrBlank() ||
                    rule.targetPackage == sbn.packageName
                val textMatch = if (rule.isRegex) {
                    runCatching {
                        Regex(rule.keyword, RegexOption.IGNORE_CASE).containsMatchIn(combinedText)
                    }.getOrDefault(false)
                } else {
                    combinedText.contains(rule.keyword, ignoreCase = true)
                }
                packageMatch && textMatch
            } ?: return@launch

            val displayTitle = title.ifBlank { "来自 ${sbn.packageName}" }
            val record = PinnedNotificationEntity(
                sourcePackage = sbn.packageName,
                title = displayTitle,
                content = fullContent,
                matchedKeyword = matchedRule.keyword,
                isPinned = true
            )
            val insertedId = db.pinnedNotificationDao().insert(record).toInt()

            PinNotificationHelper(applicationContext).pinNote(
                id = insertedId,
                title = displayTitle,
                content = fullContent,
                ongoing = true,
                contentIntent = sbn.notification.contentIntent
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
