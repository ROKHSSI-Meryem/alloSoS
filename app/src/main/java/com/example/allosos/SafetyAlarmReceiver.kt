package com.example.allosos

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions

class SafetyAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_CONFIRM_SAFE -> {
                SafetyAlarm.cancel(context)
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
                context.getSharedPreferences("history", Context.MODE_PRIVATE).edit()
                    .putString("lastSafetyAction", "Check-in confirmé par l'utilisateur").apply()
                showResult(context, "Confirmation enregistrée", "Merci d'avoir confirmé que vous êtes en sécurité.")
            }
            ACTION_REQUEST_HELP -> sendSafetyAlert(context, "Alerte demandée manuellement")
            ACTION_GRACE_EXPIRED -> {
                val active = context.getSharedPreferences("safety_timer", Context.MODE_PRIVATE).getBoolean("active", false)
                if (active) sendSafetyAlert(context, "Aucune confirmation reçue après la fin du minuteur")
            }
            else -> {
                val active = context.getSharedPreferences("safety_timer", Context.MODE_PRIVATE).getBoolean("active", false)
                if (!active) return
                createChannel(context)
                SafetyAlarm.scheduleGrace(context, 2)
                val safeIntent = Intent(context, SafetyAlarmReceiver::class.java).setAction(ACTION_CONFIRM_SAFE)
                val helpIntent = Intent(context, SafetyAlarmReceiver::class.java).setAction(ACTION_REQUEST_HELP)
                val safePending = PendingIntent.getBroadcast(context, 731, safeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val helpPending = PendingIntent.getBroadcast(context, 732, helpIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .setContentTitle("Allô SOS — Tout va bien ?")
                    .setContentText("Confirmez votre sécurité. Sans réponse sous 2 minutes, vos contacts autorisés seront alertés.")
                    .setStyle(NotificationCompat.BigTextStyle().bigText("Confirmez que vous êtes en sécurité. Si vous ne répondez pas sous 2 minutes, Allô SOS enverra automatiquement une alerte Firebase à vos contacts ayant accepté de recevoir vos alertes."))
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setAutoCancel(false)
                    .setOngoing(true)
                    .addAction(0, "Je suis en sécurité", safePending)
                    .addAction(0, "Alerter maintenant", helpPending)
                    .build()
                try { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) } catch (_: SecurityException) {}
            }
        }
    }

    private fun sendSafetyAlert(context: Context, reason: String) {
        val prefs = context.getSharedPreferences("safety_timer", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("active", false)) return
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            showResult(context, "Alerte non envoyée", "Connexion Firebase nécessaire. Ouvrez Allô SOS et connectez-vous.")
            return
        }
        val locationPrefs = context.getSharedPreferences("safety_location", Context.MODE_PRIVATE)
        val lat = prefs.getFloat("lat", locationPrefs.getFloat("lat", 0f)).toDouble()
        val lon = prefs.getFloat("lon", locationPrefs.getFloat("lon", 0f)).toDouble()
        if (lat == 0.0 && lon == 0.0) {
            showResult(context, "Position indisponible", "Aucune position GPS enregistrée. Ouvrez l'application pour actualiser votre position.")
            return
        }
        val payload = hashMapOf<String, Any>(
            "latitude" to lat,
            "longitude" to lon,
            "timerId" to (prefs.getString("timerId", "unknown") ?: "unknown"),
            "reason" to reason,
            "createdAt" to System.currentTimeMillis()
        )
        val pendingResult = goAsync()
        FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("sendSafetyAlert")
            .call(payload)
            .addOnSuccessListener { result ->
                SafetyAlarm.cancel(context)
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
                val data = result.getData() as? Map<*, *>
                val sent = (data?.get("sent") as? Number)?.toInt() ?: 0
                val alertId = data?.get("alertId") as? String
                if (sent > 0) {
                    showResult(context, "Alerte envoyée", "Firebase a transmis l'alerte à $sent appareil(s) autorisé(s). Ouvrez pour suivre les personnes qui viennent aider.", alertId)
                    context.getSharedPreferences("history", Context.MODE_PRIVATE).edit()
                        .putString("lastSafetyAlert", "Alerte Firebase envoyée ($sent) — $reason — $lat,$lon").apply()
                } else {
                    showResult(context, "Aucun contact joignable", "Aucun contact ou secouriste proche avec accord actif et notifications disponibles n'a reçu l'alerte.", alertId)
                }
                pendingResult.finish()
            }
            .addOnFailureListener { error ->
                val retryCount = prefs.getInt("retryCount", 0)
                if (retryCount < 3) {
                    prefs.edit().putInt("retryCount", retryCount + 1).apply()
                    SafetyAlarm.scheduleGrace(context, 1)
                }
                showResult(context, "Échec de l'alerte", "L'envoi Firebase a échoué : ${error.localizedMessage ?: "erreur réseau"}. ${if (retryCount < 3) "Nouvelle tentative dans 1 minute." else "Ouvrez Allô SOS et réessayez manuellement."}")
                pendingResult.finish()
            }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Alertes du minuteur de sécurité", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Confirmation de sécurité et alertes automatiques Allô SOS"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun showResult(context: Context, title: String, message: String, alertId: String? = null) {
        createChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (alertId != null) putExtra("OPEN_ALERT_ID", alertId)
            putExtra("SENDER_UID", FirebaseAuth.getInstance().currentUser?.uid ?: "")
        }
        val openPending = PendingIntent.getActivity(context, 8588, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title).setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openPending)
            .setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build()
        try { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID + 1, notification) } catch (_: SecurityException) {}
    }

    companion object {
        const val ACTION_TIMER_EXPIRED = "com.example.allosos.TIMER_EXPIRED"
        const val ACTION_GRACE_EXPIRED = "com.example.allosos.GRACE_EXPIRED"
        const val ACTION_CONFIRM_SAFE = "com.example.allosos.CONFIRM_SAFE"
        const val ACTION_REQUEST_HELP = "com.example.allosos.REQUEST_HELP"
        private const val CHANNEL_ID = "allos_safety_checkin"
        private const val NOTIFICATION_ID = 8501
    }
}
