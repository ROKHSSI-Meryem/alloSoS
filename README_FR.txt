ALLÔ SOS 1.6 — PROJET ANDROID KOTLIN

STYLE
Palette inspirée des maquettes fournies : violet foncé #211C38, violet #7852BD,
lavande #E8DDF8, blanc cassé #F8F7FC, rouge SOS #E34D61.

OUVRIR
1. Décompresser le ZIP.
2. Android Studio > Open > choisir AlloSOS_Complet.
3. Attendre Gradle Sync, puis Run.
JVM Java/Kotlin réglée sur 17. Aucun fichier source Java.

FONCTIONS PRÉSENTES DANS CETTE BASE
- Accueil avec grand bouton SOS.
- Carte OpenStreetMap avec position GPS actuelle et marqueurs des secouristes qui ont accepté l’alerte et partagé leur position.
- Contacts : lecture de la liste Android avec permission et ajout local de contacts.
- Faux appel simulé à l'écran.
- Coffre-fort local avec PIN, sélecteur photo/vidéo/audio et notes locales.
- Fiche d'urgence hors ligne (groupe sanguin, allergies, contact).
- Chronomètre avec bouton de confirmation « Je suis en sécurité ».
- Historique local basique, profil, conseils et paramètres.
- Widget SOS.

IMPORTANT — CE QUI N'EST PAS ENCORE UNE FONCTION CLOUD RÉELLE
Le ZIP est une base Android Kotlin riche et exécutable, mais pas une application de sécurité
prête à publier. Le SOS partage actuellement un message via le sélecteur Android; il n'envoie
pas automatiquement une alerte aux contacts. Le matching des contacts, le partage de position
en arrière-plan, le suivi temps réel, les notifications push, la connexion complète et le
stockage chiffré des médias demandent une configuration Firebase/Backend et des tests réels.
Le coffre actuel utilise un PIN local simple : ne pas y stocker des contenus sensibles avant
l'ajout d'un chiffrement robuste. Le minuteur affiche un rappel local simple; il ne remplace
pas une surveillance d'urgence fiable.

FIREBASE
Le plugin Google Services est activé automatiquement si app/google-services.json existe.
Package Android : com.example.allosos.
Activer Firebase Authentication, Firestore et FCM, puis ajouter les règles de sécurité et
le backend. Ne jamais mettre une clé serveur FCM dans l'application.

LIMITATION ANDROID
Une application ordinaire ne peut pas surveiller de façon fiable le double-clic sur le bouton
Power. Utiliser le bouton SOS ou le widget de l'écran d'accueil.


NOUVEAU — SPLASH ET AUTHENTIFICATION
- Splash animé au démarrage : logo SOS, nom Allô SOS et slogan.
- Après le Splash : écran de connexion / inscription par e-mail et mot de passe.
- Mot de passe oublié : envoi du lien Firebase de réinitialisation.
- Si l'utilisateur est déjà connecté, l'écran d'authentification redirige vers l'accueil.
- Activer dans Firebase Console > Authentication > Sign-in method > Email/Password.
- Ajouter le fichier google-services.json dans le dossier app/.


AMELIORATIONS AUTHENTIFICATION / DESIGN
- Nouveau logo bouclier + croix médicale pour Splash et écran d'authentification.
- Icône de visibilité dans les champs mot de passe et confirmation.
- Mot de passe oublié : formulaire séparé demandant l'adresse e-mail, puis envoi
  du lien officiel Firebase de réinitialisation. L'utilisateur choisit son nouveau
  mot de passe depuis le lien reçu par e-mail (ce n'est pas un code OTP).
- Inscription Firebase : création du compte e-mail/mot de passe, enregistrement
  du nom d'affichage et ouverture de l'application après réussite.
- Connexion Firebase : ouverture de l'application uniquement après authentification.

CONFIGURATION REQUISE POUR LES FONCTIONS RÉELLES
1. Créer un projet Firebase et ajouter une application Android avec le package
   com.example.allosos.
2. Télécharger google-services.json et le placer dans le dossier app/.
3. Dans Firebase Console > Authentication > Sign-in method, activer Email/Password.
4. Dans Authentication > Templates, vérifier le modèle Password reset et le domaine
   autorisé. Tester l'adresse de réception et le dossier Spam.
5. Synchroniser Gradle puis tester sur un appareil connecté à Internet.

Sans google-services.json valide et fournisseur Email/Password activé, la création
de compte, la connexion et l'envoi du lien ne fonctionneront pas réellement.

LOGO
Le nouveau logo SOS est utilisé sur l'écran Splash, l'écran de connexion et comme icône de l'application Android.


CARTE OPENSTREETMAP
- La page d'accueil et l'onglet Carte affichent une carte OpenStreetMap intégrée.
- Le marqueur "Ma position" est ajouté uniquement après réception d'une position GPS autorisée.
- La carte utilise des tuiles en ligne : une connexion Internet est nécessaire.
- OpenStreetMap est un service communautaire avec une politique d'utilisation des tuiles;
  ce n'est pas une garantie de service illimité ou sans aucune limite.

FONCTIONS QUI EXIGENT ENCORE UN BACKEND ET UN CONSENTEMENT
- Le suivi en direct entre plusieurs personnes n'est pas activé par cette modification.
- Il faut Authentication, Firestore, des règles de sécurité et un système d'invitation
  où chaque contact accepte explicitement le partage de position.
- L'alerte automatique à tous les téléphones proches n'est pas implémentée.
- Android ne permet généralement pas à une application ordinaire d'intercepter de façon
  fiable un double appui sur le bouton Power. Utiliser le bouton SOS de l'application,
  son widget, ou la fonction Emergency SOS intégrée au téléphone.


MISE A JOUR 1.3 — CARTE SIMPLIFIEE
- Suppression des boutons et cartes d'action sous la carte dans l'onglet Carte.
- Suppression du bouton d'actualisation placé directement sous la carte d'accueil.
- Carte plus grande, sans commandes de zoom visibles, avec statut GPS au-dessus.
- Le marqueur GPS reste conditionné à l'autorisation et à la réception d'une position.

AVANT PUBLICATION GOOGLE PLAY
Cette version est une base de développement, pas une version certifiée prête à publier.
Avant toute publication, il faut notamment :
- finaliser et tester le flux SOS réel, les destinataires et le backend;
- finaliser les écrans et règles Firebase, les règles Firestore et la protection des données;
- remplacer les fonctions simulées ou locales par des fonctions réelles clairement testées;
- publier une politique de confidentialité accessible et remplir la fiche Sécurité des données;
- vérifier les permissions sensibles, le ciblage API Google Play et les exigences Play Console;
- tester sur plusieurs appareils et générer/signer un Android App Bundle (.aab) de production.

MISE A JOUR INTERFACE ACCUEIL (28/11/2026)
- Grand bouton SOS circulaire rouge avec animation de pulsation.
- Quatre raccourcis carrés en grille 2 x 2 : Appel faux, Minuteur, Carte et Historique.
- Suppression de la carte intégrée à l'accueil, des autres raccourcis et de la barre de navigation inférieure.
- Les pages secondaires disposent d'un lien « Accueil » pour revenir à l'écran principal.

NOUVEAU — MINUTEUR DE SÉCURITÉ + ALERTES FIREBASE (VERSION DE TRAVAIL)
- Le minuteur propose 5, 10, 20, 30, 60 minutes ou une durée personnalisée.
- À la fin, une notification persistante propose « Je suis en sécurité » et « Alerter maintenant ».
- Sans action pendant 2 minutes, l'application appelle la Cloud Function sendSafetyAlert.
- Les alertes push sont envoyées uniquement aux contacts Allô SOS ayant accepté l'invitation.
- L'utilisateur peut partager son UID, inviter un autre utilisateur par UID et accepter les invitations reçues.
- La position transmise est la dernière position GPS enregistrée au démarrage du minuteur. Elle est incluse dans la notification et ouvrable sur une carte.
- La barre inférieure comporte Appel faux, Minuteur, Carte et Historique.

CONFIGURATION FIREBASE OBLIGATOIRE AVANT TOUT TEST RÉEL
1. Placer votre vrai google-services.json dans app/ (package com.example.allosos).
2. Activer Authentication > Email/Password, Firestore Database et Cloud Messaging.
3. Installer Firebase CLI, se connecter puis sélectionner le bon projet Firebase : firebase login ; firebase use --add.
4. Dans le dossier du projet : cd functions ; npm install ; cd ..
5. Déployer les règles et fonctions : firebase deploy --only firestore:rules,functions
6. Chaque utilisateur doit ouvrir l'application au moins une fois afin d'enregistrer son jeton FCM.
7. Dans Contacts de confiance, partager son UID, envoyer une invitation, puis le destinataire doit ouvrir Allô SOS et accepter.
8. Tester avec deux comptes et deux téléphones distincts, application au premier plan puis en arrière-plan, notifications autorisées et réseau actif.

MODÈLE DE CONSENTEMENT
- Une relation est créée côté serveur seulement après que le destinataire appuie sur Accepter.
- Le serveur exige une relation acceptée et receiveSafetyAlerts=true des deux côtés avant d'envoyer.
- Aucun jeton FCM de serveur n'est placé dans l'application.
- Les règles Firestore interdisent aux clients de créer eux-mêmes des relations acceptées ou des journaux d'alerte.

LIMITES IMPORTANTES / SÉCURITÉ
- Ce mécanisme doit être considéré comme une aide supplémentaire, jamais comme un service d'urgence garanti. Une absence de réseau, un téléphone éteint, les restrictions Android, les notifications désactivées ou une panne Firebase peuvent empêcher l'alerte.
- Le timer utilise AlarmManager non exact pour éviter de demander l'accès spécial aux alarmes exactes. Le déclenchement peut donc être retardé par Android.
- La position envoyée est une position GPS mémorisée au démarrage du minuteur, pas une localisation live. Actualisez la position avant de démarrer.
- Les contacts proches ne sont pas géolocalisés par cette version. Seuls les contacts mutuellement autorisés sont notifiés; le destinataire ouvre le lien cartographique de la position de l'expéditeur.
- Avant Google Play : publier une politique de confidentialité, expliquer clairement le partage de position, ajouter un moyen de révoquer le consentement, tester les règles et réaliser un audit de sécurité.

MISE A JOUR 1.5 — CARTE GPS + SOS DE PROXIMITE + SUIVI DES SECOURISTES
- Carte intégrée OpenStreetMap/Mapnik (données cartographiques gratuites, connexion Internet requise).
- GPS haute précision via Fused Location Provider; la précision réelle dépend du téléphone, du GPS, du réseau et de l'environnement. Aucune carte/GPS ne peut garantir 100 % de précision.
- Marqueurs Emoji : 📍 position du téléphone, 🆘 personne qui demande de l'aide, 🚑 personnes qui ont accepté d'intervenir.
- Le bouton SOS crée une alerte Firebase et envoie des notifications FCM aux utilisateurs ayant activé « Mode aide », avec une position récente (15 minutes maximum) située à 10 km ou moins.
- Les alertes du minuteur envoient également les alertes aux contacts de confiance mutuellement acceptés et aux secouristes proches éligibles.
- Le destinataire ouvre la notification, voit la position sur la carte et choisit « Je viens aider ». Ce n'est qu'après ce clic que sa position est publiée dans l'intervention.
- Le secouriste utilise un service Android au premier plan avec notification persistante pour mettre à jour sa position pendant le mode aide. Il peut arrêter le partage depuis la page d'intervention ou désactiver le Mode aide dans Paramètres.
- La personne ayant déclenché le SOS voit les secouristes qui ont rejoint l'intervention en temps réel et peut clôturer son alerte.
- Le mode aide est volontaire : chaque utilisateur doit être connecté, autoriser GPS + notifications, puis activer explicitement le mode aide.

CONFIGURATION FIREBASE OBLIGATOIRE POUR LES ALERTES REELLES
1. Ajouter le fichier google-services.json correspondant exactement au package com.example.allosos dans app/.
2. Activer Firebase Authentication (Email/Password), Firestore et Firebase Cloud Messaging.
3. Installer Firebase CLI et sélectionner le projet Firebase depuis le dossier racine du projet.
4. Dans PowerShell :
   cd functions
   npm install
   cd ..
   firebase login
   firebase use --add
   firebase deploy --only firestore:rules,functions
5. Installer l'application sur au moins deux téléphones réels, créer deux comptes, activer le Mode aide sur le téléphone qui reçoit, puis tester un SOS depuis l'autre téléphone.

LIMITES ET SECURITE
- Le rayon d'alerte des secouristes est fixé à 10 km. Les appareils dont la dernière position date de plus de 15 minutes ne sont pas ciblés.
- Le GPS ne fonctionne pas sans autorisation et peut être imprécis à l'intérieur, entre de hauts bâtiments ou si le téléphone est hors ligne.
- Les notifications push nécessitent Internet, un token FCM valide et les notifications autorisées. Aucun système mobile ne garantit la livraison si le téléphone est éteint, hors réseau ou si le système bloque l'application.
- Le mode aide utilise un service de localisation au premier plan et affiche une notification permanente tant qu'il est actif. L'utilisateur peut le désactiver.
- Les tuiles OpenStreetMap sont gratuites sous réserve de leur politique d'utilisation. Le serveur public de tuiles n'offre pas de garantie d'illimité, de disponibilité ou de niveau de service pour une application commerciale à grande échelle. Pour une publication Play Store à grande audience, prévoir un fournisseur de tuiles adapté ou un serveur propre, tout en conservant les données OpenStreetMap et leur attribution.
- Les Cloud Functions et FCM doivent être déployés et testés dans le vrai projet Firebase. Selon la configuration Firebase et les services utilisés, le déploiement peut nécessiter un plan de facturation.
- Cette version est une base de développement à tester sur plusieurs appareils; elle n'est pas une garantie de secours d'urgence et ne remplace pas les services d'urgence locaux.
MISE A JOUR 1.7 — FIREBASE REMOTE CONFIG
- Dépendance firebase-config ajoutée. Fichier : RemoteConfigManager.kt.
- Dans Firebase Console > Remote Config, créer ces paramètres puis « Publier les modifications » :
    announcement_enabled (Boolean)  true/false : afficher la carte d'annonce sur l'accueil
    announcement_icon    (String)   emoji, ex. 📢
    announcement_title   (String)
    announcement_message (String)
    announcement_tone    (String)   "info" (lavande) ou "warning" (rose)
    safety_tips          (String)   tableau JSON : ["Conseil 1","Conseil 2","Conseil 3"]
- La carte d'annonce peut être fermée par l'utilisateur (✕) ; elle réapparaît seulement si le texte change.
- Les conseils de sécurité (Paramètres > Conseils de prévention) viennent de safety_tips ; valeurs par défaut intégrées.
- Les textes envoyés par Remote Config ne sont pas traduits automatiquement (FR/EN/AR) : saisir la langue voulue.
- Intervalle de récupération : 1 h en release, immédiat en debug.

PUBLIER REMOTE CONFIG SANS LA CONSOLE (Firebase CLI)
- Générer remoteconfig.template.json avec la page HTML « AlloSOS Remote Config » (aperçu + export), ou l'éditer à la main.
- Puis, depuis le dossier du projet :  firebase deploy --only remoteconfig

MISE A JOUR — PAGE ALARME
- La page « Chronomètre » est devenue « Alarme » : on choisit l'heure (sélecteur d'horloge), puis « Activer l'alarme ».
- L'alarme utilise AlarmManager.setAlarmClock (heure exacte, même en veille). Si l'heure est déjà passée aujourd'hui, elle sonne demain.
- À l'heure choisie : notification « Tout va bien ? ». Sans confirmation sous 2 minutes, l'alerte part vers les contacts autorisés (logique existante de SafetyAlarmReceiver, inchangée).
- Boutons : « Je suis en sécurité » (clôture) et « Annuler l'alarme ». Les alarmes ne survivent pas à un redémarrage du téléphone.
