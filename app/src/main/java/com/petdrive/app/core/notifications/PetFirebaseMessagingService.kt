package com.petdrive.app.core.notifications

import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.petdrive.app.MainActivity
import com.petdrive.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val REMINDER_NOTIFICATION_CHANNEL_ID = "recordatorios"

/// FCM notification-payload messages (see the backend's apps/notifications/push.py)
/// auto-display via the system tray when the app is backgrounded/killed, but only
/// reach onMessageReceived -- and need to be shown manually -- when the app is in the
/// foreground. This mirrors that: the channel/permission setup lives in PetApp.kt.
class PetFirebaseMessagingService : FirebaseMessagingService() {
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onNewToken(token: String) {
        scope.launch { PushTokenManager.registerToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Silent badge-update push (see apps/notifications/push.py's
        // send_overdue_count_update) -- data-only, no notification/title, handled
        // entirely by rebuilding the badge-faking notification from the carried count.
        message.data["overdue_count"]?.toIntOrNull()?.let {
            OverdueBadgeManager.show(this, it)
            return
        }
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"].orEmpty()
        val manager = NotificationManagerCompat.from(this)
        // Guards the API 33+ POST_NOTIFICATIONS runtime permission: notify() throws a
        // SecurityException if the user denied it, which would otherwise crash this
        // background service.
        if (!manager.areNotificationsEnabled()) return
        // Without a content intent, tapping this notification does nothing -- FCM only
        // auto-launches the app on tap for its own tray-displayed notifications (when the
        // app is backgrounded/killed), not for ones built here by hand.
        val contentIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            contentIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(this, REMINDER_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
