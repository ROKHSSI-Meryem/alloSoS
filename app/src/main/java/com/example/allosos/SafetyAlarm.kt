package com.example.allosos

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

object SafetyAlarm {
    private const val TIMER_REQUEST = 721
    private const val GRACE_REQUEST = 722

    fun schedule(context: Context, minutes: Int, latitude: Double, longitude: Double, onReady: (Boolean) -> Unit = {}) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) { onReady(false); return }
        val timerId = "timer_${System.currentTimeMillis()}"
        val startedAt = System.currentTimeMillis()
        context.getSharedPreferences("safety_timer", Context.MODE_PRIVATE).edit()
            .putBoolean("active", true)
            .putString("timerId", timerId)
            .putFloat("lat", latitude.toFloat())
            .putFloat("lon", longitude.toFloat())
            .putLong("startedAt", startedAt)
            .putInt("retryCount", 0)
            .apply()
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .collection("activeSafetyTimers").document("current")
            .set(mapOf("timerId" to timerId, "status" to "active", "latitude" to latitude,
                "longitude" to longitude, "startedAt" to startedAt,
                "expiresAt" to startedAt + minutes * 60_000L))
            .addOnSuccessListener {
                val intent = Intent(context, SafetyAlarmReceiver::class.java).setAction(SafetyAlarmReceiver.ACTION_TIMER_EXPIRED)
                val pending = PendingIntent.getBroadcast(context, TIMER_REQUEST, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val at = System.currentTimeMillis() + minutes * 60_000L
                if (Build.VERSION.SDK_INT >= 23) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
                else alarm.set(AlarmManager.RTC_WAKEUP, at, pending)
                onReady(true)
            }
            .addOnFailureListener {
                context.getSharedPreferences("safety_timer", Context.MODE_PRIVATE).edit().putBoolean("active", false).apply()
                onReady(false)
            }
    }

    fun scheduleGrace(context: Context, minutes: Int = 2) {
        val intent = Intent(context, SafetyAlarmReceiver::class.java).setAction(SafetyAlarmReceiver.ACTION_GRACE_EXPIRED)
        val pending = PendingIntent.getBroadcast(context, GRACE_REQUEST, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val at = System.currentTimeMillis() + minutes * 60_000L
        if (Build.VERSION.SDK_INT >= 23) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        else alarm.set(AlarmManager.RTC_WAKEUP, at, pending)
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(
            TIMER_REQUEST to SafetyAlarmReceiver.ACTION_TIMER_EXPIRED,
            GRACE_REQUEST to SafetyAlarmReceiver.ACTION_GRACE_EXPIRED
        ).forEach { (request, action) ->
            val pending = PendingIntent.getBroadcast(context, request,
                Intent(context, SafetyAlarmReceiver::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            alarm.cancel(pending)
            pending.cancel()
        }
        context.getSharedPreferences("safety_timer", Context.MODE_PRIVATE).edit().putBoolean("active", false).apply()
        FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
            FirebaseFirestore.getInstance().collection("users").document(uid)
                .collection("activeSafetyTimers").document("current").delete()
        }
    }
}
