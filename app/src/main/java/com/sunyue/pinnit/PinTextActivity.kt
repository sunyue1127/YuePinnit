package com.sunyue.pinnit

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.sunyue.pinnit.data.AppDatabase
import com.sunyue.pinnit.data.PinnedNotificationEntity
import com.sunyue.pinnit.system.PinNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PinTextActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim().orEmpty()
        if (text.isNotEmpty()) {
            CoroutineScope(Dispatchers.IO).launch {
                val record = PinnedNotificationEntity(
                    sourcePackage = packageName,
                    title = text.take(24),
                    content = text,
                    matchedKeyword = "选中固定",
                    isPinned = true
                )
                val id = AppDatabase.getInstance(applicationContext).pinnedNotificationDao().insert(record).toInt()
                PinNotificationHelper(applicationContext).pinNote(id, record.title, record.content, ongoing = true)
            }
            Toast.makeText(this, "已固定到通知栏", Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}
