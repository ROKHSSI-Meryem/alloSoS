package com.example.allosos

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val dark = Color.rgb(28, 22, 49)
    private val violet = Color.rgb(120, 82, 189)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        window.decorView.systemUiVisibility = 0

        val root = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(30, 22, 55), Color.rgb(67, 43, 105), Color.rgb(29, 23, 49))
            )
        }

        // Soft decorative glow
        val glow = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x227F5BD0)
            }
            alpha = 0f
        }
        val glowSize = dp(310)
        root.addView(glow, FrameLayout.LayoutParams(glowSize, glowSize, Gravity.CENTER))
        glow.animate().alpha(1f).setDuration(900).start()

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        root.addView(center, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))

        val logoStage = FrameLayout(this)
        val stageSize = dp(224)
        center.addView(logoStage, LinearLayout.LayoutParams(stageSize, stageSize))

        fun ring(size: Int, stroke: Int, alpha: Int): View = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke(dp(stroke), Color.argb(alpha, 207, 185, 255))
            }
            val lp = FrameLayout.LayoutParams(dp(size), dp(size), Gravity.CENTER)
            logoStage.addView(this, lp)
        }
        val ringOuter = ring(210, 1, 105)
        val ringInner = ring(184, 2, 145)
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.logo_allosos)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Logo Allô SOS"
            elevation = dp(12).toFloat()
            alpha = 0f
            scaleX = .55f
            scaleY = .55f
        }
        logoStage.addView(logo, FrameLayout.LayoutParams(dp(142), dp(142), Gravity.CENTER))

        val name = TextView(this).apply {
            text = "Allô SOS"
            textSize = 35f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            letterSpacing = .04f
            alpha = 0f
            translationY = dp(18).toFloat()
            setShadowLayer(18f, 0f, 3f, 0x887F5BD0.toInt())
        }
        center.addView(name, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(15) })

        val tagline = TextView(this).apply {
            text = "Un appel. Une aide. Une présence."
            textSize = 14f
            setTextColor(0xFFE5DDF4.toInt())
            gravity = Gravity.CENTER
            letterSpacing = .025f
            alpha = 0f
        }
        center.addView(tagline, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        val pulse = ValueAnimator.ofFloat(1f, 1.12f).apply {
            duration = 1500
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { value ->
                val s = value.animatedValue as Float
                ringInner.scaleX = s; ringInner.scaleY = s
                ringInner.alpha = 1.25f - (s - 1f) * 3f
            }
        }
        pulse.start()
        val outerPulse = ValueAnimator.ofFloat(1f, 1.16f).apply {
            duration = 2100
            startDelay = 250
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { value ->
                val s = value.animatedValue as Float
                ringOuter.scaleX = s; ringOuter.scaleY = s
                ringOuter.alpha = 1f - (s - 1f) * 3.2f
            }
        }
        outerPulse.start()

        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(logo, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(logo, View.SCALE_X, .55f, 1.08f, 1f),
                ObjectAnimator.ofFloat(logo, View.SCALE_Y, .55f, 1.08f, 1f)
            )
            duration = 1050
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
        name.animate().alpha(1f).translationY(0f).setStartDelay(450).setDuration(850).setInterpolator(AccelerateDecelerateInterpolator()).start()
        tagline.animate().alpha(1f).setStartDelay(900).setDuration(800).start()

        setContentView(root)
        I18n.attach(this, root)
        handler.postDelayed({
            startActivity(Intent(this, AuthActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }, 3100)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
