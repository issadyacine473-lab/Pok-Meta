# PokéMeta — suivi de reprise

Base vérifiée le 13 décembre 2026 : export Android pokemeta-analyzer.zip, dépôt main 178e588 (README seul). Aucun POKEMETA_PROGRESS.md antérieur, accueil ni générateur dans cet export. Aucun écran existant à remplacer.

Ordre : données hors ligne et migration, imports et restauration, validation par format, calculs, analyse et conseils, génération, finition et tests. Conserver l’identité Compose et les identifiants Android. Une case ouverte peut comporter des travaux partiels.

- [ ] 1. Index et formes multilingues, recherche, cache, reprise et synchronisation.
- [ ] 2. V1 → V2, sauvegardes, brouillon, Showdown, liens et erreurs.
- [ ] 3. Capacités, talents, objets, effets et apprentissage par jeu.
- [ ] 4. Règlements versionnés, Champions, validation à trois états.
- [ ] 5. Statistiques et dégâts avec limites de calcul explicites.
- [ ] 6. Vitesse, priorité et conditions distinctes par côté.
- [ ] 7. Sources d’usage vérifiées, cache, actualisation et péremption.
- [ ] 8. Scores explicables, menaces, synergies solo et duo.
- [ ] 9. Recommandations validées à contexte constant et verrouillages.
- [ ] 10. Coach Gemini, génération structurée, comparaison et validation.
- [ ] 11. Accueil, exemples facultatifs et gestion des équipes.
- [ ] 12. Calculs asynchrones, annulation, signature et terminologie.
- [ ] 13. Régressions, compilation Android, lint, Robolectric et aperçu.

## Journal
- Initial : Gradle 9.3.1 absent, téléchargement bloqué (UnknownHostException). SDK local 35, projet 36.1. Conserver les versions du projet, tester séparément le moteur sur JVM.

- P0/P1 : codec session V2 et lecture V1 sans réécriture, brouillon, liens et import transactionnel, catalogue généré. Tests JVM initiaux 5/6, métadonnées Méga hors catalogue perdues puis sérialisation corrigée. Gradle Android toujours bloqué.
- P1 : génération reproductible depuis PS bbd68c4 et PokéAPI 8ad6465, 1 025 espèces, 1 277 fiches, 951 capacités, 318 talents et 584 objets. Contrôle de couverture réussi. M-D est une référence Showdown, pas une attestation de la saison officielle. Les listes des autres règlements restent partielles.

- P0 : second passage JVM 6/6 réussi après correctif. P2 : statistiques Champions, priorités, Distorsion, terrain, vent distinct, dégâts bornés ; compilation moteur et 6/6 régressions de base. Les dégâts non couverts ne qualifient pas une entrée défensive.
- P3 : quatre jeux Smogon distincts, seuil 0,5 %, rafraîchissement et avertissement sur la fraîcheur. Les configurations dérivées des fréquences ne sont pas des équipes observées. Aucune fréquence VGC ou Champions vérifiée.
