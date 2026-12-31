package markershape.editor.ui.control;

import markershape.editor.action.PrefabLoader;
import markershape.editor.ui.Panel;
import markershape.editor.ui.UIResources;
import markershape.editor.ui.menu.BlurBackground;

/** Floating popup listing available prefabs (<=32 vertices) for import at the cursor. */
public final class PrefabPanel extends Panel {
    public static final float W = 264f;
    private static final float ROW_H = 22f;
    private static final float HEADER = 24f;

    private boolean open;
    private float x0, y0;
    private String[] names = new String[0];
    private java.util.function.Consumer<String> onPick;
    private Runnable onClose;

    /** Creates the prefab popup. */
    public PrefabPanel(UIResources res, java.util.function.Consumer<String> onPick, Runnable onClose) {
        super(res);
        this.onPick = onPick;
        this.onClose = onClose;
        visible = false;
    }

    public boolean isOpen() { return open; }
    public void setOpen(boolean v) {
        open = v; visible = v;
        if (v) names = PrefabLoader.listPrefabs();
    }
    public void close() { setOpen(false); }

    /** Positions the popup to the right of the side bar. */
    public void setBtnPos(float btnX, float btnY) {
        x0 = 284; y0 = btnY;
        x = x0; y = y0; w = W;
        h = HEADER + Math.max(1, Math.min(10, names.length)) * ROW_H + 22f;
    }

    @Override
    public boolean contains(float mx, float my) {
        return open && mx >= x && mx <= x + W && my >= y && my <= y + h;
    }

    /** Returns true if the click was consumed. */
    public boolean click(float mx, float my) {
        if (!contains(mx, my)) return false;
        float ly = my - y0;
        if (ly < HEADER) { close(); if (onClose != null) onClose.run(); return true; }
        int row = (int) ((ly - HEADER) / ROW_H);
        if (row >= 0 && row < names.length && row < 10) {
            String picked = names[row];
            close();
            if (onPick != null) onPick.accept(picked);
        }
        return true;
    }

    @Override
    protected void drawBackground() {
        float[] c = res.menuColor();
        res.drawQuad(x - 1, y - 1, W + 2, h + 2, c[0], c[1], c[2], BlurBackground.panelAlpha());
    }

    @Override
    protected void renderContent() {
        float[] c = res.menuColor();
        float a = BlurBackground.panelAlpha();
        if (names.length == 0) return;
        res.drawQuad(x + 4, y + HEADER, W - 8, Math.min(10, names.length) * ROW_H,
            c[0] + 0.08f, c[1] + 0.08f, c[2] + 0.08f, a);
    }

    @Override
    protected void renderText() {
        float[] tc = res.textColor();
        float r = tc[0], g = tc[1], b = tc[2];
        res.drawText("PREFABS (<=32 sommets)  (x fermer)", x0 + 8, y0 + 4, 0.9f, r, g, b);
        if (names.length == 0) {
            res.drawText("Aucun prefab dans data/markershape/prefabs/", x0 + 8, y0 + HEADER + 6, 0.85f,
                r * 0.8f, g * 0.8f, b * 0.8f);
            return;
        }
        for (int i = 0; i < Math.min(10, names.length); i++) {
            res.drawText("> " + names[i].replace(".json", ""), x0 + 10, y0 + HEADER + i * ROW_H + 4, 1.0f, r, g, b);
        }
        res.drawText("Clic = importer au curseur", x0 + 8, y0 + h - 18, 0.85f,
            r * 0.75f, g * 0.75f, b * 0.75f);
    }
}
