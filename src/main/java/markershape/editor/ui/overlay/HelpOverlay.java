package markershape.editor.ui.overlay;

import markershape.editor.ui.UIResources;
import markershape.editor.ui.widgets.AutoWindow;

/** Non-modal help panel listing the editor key bindings (toggle with H). */
public class HelpOverlay extends AutoWindow {
    private static final String[] LINES = {
        "Clic gauche : sélectionner (Ctrl = multi, vide = désélectionner)",
        "Glisser sur le vide : sélection en rectangle",
        "Shift+glisser un sommet : tirer une arête (rubber-band)",
        "Clic droit : orbite | Clic droit (tap) sur une arête : pipette couleur",
        "Glisser un sommet : déplacer (X/C/V = contraindre axe/plan)",
        "Placer un point : X/C/V = contraindre aussi le placement",
        "Molette : zoom | Molette/bouton milieu ou Shift+clic droit : déplacer la vue",
        "Ctrl+Z / Ctrl+Shift+Z : annuler / refaire | Ctrl+S : sauvegarder",
        "Suppr/Retour : supprimer (confirmation) | Ctrl+A : tout sélectionner",
        "Tab pendant un déplacement : verrouiller le grab (suit le curseur)",
        "S : subdiviser | E : extruder | M : fusionner des sommets",
        "F : remplir un contour d'arêtes",
        "N : créer une face depuis la sélection (Entrée = valider, Échap = annuler)",
        "T / Créer > Dessiner : placer+relier des points, fermer = face",
        "Ctrl+D : dupliquer | Ctrl+C : copier | Ctrl+V : coller",
        "K : nettoyer la forme | R : vue de face | H : cette aide",
        "G : ligne de construction (clic A puis B, Échap = quitter)",
        "B : sommet au centre de la sélection + placement axial (X/C/V)",
        "U : paramètres outils (dupli, primitives, prefabs, symétrie, déplacer d'un pas)",
        "J : blueprint (clone suit la souris, clic = estamper, Échap = quitter)",
        "P : placement continu au maintien du clic en mode Dessiner",
        "1/2/3 : contrainte parallèle à X/Y/Z ; 8/9/0 : perpendiculaire à X/Y/Z (plan)",
        "Mode Dessiner : clic sur un sommet existant = connexion (pas de doublon)",
        "Échap : quitter le mode / fermer les fenêtres",
    };

    /** Creates the help panel with the hard-coded shortcut lines. */
    public HelpOverlay(UIResources res) {
        super(res);
        visible = false;
        setTitle("Raccourcis MarkerShape");
        setMaxWidth(660);
        for (String line : LINES) addText(line, 1.1f);
        autoSize();
        x = 10;
        y = 40;
    }

    /** Toggles the visibility of the help panel. */
    public void toggle() { visible = !visible; }
    /** Hides the help panel. */
    public void hide() { visible = false; }
    /** @return true if the help panel is visible. */
    public boolean isVisible() { return visible; }
}