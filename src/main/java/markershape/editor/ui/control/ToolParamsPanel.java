package markershape.editor.ui.control;

import markershape.editor.measure.Measurements;
import markershape.editor.tool.ToolSettings;
import markershape.editor.ui.Panel;
import markershape.editor.ui.UIResources;
import markershape.editor.ui.menu.BlurBackground;

import java.util.function.Consumer;

/** Floating popup for dupli-translation and primitive parameters, anchored beside the left side bar. */
public final class ToolParamsPanel extends Panel {
    public static final float W = 264f;
    public static final float H = 462f;

    private ToolSettings settings;
    private final Runnable onDupli, onMove, onClose;
    private Runnable onPrefabs;
    private final Consumer<String> onPrimitive;
    private final java.util.function.BiConsumer<Integer, Boolean> onMirror;
    private final Runnable onBgChange;
    private final java.util.function.IntConsumer onFlatten;
    private boolean mirrorWeld = true;
    private boolean open;
    private float x0, y0;

    /** Creates the panel bound to shared tool settings and action callbacks. */
    public ToolParamsPanel(UIResources res, ToolSettings settings,
                           Runnable onDupli, Runnable onMove, Consumer<String> onPrimitive,
                           Runnable onPrefabs, Runnable onClose,
                           java.util.function.BiConsumer<Integer, Boolean> onMirror,
                           Runnable onBgChange,
                           java.util.function.IntConsumer onFlatten) {
        super(res);
        this.settings = settings;
        this.onDupli = onDupli;
        this.onMove = onMove;
        this.onPrimitive = onPrimitive;
        this.onPrefabs = onPrefabs;
        this.onClose = onClose;
        this.onMirror = onMirror;
        this.onBgChange = onBgChange;
        this.onFlatten = onFlatten;
        visible = false;
    }

    /** Binds the shared tool settings after construction. */
    public void bindSettings(ToolSettings s) { this.settings = s; }
    /** Sets the callback for the "Importer un prefab" button. */
    public void setOpenPrefabs(Runnable r) { this.onPrefabs = r; }

    public boolean isOpen() { return open; }
    public void setOpen(boolean v) { open = v; visible = v; }
    public void toggle() { setOpen(!open); }
    public void close() { setOpen(false); }

    /** Positions the popup to the right of the side bar. */
    public void setBtnPos(float btnX, float btnY) {
        x0 = 284; y0 = btnY;
        x = x0; y = y0; w = W; h = H;
    }

    @Override
    public boolean contains(float mx, float my) {
        return open && mx >= x && mx <= x + W && my >= y && my <= y + H;
    }

    /** Returns true if the click was consumed. */
    public boolean click(float mx, float my) {
        if (!contains(mx, my)) return false;
        float lx = mx - x0, ly = my - y0;
        if (ly < 20) { close(); if (onClose != null) onClose.run(); return true; }
        if (ly >= 28 && ly < 48) {
            if (hit(lx, 8, 38)) { settings.dupliAxis = 0; return true; }
            if (hit(lx, 44, 74)) { settings.dupliAxis = 1; return true; }
            if (hit(lx, 80, 110)) { settings.dupliAxis = 2; return true; }
            if (hit(lx, 140, 186)) { settings.dupliSign = -settings.dupliSign; return true; }
        }
        if (ly >= 54 && ly < 74) {
            if (hit(lx, 8, 38)) { settings.addStep(-1); return true; }
            if (hit(lx, 140, 186)) { settings.addStep(1); return true; }
        }
        if (ly >= 78 && ly < 98) {
            if (hit(lx, 8, 38)) { settings.addCount(-1); return true; }
            if (hit(lx, 140, 186)) { settings.addCount(1); return true; }
        }
        if (ly >= 102 && ly < 124 && hit(lx, 8, 250)) {
            if (onDupli != null) onDupli.run();
            return true;
        }
        if (ly >= 148 && ly < 168) {
            if (hit(lx, 8, 62)) { firePrimitive("plane"); return true; }
            if (hit(lx, 68, 122)) { firePrimitive("cube"); return true; }
            if (hit(lx, 128, 182)) { firePrimitive("circle"); return true; }
            if (hit(lx, 188, 250)) { firePrimitive("cylinder"); return true; }
        }
        if (ly >= 172 && ly < 192) {
            if (hit(lx, 8, 38)) { settings.primitiveSizeUnits = Math.max(Measurements.subStepUnits(), settings.primitiveSizeUnits - Measurements.subStepUnits()); return true; }
            if (hit(lx, 140, 186)) { settings.primitiveSizeUnits += Measurements.subStepUnits(); return true; }
        }
        if (ly >= 200 && ly < 224 && hit(lx, 8, 250)) {
            if (onPrefabs != null) onPrefabs.run();
            return true;
        }
        if (ly >= 246 && ly < 266) {
            if (hit(lx, 8, 88)) { settings.moveScope = 0; return true; }
            if (hit(lx, 92, 172)) { settings.moveScope = 1; return true; }
            if (hit(lx, 176, 250)) { settings.moveScope = 2; return true; }
        }
        if (ly >= 268 && ly < 290 && hit(lx, 8, 250)) {
            if (onMove != null) onMove.run();
            return true;
        }
        if (ly >= 294 && ly < 314) {
            if (hit(lx, 174, 250)) { mirrorWeld = !mirrorWeld; return true; }
        }
        if (ly >= 318 && ly < 340) {
            if (hit(lx, 8, 48)) { fireMirror(0); return true; }
            if (hit(lx, 52, 92)) { fireMirror(1); return true; }
            if (hit(lx, 96, 136)) { fireMirror(2); return true; }
            if (hit(lx, 140, 250)) { fireMirror(-1); return true; }
        }
        if (ly >= 342 && ly < 362) {
            if (hit(lx, 8, 88)) { if (onFlatten != null) onFlatten.accept(0); return true; }
            if (hit(lx, 92, 172)) { if (onFlatten != null) onFlatten.accept(1); return true; }
            if (hit(lx, 176, 250)) { if (onFlatten != null) onFlatten.accept(2); return true; }
        }
        if (ly >= 372 && ly < 392 && hit(lx, 190, 250)) {
            adjustBg("editorBgR", 0.10f); adjustBg("editorBgG", 0.10f); adjustBg("editorBgB", 0.12f);
            return true;
        }
        for (int c = 0; c < 3; c++) {
            float rowY = 396f + c * 20f;
            if (ly >= rowY && ly < rowY + 20f) {
                String key = c == 0 ? "editorBgR" : c == 1 ? "editorBgG" : "editorBgB";
                if (hit(lx, 138, 166)) { adjustBg(key, -0.02f); return true; }
                if (hit(lx, 184, 212)) { adjustBg(key, 0.02f); return true; }
            }
        }
        return true;
    }

    private boolean hit(float v, float lo, float hi) { return v >= lo && v <= hi; }

    private void firePrimitive(String kind) {
        if (onPrimitive != null) onPrimitive.accept(kind);
    }

    private void adjustBg(String key, float delta) {
        markershape.config.ConfigParametres cfg = markershape.config.ConfigParametres.get();
        cfg.setFloat(key, Math.max(0f, Math.min(1f, cfg.getFloat(key) + delta)));
        markershape.config.ConfigParametres.sauvegarder();
        if (onBgChange != null) onBgChange.run();
    }

    private void fireMirror(int axis) {
        if (onMirror != null) onMirror.accept(axis, mirrorWeld);
    }

    @Override
    protected void drawBackground() {
        float[] c = res.menuColor();
        res.drawQuad(x - 1, y - 1, W + 2, H + 2, c[0], c[1], c[2], BlurBackground.panelAlpha());
    }

    @Override
    protected void renderContent() {
        float[] c = res.menuColor();
        float a = BlurBackground.panelAlpha();
        res.drawQuad(x + 4, y + 102, W - 8, 22, c[0] + 0.1f, c[1] + 0.1f, c[2] + 0.1f, a);
        res.drawQuad(x + 4, y + 200, W - 8, 24, c[0] + 0.1f, c[1] + 0.1f, c[2] + 0.1f, a);
        res.drawQuad(x + 4, y + 268, W - 8, 22, c[0] + 0.1f, c[1] + 0.1f, c[2] + 0.1f, a);
        res.drawQuad(x + 4, y + 318, W - 8, 22, c[0] + 0.1f, c[1] + 0.1f, c[2] + 0.1f, a);
        res.drawQuad(x + 4, y + 342, W - 8, 20, c[0] + 0.1f, c[1] + 0.1f, c[2] + 0.1f, a);
        res.drawQuad(x + 4, y + 396, W - 8, 60, c[0] + 0.1f, c[1] + 0.1f, c[2] + 0.1f, a);
    }

    @Override
    protected void renderText() {
        float[] tc = res.textColor();
        float r = tc[0], g = tc[1], b = tc[2];
        String[] axis = { "X", "Y", "Z" };
        res.drawText("PARAMÈTRES OUTILS  (x fermer)", x0 + 8, y0 + 3, 0.9f, r, g, b);
        res.drawText("Dupli-translation : Dir", x0 + 8, y0 + 32, 0.95f, r, g, b);
        for (int i = 0; i < 3; i++) {
            boolean active = settings.dupliAxis == i;
            res.drawText((active ? "[" : " ") + axis[i] + (active ? "]" : " "),
                x0 + 12 + i * 36, y0 + 32, 1.0f,
                active ? 0.4f : r, active ? 0.9f : g, active ? 1f : b);
        }
        res.drawText("Sens " + (settings.dupliSign > 0 ? "+ / -" : "- / +"),
            x0 + 140, y0 + 32, 0.95f, r, g, b);
        res.drawText("Pas", x0 + 8, y0 + 58, 0.95f, r, g, b);
        res.drawText("-", x0 + 18, y0 + 58, 1.1f, r, g, b);
        res.drawText((long) settings.dupliStepUnits + " spd", x0 + 60, y0 + 58, 0.95f, r, g, b);
        res.drawText("+", x0 + 152, y0 + 58, 1.1f, r, g, b);
        res.drawText("Nombre", x0 + 8, y0 + 82, 0.95f, r, g, b);
        res.drawText("-", x0 + 18, y0 + 82, 1.1f, r, g, b);
        res.drawText(String.valueOf(settings.dupliCount), x0 + 78, y0 + 82, 0.95f, r, g, b);
        res.drawText("+", x0 + 152, y0 + 82, 1.1f, r, g, b);
        res.drawText("Appliquer dupli-translation", x0 + 16, y0 + 106, 1.05f, r, g, b);
        res.drawText("Primitives au curseur (<=32 sommets)", x0 + 8, y0 + 132, 0.9f, r, g, b);
        res.drawText("[Plan]", x0 + 10, y0 + 152, 0.95f, r, g, b);
        res.drawText("[Cube]", x0 + 70, y0 + 152, 0.95f, r, g, b);
        res.drawText("[Cercle]", x0 + 130, y0 + 152, 0.95f, r, g, b);
        res.drawText("[Cylindre]", x0 + 188, y0 + 152, 0.9f, r, g, b);
        res.drawText("Taille", x0 + 8, y0 + 176, 0.95f, r, g, b);
        res.drawText("-", x0 + 18, y0 + 176, 1.1f, r, g, b);
        res.drawText((long) settings.primitiveSizeUnits + " spd", x0 + 60, y0 + 176, 0.95f, r, g, b);
        res.drawText("+", x0 + 152, y0 + 176, 1.1f, r, g, b);
        res.drawText("Importer un prefab (.json, <=32 sommets)", x0 + 14, y0 + 205, 0.9f, r, g, b);
        res.drawText("Déplacer l'ensemble :", x0 + 8, y0 + 230, 0.85f, r, g, b);
        String[] scopes = { "[Sélect]", "[Calque]", "[Tous]" };
        float[] sx = { 12f, 96f, 180f };
        for (int i = 0; i < 3; i++) {
            boolean active = settings.moveScope == i;
            res.drawText(scopes[i], x0 + sx[i], y0 + 250, 0.9f,
                active ? 0.4f : r, active ? 0.9f : g, active ? 1f : b);
        }
        res.drawText("Déplacer d'un pas (Dir + Pas)", x0 + 14, y0 + 272, 1.0f, r, g, b);
        res.drawText("Symétrie / Miroir", x0 + 8, y0 + 298, 0.95f, r, g, b);
        res.drawText((mirrorWeld ? "[x]" : "[ ]") + " Souder", x0 + 174, y0 + 298, 0.9f, r, g, b);
        res.drawText("[X]", x0 + 12, y0 + 322, 1.0f, r, g, b);
        res.drawText("[Y]", x0 + 56, y0 + 322, 1.0f, r, g, b);
        res.drawText("[Z]", x0 + 100, y0 + 322, 1.0f, r, g, b);
        res.drawText("[Centre]", x0 + 144, y0 + 322, 1.0f, r, g, b);
        res.drawText("Aplatir (X / Y / Z)", x0 + 8, y0 + 346, 0.92f, r, g, b);
        res.drawText("Fond de l'éditeur (R/G/B)", x0 + 8, y0 + 376, 0.95f, r, g, b);
        res.drawText("[Réinit]", x0 + 190, y0 + 376, 0.9f, r, g, b);
        String[] ch = { "R", "G", "B" };
        String[] keys = { "editorBgR", "editorBgG", "editorBgB" };
        for (int i = 0; i < 3; i++) {
            float ry = y0 + 400f + i * 20f;
            float v = markershape.config.ConfigParametres.get().getFloat(keys[i]);
            res.drawText(ch[i] + " " + String.format("%.2f", v), x0 + 12, ry, 0.95f, r, g, b);
            res.drawText("[-]", x0 + 140, ry, 1.0f, r, g, b);
            res.drawText("[+]", x0 + 186, ry, 1.0f, r, g, b);
        }
    }
}
