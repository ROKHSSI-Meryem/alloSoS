package com.example.allosos

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class AuthActivity : AppCompatActivity() {
    private val purple = 0xFF7852BD.toInt()
    private val dark = 0xFF211C38.toInt()
    private val red = 0xFFE34D61.toInt()
    private lateinit var email: EditText
    private lateinit var password: EditText
    private lateinit var name: EditText
    private lateinit var confirm: EditText
    private lateinit var title: TextView
    private lateinit var submit: Button
    private lateinit var switchMode: TextView
    private lateinit var nameBox: LinearLayout
    private lateinit var confirmBox: LinearLayout
    private lateinit var nameLabel: TextView
    private lateinit var confirmLabel: TextView
    private lateinit var progress: ProgressBar
    private lateinit var authScroll: ScrollView
    private var registerMode = false
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (auth.currentUser != null) {
            openApp()
            return
        }
        buildUi()
    }

    private fun buildUi() {
        window.statusBarColor = dark
        window.navigationBarColor = 0xFFF8F7FC.toInt()
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setBackgroundColor(0xFFF8F7FC.toInt())
        }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(18), dp(20), dp(28))
        }

        // Branded hero header
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(22), dp(18), dp(24))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF211C38.toInt(), 0xFF65449A.toInt(), 0xFF39275D.toInt())
            ).apply { cornerRadius = dp(26).toFloat() }
            elevation = dp(5).toFloat()
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.logo_allosos)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Logo Allô SOS"
            elevation = dp(8).toFloat()
        }
        hero.addView(logo, LinearLayout.LayoutParams(dp(94), dp(94)))
        hero.addView(TextView(this).apply {
            text = "Allô SOS"
            textSize = 28f
            setTextColor(android.graphics.Color.WHITE)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            letterSpacing = .035f
            setPadding(0, dp(8), 0, dp(3))
        })
        hero.addView(TextView(this).apply {
            text = "Votre sécurité, à portée de main."
            textSize = 13f
            setTextColor(0xFFE7DFF4.toInt())
            gravity = Gravity.CENTER
        })
        page.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(20) })

        // Login form card
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(18))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE)
                cornerRadius = dp(23).toFloat()
                setStroke(dp(1), 0xFFECE7F3.toInt())
            }
            elevation = dp(3).toFloat()
        }
        title = TextView(this).apply {
            textSize = 23f
            setTextColor(dark)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            gravity = Gravity.START
            setPadding(0, 0, 0, dp(5))
        }
        form.addView(title)
        form.addView(TextView(this).apply {
            text = "Connectez-vous pour continuer en toute sérénité."
            textSize = 12.5f
            setTextColor(0xFF827B8C.toInt())
            setPadding(0, 0, 0, dp(17))
        })

        nameLabel = fieldLabel("Nom complet")
        form.addView(nameLabel)
        nameBox = fieldBox(form, "Votre nom complet").also { name = it.getChildAt(0) as EditText }
        form.addView(fieldLabel("Adresse e-mail"))
        email = fieldBox(form, "exemple@email.com", "textEmailAddress").getChildAt(0) as EditText
        form.addView(fieldLabel("Mot de passe"))
        password = fieldBox(form, "Votre mot de passe", "textPassword").getChildAt(0) as EditText
        confirmLabel = fieldLabel("Confirmer le mot de passe")
        form.addView(confirmLabel)
        confirmBox = fieldBox(form, "Confirmez votre mot de passe", "textPassword").also {
            confirm = it.getChildAt(0) as EditText
        }

        submit = Button(this).apply {
            text = "Se connecter"
            isAllCaps = false
            textSize = 16f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(-1)
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xFF7852BD.toInt(), 0xFF6240A5.toInt())
            ).apply { cornerRadius = dp(15).toFloat() }
            elevation = dp(3).toFloat()
            setOnClickListener { submitAuth() }
        }
        form.addView(submit, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(12) })
        progress = ProgressBar(this).apply { visibility = View.GONE }
        form.addView(progress)

        val forgot = TextView(this).apply {
            text = "Mot de passe oublié ?"
            textSize = 13.5f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(purple)
            gravity = Gravity.CENTER
            setPadding(0, dp(15), 0, dp(8))
            setOnClickListener { resetPassword() }
        }
        form.addView(forgot)
        switchMode = TextView(this).apply {
            textSize = 13.5f
            setTextColor(dark)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(10))
            setOnClickListener {
                registerMode = !registerMode
                updateMode()
            }
        }
        form.addView(switchMode)
        page.addView(form, LinearLayout.LayoutParams(-1, -2))
        page.addView(TextView(this).apply {
            text = "Vos informations restent protégées. Votre position est partagée uniquement selon les autorisations accordées."
            textSize = 11f
            setTextColor(0xFF8A8393.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(16), dp(12), dp(4))
        })
        scroll.addView(page)
        authScroll = scroll
        setContentView(scroll)
        Insets.apply(this, scroll, 0xFFF8F7FC.toInt())
        I18n.attach(this, scroll)
        listOfNotNull(name, email, password, confirm).forEach { field ->
            field.setOnFocusChangeListener { view, hasFocus ->
                if (hasFocus) view.postDelayed({
                    val rect = android.graphics.Rect()
                    view.getDrawingRect(rect)
                    authScroll.offsetDescendantRectToMyCoords(view, rect)
                    authScroll.smoothScrollTo(0, (rect.bottom - authScroll.height + dp(110)).coerceAtLeast(0))
                }, 250)
            }
        }
        updateMode()

        // Gentle entrance animation
        hero.alpha = 0f
        hero.translationY = dp(18).toFloat()
        form.alpha = 0f
        form.translationY = dp(22).toFloat()
        hero.animate().alpha(1f).translationY(0f).setDuration(550).start()
        form.animate().alpha(1f).translationY(0f).setStartDelay(130).setDuration(650).start()
    }

    private fun fieldLabel(value: String): TextView = TextView(this).apply {
        text = value
        textSize = 12.5f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setTextColor(0xFF514A60.toInt())
        setPadding(dp(2), dp(10), 0, dp(5))
    }

    private fun fieldBox(parent: LinearLayout, hintText: String, type: String = "textPersonName"): LinearLayout {
        val edit = EditText(this).apply {
            hint = hintText
            textSize = 15f
            setSingleLine(true)
            inputType = when(type) {
                "textEmailAddress" -> android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                "textPassword" -> android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                else -> android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PERSON_NAME
            }
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setTextColor(dark)
            setHintTextColor(0xFFAAA3B3.toInt())
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(-1); cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0xFFE3DDEC.toInt())
            }
        }
        val wrap = LinearLayout(this).apply {
            edit.background = null
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0xFFE3DDEC.toInt())
            }
            addView(edit, LinearLayout.LayoutParams(0, dp(54), 1f))
            if (type == "textPassword") {
                val eye = TextView(this@AuthActivity).apply {
                    text = "◉"
                    textSize = 21f
                    gravity = Gravity.CENTER
                    setTextColor(purple)
                    setPadding(dp(12), 0, dp(14), 0)
                    contentDescription = "Afficher ou masquer le mot de passe"
                    setOnClickListener {
                        val visible = edit.inputType == (android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)
                        edit.inputType = if (visible)
                            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                        else
                            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        edit.setSelection(edit.text.length)
                        text = if (visible) "◉" else "◎"
                    }
                }
                addView(eye, LinearLayout.LayoutParams(dp(48), dp(54)))
            }
        }
        parent.addView(wrap, LinearLayout.LayoutParams(-1, dp(56)).apply { bottomMargin = dp(5) })
        return wrap
    }

    private fun updateMode() {
        title.text = if (registerMode) "Créer un compte" else "Bienvenue"
        submit.text = if (registerMode) "Créer mon compte" else "Se connecter"
        switchMode.text = if (registerMode) "Déjà un compte ? Se connecter" else "Pas encore de compte ? S'inscrire"
        nameBox.visibility = if (registerMode) View.VISIBLE else View.GONE
        nameLabel.visibility = if (registerMode) View.VISIBLE else View.GONE
        confirmBox.visibility = if (registerMode) View.VISIBLE else View.GONE
        confirmLabel.visibility = if (registerMode) View.VISIBLE else View.GONE
    }

    private fun submitAuth() {
        val mail = email.text.toString().trim()
        val pass = password.text.toString()
        if (!Patterns.EMAIL_ADDRESS.matcher(mail).matches()) {
            email.error = I18n.tr(this, "Adresse e-mail invalide"); return
        }
        if (pass.length < 6) {
            password.error = I18n.tr(this, "6 caractères minimum"); return
        }
        if (registerMode) {
            if (name.text.toString().trim().isEmpty()) { name.error = I18n.tr(this, "Entrez votre nom"); return }
            if (confirm.text.toString() != pass) { confirm.error = I18n.tr(this, "Les mots de passe ne correspondent pas"); return }
        }
        setLoading(true)
        val task = if (registerMode) auth.createUserWithEmailAndPassword(mail, pass)
                   else auth.signInWithEmailAndPassword(mail, pass)
        task.addOnCompleteListener { result ->
            setLoading(false)
            if (result.isSuccessful) {
                if (registerMode) {
                    val displayName = name.text.toString().trim()
                    auth.currentUser?.updateProfile(
                        com.google.firebase.auth.userProfileChangeRequest { this.displayName = displayName }
                    )
                }
                Toast.makeText(this, I18n.tr(this, if (registerMode) "Compte créé avec succès" else "Connexion réussie"), Toast.LENGTH_LONG).show()
                openApp()
            } else {
                Toast.makeText(this, I18n.tr(this, result.exception?.localizedMessage ?: "Échec de l'authentification"), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun resetPassword() {
        val field = EditText(this).apply {
            hint = "Votre adresse Gmail / e-mail"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setSingleLine(true)
            textSize = 15f
            setTextColor(0xFF211C38.toInt())
            setHintTextColor(0xFF9A93A6.toInt())
            setPadding(dp(16), 0, dp(16), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFFF8F7FC.toInt()); cornerRadius = dp(16).toFloat()
                setStroke(dp(1), 0xFFD9CCF0.toInt())
            }
            val current = email.text.toString().trim()
            if (Patterns.EMAIL_ADDRESS.matcher(current).matches()) setText(current)
        }
        val container = LinearLayout(this).apply {
            addView(field, LinearLayout.LayoutParams(-1, dp(52)))
        }
        CardDialog.show(
            ctx = this, icon = "🔑", title = "Mot de passe oublié ?",
            subtitle = "Saisissez l'adresse e-mail liée à votre compte. Nous vous enverrons un lien sécurisé pour choisir un nouveau mot de passe.",
            content = container,
            positiveText = "Envoyer le lien", negativeText = "Annuler"
        ) { res ->
            val mail = field.text.toString().trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(mail).matches()) {
                field.error = I18n.tr(this, "Adresse e-mail invalide")
                return@show
            }
            res.positive?.isEnabled = false
            auth.sendPasswordResetEmail(mail).addOnCompleteListener { result ->
                res.dialog.dismiss()
                val message = if (result.isSuccessful)
                    "Si cette adresse correspond à un compte, un e-mail de réinitialisation a été envoyé. Vérifiez aussi les spams."
                else (result.exception?.localizedMessage ?: "Impossible d'envoyer l'e-mail. Vérifiez votre connexion et Firebase.")
                Toast.makeText(this, I18n.tr(this, message), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        submit.isEnabled = !loading
    }

    private fun openApp() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
