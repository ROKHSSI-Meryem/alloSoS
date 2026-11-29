package com.example.allosos

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class RescueLocationService : Service() {
    private var callback: LocationCallback? = null
    private var lastConsentCheck = 0L

    override fun onCreate() {
        super.onCreate()
        if (!getSharedPreferences("rescue_mode", MODE_PRIVATE).getBoolean("enabled", false)) { stopSelf(); return }
        createChannel()
        val open = PendingIntent.getActivity(this, 9901, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("Allô SOS — Mode aide actif")
            .setContentText("Votre GPS est partagé de façon sécurisée pour recevoir les SOS proches.")
            .setContentIntent(open).setOngoing(true).setCategory(NotificationCompat.CATEGORY_SERVICE).build()
        startForeground(NOTIFICATION_ID, notification)
        beginLocationUpdates()
    }

    private fun beginLocationUpdates() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: run { stopSelf(); return }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) { stopSelf(); return }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 20000L).setMinUpdateIntervalMillis(10000L).build()
        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val db = FirebaseFirestore.getInstance()
                if (System.currentTimeMillis() - lastConsentCheck > 60000L) {
                    lastConsentCheck = System.currentTimeMillis()
                    db.collection("users").document(uid).get().addOnSuccessListener { profile ->
                        if (profile.getBoolean("availableForRescue") != true) stopSelf()
                    }
                }
                db.collection("users").document(uid).set(
                    mapOf("lastLocation" to mapOf("latitude" to loc.latitude, "longitude" to loc.longitude, "updatedAt" to FieldValue.serverTimestamp())),
                    com.google.firebase.firestore.SetOptions.merge()
                )
                val alertId = getSharedPreferences("active_emergency", MODE_PRIVATE).getString("alertId", null)
                if (alertId != null) {
                    db.collection("emergencyAlerts").document(alertId).collection("responders").document(uid)
                        .set(mapOf("uid" to uid, "name" to (FirebaseAuth.getInstance().currentUser?.displayName ?: "Secouriste Allô SOS"),
                            "latitude" to loc.latitude, "longitude" to loc.longitude, "updatedAt" to FieldValue.serverTimestamp(), "status" to "on_the_way"),
                            com.google.firebase.firestore.SetOptions.merge())
                }
            }
        }
        try { LocationServices.getFusedLocationProviderClient(this).requestLocationUpdates(request, callback!!, mainLooper) }
        catch (_: SecurityException) { stopSelf() }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Mode aide Allô SOS", NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!getSharedPreferences("rescue_mode", MODE_PRIVATE).getBoolean("enabled", false)) { stopSelf(); return START_NOT_STICKY }
        return START_STICKY
    }

    override fun onDestroy() {
        callback?.let { LocationServices.getFusedLocationProviderClient(this).removeLocationUpdates(it) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL = "allos_rescue_location"
        const val NOTIFICATION_ID = 9902
    }
}
