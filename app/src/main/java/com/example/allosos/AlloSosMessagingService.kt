package com.example.allosos

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class AlloSosMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .update("fcmTokens", FieldValue.arrayUnion(token))
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val title = data["title"] ?: message.notification?.title ?: "Allô SOS — Alerte de sécurité"
        val body = data["body"] ?: message.notification?.body ?: "Une personne proche a besoin d'aide."
        val alertId = data["alertId"]
        val senderUid = data["senderUid"] ?: ""
        val openApp = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (alertId != null) putExtra("OPEN_ALERT_ID", alertId)
            putExtra("SENDER_UID", senderUid)
        }
        val pending = PendingIntent.getActivity(this, (alertId ?: System.currentTimeMillis().toString()).hashCode(), openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel("allos_contact_alerts", "Alertes SOS à proximité", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Alertes de sécurité et demandes d'aide Allô SOS"
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
            )
        }
        val notification = NotificationCompat.Builder(this, "allos_contact_alerts")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pending).setAutoCancel(true).build()
        try { getSystemService(NotificationManager::class.java).notify((alertId ?: System.currentTimeMillis().toString()).hashCode(), notification) }
        catch (_: SecurityException) { }
    }
}
