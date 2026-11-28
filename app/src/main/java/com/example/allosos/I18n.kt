package com.example.allosos

import android.app.AlertDialog
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.EditText
import android.widget.TextView
import java.util.WeakHashMap

/**
 * Traduction de toute l'application (Français / English / العربية).
 * Le texte source reste en français dans le code ; chaque vue affichée est traduite automatiquement
 * (textes, hints, boîtes de dialogue, toasts). Le choix de langue est conservé entre les écrans.
 */
object I18n {
    const val FR = "fr"
    const val EN = "en"
    const val AR = "ar"

    private class Entry(val fr: String, val en: String, val ar: String, val exactOnly: Boolean)

    private val texts = WeakHashMap<TextView, Array<String>>()   // [original, affiché]
    private val hints = WeakHashMap<TextView, Array<String>>()
    private val attached = WeakHashMap<View, Boolean>()

    fun lang(ctx: Context): String =
        ctx.getSharedPreferences("app_language", Context.MODE_PRIVATE).getString("lang", FR) ?: FR

    fun setLang(ctx: Context, code: String) {
        ctx.getSharedPreferences("app_language", Context.MODE_PRIVATE).edit().putString("lang", code).apply()
    }

    private val entries: List<Entry> = listOf(
        Entry("📍 Actualiser ma position", "📍 Refresh my position", "📍 تحديث موقعي", false),
        Entry("Autorisation de localisation manquante. Appuyez sur « Actualiser ma position ».", "Location permission missing. Tap “Refresh my position”.", "إذن الموقع غير ممنوح. اضغط على «تحديث موقعي».", false),
        Entry("Le GPS du téléphone est désactivé. Appuyez sur « Actualiser ma position ».", "The phone's GPS is turned off. Tap “Refresh my position”.", "GPS الهاتف متوقف. اضغط على «تحديث موقعي».", false),
        Entry("Recherche de votre position GPS… Patientez quelques secondes (idéalement à l'extérieur).", "Looking for your GPS position… Wait a few seconds (ideally outdoors).", "جارٍ البحث عن موقعك عبر GPS… انتظر بضع ثوانٍ (يفضل في الخارج).", false),
        Entry("Votre sécurité, à portée de main", "Your safety, within reach", "أمانك في متناول يدك", false),
        Entry("Accès rapides", "Quick access", "وصول سريع", false),
        Entry("Appel faux", "Fake call", "مكالمة وهمية", true),
        Entry("Minuteur", "Timer", "المؤقت", true),
        Entry("Carte", "Map", "الخريطة", true),
        Entry("Historique", "History", "السجل", true),
        Entry("Paramètres", "Settings", "الإعدادات", true),
        Entry("Annuler", "Cancel", "إلغاء", false),
        Entry("Fermer", "Close", "إغلاق", false),
        Entry("Enregistrer", "Save", "حفظ", false),
        Entry("Envoyer", "Send", "إرسال", false),
        Entry("Erreur : ", "Error: ", "خطأ: ", false),
        Entry("▶  Commencer", "▶  Start", "▶  ابدأ", false),
        Entry("↻  Recommencer", "↻  Restart", "↻  أعد البدء", false),
        Entry("✓  Je suis en sécurité", "✓  I am safe", "✓  أنا بأمان", false),
        Entry("Vous avez confirmé être en sécurité.", "You confirmed that you are safe.", "لقد أكدت أنك بأمان.", false),
        Entry("Sécurité confirmée depuis le chronomètre", "Safety confirmed from the stopwatch", "تم تأكيد السلامة من المؤقت", false),
        Entry("👥 Les personnes qui viennent vous aider sont affichées sur la carte.", "👥 The people coming to help you are shown on the map.", "👥 الأشخاص القادمون لمساعدتك ظاهرون على الخريطة.", false),
        Entry("🧑 Votre position GPS apparaît ici. Après un SOS, les 🚑 secouristes ne s’affichent qu’après avoir accepté de venir aider et partagé leur position.", "🧑 Your GPS position appears here. After an SOS, 🚑 rescuers only appear once they have agreed to help and shared their position.", "🧑 يظهر موقعك عبر GPS هنا. بعد إرسال SOS، لا يظهر 🚑 المسعفون إلا بعد موافقتهم على المساعدة ومشاركة موقعهم.", false),
        Entry("GPS : ", "GPS: ", "GPS: ", false),
        Entry("Position indisponible. Activez le GPS.", "Position unavailable. Turn on GPS.", "الموقع غير متاح. فعّل GPS.", false),
        Entry("GPS indisponible. Activez la localisation et réessayez.", "GPS unavailable. Turn on location and try again.", "GPS غير متاح. فعّل الموقع وحاول مجدداً.", false),
        Entry("GPS indisponible", "GPS unavailable", "GPS غير متاح", false),
        Entry("Journal local des actions effectuées sur cet appareil.", "Local log of the actions performed on this device.", "سجل محلي بالإجراءات المنفذة على هذا الجهاز.", false),
        Entry("Aucune activité enregistrée.", "No activity recorded.", "لا يوجد نشاط مسجل.", false),
        Entry("Alerte SOS envoyée à ", "SOS alert sent to ", "تم إرسال تنبيه SOS إلى ", false),
        Entry(" appareil(s) proche(s).", " nearby device(s).", " جهاز/أجهزة قريبة.", false),
        Entry("CONTACTS", "CONTACTS", "جهات الاتصال", true),
        Entry("Contact familial", "Family contact", "فرد من العائلة", false),
        Entry("Amie", "Friend", "صديقة", true),
        Entry("Ami", "Friend", "صديق", true),
        Entry("Contact de confiance", "Trusted contact", "جهة اتصال موثوقة", false),
        Entry("Maman", "Mom", "ماما", true),
        Entry("Papa", "Dad", "بابا", true),
        Entry("Sara", "Sara", "سارة", true),
        Entry("Youssef", "Youssef", "يوسف", true),
        Entry("Mehdi", "Mehdi", "مهدي", true),
        Entry("Allô SOS  •  APPEL SIMULÉ", "Allô SOS  •  SIMULATED CALL", "ألو SOS  •  مكالمة تجريبية", false),
        Entry("Allô SOS  •  APPEL EN COURS", "Allô SOS  •  CALL IN PROGRESS", "ألو SOS  •  مكالمة جارية", false),
        Entry("Contact fictif", "Fictional contact", "جهة اتصال وهمية", false),
        Entry("Appel entrant…", "Incoming call…", "مكالمة واردة…", false),
        Entry("Refuser", "Decline", "رفض", true),
        Entry("Décrocher", "Answer", "رد", false),
        Entry("Simulation d'appel — aucun réseau téléphonique utilisé.", "Call simulation — no phone network used.", "محاكاة مكالمة — لا يتم استخدام أي شبكة هاتف.", false),
        Entry("Terminer", "End", "إنهاء", true),
        Entry("Envoyer une alerte SOS ?", "Send an SOS alert?", "إرسال تنبيه SOS؟", false),
        Entry("Votre position GPS sera transmise aux utilisateurs proches qui ont activé le mode aide. Seuls les secouristes qui acceptent votre alerte pourront partager leur position avec vous.", "Your GPS position will be sent to nearby users who enabled help mode. Only rescuers who accept your alert will be able to share their position with you.", "سيتم إرسال موقعك عبر GPS إلى المستخدمين القريبين الذين فعّلوا وضع المساعدة. لن يتمكن من مشاركة موقعه معك إلا المسعفون الذين يقبلون تنبيهك.", false),
        Entry("Envoyer SOS", "Send SOS", "إرسال SOS", false),
        Entry("Connectez-vous pour envoyer une alerte SOS.", "Sign in to send an SOS alert.", "سجّل الدخول لإرسال تنبيه SOS.", false),
        Entry("Autorisez la localisation pour envoyer votre SOS.", "Allow location access to send your SOS.", "اسمح بالوصول إلى الموقع لإرسال SOS.", false),
        Entry("Recherche de votre position GPS actuelle…", "Looking for your current GPS position…", "جارٍ البحث عن موقعك الحالي عبر GPS…", false),
        Entry("Impossible de lire le GPS : ", "Unable to read GPS: ", "تعذّر قراءة GPS: ", false),
        Entry("Autorisation GPS manquante.", "GPS permission missing.", "إذن GPS غير ممنوح.", false),
        Entry("Envoi de l'alerte aux personnes proches autorisées…", "Sending the alert to authorized people nearby…", "جارٍ إرسال التنبيه إلى الأشخاص القريبين المصرّح لهم…", false),
        Entry("Alerte envoyée, mais carte de suivi indisponible.", "Alert sent, but the tracking map is unavailable.", "تم إرسال التنبيه، لكن خريطة التتبع غير متاحة.", false),
        Entry("Aucun utilisateur avec mode aide activé n'est actuellement détecté à moins de 10 km.", "No user with help mode enabled is currently detected within 10 km.", "لا يوجد حالياً أي مستخدم مفعّل لوضع المساعدة ضمن 10 كم.", false),
        Entry("Échec de l'envoi SOS : ", "SOS sending failed: ", "فشل إرسال SOS: ", false),
        Entry("Intervention SOS", "SOS response", "التدخل لـ SOS", false),
        Entry("Suivez la position de la personne et des personnes qui viennent aider.", "Follow the position of the person and of those coming to help.", "تابع موقع الشخص والأشخاص القادمين للمساعدة.", false),
        Entry("🚑 Je viens aider", "🚑 I'm coming to help", "🚑 أنا قادم للمساعدة", false),
        Entry("Connectez-vous pour participer", "Sign in to take part", "سجّل الدخول للمشاركة", false),
        Entry("Vous êtes inscrit comme personne qui vient aider. Votre position est maintenant partagée avec la personne en détresse.", "You are registered as someone coming to help. Your position is now shared with the person in distress.", "تم تسجيلك كشخص قادم للمساعدة. موقعك الآن مشارك مع الشخص في خطر.", false),
        Entry("Impossible de rejoindre : ", "Unable to join: ", "تعذّر الانضمام: ", false),
        Entry("Arrêter le partage de ma position", "Stop sharing my position", "إيقاف مشاركة موقعي", false),
        Entry("Partage de position arrêté.", "Position sharing stopped.", "تم إيقاف مشاركة الموقع.", false),
        Entry("Je suis en sécurité — clôturer le SOS", "I am safe — close the SOS", "أنا بأمان — إغلاق SOS", false),
        Entry("Alerte clôturée.", "Alert closed.", "تم إغلاق التنبيه.", false),
        Entry("Impossible de clôturer : ", "Unable to close: ", "تعذّر الإغلاق: ", false),
        Entry("Actualiser ma position sur la carte", "Refresh my position on the map", "تحديث موقعي على الخريطة", false),
        Entry("Chargement des personnes qui viennent aider…", "Loading the people coming to help…", "جارٍ تحميل الأشخاص القادمين للمساعدة…", false),
        Entry("Personne n'a encore confirmé son arrivée.", "Nobody has confirmed their arrival yet.", "لم يؤكد أحد وصوله بعد.", false),
        Entry("En route pour vous aider :", "On their way to help you:", "في طريقهم لمساعدتك:", false),
        Entry("Alertes à proximité", "Nearby alerts", "التنبيهات القريبة", false),
        Entry("Alertes actives partagées avec les utilisateurs autorisés.", "Active alerts shared with authorized users.", "تنبيهات نشطة مشاركة مع المستخدمين المصرّح لهم.", false),
        Entry("Connectez-vous pour consulter les alertes.", "Sign in to view alerts.", "سجّل الدخول لعرض التنبيهات.", false),
        Entry("Aucune alerte active à proximité.", "No active alert nearby.", "لا توجد تنبيهات نشطة قريبة.", false),
        Entry("Alerte SOS", "SOS alert", "تنبيه SOS", true),
        Entry("Alerte active — appuyez pour ouvrir la carte", "Active alert — tap to open the map", "تنبيه نشط — اضغط لفتح الخريطة", false),
        Entry("Impossible de charger les alertes : ", "Unable to load alerts: ", "تعذّر تحميل التنبيهات: ", false),
        Entry("Coffre-fort sécurisé", "Secure vault", "الخزنة الآمنة", false),
        Entry("Accès protégé par PIN ou biométrie — à configurer.", "Access protected by PIN or biometrics — to be configured.", "وصول محمي برمز PIN أو البصمة — قيد الإعداد.", false),
        Entry("Créer un code PIN", "Create a PIN code", "إنشاء رمز PIN", false),
        Entry("Définissez un code local pour verrouiller l'accès au coffre", "Set a local code to lock access to the vault", "عيّن رمزاً محلياً لقفل الوصول إلى الخزنة", false),
        Entry("Code PIN (4 à 8 chiffres)", "PIN code (4 to 8 digits)", "رمز PIN (من 4 إلى 8 أرقام)", false),
        Entry("Créer le PIN", "Create the PIN", "إنشاء PIN", false),
        Entry("PIN invalide", "Invalid PIN", "PIN غير صالح", false),
        Entry("PIN incorrect", "Incorrect PIN", "PIN غير صحيح", false),
        Entry("Déverrouiller le coffre", "Unlock the vault", "فتح الخزنة", false),
        Entry("Saisissez votre PIN pour accéder aux éléments", "Enter your PIN to access the items", "أدخل PIN للوصول إلى العناصر", false),
        Entry("Déverrouiller", "Unlock", "فتح", false),
        Entry("Coffre-fort", "Vault", "الخزنة", false),
        Entry("Fiche d'urgence hors ligne", "Offline emergency card", "بطاقة الطوارئ دون اتصال", false),
        Entry("Groupe sanguin, allergies et contacts d'urgence", "Blood type, allergies and emergency contacts", "فصيلة الدم والحساسية وجهات اتصال الطوارئ", false),
        Entry("Mon coffre-fort", "My vault", "خزنتي", false),
        Entry("Espace privé local — sélectionnez un type de contenu.", "Private local space — select a type of content.", "مساحة خاصة محلية — اختر نوع المحتوى.", false),
        Entry("📷 Photos témoins", "📷 Witness photos", "📷 صور الشهود", false),
        Entry("Ajouter une photo choisie par vous", "Add a photo chosen by you", "أضف صورة تختارها أنت", false),
        Entry("🎥 Vidéos d'urgence", "🎥 Emergency videos", "🎥 فيديوهات الطوارئ", false),
        Entry("Ajouter une vidéo choisie par vous", "Add a video chosen by you", "أضف فيديو تختاره أنت", false),
        Entry("🎙 Enregistrements audio", "🎙 Audio recordings", "🎙 تسجيلات صوتية", false),
        Entry("Ouvrir le sélecteur de fichiers audio", "Open the audio file picker", "فتح منتقي الملفات الصوتية", false),
        Entry("📝 Notes sécurisées", "📝 Secure notes", "📝 ملاحظات آمنة", false),
        Entry("Créer une note locale", "Create a local note", "إنشاء ملاحظة محلية", false),
        Entry("Votre note", "Your note", "ملاحظتك", false),
        Entry("Nouvelle note", "New note", "ملاحظة جديدة", false),
        Entry("Note enregistrée localement", "Note saved locally", "تم حفظ الملاحظة محلياً", false),
        Entry("Fichier sélectionné. Pour un stockage chiffré permanent, activer le coffre sécurisé final.", "File selected. For permanent encrypted storage, enable the final secure vault.", "تم اختيار الملف. للتخزين المشفر الدائم، فعّل الخزنة الآمنة النهائية.", false),
        Entry("Informations visibles même sans connexion.", "Information visible even without a connection.", "معلومات ظاهرة حتى بدون اتصال.", false),
        Entry("Groupe sanguin", "Blood type", "فصيلة الدم", false),
        Entry("Allergies", "Allergies", "الحساسية", false),
        Entry("Contact d'urgence", "Emergency contact", "جهة اتصال الطوارئ", false),
        Entry("Enregistrer la fiche", "Save the card", "حفظ البطاقة", false),
        Entry("Fiche enregistrée sur cet appareil", "Card saved on this device", "تم حفظ البطاقة على هذا الجهاز", false),
        Entry("Contacts de confiance", "Trusted contacts", "جهات الاتصال الموثوقة", false),
        Entry("Invitez des utilisateurs Allô SOS. Une alerte n'est envoyée qu'après leur acceptation explicite.", "Invite Allô SOS users. An alert is only sent after their explicit acceptance.", "ادعُ مستخدمي Allô SOS. لا يتم إرسال التنبيه إلا بعد موافقتهم الصريحة.", false),
        Entry("Connectez-vous pour gérer vos contacts Allô SOS.", "Sign in to manage your Allô SOS contacts.", "سجّل الدخول لإدارة جهات اتصالك في Allô SOS.", false),
        Entry("Copier mon identifiant Allô SOS", "Copy my Allô SOS ID", "نسخ معرّفي في Allô SOS", false),
        Entry("Identifiant copié : partagez-le avec votre contact", "ID copied: share it with your contact", "تم نسخ المعرّف: شاركه مع جهة اتصالك", false),
        Entry("Inviter un contact par son identifiant", "Invite a contact by ID", "دعوة جهة اتصال بمعرّفها", false),
        Entry("Identifiant Firebase (UID) du contact", "Contact's Firebase ID (UID)", "معرّف Firebase (UID) لجهة الاتصال", false),
        Entry("Invitation Allô SOS", "Allô SOS invitation", "دعوة Allô SOS", false),
        Entry("Identifiant invalide", "Invalid ID", "معرّف غير صالح", false),
        Entry("Invitation envoyée. En attente de son accord.", "Invitation sent. Waiting for their approval.", "تم إرسال الدعوة. بانتظار موافقته.", false),
        Entry("Invitation impossible : ", "Invitation failed: ", "تعذّرت الدعوة: ", false),
        Entry("Invitations reçues", "Received invitations", "الدعوات المستلمة", false),
        Entry("Aucune invitation en attente.", "No pending invitation.", "لا توجد دعوات قيد الانتظار.", false),
        Entry("Utilisateur Allô SOS", "Allô SOS user", "مستخدم Allô SOS", false),
        Entry("Souhaite vous ajouter comme contact de confiance. Acceptez uniquement si vous connaissez cette personne.", "Wants to add you as a trusted contact. Only accept if you know this person.", "يرغب في إضافتك كجهة اتصال موثوقة. اقبل فقط إذا كنت تعرف هذا الشخص.", false),
        Entry("Accepter l'invitation ?", "Accept the invitation?", "قبول الدعوة؟", false),
        Entry("En acceptant, vous autorisez ", "By accepting, you allow ", "بالقبول، فإنك تسمح لـ ", false),
        Entry(" à vous envoyer des alertes de sécurité via Allô SOS. Vous pourrez retirer cet accord plus tard.", " to send you safety alerts via Allô SOS. You can withdraw this consent later.", " بإرسال تنبيهات الأمان إليك عبر Allô SOS. يمكنك سحب هذه الموافقة لاحقاً.", false),
        Entry("Accepter", "Accept", "قبول", false),
        Entry("Contact accepté. Vous recevrez ses alertes de sécurité.", "Contact accepted. You will receive their safety alerts.", "تم قبول جهة الاتصال. ستتلقى تنبيهات الأمان الخاصة بها.", false),
        Entry("Contacts qui peuvent recevoir mes alertes", "Contacts who can receive my alerts", "جهات الاتصال التي يمكنها تلقي تنبيهاتي", false),
        Entry("Aucun contact autorisé pour le moment.", "No authorized contact at the moment.", "لا توجد جهات اتصال مصرّح لها حالياً.", false),
        Entry("Contact Allô SOS", "Allô SOS contact", "جهة اتصال Allô SOS", false),
        Entry("Autorisé à recevoir vos alertes de sécurité", "Allowed to receive your safety alerts", "مصرّح له بتلقي تنبيهات الأمان الخاصة بك", false),
        Entry("Retirer ce contact ?", "Remove this contact?", "إزالة جهة الاتصال هذه؟", false),
        Entry("Ce contact ne recevra plus vos alertes de sécurité.", "This contact will no longer receive your safety alerts.", "لن تتلقى جهة الاتصال هذه تنبيهات الأمان الخاصة بك بعد الآن.", false),
        Entry("Retirer", "Remove", "إزالة", false),
        Entry("Accord retiré", "Consent withdrawn", "تم سحب الموافقة", false),
        Entry("Impossible de retirer : ", "Unable to remove: ", "تعذّرت الإزالة: ", false),
        Entry("Personnes dont j'accepte les alertes", "People whose alerts I accept", "الأشخاص الذين أقبل تنبيهاتهم", false),
        Entry("Aucun contact ne peut encore vous envoyer d'alerte.", "No contact can send you an alert yet.", "لا يمكن لأي جهة اتصال إرسال تنبيه إليك بعد.", false),
        Entry("Vous avez accepté de recevoir ses alertes", "You agreed to receive their alerts", "لقد وافقت على تلقي تنبيهاتهم", false),
        Entry("Révoquer cet accord ?", "Revoke this consent?", "إلغاء هذه الموافقة؟", false),
        Entry("Vous ne recevrez plus les alertes de cette personne.", "You will no longer receive this person's alerts.", "لن تتلقى تنبيهات هذا الشخص بعد الآن.", false),
        Entry("Révoquer", "Revoke", "إلغاء", false),
        Entry("Accord révoqué", "Consent revoked", "تم إلغاء الموافقة", false),
        Entry("Impossible de révoquer : ", "Unable to revoke: ", "تعذّر الإلغاء: ", false),
        Entry("La position GPS incluse dans une alerte est celle enregistrée sur votre appareil au démarrage du minuteur. Les destinataires voient cette position sur une carte. Aucune position des contacts n'est collectée pour les prévenir.", "The GPS position included in an alert is the one saved on your device when the timer started. Recipients see this position on a map. No contact position is collected to notify them.", "موقع GPS المضمّن في التنبيه هو الموقع المحفوظ على جهازك عند بدء المؤقت. يرى المستلمون هذا الموقع على خريطة. لا يتم جمع أي موقع لجهات الاتصال لإبلاغهم.", false),
        Entry("Contacts du téléphone", "Phone contacts", "جهات اتصال الهاتف", false),
        Entry("Confidentialité et préférences.", "Privacy and preferences.", "الخصوصية والتفضيلات.", false),
        Entry("Profil", "Profile", "الملف الشخصي", true),
        Entry("Vos informations personnelles", "Your personal information", "معلوماتك الشخصية", false),
        Entry("Langues", "Languages", "اللغات", true),
        Entry("Choisissez la langue de l'application.", "Choose the app language.", "اختر لغة التطبيق.", false),
        Entry("✓ Langue actuelle", "✓ Current language", "✓ اللغة الحالية", false),
        Entry("Appuyez pour choisir", "Tap to choose", "اضغط للاختيار", false),
        Entry("Langue modifiée", "Language changed", "تم تغيير اللغة", false),
        Entry("Autorisations", "Permissions", "الأذونات", true),
        Entry("GPS, contacts, caméra, micro et notifications", "GPS, contacts, camera, microphone and notifications", "GPS وجهات الاتصال والكاميرا والميكروفون والإشعارات", false),
        Entry("Mon profil", "My profile", "ملفي الشخصي", false),
        Entry("Informations de votre compte Allô SOS.", "Your Allô SOS account information.", "معلومات حسابك في Allô SOS.", false),
        Entry("Nom complet", "Full name", "الاسم الكامل", false),
        Entry("Identifiant", "User ID", "المعرّف", false),
        Entry("Compte créé le", "Account created on", "تاريخ إنشاء الحساب", false),
        Entry("Dernière connexion", "Last sign-in", "آخر تسجيل دخول", false),
        Entry("E-mail vérifié", "Email verified", "تم التحقق من البريد", false),
        Entry("Oui", "Yes", "نعم", true),
        Entry("Non", "No", "لا", true),
        Entry("Téléphone", "Phone", "الهاتف", true),
        Entry("Non renseigné", "Not provided", "غير مُدخل", false),
        Entry("Non connecté à Firebase", "Not signed in to Firebase", "غير مسجّل الدخول في Firebase", false),
        Entry("Connectez-vous pour voir vos informations.", "Sign in to see your information.", "سجّل الدخول لعرض معلوماتك.", false),
        Entry("Connexion / Inscription", "Sign in / Sign up", "تسجيل الدخول / إنشاء حساب", false),
        Entry("Configurer Firebase Authentication", "Set up Firebase Authentication", "إعداد Firebase Authentication", false),
        Entry("Authentification Firebase", "Firebase authentication", "مصادقة Firebase", false),
        Entry("Ajoutez google-services.json dans app/ puis activez Phone Authentication dans Firebase Console. Le formulaire d'inscription et de connexion doit être finalisé avec votre projet Firebase.", "Add google-services.json in app/ then enable Phone Authentication in the Firebase Console. The sign-up and sign-in form must be finalized with your Firebase project.", "أضف google-services.json داخل app/ ثم فعّل Phone Authentication في Firebase Console. يجب إنهاء نموذج التسجيل وتسجيل الدخول مع مشروع Firebase الخاص بك.", false),
        Entry("Déconnexion", "Log out", "تسجيل الخروج", true),
        Entry("Déconnecté de Firebase", "Logged out of Firebase", "تم تسجيل الخروج من Firebase", false),
        Entry("Gérez les autorisations de l'application.", "Manage the app's permissions.", "إدارة أذونات التطبيق.", false),
        Entry("Localisation précise (GPS)", "Precise location (GPS)", "الموقع الدقيق (GPS)", false),
        Entry("Afficher votre position sur la carte et l'envoyer lors d'un SOS", "Show your position on the map and send it during an SOS", "عرض موقعك على الخريطة وإرساله عند إرسال SOS", false),
        Entry("Localisation approximative", "Approximate location", "الموقع التقريبي", false),
        Entry("Position estimée si le GPS précis est indisponible", "Estimated position when precise GPS is unavailable", "موقع تقديري عند عدم توفر GPS الدقيق", false),
        Entry("Contacts", "Contacts", "جهات الاتصال", true),
        Entry("Afficher vos contacts proches de vous sur la carte", "Show your contacts near you on the map", "عرض جهات اتصالك القريبة منك على الخريطة", false),
        Entry("Notifications", "Notifications", "الإشعارات", true),
        Entry("Recevoir les alertes SOS et les rappels du minuteur", "Receive SOS alerts and timer reminders", "تلقي تنبيهات SOS وتذكيرات المؤقت", false),
        Entry("Caméra", "Camera", "الكاميرا", true),
        Entry("Photos et vidéos d'urgence", "Emergency photos and videos", "صور وفيديوهات الطوارئ", false),
        Entry("Microphone", "Microphone", "الميكروفون", true),
        Entry("Enregistrements audio d'urgence", "Emergency audio recordings", "تسجيلات صوتية للطوارئ", false),
        Entry("Internet", "Internet", "الإنترنت", true),
        Entry("Connexion aux services Allô SOS", "Connection to Allô SOS services", "الاتصال بخدمات Allô SOS", false),
        Entry("Vibration", "Vibration", "الاهتزاز", true),
        Entry("Vibreur pour les appels simulés et les alertes", "Vibration for simulated calls and alerts", "اهتزاز للمكالمات التجريبية والتنبيهات", false),
        Entry("Service de localisation en arrière-plan", "Background location service", "خدمة الموقع في الخلفية", false),
        Entry("Partage de position pendant le mode aide", "Position sharing during help mode", "مشاركة الموقع أثناء وضع المساعدة", false),
        Entry("✅ Accordée automatiquement", "✅ Granted automatically", "✅ ممنوح تلقائياً", false),
        Entry("✅ Accordée", "✅ Granted", "✅ ممنوح", false),
        Entry("❌ Non accordée — appuyez pour autoriser", "❌ Not granted — tap to allow", "❌ غير ممنوح — اضغط للسماح", false),
        Entry("Paramètres du téléphone", "Phone settings", "إعدادات الهاتف", false),
        Entry("Gérer toutes les autorisations de l'application", "Manage all of the app's permissions", "إدارة جميع أذونات التطبيق", false),
        Entry("Mode aide — recevoir les SOS proches", "Help mode — receive nearby SOS", "وضع المساعدة — تلقي نداءات SOS القريبة", false),
        Entry("Activez cette option pour recevoir les SOS autour de vous. Votre position GPS est utilisée en privé pour calculer la proximité; elle n'est montrée à la personne en détresse qu'après votre clic sur Je viens aider.", "Enable this option to receive SOS alerts around you. Your GPS position is used privately to calculate proximity; it is only shown to the person in distress after you tap I'm coming to help.", "فعّل هذا الخيار لتلقي نداءات SOS من حولك. يُستخدم موقعك عبر GPS بشكل خاص لحساب القرب؛ ولا يظهر للشخص في خطر إلا بعد ضغطك على أنا قادم للمساعدة.", false),
        Entry("Mode aide", "Help mode", "وضع المساعدة", false),
        Entry("Désactiver la réception des alertes SOS proches ?", "Turn off receiving nearby SOS alerts?", "إيقاف تلقي تنبيهات SOS القريبة؟", false),
        Entry("Acceptez-vous de recevoir les alertes SOS proches ? Pendant le mode aide, votre GPS sera envoyé de façon privée à Firebase pour calculer la proximité. Il ne sera visible à la personne en détresse qu'après votre clic sur Je viens aider.", "Do you agree to receive nearby SOS alerts? During help mode, your GPS will be sent privately to Firebase to calculate proximity. It will only be visible to the person in distress after you tap I'm coming to help.", "هل توافق على تلقي تنبيهات SOS القريبة؟ أثناء وضع المساعدة، سيتم إرسال GPS الخاص بك بشكل خاص إلى Firebase لحساب القرب. ولن يكون مرئياً للشخص في خطر إلا بعد ضغطك على أنا قادم للمساعدة.", false),
        Entry("Désactiver", "Turn off", "إيقاف", false),
        Entry("Activer", "Turn on", "تفعيل", false),
        Entry("Autorisez la localisation et les notifications avant d'activer le mode aide.", "Allow location and notifications before enabling help mode.", "اسمح بالموقع والإشعارات قبل تفعيل وضع المساعدة.", false),
        Entry("Connectez-vous pour activer le mode aide.", "Sign in to enable help mode.", "سجّل الدخول لتفعيل وضع المساعدة.", false),
        Entry("Mode aide désactivé — partage GPS arrêté", "Help mode off — GPS sharing stopped", "تم إيقاف وضع المساعدة — توقفت مشاركة GPS", false),
        Entry("Mode aide activé — GPS partagé pendant le mode aide", "Help mode on — GPS shared during help mode", "تم تفعيل وضع المساعدة — تتم مشاركة GPS أثناءه", false),
        Entry("Conseils de prévention", "Prevention tips", "نصائح وقائية", false),
        Entry("Quelques réflexes utiles", "A few useful habits", "بعض العادات المفيدة", false),
        Entry("Conseils sécurité", "Safety tips", "نصائح الأمان", false),
        Entry("• Prévenez un proche de votre trajet.", "• Tell a relative about your route.", "• أخبر أحد المقربين بمسارك.", false),
        Entry("• Gardez votre téléphone chargé.", "• Keep your phone charged.", "• أبقِ هاتفك مشحوناً.", false),
        Entry("• Restez dans les zones éclairées.", "• Stay in well-lit areas.", "• ابقَ في المناطق المضاءة.", false),
        Entry("• En cas de danger immédiat, contactez les services d'urgence locaux.", "• In case of immediate danger, contact local emergency services.", "• في حال الخطر الداهم، اتصل بخدمات الطوارئ المحلية.", false),
        Entry("Connectez-vous pour continuer en toute sérénité.", "Sign in to continue with peace of mind.", "سجّل الدخول للمتابعة بكل اطمئنان.", false),
        Entry("Votre nom complet", "Your full name", "اسمك الكامل", false),
        Entry("Adresse e-mail invalide", "Invalid email address", "عنوان البريد الإلكتروني غير صالح", false),
        Entry("Adresse e-mail", "Email address", "البريد الإلكتروني", false),
        Entry("Mot de passe oublié ?", "Forgot password?", "نسيت كلمة المرور؟", false),
        Entry("Confirmer le mot de passe", "Confirm password", "تأكيد كلمة المرور", false),
        Entry("Confirmez votre mot de passe", "Confirm your password", "أكّد كلمة المرور", false),
        Entry("Votre mot de passe", "Your password", "كلمة المرور الخاصة بك", false),
        Entry("Mot de passe", "Password", "كلمة المرور", false),
        Entry("Se connecter", "Sign in", "تسجيل الدخول", true),
        Entry("Bienvenue", "Welcome", "مرحباً", true),
        Entry("Créer un compte", "Create an account", "إنشاء حساب", false),
        Entry("Créer mon compte", "Create my account", "إنشاء حسابي", false),
        Entry("Déjà un compte ? Se connecter", "Already have an account? Sign in", "لديك حساب بالفعل؟ سجّل الدخول", false),
        Entry("Pas encore de compte ? S'inscrire", "No account yet? Sign up", "ليس لديك حساب؟ سجّل الآن", false),
        Entry("Vos informations restent protégées. Votre position est partagée uniquement selon les autorisations accordées.", "Your information stays protected. Your position is only shared according to the permissions granted.", "معلوماتك تبقى محمية. يتم مشاركة موقعك فقط وفقاً للأذونات الممنوحة.", false),
        Entry("6 caractères minimum", "6 characters minimum", "6 أحرف على الأقل", false),
        Entry("Entrez votre nom", "Enter your name", "أدخل اسمك", false),
        Entry("Les mots de passe ne correspondent pas", "Passwords do not match", "كلمتا المرور غير متطابقتين", false),
        Entry("Compte créé avec succès", "Account created successfully", "تم إنشاء الحساب بنجاح", false),
        Entry("Connexion réussie", "Signed in successfully", "تم تسجيل الدخول بنجاح", false),
        Entry("Échec de l'authentification", "Authentication failed", "فشلت المصادقة", false),
        Entry("Votre adresse Gmail / e-mail", "Your Gmail / email address", "عنوان Gmail / بريدك الإلكتروني", false),
        Entry("Saisissez l'adresse e-mail liée à votre compte. Nous vous enverrons un lien sécurisé pour choisir un nouveau mot de passe.", "Enter the email address linked to your account. We will send you a secure link to choose a new password.", "أدخل البريد الإلكتروني المرتبط بحسابك. سنرسل لك رابطاً آمناً لاختيار كلمة مرور جديدة.", false),
        Entry("Envoyer le lien", "Send the link", "إرسال الرابط", false),
        Entry("Si cette adresse correspond à un compte, un e-mail de réinitialisation a été envoyé. Vérifiez aussi les spams.", "If this address matches an account, a reset email has been sent. Also check your spam folder.", "إذا كان هذا العنوان مرتبطاً بحساب، فقد تم إرسال بريد لإعادة التعيين. تحقق أيضاً من البريد غير المرغوب فيه.", false),
        Entry("Impossible d'envoyer l'e-mail. Vérifiez votre connexion et Firebase.", "Unable to send the email. Check your connection and Firebase.", "تعذّر إرسال البريد. تحقق من اتصالك ومن Firebase.", false),
        Entry("Un appel. Une aide. Une présence.", "A call. Help. A presence.", "اتصال. مساعدة. حضور.", false),
    )

    private val enMap: Map<String, String> by lazy { entries.associate { it.fr to it.en } }
    private val arMap: Map<String, String> by lazy { entries.associate { it.fr to it.ar } }
    private val partsRegex: Regex by lazy {
        Regex(entries.filter { !it.exactOnly }.map { it.fr }.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) })
    }

    fun tr(ctx: Context, s: String): String {
        val l = lang(ctx)
        if (l == FR || s.isEmpty()) return s
        val table = if (l == EN) enMap else arMap
        table[s]?.let { return it }
        return partsRegex.replace(s) { m -> table[m.value] ?: m.value }
    }

    private fun translateText(ctx: Context, tv: TextView) {
        val cur = tv.text?.toString() ?: return
        val e = texts[tv]
        val orig = if (e != null && e[1] == cur) e[0] else cur
        val out = tr(ctx, orig)
        if (out != cur) tv.text = out
        texts[tv] = arrayOf(orig, out)
    }

    private fun translateHint(ctx: Context, tv: TextView) {
        val cur = tv.hint?.toString() ?: return
        val e = hints[tv]
        val orig = if (e != null && e[1] == cur) e[0] else cur
        val out = tr(ctx, orig)
        if (out != cur) tv.hint = out
        hints[tv] = arrayOf(orig, out)
    }

    fun translateTree(ctx: Context, v: View?) {
        if (v == null || v is org.osmdroid.views.MapView) return
        if (v is TextView && v !is Chronometer) {
            if (v !is EditText) translateText(ctx, v)
            translateHint(ctx, v)
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) translateTree(ctx, v.getChildAt(i))
    }

    private fun applyDirection(ctx: Context, root: View) {
        root.layoutDirection = if (lang(ctx) == AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    }

    /** Applique immédiatement la langue courante (après un changement de langue). */
    fun refresh(ctx: Context, root: View) {
        applyDirection(ctx, root)
        translateTree(ctx, root)
    }

    /** À appeler après setContentView / show : traduit maintenant et à chaque changement de l'écran. */
    fun attach(ctx: Context, root: View) {
        refresh(ctx, root)
        if (attached.put(root, true) != null) return
        root.viewTreeObserver.addOnGlobalLayoutListener { translateTree(ctx, root) }
    }
}

/** Affiche un AlertDialog traduit dans la langue choisie. */
fun AlertDialog.Builder.showT(ctx: Context): AlertDialog {
    val dialog = create()
    dialog.show()
    DialogStyle.apply(ctx, dialog)
    dialog.window?.decorView?.let { I18n.attach(ctx, it) }
    return dialog
}
