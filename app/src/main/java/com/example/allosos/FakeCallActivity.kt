package com.example.allosos

import android.app.Activity
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Appels de démonstration entièrement fictifs : aucun numéro réel n'est composé. */
class FakeCallActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var ringtone: Ringtone? = null
    private var seconds = 0
    private var callStarted = false
    private lateinit var root: LinearLayout
    private lateinit var timer: TextView
    private var vibrator: Vibrator? = null
    private var selectedName = "Maman"
    private var selectedEmoji = "👩🏻"
    private var selectedNumber = "Contact fictif"

    private data class FakeContact(val name: String, val emoji: String, val subtitle: String)
    private val contacts = listOf(
        FakeContact("Maman", "👩🏻", "Contact familial"),
        FakeContact("Papa", "👨🏻", "Contact familial"),
        FakeContact("Sara", "👩🏽", "Amie"),
        FakeContact("Youssef", "👨🏽", "Ami"),
        FakeContact("Mehdi", "🧑🏻", "Contact de confiance")
    )

    private val tick = object : Runnable {
        override fun run() {
            seconds++
            timer.text = "%02d:%02d".format(seconds / 60, seconds % 60)
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as? Vibrator
        }
        showContacts()
    }

    private fun showRoot() {
        val bg = (root.background as? android.graphics.drawable.ColorDrawable)?.color ?: 0xFFF8F7FC.toInt()
        val wrap = android.widget.FrameLayout(this).apply { setBackgroundColor(bg) }
        wrap.addView(root, android.widget.FrameLayout.LayoutParams(-1, -1))
        setContentView(wrap)
        Insets.apply(this, wrap, bg)
        I18n.attach(this, wrap)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun baseLayout(background: Int = 0xFFF7F5FA.toInt()): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(18), dp(18), dp(18), dp(22))
        setBackgroundColor(background)
    }

    private fun addText(parent: LinearLayout, value: String, size: Float, color: Int, bold: Boolean = false, gravityValue: Int = Gravity.START) {
        parent.addView(TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = gravityValue
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }, LinearLayout.LayoutParams(-1, -2))
    }

    private val purple = 0xFF7852BD.toInt()
    private val dark = 0xFF211C38.toInt()

    private fun showContacts() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFF8F7FC.toInt())
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val pageContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
        }
        pageContent.addView(TextView(this).apply {
            text = "✦  ALLÔ SOS"
            textSize = 20f
            setTextColor(purple)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            letterSpacing = .07f
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(12))
        }, LinearLayout.LayoutParams(-1, -2))
        pageContent.addView(TextView(this).apply {
            text = "CONTACTS"
            textSize = 12f
            setTextColor(purple)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(8))
        }, LinearLayout.LayoutParams(-1, -2))

        contacts.forEach { contact ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(android.graphics.Color.WHITE)
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(1), 0xFFE9E4EF.toInt())
                }
                elevation = dp(2).toFloat()
            }
            val avatar = TextView(this).apply {
                text = contact.emoji
                textSize = 26f
                gravity = Gravity.CENTER
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(0xFFF0EAF8.toInt())
                }
            }
            card.addView(avatar, LinearLayout.LayoutParams(dp(50), dp(50)))
            val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(8), 0) }
            details.addView(TextView(this).apply {
                text = contact.name; textSize = 17f; setTextColor(dark)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                maxLines = 1
            })
            details.addView(TextView(this).apply {
                text = contact.subtitle; textSize = 12f; setTextColor(0xFF777184.toInt())
                maxLines = 2
            })
            card.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
            val call = TextView(this).apply {
                text = "📞"
                textSize = 20f
                gravity = Gravity.CENTER
                contentDescription = "Appeler ${contact.name}"
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(0xFF218A63.toInt())
                }
                setOnClickListener {
                    selectedName = contact.name
                    selectedEmoji = contact.emoji
                    selectedNumber = "Contact fictif"
                    startRingingScreen()
                }
            }
            card.addView(call, LinearLayout.LayoutParams(dp(46), dp(46)))
            pageContent.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        scroll.addView(pageContent, android.widget.FrameLayout.LayoutParams(-1, -2))
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        addBottomNavigation(root, "calls")
        showRoot()
    }

    /** Même barre de navigation que MainActivity. */
    private fun addBottomNavigation(parent: LinearLayout, active: String) {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(7), dp(6), dp(7))
            setBackgroundColor(android.graphics.Color.WHITE)
            elevation = dp(12).toFloat()
        }
        val items = listOf(
            Triple("📞", "Appel faux", "calls"),
            Triple("⏱️", "Minuteur", "timer"),
            Triple("🗺️", "Carte", "map"),
            Triple("🗃️", "Historique", "history"),
            Triple("⚙️", "Paramètres", "settings")
        )
        items.forEach { (emoji, label, key) ->
            val selected = key == active
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(5), dp(4), dp(5))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(if (selected) 0xFFF0EAF9.toInt() else android.graphics.Color.TRANSPARENT)
                    cornerRadius = dp(14).toFloat()
                    if (selected) setStroke(dp(1), 0xFFD8C9F0.toInt())
                }
                alpha = if (selected) 1f else .78f
                setOnClickListener {
                    if (key == "calls") return@setOnClickListener
                    startActivity(Intent(this@FakeCallActivity, MainActivity::class.java).putExtra("OPEN_SECTION", key))
                    finish()
                }
            }
            item.contentDescription = label
            item.addView(TextView(this).apply {
                text = emoji
                textSize = 23f
                gravity = Gravity.CENTER
                setTextColor(purple)
            })
            if (selected) item.animate().scaleX(1.04f).scaleY(1.04f).setDuration(180).start()
            bar.addView(item, LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
        }
        parent.addView(bar, LinearLayout.LayoutParams(-1, dp(62)))
    }

    private fun roundButton(symbol: String, label: String, color: Int, action: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(TextView(this@FakeCallActivity).apply {
                text = symbol
                textSize = 28f
                setTextColor(android.graphics.Color.WHITE)
                gravity = Gravity.CENTER
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(color)
                }
                elevation = dp(6).toFloat()
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(dp(74), dp(74)))
            addView(TextView(this@FakeCallActivity).apply {
                text = label
                textSize = 14f
                setTextColor(0xFFD9D2E8.toInt())
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, 0)
            }, LinearLayout.LayoutParams(-2, -2))
        }

    private fun startRingingScreen() {
        root = baseLayout(0xFF101B2B.toInt()).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(40), dp(24), dp(56))
        }
        addText(root, "Allô SOS  •  APPEL SIMULÉ", 13f, 0xFFD9D2E8.toInt(), true, Gravity.CENTER)
        root.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
        addText(root, selectedEmoji, 92f, android.graphics.Color.WHITE, false, Gravity.CENTER)
        addText(root, selectedName, 32f, android.graphics.Color.WHITE, true, Gravity.CENTER)
        addText(root, selectedNumber, 15f, 0xFFD4D0E2.toInt(), false, Gravity.CENTER)
        addText(root, "Appel entrant…", 16f, 0xFFD4D0E2.toInt(), false, Gravity.CENTER)
        root.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        actions.addView(roundButton("✕", "Refuser", 0xFFE34D61.toInt()) { stopRinging(); showContacts() },
            LinearLayout.LayoutParams(0, -2, 1f))
        actions.addView(roundButton("📞", "Décrocher", 0xFF218A63.toInt()) { answerCall() },
            LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(actions, LinearLayout.LayoutParams(-1, -2))
        showRoot()
        playRingtoneAndVibration()
    }

    private fun playRingtoneAndVibration() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(this, uri)
            ringtone?.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) ringtone?.isLooping = true
            ringtone?.play()
        } catch (_: Exception) { }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 500), 0))
            else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 700, 500), 0)
            }
        } catch (_: Exception) { }
    }

    private fun stopRinging() {
        try { ringtone?.stop() } catch (_: Exception) { }
        ringtone = null
        try { vibrator?.cancel() } catch (_: Exception) { }
    }

    private fun answerCall() {
        stopRinging()
        callStarted = true
        seconds = 0
        root = baseLayout(0xFF101B2B.toInt()).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(40), dp(24), dp(56))
        }
        addText(root, "Allô SOS  •  APPEL EN COURS", 13f, 0xFFD9D2E8.toInt(), true, Gravity.CENTER)
        root.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
        addText(root, selectedEmoji, 92f, android.graphics.Color.WHITE, false, Gravity.CENTER)
        addText(root, selectedName, 32f, android.graphics.Color.WHITE, true, Gravity.CENTER)
        timer = TextView(this).apply {
            text = "00:00"; textSize = 24f; setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER; setPadding(dp(8), dp(12), dp(8), dp(12))
        }
        root.addView(timer)
        addText(root, "Simulation d'appel — aucun réseau téléphonique utilisé.", 13f, 0xFFD4D0E2.toInt(), false, Gravity.CENTER)
        root.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
        root.addView(roundButton("📞", "Terminer", 0xFFE34D61.toInt()) { handler.removeCallbacks(tick); showContacts() },
            LinearLayout.LayoutParams(-2, -2))
        showRoot()
        handler.post(tick)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        stopRinging()
        super.onDestroy()
    }
}
