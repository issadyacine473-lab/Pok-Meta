# PokéMeta · 13 décembre 2026

## Base et ordre de reprise
La branche main au commit 178e588 ne contenait que le README. Source Android récupérée dans pokemeta-analyzer.zip, sans checklist, écran d’accueil ni générateur dans cette version. Le coach, les onglets, les thèmes, les animations et les identifiants Android d’origine sont conservés. Travail sur codex/pokemeta-overhaul.

P0 intégrité et compilation → P1 données et légalité → P2 calculs → P3 statistiques et conseils → P4 IA → P5 performances et QA. Les validations JVM indiquées ci-dessous portent uniquement sur les fonctions testées. Une case ouverte signale un reste à faire.

## 1 · Données
- [x] Index local dans app/src/main/resources/pokemeta, résolution par clé Showdown et espèce PokéAPI. 1 025 numéros, 1 277 fiches espèce/forme, dont les trois Paradoxes du test. Recherche FR/EN, n°, gen, forme, type et talent. Statistiques et talents fictifs retirés du chargement distant.
- [x] Identifiants numériques de sprites et choix de Méga selon l’objet, formes X et Y testées.
- [ ] Vérifier toutes les images normales et chromatiques sur appareil, les traductions manquantes et formes non appariées. Index distant avec expiration et reprise manuelle, sans mise à jour différentielle des tables Showdown embarquées. Détails distants partiels.

## 2 · Équipes
- [x] Codec V2 avec fiche hors catalogue, lecture V1 sans destruction, brouillon et règlement, identités distinctes après import ou copie. Sauvegarde et liens complets, anciens liens emeraldnav lisibles. Surnoms, genre, chromatique, EV/IV, points Champions, attaques, talents, objets et formes. Erreurs d’import en français avant application.
- [x] Tests de relecture des six membres, échanges Showdown, liens, protection d’une sauvegarde existante et erreur de migration.
- [ ] Redémarrage réel en mode avion, mise à jour installée et ouverture par Android à vérifier. Si la V1 référence une forme inconnue absente du cache, l’écriture est suspendue. Les champs internes et le nom d’équipe restent propres aux liens PokéMeta. Pas de conversion des mécaniques non représentables dans le texte Showdown.

## 3–4 · Catalogue et règlements
- [x] Données versionnées, 951 capacités, 318 talents, 584 objets. Métadonnées et descriptions de référence, filtres des apprentissages. Poing Glace et Ball’Météo comptés. M-D Solo et Duo selon Showdown, niveau 50, points 32/66, rosters et objets par format. Conformité locale à trois états. Limitation des transformations actives séparée de la possession des gemmes.
- [ ] Saison officielle et dates non certifiées. VGC I/G/H, BSS, OU, UU, Ubers, National Dex et format Méga restent partiels. Le mode personnalisé propose des listes JSON. Combinaisons événementielles, transferts, restrictions spéciales et effets exhaustifs à compléter. Ne pas interpréter un résultat local comme un certificat de tournoi.

## 5–6 · Combat
- [x] Stats selon le jeu, rangs, nature, IV/EV ou points. Vitesse effective, égalités, priorités, Distorsion, Vent Arrière séparé, météo, terrain, paralysie, Énergie Booster par statistique calculée. Calculateur de duel et scénarios avec 16 jets, dégâts en PV et pourcentage, K.O. sur un ou deux tours, convolution de coups fixes.
- [ ] Vérifier contre un calculateur indépendant sur un ensemble plus large. Couverture partielle des talents, objets, cibles multiples, immunités conditionnelles, coups variables, effets de fin de tour, priorités et arrondis combinés. Les effets reconnus comme non pris en charge donnent un résultat incomplet. Pas de simulation complète tour par tour.

## 7–9 · Analyse
- [x] Archives Smogon par format OU/UU/Ubers/National Dex, taille des échantillons, usage pondéré, choix fréquents et partenaires. Seuil 0,5 ou 2 %. Aucune fréquence manuelle présentée comme mesurée. Fin du plafond des 28 menaces. Analyse du duel dans les deux sens, explication des scores et rôles, dégâts sous hypothèses explicites. Conseils filtrés par équipe, verrouillages et contexte, sans ajout automatique d’Abri.
- [ ] Synchronisation hebdomadaire pendant l’utilisation et manuelle à tester sur Android. Pas de tâche périodique appli fermée. Périodes de collecte absentes de la source. Pas de statistiques M-D/VGC vérifiées. Les scénarios construits à partir des distributions marginales ne prouvent pas une combinaison jouée. Synergie, leads, noyaux défensifs, conditions de victoire, métagame et catégories de conseils restent partiels. Les remplacements Champions exploitent les autres équipes sauvegardées du même règlement.

## 10–12 · IA, accueil et exécution
- [x] Schéma JSON, double tentative, contrôle Kotlin, rejet d’un talent impossible, application conditionnée à la validation. Accueil facultatif, création vide, exemples, gestion, recherche, tri, comparaison, confirmation et annulation. Calcul différé et versions des requêtes, cache et IO séparés. Signature debug Android si le fichier AI Studio manque.
- [ ] Appels Gemini, régénération, quotas et App Check à vérifier avec le projet Firebase d’origine. Génération appliquée seulement si le règlement est vérifiable. Intentions complexes, contraintes stratégiques et sélection des candidats à approfondir. Tester les courses, l’annulation sur appareil et la fluidité. Aucune clé privée ni fichier google-services.json envoyé. Pour AI Studio conserver la configuration Firebase locale et le keystore d’origine.

## 13 · Contrôles
- [x] Génération et couverture du catalogue. JVM JDK 17 / Kotlin 1.9.22 avec JSON AOSP, sans couche graphique Compose, 12 tests JUnit réussis. 324 cases simples et 2 754 cas doubles vérifiés contre les codes Showdown. Test Robolectric corrigé et cas DataStore ajouté. Syntaxe Kotlin vérifiée séparément.
- [ ] Validation Android, lint, Robolectric et aperçu à confirmer selon le journal ci-dessous.

## Journal
- P0/P1 : Gradle 9.3.1 inaccessible en local (DNS), SDK 35 au lieu de 36.1. Premier test JVM 5/6, perte d’une Méga hors catalogue corrigée puis 6/6.
- P2/P3 : 11/12, plancher du score offensif masquant un gain. Correction par taux de couverture simple et double. 12/12. Nouvelle erreur de formatage du pourcentage multicapacité ensuite corrigée et retestée.
- P4/P5 : 12/12 après ajout des cas de génération positive et négative, de coups multiples et de comparaison du contexte. GitHub Actions, premier essai bloqué par sdkmanager hors PATH, chemin corrigé, SDK 36.1 installé au deuxième essai.

## Sources et reproduction
- Voir NOTICE-data.txt. Pokémon Showdown bbd68c4, PokéAPI 8ad6465 et pkmn/smogon 52f1667. Pour régénérer les quatre tables, réunir data/ de Showdown et data/v2/csv/ de PokéAPI sous un dossier commun et lancer python tools/build_catalog.py DOSSIER. Les archives statistiques sont séparées.
- Android avec JDK 17 et SDK 36.1 : bash gradlew --continue assembleDebug testDebugUnitTest lintDebug.

