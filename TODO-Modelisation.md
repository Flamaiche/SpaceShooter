# MarkerShape — Plan modélisation 3D (construction par calques)

> Document de travail. Objectif : rendre l'éditeur plus visuel, plus intuitif et plus simple pour créer des modèles 3D, tout en gardant le cœur actuel.
> Contexte : éditeur type Blender (tout peut être créé), inspiration « centre de construction Robocraft » pour le ressenti de construction, mais **tout reste dans un vide / un espace** (pas de terrain/physique).

## 0. État actuel (à conserver comme cœur)
- Données : `ShapeData` (vertices/edges/faces), IDs, lookup O(1), copie profonde.
- Édition : sélection sommet/arête (simple + multi + rectangle), déplacement (drag/grab), contrainte axe/plan (`X/C/V`, masque bit 1/2/4), création point/arête (`T` dessin/chaîne, `L` verrou chaîne), outil face (`N` + Entrée), suppression, undo/redo, copier/coller/dupliquer.
- Outils existants : subdiviser arête, extruder arête, remplir contour, fusionner (weld), nettoyer, origine globale, couleur de création + pipette.
- Rendu : points/arêtes/faces, grille monde 3 plans, crosshair, ghost de placement, preview trace/face, flèche de direction (front), panneau d'axes.
- I/O : save/load JSON shape (`ShapeIO`/`ShapeLoader`), config paramètres.
- Récent : contrainte placement/drag alignée sur les axes/plan monde (`PickUtils.constrainRayToAxes`), grille locale de contrainte affichée, panneau Axe/Plan.

## 1. Vision / principes (mot d'ordre)
- [ ] Garder le cœur actuel (points/vertices + arêtes + sélection de faces) : c'est la base.
- [ ] Rendre la création plus visuelle/intuitive (feedback clair, mesures, repères).
- [ ] Tout se passe dans un **vide** (espace). Le sol/grille est une aide de construction, pas un monde.
- [ ] Inspiration Robocraft (centre de construction) : construire block/layer par layer, déplacer l'ensemble, créer des formes/blocs — mais dans un esprit Blender (libre).
- [ ] L'utilisateur peut créer ses propres formes/patrons (pas uniquement des patterns imposés).
- [ ] **Workflow cible** : créer une forme à la main (ou un groupe) -> la transformer -> la déplacer -> une fois fini passer à un autre layer et faire pareil **sans modifier** ce qui est déjà fait -> pouvoir revenir sur les layers, les bouger dans la liste, les renommer, les cacher, etc. C'est le fonctionnement visé du “Blender” MarkerShape.

## 2. Unités de mesure (fondation)
- [ ] Définir une unité de référence : **base 1024** (multiple de 64, assez grand pour zoomer en gardant des nombres “pleins”). Modifiable plus tard.
- [ ] **Tout est marqué/exprimé dans cette unité** (grille, pas, mesures, coordonnées affichées, distances, tailles de primitives/prefabs).
- [ ] Afficher l'unité dans l'UI (ex. `1024u`, ou valeur en `u`) de façon cohérente partout.
- [ ] Sous-pas pratiques (multiples de 64) pour le zoom/précision (ex. 64 / 256 / 1024) — configurable.
- [ ] Paramètres à ajouter/adapter : unité de base, pas de grille (en unité), sous-pas snap.
- [ ] Fichiers pressentis : `config/ConfigParametres`, `data/markershape/config/parametres.json`, `editor/ui/*` (affichage), `shape/render/GridRenderer`.

## 3. Sol + grille de placement (dans le vide)
- [ ] Ajouter un **sol** visuel (plan de référence, ex. Y=0) dans le vide.
- [ ] Ajouter un **cadrillage/grille de placement** clair sur ce sol (et cohérent avec la grille 3D existante).
- [ ] Toggles d'affichage indépendants : sol / grille / axes (et conserver les réglages existants).
- [ ] Grille alignée sur l'unité (pas en multiple de 64/1024).
- [ ] La grille locale de contrainte (déjà en place) doit rester cohérente avec le pas d'unité.
- [ ] Fichiers pressentis : `shape/render/GridRenderer` (ou renderer dédié sol), `ShapeRenderer`, `editor/ui/control/FilterPanel`, `editor/action/ShapeIO`, config.

## 4. Mesures / distances / repères (style logiciel de construction / Canva)
- [ ] Afficher les **coordonnées** du point/cible (curseur, sommet survolé, point placé).
- [ ] Afficher la **longueur** d'une arête sélectionnée.
- [ ] Afficher la **distance** entre 2 points/sommets sélectionnés.
- [ ] Pendant un déplacement/placement : afficher le **delta X/Y/Z** et la distance totale par rapport au point de départ.
- [ ] Afficher les distances/mesures **par rapport aux autres choses** (références proches : sommet, centre, origine, grille) — comportement à préciser (voir questions).
- [ ] Guides d'alignement visuels (lignes/repères) quand un point s'aligne sur X/Y/Z avec un autre point.
- [ ] **Lignes de construction non affectives** (guides/droites d'aide) : placement de lignes droites qui n'affectent pas la géométrie, servant d'aide au placement/alignement ; l'utilisateur peut en créer lui-même.
- [ ] Indicateur de snap/cible (sommet / milieu d'arête / point grille / centre) visible.
- [ ] Unités affichées dans l'unité définie (base 1024). **Mesures permanentes, partout.**
- [ ] Fichiers pressentis : nouvel overlay/rendu de mesure (`editor/ui/overlay/*` ou renderer), `HoverManager`, `DragAction`, `InputManager`, `Editor`/`EditorUI`.

## 5. Layers / calques empilés (pièce centrale)
- [ ] Introduire des **calques empilés** (layers) pour construire pièce par pièce.
- [ ] Seul le **calque actif** est modifiable/touchable (sélection, déplacement, création, suppression limités au calque actif).
- [ ] Les autres calques sont protégés (verrouillés contre édition), éventuellement visibles/atténués.
- [ ] Fonctions layer : ajouter, supprimer, renommer, réordonner (monter/descendre), dupliquer, copier/coller, modifier.
- [ ] Fonctions de visibilité/verrouillage par layer (œil / cadenas) — recommandé pour l'UX.
- [ ] Déplacer un layer entier (translation de son contenu).
- [ ] Fusionner calques (option) / aplatir pour export.
- [ ] **Export jeu = forme finale construite de tous les layers** (fusion/aplatissement en une seule forme).
- [ ] **Les layers restent dans l'app** (le format éditeur conserve les calques).
- [ ] **Persistance/visibilité (décision utilisateur)** : le contenu des layers est **enregistré** ; il reste en **fantôme** et n'apparaît que **quand on est dans le layer précis** (comportement exact du fantôme à préciser à l'implémentation : ghost du layer actif seulement / ou aperçu discret contextuel, sans permettre l'édition des autres).
- [ ] Compatibilité : **pas de layer dans le fichier => 1 seul layer (layer 0)**.
- [ ] Sauvegarde éditeur = format versionné incluant les layers ; export jeu = format forme finale (à définir précisément).
- [ ] Undo/redo doit prendre en compte les opérations de layer (ou être clairement défini).
- [ ] Fichiers pressentis : `shape/Vertex.java`, `shape/Edge.java`, `shape/Face.java`, `shape/ShapeData.java` (ou structure par layer), `shape/ShapeLoader.java`, `editor/action/ShapeIO.java`, `editor/Context.java`, `editor/SelectionManager.java`, `editor/PickUtils.java`, `editor/input/*`, `shape/render/*`, nouveau `editor/ui` panel Layers, `editor/action/UndoRedo.java`.
- [ ] Décision technique à valider : **tag `layerId` sur les entités** (compatible/incrémental) vs **ShapeData séparé par layer**.

## 6. Outils de création / modélisation 3D
### 6.1 Conserver
- [ ] Placement de points/vertex, création d'arêtes, sélection de faces — comportement actuel conservé.

### 6.2 Placer un sommet au centre d'une sélection
- [ ] Sélectionner un ensemble de points/vertices (et/ou arêtes/faces -> utiliser leurs sommets).
- [ ] Calculer le **centre** (centroïde) de la sélection.
- [ ] Placer un nouveau sommet au centre, puis permettre de le **placer le long d'un axe** depuis ce centre.
- [ ] Axe à clarifier (X/Y/Z choisi, axe de contrainte actif, ou normal de sélection) — voir questions.
- [ ] Distance/réglage : drag + saisie numérique (à confirmer).
- [ ] Action annulable (undo).

### 6.3 Dupli-translation (prolonger une forme)
- [ ] Dupliquer une forme/sélection et la faire se prolonger (répétition avec offset).
- [ ] Paramètres : direction/axe, distance (en unité), nombre de répétitions.
- [ ] Mode interactif (glisser = copies) et/ou mode numérique (N + offset) — à confirmer.
- [ ] Aperçu avant validation (recommandé).
- [ ] Résultat sélectionnable sur le calque actif.

### 6.4 Formes directes / primitives (aide, sans limiter)
- [ ] Pouvoir créer des formes directement (primitives éditables en points/edges/faces).
- [ ] Primitives de base possibles (confort) : plan, cube, cercle, cylindre — en unité 1024.
- [ ] L'utilisateur n'est pas limité aux primitives : il peut tout créer manuellement.
- [ ] Les primitives créées sont des formes normales (éditables comme le reste).

### 6.5 Déplacer l'ensemble
- [ ] Déplacer l'ensemble de la forme / le layer actif / tous les layers (selon mode) — **les 3 modes** prévus.
- [ ] Compléter l'outil “origine/déplacer tout” existant avec un contrôle plus visuel (gizmo/poignées ou mode dédié).

## 6.6 Lignes de construction (aide non destructive)
- [ ] Outil pour placer des **lignes/droites de construction** (non affectives, n'impactent pas la géométrie/export).
- [ ] L'utilisateur peut créer ses propres lignes de construction pour s'aider.
- [ ] Visibles comme guides (style différent des arêtes réelles), masquables, supprimables.
- [ ] Utilisables comme références (snap/alignement/parallèle/perpendiculaire).
- [ ] **Propres au layer** (enregistrées avec le layer) ; suivent la même règle de visibilité : **fantôme / visibles seulement dans le layer précis**.

## 6.7 Placement / contraintes avancées (confort)
- [ ] Touches/modes pour se placer **parallèle** à un axe / une direction.
- [ ] Touches/modes pour se placer **perpendiculaire** à un axe / une direction.
- [ ] Mode **placement continu** (enchaîner les placements sans re-sélectionner l'outil).
- [ ] Geste basé sur une **direction placée par l'utilisateur** (référence directionnelle).
- [ ] Autres outils de confort à ajouter (ex. miroir, changer les angles, etc.).

### 6.6 Sauvegarde de forme simple (prefab / patron personnel)
- [ ] Fonction **sauvegarder une forme simple** (sélection ou forme) comme patron réutilisable.
- [ ] **Nombre max de vertex** pour une forme “simple/prefab” (limite à définir, ex. 64).
- [ ] **Importer** une forme personnalisée (prefab) dans la scène.
- [ ] **Exporter** une forme personnalisée.
- [ ] Stockage des prefabs utilisateur (dossier dédié, ex. `data/markershape/prefabs/`).
- [ ] Placement à l'import : sur le layer actif, à une position claire (curseur/origine/centre) — à confirmer.
- [ ] Validation : refuser/avertir si la forme dépasse le max de vertex (avec message clair).

## 7. UX / interface (plus visuel et simple)
- [x] Couleurs **fixes** partout ; **retirer le changement de couleur** dans les paramètres.
- [ ] Éditeur : **plus de barre en haut ni en bas** ; tous les outils dans des **barres latérales gauche/droite** (plus d'espace viewport).
- [ ] **Fenêtre forcée en grand** au lancement (maximisée).
- [ ] Barre d'état compacte (dans une barre latérale ou overlay discret) : mode, layer actif, contrainte axe/plan, snap, unité, nb sélection, coords.
- [ ] Aide raccourcis mise à jour (et aide contextuelle courte selon le mode).
- [ ] Raccourcis pour layers/outils nouveaux (à définir sans conflit avec existants).
- [ ] Mettre à jour `CommandesEditeur(MarkerShape).md` au fur et à mesure.
- [ ] Mettre à jour `TODO.md` (liens / items).

## 8. Système de touches / contexte (prototype sur une autre branche)
- [ ] Reprendre le **prototype de gestion des touches** présent sur une autre branche et l'adapter à MarkerShape (`learngl/commandes/ComboTouche.java` + `Touche.java` / `touches.txt` existent sur `origin/dev` & `origin/com-d`).
- [ ] Le système doit gérer les actions selon : **combinaison de touches** + **situation/contexte** (flags string d'état).
- [ ] Ajouter des **flags string de situation** (ex. mode draw/face/drag/idle, contrainte active, layer, sélection...) pour savoir quelle action activer.
- [ ] Une action ne s'active que si la combinaison **et** la situation (flag) correspondent.
- [ ] Actions cibles (exemples demandés) : se placer **parallèle** à un axe, **perpendiculaire** à un axe, **continuer les placements en continu**, etc.
- [ ] Conception extensible (ajout facile d'autres comportements contextuels / nouveaux flags).

## 8. Données / compatibilité / technique
- [ ] Versionner le format shape éditeur (layers, métadonnées d'unité si nécessaire).
- [ ] Compat lecture anciens fichiers (sans layer / sans nouveaux champs).
- [ ] Export jeu aplati (tous layers) séparé de la sauvegarde projet éditeur (layers conservés).
- [ ] Garder les IDs stables/uniques lors des merges/copies/imports.
- [ ] Ne pas modifier `gamegl/` ni `learngl/` (règle projet).

## 9. Ordre d'implémentation proposé (à valider)
1. **Fondation** : unité 1024 + grille/sol + affichage mesures de base.
2. **Mesures/guides** : delta/longueurs/distances/alignements.
3. **Layers** : modèle + UI + save/load éditeur + export aplati jeu.
4. **Outils 3D** : centre de sélection + placer sur axe, dupli-translation, déplacer layer/ensemble.
5. **Prefabs/primitives** : save/import/export forme simple (max vertex) + primitives de confort.
6. **Polish** : barre d'état, aide, doc, raccourcis.

## 10. Décisions (réponses utilisateur)
- [x] **Sol** : plan visuel de référence dans le vide, sur le **plan positif relatif** ; rendu en **aplat de couleur coloré-transparent** (toggle).
- [x] **Layers / fichiers** : si pas de layer dans le fichier => **1 seul layer (layer 0)**. Export jeu = forme finale construite de tous les layers ; les layers restent dans l'app.
- [x] **Contrainte / axe** : contrainte active sur l'axe (à confirmer au moment de l'outil). Le geste est basé sur une **direction placée par l'utilisateur**.
- [x] **Dupli-translation** : geste basé sur une direction placée par l'utilisateur (prolongation/duplication directionnelle).
- [x] **Prefab “forme simple”** : **32 vertices max** pour l'instant. Import placé **au curseur**, sélectionné, suit le curseur jusqu'au clic. Sauvegarde/import/export de formes personnalisées.
- [x] **Primitives intégrées** : oui.
- [x] **Mesures** : **permanentes**, partout à remplacer/afficher. Tout marqué en unité 1024.
- [x] **Priorité** : à voir plus tard.

## 10b. Demandes UX à traiter
- [x] Couleurs **fixes partout** ; enlever le changement de couleur dans les paramètres.
- [x] Éditeur : **plus de barre en haut ni en bas** ; tous les outils dans des **barres à gauche et à droite**.
- [x] Forcer la fenêtre en grand (maximisée/plein écran de travail) au lancement.
- [ ] Ajouter touches : se placer **parallèle** / **perpendiculaire** à un axe ; continuer les placements **en continu** ; etc. (à détailler)

## 11. Questions encore ouvertes (mineures)
- [ ] Nom/attributs layer par défaut (nom, visible, lock, couleur) ?
- [ ] Distance du “sommet au centre le long d'un axe” : drag + saisie numérique ?
- [ ] Dupli-translation : nombre de répétitions / aperçu avant validation ?
- [ ] Dossier/format prefab exact (`data/markershape/prefabs/`, extension) ?

## 11. Suggestions complémentaires (optionnelles)
- [ ] Symétrie/miroir (X/Y/Z, point de miroir = origine ou centre) avec option “souder” les points proches du plan.
- [ ] Snap milieu d'arête / centre de face / grille (avec indicateur visuel).
- [ ] Aplatir sur axe/plan, aligner la sélection.
- [ ] Extruder une face (pas seulement une arête) ; dupliquer en ligne/radial.
- [ ] Barre d'état bas persistante (mode, layer, contrainte, snap, unité, sélection).
- [ ] Gizmo de déplacement visible (axes RGB) au point manipulé.
