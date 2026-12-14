# PokéMeta 2.3.2 pour Android

Ce dépôt contient le projet Android natif en Kotlin et Jetpack Compose. Ouvrir dans Android Studio le dossier qui contient `settings.gradle.kts`. La configuration de compilation cible Android 36.1 et le projet inclut le wrapper Gradle. La version 2.3.2 porte le code 7. Vérifier ce numéro avant une publication si une version plus récente a déjà été distribuée.

## Protection des équipes

La version 2.3.2 demande une confirmation avant d’ouvrir un lien d’équipe. Elle vérifie la taille, le format et les valeurs de chaque membre avant de remplacer le brouillon. Une fiche reçue pour une espèce absente du catalogue reste non vérifiée. Les liens contiennent les données de l’équipe en clair après décodage. Partager un lien revient à partager l’équipe.

Les sauvegardes Android automatiques et le transfert automatique des données sont désactivés. Exporter les équipes à conserver avant de changer de téléphone ou de désinstaller l’application. Une mise à jour avec le même identifiant et la même clé conserve les données sur place.

L’application bloque le trafic HTTP en clair et limite les avatars aux sources du catalogue. Les fichiers `.env` ne sont plus copiés dans les champs générés de l’APK. Aucun jeton App Check ne doit être transmis par une intention Android.

## Accueil

Faire défiler verticalement pour parcourir toutes les équipes, puis les modèles de « Découvrir ». Le retour depuis un autre onglet conserve la position. Toucher à nouveau « Accueil » ou le logo pour remonter.

## Formats

Dans l’en-tête, toucher le format actif pour retrouver les douze choix regroupés par famille. « Voir les règles » affiche les conditions du format en cours et permet d’actualiser le règlement Champions. Dans « Préférences », le choix du format par défaut concerne les nouvelles équipes. Les identifiants des équipes enregistrées restent inchangés.

Le sélecteur se trouve dans `app/src/main/java/com/example/ui/components/FormatPicker.kt`. Ses six emblèmes vectoriels originaux se trouvent dans `app/src/main/res/drawable/pm_format_*.xml`.

## Firebase Auth et Cloud Firestore

Le projet utilise l’application Android `com.aistudio.emeraldnav.vqkrmx` et la base Firestore nommée `ai-studio-android-pokemeta-096b6ea6-fe32-4d38-a2c2-a49b3254a2c4`. Cette base est référencée dans `firebase.json` et dans `app/src/main/res/values/firebase_applet_config.xml`. Son identifiant seul ne permet pas de connecter un client Android.

1. Dans les paramètres généraux du projet Firebase existant, vérifier le nom du package sous « Vos applications ». Vérifier que la connexion Google est activée dans Authentication et que les empreintes des certificats de l’application distribuée sont enregistrées. En cas de distribution via Google Play, tenir compte du certificat de signature de l’application.
2. Télécharger le fichier Android **google-services.json** correspondant et le placer dans `app/google-services.json`. Cette copie locale est exclue de Git. Ne jamais utiliser un fichier de compte de service dans l’application.
3. Vérifier que la base nommée existe dans ce même projet et que ses règles de sécurité correspondent à `firestore.rules`. L’application utilise les collections `profiles` et `team_posts` ainsi que les sous-collections `likes` et `comments`. La bibliothèque personnelle reste locale. La compilation ne déploie aucune règle.
4. Vérifier le rattachement de la clé de site reCAPTCHA à App Check pour cette application. Le fournisseur de débogage est exclu de la variante release.
5. Contrôler la configuration locale avec `./gradlew :app:processReleaseGoogleServices`. Ce contrôle exige les ressources Firebase et le client OAuth Web de connexion Google. Il ne valide pas les autorisations du serveur.

## Vérification des règles

Les documents complets des profils sont réservés à leur propriétaire. Le nom et l’avatar restent visibles sur les contributions publiques. Les réactions sont privées et les compteurs évoluent dans le même lot que l’ajout ou la suppression correspondante. Le champ `lastCommentId` relie la modification du compteur au commentaire concerné.

Avant le déploiement des règles, distribuer le client connecté mis à jour. Les anciens clients ne transmettent pas `lastCommentId`. Ils ne pourront plus ajouter ni retirer de commentaires avec les nouvelles règles. Les profils existants doivent utiliser un avatar du catalogue.

Pour les tests, lancer un émulateur Firestore local sur `127.0.0.1:8085` avec le projet fictif `demo-pokemeta`. Installer les dépendances de test `@firebase/rules-unit-testing@5` et `firebase@12`, puis exécuter `node --test firestore.test.js`. Si le port est occupé, choisir le même port dans l’émulateur et dans la variable `POKEMETA_EMULATOR_PORT`. La suite charge les règles dans la base par défaut de cet émulateur. Elle ne modifie aucune base en production.

## Signature et validation

Conserver la clé de publication existante dans l’environnement de signature. Le projet utilise `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` et l’alias `upload`. Aucun trousseau, mot de passe ou fichier de compte de service ne doit être ajouté au dépôt. Lancer `./gradlew :app:assembleRelease` pour l’APK signé ou `./gradlew :app:bundleRelease` pour le bundle Android une fois la configuration complète.

Avant diffusion, vérifier sur téléphone la connexion Google, la lecture du profil et de la communauté, la déconnexion et le mode invité. Vérifier les règles Firestore dans un environnement isolé avant toute modification du serveur.

L’APK local 2.3.2 conserve le suffixe `.preview` de la version locale 2.3.1. Il fonctionne sans client Firebase. Pour reproduire cette variante dans une copie sans configuration Firebase, utiliser `./gradlew -I gradle/local-apk.gradle :app:assembleLocal` avec le trousseau local déjà présent. La variante est non débogable et utilise la clé de développement locale. La variante de publication conserve son propre identifiant et sa propre signature. Android sépare leurs données.

Les tests automatisés du projet se lancent avec `./gradlew :app:testDebugUnitTest`. Ils ne nécessitent aucune donnée de production.
