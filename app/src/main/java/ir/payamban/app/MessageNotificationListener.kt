package ir.payamban.app

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification
import org.json.JSONArray
import org.json.JSONObject

class MessageNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        val appName = when (pkg) {
            "com.whatsapp" -> "واتساپ"
            "org.telegram.messenger", "org.thunderdog.challegram" -> "تلگرام"
            else -> return
        }
        val n = sbn.notification ?: return
        val extras = n.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (text.isBlank() || text == "پیام جدید" || text == "New message") return

        val prefs = getSharedPreferences("payamban_store", MODE_PRIVATE)
        val old = try { JSONArray(prefs.getString("messages", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
        val item = JSONObject().apply {
            put("id", "${sbn.key}_${sbn.postTime}")
            put("app", appName)
            put("sender", title.ifBlank { appName })
            put("body", text)
            put("time", sbn.postTime)
        }
        val next = JSONArray()
        next.put(item)
        for (i in 0 until old.length()) {
            val existing = old.optJSONObject(i) ?: continue
            if (existing.optString("id") != item.optString("id")) next.put(existing)
            if (next.length() >= 500) break
        }
        prefs.edit().putString("messages", next.toString()).apply()
    }
}
