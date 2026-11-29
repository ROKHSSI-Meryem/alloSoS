package com.example.allosos

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/** Gère la barre d'état, la barre de navigation et le clavier (le contenu remonte au-dessus du clavier). */
object Insets {
    fun apply(activity: Activity, root: View, backgroundColor: Int) {
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        val light = ColorUtils.calculateLuminance(backgroundColor) > 0.5
        WindowCompat.getInsetsController(activity.window, root).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(root)
    }
}

/** Habille toutes les boîtes de dialogue : carte blanche arrondie, titre, texte et boutons colorés. */
object DialogStyle {
    fun apply(ctx: Context, d: AlertDialog) {
        val density = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        d.window?.apply {
            setBackgroundDrawable(InsetDrawable(GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE); cornerRadius = dp(28).toFloat()
            }, dp(16), 0, dp(16), 0))
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        val titleId = ctx.resources.getIdentifier("alertTitle", "id", "android")
        d.findViewById<TextView>(titleId)?.apply {
            setTextColor(0xFF211C38.toInt()); setTypeface(null, Typeface.BOLD); textSize = 21f
        }
        d.findViewById<TextView>(android.R.id.message)?.apply {
            setTextColor(0xFF6D6578.toInt()); textSize = 15f; setLineSpacing(0f, 1.2f)
        }
        fun style(btn: Button?, bg: Int, fg: Int) {
            if (btn == null) return
            btn.isAllCaps = false
            btn.setTextColor(fg)
            btn.textSize = 15f
            btn.setTypeface(null, Typeface.BOLD)
            btn.minHeight = 0; btn.minimumHeight = 0; btn.minWidth = 0; btn.minimumWidth = 0
            btn.setPadding(dp(18), dp(12), dp(18), dp(12))
            btn.background = GradientDrawable().apply { setColor(bg); cornerRadius = dp(16).toFloat() }
            (btn.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
                lp.setMargins(dp(4), dp(4), dp(4), dp(4)); btn.layoutParams = lp
            }
        }
        style(d.getButton(AlertDialog.BUTTON_POSITIVE), 0xFF7852BD.toInt(), android.graphics.Color.WHITE)
        style(d.getButton(AlertDialog.BUTTON_NEGATIVE), 0xFFECE8F2.toInt(), 0xFF211C38.toInt())
        style(d.getButton(AlertDialog.BUTTON_NEUTRAL), 0xFFECE8F2.toInt(), 0xFF211C38.toInt())
    }
}

/**
 * Boîte de dialogue « carte » : pastille d'icône, titre, contenu libre et boutons arrondis.
 * Utilisée pour « Conseils sécurité » et « Mot de passe oublié ».
 */
object CardDialog {
    class Result(val dialog: AlertDialog, val positive: Button?, val negative: Button?)

    fun show(
        ctx: Context,
        icon: String,
        title: String,
        subtitle: String? = null,
        content: View? = null,
        positiveText: String,
        negativeText: String? = null,
        onNegative: (() -> Unit)? = null,
        onPositive: (Result) -> Unit,
    ): Result {
        val density = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val dark = 0xFF211C38.toInt()
        val purple = 0xFF7852BD.toInt()
        val lavender = 0xFFE8DDF8.toInt()

        val panel = android.widget.LinearLayout(ctx).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(26), dp(24), dp(20))
        }
        panel.addView(TextView(ctx).apply {
            text = icon; textSize = 28f; gravity = android.view.Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(lavender) }
        }, android.widget.LinearLayout.LayoutParams(dp(64), dp(64)))
        panel.addView(TextView(ctx).apply {
            text = title; textSize = 21f; setTextColor(dark)
            setTypeface(null, Typeface.BOLD); gravity = android.view.Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
        }, android.widget.LinearLayout.LayoutParams(-1, -2))
        if (subtitle != null) panel.addView(TextView(ctx).apply {
            text = subtitle; textSize = 14.5f; setTextColor(0xFF6D6578.toInt())
            gravity = android.view.Gravity.CENTER; setLineSpacing(0f, 1.2f)
            setPadding(0, dp(8), 0, 0)
        }, android.widget.LinearLayout.LayoutParams(-1, -2))
        if (content != null) panel.addView(content, android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })

        val dialog = AlertDialog.Builder(ctx).setView(panel).create()

        fun makeButton(label: String, bg: Int, fg: Int) = Button(ctx).apply {
            text = label; isAllCaps = false; textSize = 15f; setTextColor(fg)
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply { setColor(bg); cornerRadius = dp(16).toFloat() }
        }
        val actions = android.widget.LinearLayout(ctx).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
        }
        var neg: Button? = null
        if (negativeText != null) {
            neg = makeButton(negativeText, 0xFFECE8F2.toInt(), dark).apply {
                setOnClickListener { dialog.dismiss(); onNegative?.invoke() }
            }
            actions.addView(neg, android.widget.LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginEnd = dp(6) })
        }
        val pos = makeButton(positiveText, purple, android.graphics.Color.WHITE)
        actions.addView(pos, android.widget.LinearLayout.LayoutParams(0, dp(50), 1f).apply {
            if (negativeText != null) marginStart = dp(6)
        })
        panel.addView(actions, android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(22) })

        val result = Result(dialog, pos, neg)
        pos.setOnClickListener { onPositive(result) }

        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(InsetDrawable(GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE); cornerRadius = dp(28).toFloat()
            }, dp(16), 0, dp(16), 0))
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            decorView.let { I18n.attach(ctx, it) }
        }
        return result
    }
}
