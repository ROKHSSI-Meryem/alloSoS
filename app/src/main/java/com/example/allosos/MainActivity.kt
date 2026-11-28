package com.example.allosos

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.messaging.FirebaseMessaging
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private val purple = 0xFF7852BD.toInt()
    private val dark = 0xFF211C38.toInt()
    private val pale = 0xFFF8F7FC.toInt()
    private val red = 0xFFE34D61.toInt()
    private lateinit var content: LinearLayout
    private lateinit var rootLayout: LinearLayout
    private lateinit var bottomNavigation: LinearLayout
    private val navItemViews = mutableMapOf<String, LinearLayout>()
    private lateinit var locationLabel: TextView
    private var location: Location? = null
    private var homeMap: MapView? = null
    private var emergencyMap: MapView? = null
    private var emergencyListener: ListenerRegistration? = null
    private var locationCallback: LocationCallback? = null
    private var activeEmergencyId: String? = null
    private val auth by lazy { FirebaseAuth.getInstance() }

    // Contacts du téléphone affichés autour de moi sur la carte (après SOS / "Je suis en sécurité").
    private data class NearbyPerson(val name: String, val emoji: String, val point: GeoPoint)
    private var wantNearby = false
    private var needsZoom = false
    private var permissionsOpen = false
    private val singlePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { if (permissionsOpen) showPermissions() }
    private var nearby: List<NearbyPerson> = emptyList()

    private val permissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshLocation(); if (homeMap != null) startLiveLocationUpdates() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildShell()
        showHome()
        when (intent.getStringExtra("OPEN_SECTION")) {
            "timer" -> showSafetyTimer()
            "map" -> showMap()
            "history" -> showHistory()
            "settings" -> showSettings()
        }
        askPermissions()
        registerFcmToken()
        if (auth.currentUser != null && getSharedPreferences("rescue_mode", MODE_PRIVATE).getBoolean("enabled", false)) {
            try { ContextCompat.startForegroundService(this, Intent(this, RescueLocationService::class.java)) } catch (_: Exception) { }
        }
        if (intent.getBooleanExtra("OPEN_SOS", false)) confirmSos()
        intent.getStringExtra("OPEN_ALERT_ID")?.let { showEmergencyAlert(it, intent.getStringExtra("SENDER_UID") ?: "") }
    }

    private fun buildShell() {
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pale)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
        }
        scroll.addView(content, android.widget.FrameLayout.LayoutParams(-1, -2))
        rootLayout.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        bottomNavigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(7), dp(6), dp(7))
            setBackgroundColor(android.graphics.Color.WHITE)
            elevation = dp(12).toFloat()
        }
        navItemViews.clear()
        val navItems: List<Triple<String, String, () -> Unit>> = listOf(
            Triple("📞", "Appel faux", { startActivity(Intent(this, FakeCallActivity::class.java)) }),
            Triple("⏱️", "Minuteur", { showSafetyTimer() }),
            Triple("🗺️", "Carte", { showMap() }),
            Triple("🗃️", "Historique", { showHistory() }),
            Triple("⚙️", "Paramètres", { showSettings() })
        )
        navItems.forEach { (symbol, label, action) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(5), dp(4), dp(5))
                background = navBackground(false)
                setOnClickListener { action() }
            }
            item.contentDescription = label
            item.addView(TextView(this).apply {
                text = symbol
                textSize = 23f
                gravity = Gravity.CENTER
                setTextColor(purple)
            })
            navItemViews[label] = item
            bottomNavigation.addView(item, LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
        }
        rootLayout.addView(bottomNavigation, LinearLayout.LayoutParams(-1, dp(62)))
        setContentView(rootLayout)
        Insets.apply(this, rootLayout, pale)
        I18n.attach(this, rootLayout)
    }

    private fun header(title: String, subtitle: String? = null, showHome: Boolean = true, showPageTitle: Boolean = true) {
        permissionsOpen = false
        bottomNavigation.visibility = View.VISIBLE
        content.removeAllViews()
        val brand = TextView(this).apply {
            text = "✦  ALLÔ SOS"
            textSize = 20f
            setTextColor(purple)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            letterSpacing = .07f
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(12))
        }
        content.addView(brand, LinearLayout.LayoutParams(-1, -2))
        if (showPageTitle && title.isNotBlank()) text(title, 28f, dark, true)
        if (showPageTitle && subtitle != null) text(subtitle, 14f, 0xFF6D6578.toInt())
        space(12)
        val active = when {
            title.contains("Chronomètre", true) -> "Minuteur"
            title.contains("Carte", true) -> "Carte"
            title.contains("Historique", true) -> "Historique"
            title == "Paramètres" || title == "Mon profil" || title == "Langues" || title == "Autorisations" -> "Paramètres"
            else -> ""
        }
        navItemViews.forEach { (label, view) ->
            val selected = label == active
            view.background = navBackground(selected)
            view.animate().alpha(if (selected) 1f else .78f).scaleX(if (selected) 1.04f else 1f).scaleY(if (selected) 1.04f else 1f).setDuration(180).start()
        }
    }

    private fun navBackground(selected: Boolean): android.graphics.drawable.Drawable = android.graphics.drawable.GradientDrawable().apply {
        setColor(if (selected) 0xFFF0EAF9.toInt() else android.graphics.Color.TRANSPARENT)
        cornerRadius = dp(14).toFloat()
        if (selected) setStroke(dp(1), 0xFFD8C9F0.toInt())
    }
    private fun text(value: String, size: Float = 16f, color: Int = dark, bold: Boolean = false) {
        content.addView(TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(4))
        })
    }
    private fun space(h: Int) { content.addView(View(this), LinearLayout.LayoutParams(1, dp(h))) }
    private fun card(title: String, detail: String, action: () -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setBackgroundColor(0xFFFFFFFF.toInt())
            elevation = dp(2).toFloat()
            setOnClickListener { action() }
        }
        box.addView(TextView(this).apply {
            text = title; textSize = 18f; setTextColor(dark)
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        box.addView(TextView(this).apply {
            text = detail; textSize = 13f; setTextColor(0xFF716A7B.toInt())
        })
        val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(12)
        content.addView(box, lp)
    }
    private fun button(label: String, color: Int = purple, action: () -> Unit) {
        val b = Button(this).apply {
            text = label; isAllCaps = false; textSize = 15f
            setTextColor(0xFFFFFFFF.toInt()); setBackgroundColor(color)
            setOnClickListener { action() }
        }
        val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(10)
        content.addView(b, lp)
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun registerFcmToken() {
        val uid = auth.currentUser?.uid ?: return
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("users").document(uid)
                .set(mapOf(
                    "fcmTokens" to FieldValue.arrayUnion(token),
                    "displayName" to (auth.currentUser?.displayName ?: "Utilisateur Allô SOS"),
                    "email" to (auth.currentUser?.email ?: "")
                ), com.google.firebase.firestore.SetOptions.merge())
        }
    }

    private fun showHome() {
        bottomNavigation.visibility = View.GONE
        content.removeAllViews()
        content.gravity = Gravity.CENTER_HORIZONTAL
        content.addView(TextView(this).apply {
            text = "✦  ALLÔ SOS"
            textSize = 20f
            setTextColor(purple)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            letterSpacing = .07f
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(12))
        }, LinearLayout.LayoutParams(-1, -2))
        text("Votre sécurité, à portée de main", 14f, 0xFF756D80.toInt())
        space(20)

        // Large animated SOS button with expanding red pulse rings.
        val pulseArea = android.widget.FrameLayout(this)
        val size = dp(270)
        pulseArea.layoutParams = LinearLayout.LayoutParams(size, size).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(24)
        }
        val ring1 = View(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(0x22E53945)
            }
        }
        val ring2 = View(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(0x33E53945)
            }
        }
        val ringParams = android.widget.FrameLayout.LayoutParams(-1, -1, Gravity.CENTER)
        pulseArea.addView(ring1, ringParams)
        pulseArea.addView(ring2, ringParams)

        val sosCircle = TextView(this).apply {
            text = "SOS"
            gravity = Gravity.CENTER
            textSize = 23f
            setTextColor(0xFFFFFFFF.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFFFF5964.toInt(), 0xFFD50020.toInt())
            ).apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setStroke(dp(5), 0xFFFFC7CC.toInt())
            }
            elevation = dp(12).toFloat()
            setOnClickListener { confirmSos() }
        }
        val circleSize = dp(205)
        pulseArea.addView(sosCircle, android.widget.FrameLayout.LayoutParams(circleSize, circleSize, Gravity.CENTER))

        val pulseAnimation = android.view.animation.ScaleAnimation(
            0.78f, 1.08f, 0.78f, 1.08f,
            android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f,
            android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f
        ).apply {
            duration = 1500
            repeatCount = android.view.animation.Animation.INFINITE
            repeatMode = android.view.animation.Animation.RESTART
            interpolator = android.view.animation.DecelerateInterpolator()
        }
        val fadeAnimation = android.view.animation.AlphaAnimation(0.55f, 0.05f).apply {
            duration = 1500
            repeatCount = android.view.animation.Animation.INFINITE
            repeatMode = android.view.animation.Animation.RESTART
        }
        ring1.startAnimation(pulseAnimation)
        ring1.startAnimation(fadeAnimation)
        ring2.startAnimation(android.view.animation.ScaleAnimation(
            0.65f, 1.18f, 0.65f, 1.18f,
            android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f,
            android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f
        ).apply { duration = 1900; repeatCount = android.view.animation.Animation.INFINITE; repeatMode = android.view.animation.Animation.RESTART })
        content.addView(pulseArea)

        text("Accès rapides", 18f, dark, true)
        space(10)
        val grid = android.widget.GridLayout(this).apply {
            columnCount = 2
            rowCount = 2
            useDefaultMargins = false
            alignmentMode = android.widget.GridLayout.ALIGN_BOUNDS
        }
        val actions = listOf(
            Triple("📞", "Appel faux", { startActivity(Intent(this, FakeCallActivity::class.java)) }),
            Triple("⏱️", "Minuteur", { showSafetyTimer() }),
            Triple("🗺️", "Carte", { showMap() }),
            Triple("🗃️", "Historique", { showHistory() })
        )
        actions.forEach { (emoji, label, action) ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(14), dp(10), dp(14))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFFFFFFFF.toInt())
                    cornerRadius = dp(22).toFloat()
                    setStroke(dp(1), 0xFFE8E2EF.toInt())
                }
                elevation = dp(3).toFloat()
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
            }
            tile.addView(TextView(this).apply {
                text = emoji
                textSize = 34f
                gravity = Gravity.CENTER
            })
            tile.addView(TextView(this).apply {
                text = label
                textSize = 15f
                setTextColor(dark)
                setTypeface(null, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, 0)
            })
            val params = android.widget.GridLayout.LayoutParams().apply {
                width = 0
                height = dp(132)
                columnSpec = android.widget.GridLayout.spec(if (grid.childCount % 2 == 0) 0 else 1, 1f)
                rowSpec = android.widget.GridLayout.spec(grid.childCount / 2)
                setMargins(dp(5), dp(5), dp(5), dp(5))
            }
            grid.addView(tile, params)
        }
        content.addView(grid, LinearLayout.LayoutParams(-1, -2))
    }

    private fun showMap(withContacts: Boolean = true) {
        wantNearby = withContacts; nearby = emptyList()
        header("Carte en direct", null, showHome = false, showPageTitle = false)
        val status = TextView(this).apply {
            text = locationText(); textSize = 14f; setTextColor(dark)
            setPadding(dp(14), dp(12), dp(14), dp(12)); setBackgroundColor(0xFFEDE7F7.toInt())
        }
        locationLabel = status
        content.addView(status, LinearLayout.LayoutParams(-1, -2))
        space(12)
        val map = createRealMap(); homeMap = map
        map.setOnTouchListener { view, _ -> view.parent?.requestDisallowInterceptTouchEvent(true); false }
        content.addView(map, LinearLayout.LayoutParams(-1, dp(480)))
        content.addView(Button(this).apply {
            text = "📍 Actualiser ma position"; isAllCaps = false; textSize = 15f
            setTextColor(android.graphics.Color.WHITE)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(purple); cornerRadius = dp(16).toFloat() }
            minHeight = 0; minimumHeight = 0
            setOnClickListener {
                if (!hasLocationPermission()) askPermissions()
                else if (!isLocationEnabled()) startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                else { locationLabel.text = locationText(); refreshLocation(); startLiveLocationUpdates() }
            }
        }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) })
        space(8)
        if (withContacts) text("👥 Les personnes qui viennent vous aider sont affichées sur la carte.", 12f, 0xFF716A7B.toInt())
        text("🧑 Votre position GPS apparaît ici. Après un SOS, les 🚑 secouristes ne s’affichent qu’après avoir accepté de venir aider et partagé leur position.", 12f, 0xFF716A7B.toInt())
        if (!hasLocationPermission()) askPermissions()
        refreshLocation()
        startLiveLocationUpdates()
    }

    private fun createRealMap(): MapView {
        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = "AlloSOS-Android/1.6 (${packageName})"
        val osmBase = java.io.File(cacheDir, "osmdroid").apply { mkdirs() }
        osmConfig.osmdroidBasePath = osmBase
        osmConfig.osmdroidTileCache = java.io.File(osmBase, "tiles").apply { mkdirs() }
        osmConfig.tileDownloadThreads = 2
        osmConfig.tileFileSystemCacheMaxBytes = 80L * 1024L * 1024L
        osmConfig.tileFileSystemCacheTrimBytes = 60L * 1024L * 1024L
        val map = MapView(this).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            setBuiltInZoomControls(true)
            controller.setZoom(16.0)
            setUseDataConnection(true)
        }
        val saved = getSharedPreferences("safety_location", MODE_PRIVATE)
        val current = location ?: if (saved.contains("lat") && saved.contains("lon")) Location("saved").apply {
            latitude = saved.getFloat("lat", 0f).toDouble(); longitude = saved.getFloat("lon", 0f).toDouble()
        } else null
        if (current != null) {
            val point = GeoPoint(current.latitude, current.longitude)
            map.controller.setCenter(point); addEmojiMarker(map, point, "Moi", "🧑")
            needsZoom = false
            ensureNearby(); addNearbyMarkers(map)
        } else {
            needsZoom = true
            // Ne jamais afficher une position géographique inventée : le GPS sera centré dès sa lecture.
            map.controller.setCenter(GeoPoint(0.0, 0.0))
            map.controller.setZoom(2.5)
        }
        map.invalidate(); return map
    }

    private fun addEmojiMarker(map: MapView, point: GeoPoint, title: String, emoji: String, snippetText: String = "Position GPS", ring: Int = purple) {
        val marker = Marker(map).apply {
            position = point; this.title = title; snippet = snippetText; setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            icon = emojiDrawable(emoji, ring)
        }
        map.overlays.add(marker)
    }

    private fun emojiDrawable(emoji: String, ring: Int = purple): android.graphics.drawable.Drawable {
        val size = dp(48)
        val view = TextView(this).apply {
            text = emoji; textSize = 29f; gravity = Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.OVAL; setColor(android.graphics.Color.WHITE); setStroke(dp(2), ring) }
        }
        view.measure(View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, size, size)
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        return android.graphics.drawable.BitmapDrawable(resources, bitmap)
    }

    private fun currentPoint(): GeoPoint? {
        location?.let { return GeoPoint(it.latitude, it.longitude) }
        val saved = getSharedPreferences("safety_location", MODE_PRIVATE)
        return if (saved.contains("lat") && saved.contains("lon")) GeoPoint(saved.getFloat("lat", 0f).toDouble(), saved.getFloat("lon", 0f).toDouble()) else null
    }

    private fun phoneContactNames(): List<String> {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
        val out = linkedSetOf<String>()
        try {
            contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME), null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")?.use { c ->
                while (c.moveToNext() && out.size < 60) c.getString(0)?.takeIf { it.isNotBlank() }?.let { out.add(it) }
            }
        } catch (_: Exception) { }
        return out.toList()
    }

    /** Démo : positions simulées dans le code, autour de ma position (100–700 m), stables pour un même contact. */
    private fun ensureNearby() {
        if (!wantNearby || nearby.isNotEmpty()) return
        val me = currentPoint() ?: return
        val names = phoneContactNames().ifEmpty { listOf("Maman", "Papa", "Sara", "Youssef", "Mehdi") }
            .sortedBy { it.hashCode() }.take(5)
        val emojis = listOf("👩🏻", "👨🏻", "👩🏽", "👨🏽", "🧑🏻", "👩🏼", "👨🏼", "🧑🏽")
        nearby = names.map { name ->
            val h = name.hashCode().toLong() and 0x7fffffffL
            val angle = Math.toRadians((h % 360).toDouble())
            val meters = 100.0 + (h / 360 % 600)
            val dLat = meters * Math.cos(angle) / 111320.0
            val dLon = meters * Math.sin(angle) / (111320.0 * Math.cos(Math.toRadians(me.latitude)))
            NearbyPerson(name, emojis[(h % emojis.size).toInt()], GeoPoint(me.latitude + dLat, me.longitude + dLon))
        }
    }

    private fun addNearbyMarkers(map: MapView) {
        nearby.forEach { addEmojiMarker(map, it.point, it.name, it.emoji, "Contact à proximité", 0xFF218A63.toInt()) }
    }

    private fun updateMapMarker() {
        val map = homeMap ?: return
        map.overlays.clear()
        location?.let { l ->
            val point = GeoPoint(l.latitude, l.longitude)
            if (needsZoom) { map.controller.setZoom(16.0); needsZoom = false }
            map.controller.setCenter(point); addEmojiMarker(map, point, "Moi", "🧑")
            ensureNearby(); addNearbyMarkers(map)
        }
        map.invalidate()
    }

    private fun startLiveLocationUpdates() {
        if (!hasLocationPermission()) return
        startPlatformUpdates()
        val client = LocationServices.getFusedLocationProviderClient(this)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 8000L).setMinUpdateIntervalMillis(5000L).build()
        if (locationCallback == null) locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val l = result.lastLocation ?: return
                onNewLocation(l)
            }
        }
        try { client.requestLocationUpdates(request, locationCallback!!, mainLooper) } catch (_: SecurityException) {}
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun isLocationEnabled(): Boolean = try {
        androidx.core.location.LocationManagerCompat.isLocationEnabled(getSystemService(LOCATION_SERVICE) as android.location.LocationManager)
    } catch (_: Exception) { true }

    private fun onNewLocation(l: Location) {
        location = l
        getSharedPreferences("safety_location", MODE_PRIVATE).edit()
            .putFloat("lat", l.latitude.toFloat()).putFloat("lon", l.longitude.toFloat())
            .putLong("updatedAt", System.currentTimeMillis()).apply()
        if (::locationLabel.isInitialized) locationLabel.text = locationText()
        updateMapMarker()
        publishResponderLocation(l)
    }

    // Plan B sans Google Play Services : GPS / réseau directement via Android.
    private var platformListener: android.location.LocationListener? = null

    private fun startPlatformUpdates() {
        if (!hasLocationPermission()) return
        val lm = getSystemService(LOCATION_SERVICE) as android.location.LocationManager
        if (platformListener == null) platformListener = object : android.location.LocationListener {
            override fun onLocationChanged(l: Location) { onNewLocation(l) }
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        try {
            listOf(android.location.LocationManager.GPS_PROVIDER, android.location.LocationManager.NETWORK_PROVIDER).forEach { p ->
                if (lm.isProviderEnabled(p)) lm.requestLocationUpdates(p, 5000L, 0f, platformListener!!, mainLooper)
            }
        } catch (_: SecurityException) { } catch (_: IllegalArgumentException) { }
    }

    private fun stopPlatformUpdates() {
        platformListener?.let {
            try { (getSystemService(LOCATION_SERVICE) as android.location.LocationManager).removeUpdates(it) } catch (_: Exception) { }
        }
    }

    private fun lastKnownPlatformLocation(): Location? = try {
        val lm = getSystemService(LOCATION_SERVICE) as android.location.LocationManager
        lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
    } catch (_: SecurityException) { null }

    private fun publishResponderLocation(l: Location) {
        val uid = auth.currentUser?.uid ?: return
        val db = FirebaseFirestore.getInstance()
        db.collection("users").document(uid).get().addOnSuccessListener { profile ->
            if (profile.getBoolean("availableForRescue") != true) return@addOnSuccessListener
            db.collection("users").document(uid).set(mapOf("lastLocation" to mapOf("latitude" to l.latitude, "longitude" to l.longitude, "updatedAt" to FieldValue.serverTimestamp())), com.google.firebase.firestore.SetOptions.merge())
            activeEmergencyId?.let { id ->
                db.collection("emergencyAlerts").document(id).collection("responders").document(uid)
                    .set(mapOf("uid" to uid, "name" to (profile.getString("displayName") ?: "Secouriste Allô SOS"), "latitude" to l.latitude, "longitude" to l.longitude, "updatedAt" to FieldValue.serverTimestamp()), com.google.firebase.firestore.SetOptions.merge())
            }
        }
    }

    private fun showNearbyEmergencyList() {
        header("Alertes à proximité", "Alertes actives partagées avec les utilisateurs autorisés.")
        val uid = auth.currentUser?.uid ?: run { text("Connectez-vous pour consulter les alertes."); return }
        FirebaseFirestore.getInstance().collection("emergencyAlerts").whereArrayContains("recipientUids", uid).get()
            .addOnSuccessListener { result ->
                val active = result.documents.filter { it.getString("status") == "active" }
                if (active.isEmpty()) text("Aucune alerte active à proximité.")
                active.forEach { doc ->
                    card(doc.getString("senderName") ?: "Alerte SOS", "Alerte active — appuyez pour ouvrir la carte") { showEmergencyAlert(doc.id, doc.getString("senderUid") ?: "") }
                }
            }.addOnFailureListener { text("Impossible de charger les alertes : ${it.localizedMessage}") }
    }

    private fun showEmergencyAlert(alertId: String, senderUid: String) {
        header("Intervention SOS", "Suivez la position de la personne et des personnes qui viennent aider.")
        wantNearby = auth.currentUser?.uid == senderUid; nearby = emptyList()
        val map = createRealMap(); emergencyMap = map
        content.addView(map, LinearLayout.LayoutParams(-1, dp(470)))
        if (auth.currentUser?.uid != senderUid) {
            button("🚑 Je viens aider", 0xFF208A62.toInt()) {
                if (auth.currentUser == null) { toast("Connectez-vous pour participer"); return@button }
                FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("joinEmergency").call(mapOf("alertId" to alertId))
                    .addOnSuccessListener {
                        activeEmergencyId = alertId
                        getSharedPreferences("active_emergency", MODE_PRIVATE).edit().putString("alertId", alertId).apply()
                        toast("Vous êtes inscrit comme personne qui vient aider. Votre position est maintenant partagée avec la personne en détresse.")
                        startLiveLocationUpdates()
                    }
                    .addOnFailureListener { toast("Impossible de rejoindre : ${it.localizedMessage}") }
            }
            button("Arrêter le partage de ma position", red) {
                getSharedPreferences("active_emergency", MODE_PRIVATE).edit().remove("alertId").apply()
                activeEmergencyId = null
                auth.currentUser?.uid?.let { helperUid -> FirebaseFirestore.getInstance().collection("emergencyAlerts").document(alertId).collection("responders").document(helperUid).delete() }
                toast("Partage de position arrêté.")
            }
        } else {
            button("Je suis en sécurité — clôturer le SOS", 0xFF208A62.toInt()) {
                FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("closeEmergencyAlert").call(mapOf("alertId" to alertId))
                    .addOnSuccessListener { toast("Alerte clôturée."); showHome() }
                    .addOnFailureListener { toast("Impossible de clôturer : ${it.localizedMessage}") }
            }
        }
        button("Actualiser ma position sur la carte") { refreshLocation(); startLiveLocationUpdates() }
        val responderText = TextView(this).apply { text = "Chargement des personnes qui viennent aider…"; textSize = 15f; setTextColor(dark) }
        content.addView(responderText)
        emergencyListener?.remove()
        emergencyListener = FirebaseFirestore.getInstance().collection("emergencyAlerts").document(alertId).collection("responders")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                map.overlays.removeAll { it is Marker && it.title != "Moi" && it.title != "Personne en danger" && it.snippet != "Contact à proximité" }
                val names = mutableListOf<String>()
                snapshot.documents.forEach { doc ->
                    val lat = doc.getDouble("latitude") ?: return@forEach
                    val lon = doc.getDouble("longitude") ?: return@forEach
                    val name = doc.getString("name") ?: "Secouriste"
                    names.add(name)
                    addEmojiMarker(map, GeoPoint(lat, lon), name, "🚑")
                }
                responderText.text = if (names.isEmpty()) "Personne n'a encore confirmé son arrivée." else "En route pour vous aider :\n" + names.joinToString("\n") { "🚑 $it" }
                map.invalidate()
            }
        FirebaseFirestore.getInstance().collection("emergencyAlerts").document(alertId).get().addOnSuccessListener { doc ->
            val lat = doc.getDouble("latitude"); val lon = doc.getDouble("longitude")
            if (lat != null && lon != null) {
                addEmojiMarker(map, GeoPoint(lat, lon), "Personne en danger", "🆘")
                map.controller.setCenter(GeoPoint(lat, lon)); map.controller.setZoom(16.0); map.invalidate()
            }
        }
    }

    private fun showVault() {
        header("Coffre-fort sécurisé", "Accès protégé par PIN ou biométrie — à configurer.")
        val pin = getSharedPreferences("secure_vault", MODE_PRIVATE).getString("pin", null)
        if (pin == null) {
            card("Créer un code PIN", "Définissez un code local pour verrouiller l'accès au coffre") {
                val field = EditText(this).apply { hint = "Code PIN (4 à 8 chiffres)"; inputType = 2 }
                AlertDialog.Builder(this).setTitle("Créer le PIN").setView(field)
                    .setPositiveButton("Enregistrer") { _, _ ->
                        val p = field.text.toString()
                        if (p.length in 4..8 && p.all { it.isDigit() }) {
                            getSharedPreferences("secure_vault", MODE_PRIVATE).edit().putString("pin", p).apply()
                            showVault()
                        } else toast("PIN invalide")
                    }.setNegativeButton("Annuler", null).showT(this@MainActivity)
            }
        } else {
            card("Déverrouiller le coffre", "Saisissez votre PIN pour accéder aux éléments") {
                val field = EditText(this).apply { hint = "PIN"; inputType = 2 }
                AlertDialog.Builder(this).setTitle("Coffre-fort").setView(field)
                    .setPositiveButton("Déverrouiller") { _, _ ->
                        if (field.text.toString() == pin) showVaultItems() else toast("PIN incorrect")
                    }.setNegativeButton("Annuler", null).showT(this@MainActivity)
            }
        }
        card("Fiche d'urgence hors ligne", "Groupe sanguin, allergies et contacts d'urgence") { showEmergencyCard() }
    }
    private fun showVaultItems() {
        header("Mon coffre-fort", "Espace privé local — sélectionnez un type de contenu.")
        card("📷 Photos témoins", "Ajouter une photo choisie par vous") { pickMedia("image/*") }
        card("🎥 Vidéos d'urgence", "Ajouter une vidéo choisie par vous") { pickMedia("video/*") }
        card("🎙 Enregistrements audio", "Ouvrir le sélecteur de fichiers audio") { pickMedia("audio/*") }
        card("📝 Notes sécurisées", "Créer une note locale") {
            val input = EditText(this).apply { hint = "Votre note"; minLines = 4 }
            AlertDialog.Builder(this).setTitle("Nouvelle note").setView(input)
                .setPositiveButton("Enregistrer") { _, _ ->
                    getSharedPreferences("vault_notes", MODE_PRIVATE).edit()
                        .putString("note_${System.currentTimeMillis()}", input.text.toString()).apply()
                    toast("Note enregistrée localement")
                }.setNegativeButton("Annuler", null).showT(this@MainActivity)
        }
    }
    private val mediaPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) toast("Fichier sélectionné. Pour un stockage chiffré permanent, activer le coffre sécurisé final.")
    }
    private fun pickMedia(type: String) { mediaPicker.launch(type) }

    private fun showEmergencyCard() {
        header("Fiche d'urgence hors ligne", "Informations visibles même sans connexion.")
        val prefs = getSharedPreferences("emergency", MODE_PRIVATE)
        val group = EditText(this).apply { hint = "Groupe sanguin"; setText(prefs.getString("group", "")) }
        val allergies = EditText(this).apply { hint = "Allergies"; setText(prefs.getString("allergies", "")) }
        val contact = EditText(this).apply { hint = "Contact d'urgence"; setText(prefs.getString("contact", "")) }
        listOf(group, allergies, contact).forEach { content.addView(it) }
        button("Enregistrer la fiche") {
            prefs.edit().putString("group", group.text.toString())
                .putString("allergies", allergies.text.toString())
                .putString("contact", contact.text.toString()).apply()
            toast("Fiche enregistrée sur cet appareil")
        }
    }

    private fun showContacts() {
        header("Contacts de confiance", "Invitez des utilisateurs Allô SOS. Une alerte n'est envoyée qu'après leur acceptation explicite.")
        val uid = auth.currentUser?.uid
        if (uid == null) {
            text("Connectez-vous pour gérer vos contacts Allô SOS.", 14f)
            return
        }
        button("Copier mon identifiant Allô SOS") {
            val clip = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clip.setPrimaryClip(android.content.ClipData.newPlainText("Allô SOS UID", uid))
            toast("Identifiant copié : partagez-le avec votre contact")
        }
        button("Inviter un contact par son identifiant") {
            val input = EditText(this).apply { hint = "Identifiant Firebase (UID) du contact" }
            AlertDialog.Builder(this).setTitle("Invitation Allô SOS").setView(input)
                .setPositiveButton("Envoyer") { _, _ ->
                    val target = input.text.toString().trim()
                    if (target.isBlank() || target == uid) {
                        toast("Identifiant invalide")
                    } else {
                        FirebaseFunctions.getInstance("europe-west1")
                            .getHttpsCallable("inviteTrustedContact").call(mapOf("contactUid" to target))
                            .addOnSuccessListener { toast("Invitation envoyée. En attente de son accord.") }
                            .addOnFailureListener { toast("Invitation impossible : ${it.localizedMessage}") }
                    }
                }.setNegativeButton("Annuler", null).showT(this@MainActivity)
        }
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        text("Invitations reçues", 18f, dark, true)
        db.collection("users").document(uid).collection("incomingInvites")
            .whereEqualTo("status", "pending").get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    if (!isFinishing) text("Aucune invitation en attente.", 13f, 0xFF716A7B.toInt())
                } else result.documents.forEach { invite ->
                    val senderUid = invite.id
                    val senderName = invite.getString("senderName") ?: "Utilisateur Allô SOS"
                    card(senderName, "Souhaite vous ajouter comme contact de confiance. Acceptez uniquement si vous connaissez cette personne.") {
                        AlertDialog.Builder(this).setTitle("Accepter l'invitation ?")
                            .setMessage("En acceptant, vous autorisez $senderName à vous envoyer des alertes de sécurité via Allô SOS. Vous pourrez retirer cet accord plus tard.")
                            .setNegativeButton("Refuser", null)
                            .setPositiveButton("Accepter") { _, _ ->
                                FirebaseFunctions.getInstance("europe-west1")
                                    .getHttpsCallable("acceptTrustedContactInvite")
                                    .call(mapOf("senderUid" to senderUid))
                                    .addOnSuccessListener { toast("Contact accepté. Vous recevrez ses alertes de sécurité."); showContacts() }
                                    .addOnFailureListener { toast("Erreur : ${it.localizedMessage}") }
                            }.showT(this@MainActivity)
                    }
                }
            }
        text("Contacts qui peuvent recevoir mes alertes", 18f, dark, true)
        db.collection("users").document(uid).collection("trustedContacts")
            .whereEqualTo("status", "accepted").get()
            .addOnSuccessListener { result ->
                val accepted = result.documents.filter { it.getBoolean("receiveSafetyAlerts") == true }
                if (accepted.isEmpty()) text("Aucun contact autorisé pour le moment.", 13f, 0xFF716A7B.toInt())
                else accepted.forEach { relation ->
                    val contactUid = relation.id
                    val contactName = relation.getString("contactName") ?: "Contact Allô SOS"
                    card("✓ $contactName", "Autorisé à recevoir vos alertes de sécurité") {
                        AlertDialog.Builder(this).setTitle("Retirer ce contact ?")
                            .setMessage("Ce contact ne recevra plus vos alertes de sécurité.")
                            .setNegativeButton("Annuler", null)
                            .setPositiveButton("Retirer") { _, _ ->
                                FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("revokeTrustedContact")
                                    .call(mapOf("otherUid" to contactUid))
                                    .addOnSuccessListener { toast("Accord retiré"); showContacts() }
                                    .addOnFailureListener { toast("Impossible de retirer : ${it.localizedMessage}") }
                            }.showT(this@MainActivity)
                    }
                }
            }
        text("Personnes dont j'accepte les alertes", 18f, dark, true)
        db.collection("users").document(uid).collection("trustedBy").get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) text("Aucun contact ne peut encore vous envoyer d'alerte.", 13f, 0xFF716A7B.toInt())
                else result.documents.forEach { relation ->
                    val senderUid = relation.id
                    val senderName = relation.getString("displayName") ?: "Contact Allô SOS"
                    card(senderName, "Vous avez accepté de recevoir ses alertes") {
                        AlertDialog.Builder(this).setTitle("Révoquer cet accord ?")
                            .setMessage("Vous ne recevrez plus les alertes de cette personne.")
                            .setNegativeButton("Annuler", null)
                            .setPositiveButton("Révoquer") { _, _ ->
                                FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("revokeTrustedContact")
                                    .call(mapOf("otherUid" to senderUid))
                                    .addOnSuccessListener { toast("Accord révoqué"); showContacts() }
                                    .addOnFailureListener { toast("Impossible de révoquer : ${it.localizedMessage}") }
                            }.showT(this@MainActivity)
                    }
                }
            }
        space(10)
        text("La position GPS incluse dans une alerte est celle enregistrée sur votre appareil au démarrage du minuteur. Les destinataires voient cette position sur une carte. Aucune position des contacts n'est collectée pour les prévenir.", 12f, 0xFF716A7B.toInt())
    }

    private fun listPhoneContacts() {
        val names = mutableListOf<String>()
        contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")?.use { c ->
            while (c.moveToNext()) names.add("${c.getString(0)} — ${c.getString(1)}")
        }
        AlertDialog.Builder(this).setTitle("Contacts du téléphone")
            .setItems(names.take(100).toTypedArray(), null).setPositiveButton("OK", null).showT(this@MainActivity)
    }

    private fun showSafetyTimer() {
        header("Chronomètre", null, showHome = false, showPageTitle = false)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(30), dp(18), dp(30))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE)
                cornerRadius = dp(26).toFloat()
                setStroke(dp(1), 0xFFE8E2EF.toInt())
            }
            elevation = dp(3).toFloat()
        }
        panel.addView(TextView(this).apply { text = "⏱️"; textSize = 48f; gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, -2))
        val chrono = android.widget.Chronometer(this).apply {
            text = "00:00"
            textSize = 42f
            gravity = Gravity.CENTER
            setTextColor(dark)
            setTypeface(null, android.graphics.Typeface.BOLD)
            format = "%s"
            base = android.os.SystemClock.elapsedRealtime()
        }
        panel.addView(chrono, LinearLayout.LayoutParams(-1, dp(82)))
        content.addView(panel, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(22) })

        fun styledTimerButton(label: String, color: Int, action: () -> Unit): Button = Button(this).apply {
            text = label; isAllCaps = false; textSize = 15f
            setTextColor(android.graphics.Color.WHITE)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = dp(16).toFloat() }
            minHeight = 0; minimumHeight = 0
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener { action() }
        }
        lateinit var start: Button
        lateinit var restart: Button
        lateinit var safe: Button
        start = styledTimerButton("▶  Commencer", purple) {
            chrono.base = android.os.SystemClock.elapsedRealtime()
            chrono.start()
            start.visibility = View.GONE
            restart.visibility = View.VISIBLE
            safe.visibility = View.VISIBLE
        }
        restart = styledTimerButton("↻  Recommencer", purple) {
            chrono.stop()
            chrono.base = android.os.SystemClock.elapsedRealtime()
            chrono.start()
        }.apply { visibility = View.GONE }
        safe = styledTimerButton("✓  Je suis en sécurité", 0xFF218A63.toInt()) {
            chrono.stop()
            safe.visibility = View.GONE
            restart.visibility = View.GONE
            toast("Vous avez confirmé être en sécurité.")
            addHistory("Sécurité confirmée depuis le chronomètre")
            showMap(true)
        }.apply { visibility = View.GONE }
        listOf(start, restart, safe).forEach { b ->
            content.addView(b, LinearLayout.LayoutParams(-1, dp(56)).apply { bottomMargin = dp(10) })
        }
    }

    private fun showHistory() {
        header("Historique", "Journal local des actions effectuées sur cet appareil.")
        val events = getSharedPreferences("history", MODE_PRIVATE).getString("events", "") ?: ""
        text(if (events.isBlank()) "Aucune activité enregistrée." else events.replace("\\n", "\n"), 14f)
    }
    private fun settingsRow(emoji: String, title: String, detail: String, action: (() -> Unit)? = null) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE); cornerRadius = dp(22).toFloat(); setStroke(dp(1), 0xFFE8E2EF.toInt())
            }
            elevation = dp(3).toFloat()
            if (action != null) { isClickable = true; isFocusable = true; setOnClickListener { action() } }
        }
        row.addView(TextView(this).apply {
            text = emoji; textSize = 26f; gravity = Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.OVAL; setColor(0xFFF0EAF8.toInt()) }
        }, LinearLayout.LayoutParams(dp(52), dp(52)))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0) }
        col.addView(TextView(this).apply { text = title; textSize = 17f; setTextColor(dark); setTypeface(null, android.graphics.Typeface.BOLD) })
        col.addView(TextView(this).apply { text = detail; textSize = 13f; setTextColor(0xFF716A7B.toInt()) })
        row.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
    }

    private fun showProfile() {
        header("Mon profil", "Informations de votre compte Allô SOS.", showHome = false)
        val user = auth.currentUser
        if (user == null) {
            settingsRow("🧑", "Non connecté à Firebase", "Connectez-vous pour voir vos informations.")
            settingsRow("🔐", "Connexion / Inscription", "Configurer Firebase Authentication") { showAuthInfo() }
            return
        }
        val fmt = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        fun date(ms: Long?): String = if (ms == null || ms == 0L) "Non renseigné" else fmt.format(java.util.Date(ms))
        settingsRow("🧑", "Nom complet", user.displayName?.takeIf { it.isNotBlank() } ?: "Non renseigné")
        settingsRow("✉️", "Adresse e-mail", user.email ?: "Non renseigné")
        settingsRow("🆔", "Identifiant", user.uid)
        settingsRow("📅", "Compte créé le", date(user.metadata?.creationTimestamp))
        settingsRow("🕒", "Dernière connexion", date(user.metadata?.lastSignInTimestamp))
        settingsRow("✅", "E-mail vérifié", if (user.isEmailVerified) "Oui" else "Non")
        content.addView(Button(this).apply {
            text = "Déconnexion"; isAllCaps = false; textSize = 15f
            setTextColor(android.graphics.Color.WHITE)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(red); cornerRadius = dp(16).toFloat() }
            minHeight = 0; minimumHeight = 0
            setOnClickListener {
                auth.signOut(); toast("Déconnecté de Firebase")
                this@MainActivity.startActivity(Intent(this@MainActivity, AuthActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                finish()
            }
        }, LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(6) })
    }

    private fun showLanguages() {
        header("Langues", "Choisissez la langue de l'application.", showHome = false)
        val current = I18n.lang(this)
        listOf(Triple(I18n.FR, "🇫🇷", "Français"), Triple(I18n.EN, "🇬🇧", "English"), Triple(I18n.AR, "🇲🇦", "العربية")).forEach { (code, flag, name) ->
            settingsRow(flag, name, if (code == current) "✓ Langue actuelle" else "Appuyez pour choisir") {
                I18n.setLang(this, code)
                I18n.refresh(this, rootLayout)
                showLanguages()
                toast("Langue modifiée")
            }
        }
    }

    private fun openAppSettings() {
        startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }

    private fun showPermissions() {
        header("Autorisations", "Gérez les autorisations de l'application.", showHome = false)
        permissionsOpen = true
        data class Perm(val perm: String, val emoji: String, val title: String, val detail: String)
        val list = mutableListOf(
            Perm(Manifest.permission.ACCESS_FINE_LOCATION, "📍", "Localisation précise (GPS)", "Afficher votre position sur la carte et l'envoyer lors d'un SOS"),
            Perm(Manifest.permission.ACCESS_COARSE_LOCATION, "🧭", "Localisation approximative", "Position estimée si le GPS précis est indisponible"),
            Perm(Manifest.permission.READ_CONTACTS, "👥", "Contacts", "Afficher vos contacts proches de vous sur la carte")
        )
        if (Build.VERSION.SDK_INT >= 33) list.add(Perm(Manifest.permission.POST_NOTIFICATIONS, "🔔", "Notifications", "Recevoir les alertes SOS et les rappels du minuteur"))
        list.add(Perm(Manifest.permission.CAMERA, "📷", "Caméra", "Photos et vidéos d'urgence"))
        list.add(Perm(Manifest.permission.RECORD_AUDIO, "🎙️", "Microphone", "Enregistrements audio d'urgence"))
        val asked = getSharedPreferences("permissions_asked", MODE_PRIVATE)
        list.forEach { p ->
            val granted = ContextCompat.checkSelfPermission(this, p.perm) == PackageManager.PERMISSION_GRANTED
            settingsRow(p.emoji, p.title, p.detail + "\n" + if (granted) "✅ Accordée" else "❌ Non accordée — appuyez pour autoriser") {
                if (granted || (asked.getBoolean(p.perm, false) && !shouldShowRequestPermissionRationale(p.perm))) openAppSettings()
                else { asked.edit().putBoolean(p.perm, true).apply(); singlePermission.launch(p.perm) }
            }
        }
        settingsRow("🌐", "Internet", "Connexion aux services Allô SOS\n✅ Accordée automatiquement")
        settingsRow("📳", "Vibration", "Vibreur pour les appels simulés et les alertes\n✅ Accordée automatiquement")
        settingsRow("🛰️", "Service de localisation en arrière-plan", "Partage de position pendant le mode aide\n✅ Accordée automatiquement")
        settingsRow("⚙️", "Paramètres du téléphone", "Gérer toutes les autorisations de l'application") { openAppSettings() }
    }

    private fun showAuthInfo() {
        AlertDialog.Builder(this).setTitle("Authentification Firebase")
            .setMessage("Ajoutez google-services.json dans app/ puis activez Phone Authentication dans Firebase Console. Le formulaire d'inscription et de connexion doit être finalisé avec votre projet Firebase.")
            .setPositiveButton("OK", null).showT(this@MainActivity)
    }
    private fun showSettings() {
        header("Paramètres", null, showHome = false, showPageTitle = false)
        settingsRow("👤", "Profil", "Vos informations personnelles") { showProfile() }
        settingsRow("🌐", "Langues", "Français · English · العربية") { showLanguages() }
        settingsRow("🔐", "Autorisations", "GPS, contacts, caméra, micro et notifications") { showPermissions() }
        settingsRow("🛟", "Mode aide — recevoir les SOS proches", "Activez cette option pour recevoir les SOS autour de vous. Votre position GPS est utilisée en privé pour calculer la proximité; elle n'est montrée à la personne en détresse qu'après votre clic sur Je viens aider.") {
            val uid = auth.currentUser?.uid
            if (uid == null) { toast("Connectez-vous pour activer le mode aide."); return@settingsRow }
            val db = FirebaseFirestore.getInstance()
            db.collection("users").document(uid).get().addOnSuccessListener { profile ->
                val enabled = profile.getBoolean("availableForRescue") == true
                AlertDialog.Builder(this).setTitle("Mode aide")
                    .setMessage(if (enabled) "Désactiver la réception des alertes SOS proches ?" else "Acceptez-vous de recevoir les alertes SOS proches ? Pendant le mode aide, votre GPS sera envoyé de façon privée à Firebase pour calculer la proximité. Il ne sera visible à la personne en détresse qu'après votre clic sur Je viens aider.")
                    .setNegativeButton("Annuler", null).setPositiveButton(if (enabled) "Désactiver" else "Activer") { _, _ ->
                        if (!enabled) {
                            val hasLocation = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasNotifications = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                            if (!hasLocation || !hasNotifications) { toast("Autorisez la localisation et les notifications avant d'activer le mode aide."); askPermissions(); return@setPositiveButton }
                        }
                        db.collection("users").document(uid).set(mapOf("availableForRescue" to !enabled, "rescueConsentAt" to FieldValue.serverTimestamp()), com.google.firebase.firestore.SetOptions.merge())
                            .addOnSuccessListener {
                        getSharedPreferences("rescue_mode", MODE_PRIVATE).edit().putBoolean("enabled", !enabled).apply()
                        if (enabled) stopService(Intent(this, RescueLocationService::class.java))
                        else ContextCompat.startForegroundService(this, Intent(this, RescueLocationService::class.java))
                        toast(if (enabled) "Mode aide désactivé — partage GPS arrêté" else "Mode aide activé — GPS partagé pendant le mode aide")
                    }
                            .addOnFailureListener { toast("Erreur : ${it.localizedMessage}") }
                    }.showT(this@MainActivity)
            }
        }
        settingsRow("💡", "Conseils de prévention", "Quelques réflexes utiles") {
            val tips = listOf(
                "• Prévenez un proche de votre trajet.",
                "• Gardez votre téléphone chargé.",
                "• Restez dans les zones éclairées.",
                "• En cas de danger immédiat, contactez les services d'urgence locaux."
            )
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            tips.forEach { tip ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(0xFFF8F7FC.toInt()); cornerRadius = dp(16).toFloat()
                    }
                }
                row.addView(TextView(this).apply {
                    text = "✓"; textSize = 14f; gravity = Gravity.CENTER
                    setTextColor(android.graphics.Color.WHITE)
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    background = android.graphics.drawable.GradientDrawable().apply {
                        shape = android.graphics.drawable.GradientDrawable.OVAL; setColor(0xFF7852BD.toInt())
                    }
                }, LinearLayout.LayoutParams(dp(26), dp(26)).apply { marginEnd = dp(12) })
                row.addView(TextView(this).apply {
                    text = I18n.tr(this@MainActivity, tip).removePrefix("• ")
                    textSize = 15f; setTextColor(0xFF211C38.toInt()); setLineSpacing(0f, 1.15f)
                }, LinearLayout.LayoutParams(0, -2, 1f))
                list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
            }
            CardDialog.show(
                ctx = this, icon = "🛡️", title = "Conseils sécurité",
                subtitle = "Quelques réflexes utiles",
                content = list, positiveText = "Fermer"
            ) { it.dialog.dismiss() }
        }
    }

    private fun confirmSos() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(20), dp(24), dp(10))
            gravity = Gravity.CENTER_HORIZONTAL
        }
        panel.addView(TextView(this).apply {
            text = "🆘"
            textSize = 48f
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, -2))
        panel.addView(TextView(this).apply {
            text = "Envoyer une alerte SOS ?"
            textSize = 21f
            setTextColor(dark)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        }, LinearLayout.LayoutParams(-1, -2))
        panel.addView(TextView(this).apply {
            text = "Votre position GPS sera transmise aux utilisateurs proches qui ont activé le mode aide. Seuls les secouristes qui acceptent votre alerte pourront partager leur position avec vous."
            textSize = 14f
            setTextColor(0xFF716A7B.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(16))
        }, LinearLayout.LayoutParams(-1, -2))
        val dialog = AlertDialog.Builder(this).setView(panel).create()
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val cancel = Button(this).apply {
            text = "Annuler"
            isAllCaps = false
            setTextColor(dark)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFFECE8F2.toInt()); cornerRadius = dp(14).toFloat()
            }
            setOnClickListener { dialog.dismiss() }
        }
        val send = Button(this).apply {
            text = "Envoyer SOS"
            isAllCaps = false
            setTextColor(android.graphics.Color.WHITE)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(red); cornerRadius = dp(14).toFloat()
            }
            setOnClickListener { dialog.dismiss(); sendSos(); showMap(true) }
        }
        actions.addView(cancel, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginEnd = dp(8) })
        actions.addView(send, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = dp(8) })
        panel.addView(actions, LinearLayout.LayoutParams(-1, -2))
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.decorView?.let { I18n.attach(this, it) }
    }
    private fun sendSos() {
        val user = auth.currentUser
        if (user == null) { toast("Connectez-vous pour envoyer une alerte SOS."); return }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            toast("Autorisez la localisation pour envoyer votre SOS."); askPermissions(); return
        }
        toast("Recherche de votre position GPS actuelle…")
        try {
            LocationServices.getFusedLocationProviderClient(this).getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { fresh ->
                    if (fresh != null) {
                        location = fresh
                        getSharedPreferences("safety_location", MODE_PRIVATE).edit()
                            .putFloat("lat", fresh.latitude.toFloat()).putFloat("lon", fresh.longitude.toFloat())
                            .putLong("updatedAt", System.currentTimeMillis()).apply()
                        dispatchSos(fresh)
                    } else toast("GPS indisponible. Activez la localisation et réessayez.")
                }
                .addOnFailureListener { toast("Impossible de lire le GPS : ${it.localizedMessage}") }
        } catch (_: SecurityException) { toast("Autorisation GPS manquante.") }
    }

    private fun dispatchSos(loc: Location) {
        val user = auth.currentUser ?: return
        toast("Envoi de l'alerte aux personnes proches autorisées…")
        FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("sendEmergencyAlert")
            .call(mapOf("latitude" to loc.latitude, "longitude" to loc.longitude, "reason" to "SOS manuel"))
            .addOnSuccessListener { result ->
                val data = result.getData() as? Map<*, *>
                val id = data?.get("alertId") as? String
                val sent = (data?.get("sent") as? Number)?.toInt() ?: 0
                addHistory("Alerte SOS envoyée à $sent appareil(s) proche(s).")
                if (id != null) showEmergencyAlert(id, user.uid) else toast("Alerte envoyée, mais carte de suivi indisponible.")
                if (sent == 0) toast("Aucun utilisateur avec mode aide activé n'est actuellement détecté à moins de 10 km.")
            }
            .addOnFailureListener { toast("Échec de l'envoi SOS : ${it.localizedMessage}") }
    }
    private fun shareLocation(sos: Boolean = false) {
        val l = location
        val body = if (l == null) "SOS ! J'ai besoin d'aide. Position indisponible."
        else (if (sos) "SOS ! J'ai besoin d'aide. " else "Ma position : ") +
            "https://maps.google.com/?q=${l.latitude},${l.longitude}"
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, body)
        }, if (sos) "Partager l'alerte SOS" else "Partager ma position"))
    }
    private fun refreshLocation() {
        if (!hasLocationPermission()) return
        if (location == null) lastKnownPlatformLocation()?.let { onNewLocation(it) }
        try {
            val client = LocationServices.getFusedLocationProviderClient(this)
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { fresh ->
                    if (fresh != null) onNewLocation(fresh)
                    else client.lastLocation.addOnSuccessListener { old -> if (old != null) onNewLocation(old) else lastKnownPlatformLocation()?.let { onNewLocation(it) } }
                }
                .addOnFailureListener { lastKnownPlatformLocation()?.let { onNewLocation(it) } }
        } catch (_: SecurityException) { }
    }

    private fun locationText(): String = location?.let {
        "GPS : %.5f, %.5f".format(Locale.US, it.latitude, it.longitude)
    } ?: when {
        !hasLocationPermission() -> "Autorisation de localisation manquante. Appuyez sur « Actualiser ma position »."
        !isLocationEnabled() -> "Le GPS du téléphone est désactivé. Appuyez sur « Actualiser ma position »."
        else -> "Recherche de votre position GPS… Patientez quelques secondes (idéalement à l'extérieur)."
    }
    private fun askPermissions() {
        val p = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED)
            p.add(Manifest.permission.READ_CONTACTS)
        permissionRequest.launch(p.toTypedArray())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("OPEN_ALERT_ID")?.let { showEmergencyAlert(it, intent.getStringExtra("SENDER_UID") ?: "") }
    }

    override fun onResume() {
        super.onResume()
        homeMap?.onResume(); emergencyMap?.onResume()
        if (permissionsOpen) showPermissions()
        if (homeMap != null) refreshLocation()
        if (homeMap != null || emergencyMap != null) startLiveLocationUpdates()
    }

    override fun onPause() {
        homeMap?.onPause(); emergencyMap?.onPause()
        locationCallback?.let { LocationServices.getFusedLocationProviderClient(this).removeLocationUpdates(it) }
        stopPlatformUpdates()
        super.onPause()
    }

    override fun onDestroy() {
        emergencyListener?.remove()
        super.onDestroy()
    }

    private fun addHistory(entry: String) {
        val p = getSharedPreferences("history", MODE_PRIVATE)
        val old = p.getString("events", "") ?: ""
        p.edit().putString("events", "${java.text.SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(java.util.Date())} — $entry\n$old").apply()
    }
    private fun toast(s: String) = Toast.makeText(this, I18n.tr(this, s), Toast.LENGTH_LONG).show()
}
