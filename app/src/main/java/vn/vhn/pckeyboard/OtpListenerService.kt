package vn.vhn.pckeyboard

import android.app.Notification
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Reads one-time codes out of notifications -- SMS through the messaging app's, mail
 * through the mail app's preview -- and hands them to [OtpCodes] for the keyboard to
 * offer. Nothing is stored or sent anywhere; text without a code is dropped on the spot.
 *
 * Only declared in the flavors that want it (see their manifests), and only active once
 * the user grants notification access.
 */
class OtpListenerService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.isOngoing) return
        val n = sbn.notification
        // Listener (re)connects and conversation updates re-post old messages.
        if (n.`when` > 0 && System.currentTimeMillis() - n.`when` > 5 * 60 * 1000L) return
        val text = textOf(n.extras) ?: return
        val code = OtpCodes.extract(text) ?: return
        OtpCodes.offer(code, appLabel(sbn.packageName))
    }

    private fun textOf(e: Bundle): String? {
        val parts = ArrayList<CharSequence?>()
        parts += e.getCharSequence(Notification.EXTRA_TITLE)
        // A conversation carries its history: only the newest message is news, or an
        // old code would come back with every reply.
        @Suppress("DEPRECATION")
        val messages = e.getParcelableArray(Notification.EXTRA_MESSAGES)
        val last = (messages?.lastOrNull() as? Bundle)?.getCharSequence("text")
        if (last != null) {
            parts += last
        } else {
            parts += e.getCharSequence(Notification.EXTRA_TEXT)
            parts += e.getCharSequence(Notification.EXTRA_BIG_TEXT)
            e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.let { parts.addAll(it) }
        }
        return parts.filterNotNull().joinToString("\n").takeIf { it.isNotBlank() }
    }

    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        pkg
    }
}
