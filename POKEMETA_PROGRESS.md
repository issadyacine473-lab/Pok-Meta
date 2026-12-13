# PokéMeta — Journal de Progression de la Refonte Production

Dernière mise à jour : 2026-12-13 (Toutes les phases terminées et vérifiées)

## Objectif Global
Fiabiliser et compléter l'architecture fonctionnelle et compétitive de **PokéMeta** (Phases 0 à 13), définir par défaut la réglementation officielle active de **Pokémon Champions (Regulation Set M-D — 2 déc. 2026 / 3 mars 2027)** avec synchronisation automatique/manuelle à chaque update, et intégrer les **vrais logos officiels des 18 types Pokémon** partout dans l'interface, tout en préservant la direction artistique Beige / Vert Électrique / Mauve et l'interface en français.

---

## État des Phases

- [x] **Phase 0 — Audit initial & Vérification sources officielles**
  - Audit complet et correction des bugs P0 identifiés.
  - Vérification officielle Pokémon Champions **Regulation Set M-D** (2 déc. 2026 – 3 mars 2027) : Duo Nv. 50, IVs fixes 31, **Stat Points (SP) 66 total / 32 max par stat**, Méga-Évolution active, Téracristallisation désactivée, 0 Restreint, 0 Paradoxe, 0 Fabuleux, Sous-Légendaires sélectionnés autorisés (Heatran, Latias, Latios, Regis, Lames de la Justice), Species Clause & Item Clause.
- [x] **Phase 1 — Persistance fiable & Modèles canoniques (P0)**
  - `CanonicalSpeciesKey` sans troncature `substringBefore("-")` (`iron-hands`, `iron-bundle`, `iron-valiant` distincts ; `rotom-wash`/`rotom-heat` regroupés sous `rotom`).
  - `TeamStorageRepository` schéma `v2` avec migration `v1`, snapshot d'espèce complet inline (survie hors ligne de toute espèce PokéAPI sans fallback silencieux vers Félinferno), brouillon actif persisté (`active_draft_json_v2`), et gestion complète Save / Save As Copy / Dupliquer / Renommer / Supprimer avec confirmation.
- [x] **Phase 2 — Pokédex intégral, Cache versionné & Import/Export Showdown complet (P0)**
  - `PokeApiRepository` : cache disque `v2`, retry avec backoff, extraction complète du `learnset` et des noms français via `/pokemon-species`, zéro fabrication de stats `75` ou d'attaques `Protect/Rest`.
  - `ShowdownParser` : `parsePokepasteDetailed` retournant `ImportParseResult` avec `unresolvedEntries` explicites (zéro perte silencieuse), préservation surnom, genre, shiny, EVs/SP, IVs, niveau, Téra, EN/FR, et liens `pokemeta://team?code=...` (avec rétrocompatibilité `emeraldnav://`).
- [x] **Phase 3 — Catalogue Moves / Talents / Objets / Formes complet (P0)**
  - `MoveCatalog` : **239** attaques compétitives EN/FR avec métadonnées complètes (dont `Ice Punch`, `Weather Ball`, `Mist Ball`, `Luster Purge`, `Sparkling Aria`, `Night Daze`, `Bitter Malice`, `Dragon Energy`, `Magma Storm`, flags contact/son/spread/multi-hit/priorité).
  - `PokemonDatabase` : **115** espèces embarquées enrichies (dont Latias, Latios, Zoroark, Zoroark de Hisui, Oratoria/Primarina, Dracaufeu X/Y, Mewtwo X/Y, Lucario, Ectoplasma, Kangourex, Mysdibule, Tortank, Registeel, Regidrago, Terrakium, Cobaltium, Carchacrok, Florizarre, etc.).
- [x] **Phase 4 — Moteur de Réglementations réel & Pokémon Champions par défaut (P1)**
  - **Pokémon Champions — Regulation Set M-D** défini par défaut (`DEFAULT_REGULATION_ID = "champions_reg_md"`) + variante Solo 3v3 + `RegulationSyncRepository` (synchronisation au lancement et manuelle via bouton `MAJ` / rafraîchir).
  - `RegulationEngine` à 3 états explicites : `CONFORME`, `NON_CONFORME`, `VERIFICATION_INCOMPLETE` (impossible d'afficher « 100 % conforme » si une espèce, une attaque ou un learnset est incomplet).
- [x] **Phase 5 — Moteur de Calculs Exact : Stats, Dégâts & Contexte de Combat (P2)**
  - `BattleContext`, `StatCalculationEngine` (formules exactes Gen 9 EV/IV et Pokémon Champions SP, tie-break officiel Protosynthèse/Charge Quantique `Atk > Def > SpA > SpD > Spe`), `DamageCalculationEngine` (16 rolls 85–100 %, Weather Ball dynamique, Tera Blast, Aerilate/Pixilate/Liquid Voice, STAB/Téra STAB, écrans, brûlure, spread 0.75×, Body Press, Foul Play, Freeze-Dry, multi-hit, poids).
- [x] **Phase 6 — Moteur de Vitesse & Ordre de Tour exact (P2)**
  - `TurnOrderEngine` (priorité > Distorsion > vitesse effective) + `SpeedEngine` (stages, Paralysie, Balle Fer, Délestage, Vent Arrière allié/adverse, Champ Électrifié/Psychique/Herbu/Brumeux).
- [x] **Phase 7 — Données Meta versionnées & Synchronisation transparente (P3)**
  - `MetaDataset` (**81** entrées de menaces incluant le métagame Champions Reg M-D) + `MetaRepository` (fetch Smogon Chaos JSON avec cache disque et étiquetage transparent de la source et de la date dans l'UI).
- [x] **Phase 8 — Analyseur de Menaces & Scores Explicables (P3)**
  - Suppression du plafond `.take(28)`, intégration complète `DamageCalculationEngine` + `BattleContext` (incluant `trickRoomActive` et `TurnOrderEngine`), pics de dégâts (%) et explications de scores en français (`ScoreExplanation`).
- [x] **Phase 9 — Recommandations strictement légales & Fidèles au Contexte (P3)**
  - Conservation du `BattleContext` exact dans les simulations avant/après, recommandations d'attaques strictement issues du learnset vérifié (`canLearnMove == true`), zéro doublon `Protect`, support du verrouillage de Pokémon (`isLocked`).
- [x] **Phase 10 — Pipeline IA Gemini durci (P4)**
  - `AiTeamValidator.validateBlueprint` bloque toute équipe IA illégale avant application, retry borné avec feedback correctif, annulation des tâches obsolètes, support des règles SP Champions dans les prompts.
- [x] **Phase 11 — Vrais logos de types officiels, UX Accueil & Gestion d'Équipes (P4)**
  - `PokemonTypeIcons.kt` : vrais emblèmes vectoriels officiels des **18 types Pokémon** intégrés dans `TypeBadge`, les 4 attaques de `TeamScreen`, les boutons Téra, la grille offensive 18 types et le focus d'`AffinitiesScreen`, les filtres du `PokedexPickerDialog` et le sélecteur Téra de `PokemonSlotEditorDialog`.
  - Éditeur complet Champions SP (0–32 / 66 total) & EV/IV avec stats calculées en direct ; zéro trace résiduelle de « Emerald Nav » ou « My Application ».
- [x] **Phase 12 — Architecture & Performance asynchrone (P4)**
  - `AnalyzerViewModel` exécute `ThreatAndRecommenderEngine.runFullAnalysis` sur `Dispatchers.Default` avec annulation de `Job` et persistance asynchrone du brouillon actif.
- [x] **Phase 13 — Suite de Tests Automatisés & Vérification Finale (P5)**
  - `ExampleRobolectricTest.kt` corrigé (`"PokéMeta"`).
  - `PokeMetaEngineAndPersistenceTest.kt` : **10** tests de non-régression couvrant persistance hors ligne + espèce PokéAPI distante, Poképaste/liens `pokemeta://` + entrées non résolues, Species Clause canonique, `Ice Punch`/`Weather Ball` dynamique, Distorsion (`Trick Room`), micro-ajustements strictement apprenables, barrière `AiTeamValidator`, état `VERIFICATION_INCOMPLETE`, fidélité `BattleContext` des remplacements, et conformité + maths SP/Paradoxe **Champions Reg M-D**.
  - Vérification finale exécutée : `compile_applet` **RÉUSSI** et `./gradlew :app:testDebugUnitTest` **BUILD SUCCESSFUL** (12/12 tests verts).
