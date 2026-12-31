# TODO Tickets — MarkerShape (local)

Ordre d'exécution proposé. Cocher `[x]` quand fait. Mettre à jour au fil de l'eau.

## Ticket 1 — Shell UI éditeur (en cours)
**But** : maximiser l'espace de travail, retirer les barres haut/bas, couleurs fixes.
- [x] Fenêtre maximisée au lancement (`GLFW_MAXIMIZED`).
- [x] Couleurs fixes (base) : catégories couleur retirées de `ConfigParametres` defaults; `UIResources.textColor()` fixe; fond fixe.
- [x] Supprimer la barre du haut (`EditorUI` top bar) et la barre/statut du bas.
- [x] Déplacer tous les outils dans des barres latérales gauche/droite (layout initial: gauche outils, droite actions/infos).
  - Gauche (outils/modes) : Nouveau/Point/Arête/Face, Outils (subdiv/extrude/fill/weld/clean/duplicate/delete), Origine, Aimant/Grille/Pas.
  - Droite (contexte/propriétés) : Filtres/affichage, Layers (quand implémenté), Infos sélection/mesures, Sauvegarder/Quitter.
- [x] Retirer/neutraliser le changement de couleur dans les paramètres restants (`ColorPanel` masqué en permanence, couleurs fixes).
- [x] Mettre à jour les zones de consommation souris (`isOverUI`) selon le nouveau layout.
- [x] Vérif: `./gradlew -q compileJava`.

## Ticket 2 — Système de touches/contextes (fondation)
**But** : actions déclenchées par combo + situation (flag string).
- [x] Adapter le prototype `origin/dev:learngl/commandes/ComboTouche.java` + `Touche.java` à `markershape` (`editor/input/keys/`).
- [x] Registre d'actions avec `combo + flagsSituation[]` requis (`KeyBindRegistry`, `ContextTouche`, `ComboTouche`, `KeyBindSystem`).
- [x] Flags string de situation (`Situation`: `mode.draw`, `mode.face`, `mode.drag`, `mode.idle`, `axis.active`, `sel.vertex`, `sel.edge`, `placement.continu`).
- [x] Exemples cibles: parallèle à un axe, perpendiculaire à un axe (`Measurements.axisRelation` affiche la relation du guide), placement continu (`P` toggle continu en `mode.draw` + répétition au clic maintenu).
- [x] Doc touches mise à jour (`CommandesEditeur(MarkerShape).md`, `HelpOverlay`).

## Ticket 3 — Layers (cœur)
**But** : workflow Blender (pièce par pièce, non destructif).
- [x] Modèle layer (id, nom, visible, locked, ordre). Compat: fichier sans layers => layer 0 (`editor/layer/{Layer,LayerStack,ConstructionLine}`).
- [x] Seul layer actif éditable (le renderer n'affiche/édite que `activeData()`).
- [x] UI layer list (barre gauche): ajouter, supprimer, renommer, monter/descendre, dupliquer, cacher/verrouiller, actif (`LayerPanel`).
- [x] Contenu enregistré en format éditeur multi-layers (`ShapeLoader.saveLayers/loadLayers`) ; fantôme : seul le layer actif est visible/éditable.
- [x] Déplacer ensemble: 3 modes (sélection / calque actif / tous les calques) via `ToolSettings.moveScope` + `ShapeTools.translateAll` (panneau `U`).
- [x] Export jeu = forme finale fusionnée (`LayerStack.mergedForExport()`); format éditeur conserve les layers.
- [x] Undo/redo compatible layers (`ShapeIO.loadShapeData` met à jour `active().data`).

## Ticket 4 — Lignes de construction (guides)
- [x] Entités “construction line” non affectives (pas dans export jeu), propres au layer (`ConstructionLine`, `ConstructionLineRenderer`).
- [x] Création/suppression par l'utilisateur (`G` ou Outils > Ligne de construction / Effacer les lignes du calque), rendu guide distinct.
- [x] Enregistrées avec le layer (`ShapeLoader.saveLayers/loadLayers`); fantômes seulement dans le layer précis (layer actif).
- [x] Snap/alignement utilisables (parallèle `1/2/3` / perpendiculaire `8/9/0` via `ContextTouche`, relation affichée par `Measurements`).

## Ticket 5 — Mesures permanentes
- [x] Overlay coords/delta/longueur/distance toujours visible dans la barre droite (`Measurements`).
- [x] Unité de base 1024 spd (multiples de 64 spd), affichée partout.
- [x] Distances relatives aux références proches (sommet/milieu d'arête/origine) + relation d'axe du guide.

## Ticket 6 — Outils de modélisation
- [x] Sommet au centre de sélection puis placement le long d’un axe (`B`, `ShapeTools.createCenterVertexOnAxis`).
- [x] Dupli-translation (direction/sens/pas/nombre, `U` > Appliquer, `ShapeTools.dupliTranslate`).
- [x] Primitives intégrées (plan/cube/cercle/cylindre) + import prefab (.json) 32 sommets max, au curseur (`PrimitiveFactory`, `PrefabLoader`).
- [x] Placement continu (`P` en mode Dessiner + clic maintenu au pas).

## Notes / décisions utilisateur
- Workflow cible: créer forme/groupe -> transformer -> déplacer -> passer à autre layer sans modifier l’existant -> revenir/renommer/cacher/réordonner.
- Tout dans le vide; sol = plan visuel de référence optionnel.
- Pas de calque si fichier sans calque => layer 0.
- Lignes de construction propres au layer, aussi fantômes.
- Déplacement ensemble: 3 modes.
- Couleurs fixes, pas de réglage couleur dans paramètres.
- Pas de barres haut/bas; outils dans barres latérales; fenêtre grande.
- Prototype touches sur `origin/dev` (`learngl/commandes/*`).
