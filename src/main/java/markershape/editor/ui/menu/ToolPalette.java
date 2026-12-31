package markershape.editor.ui.menu;

import markershape.config.ConfigParametres;
import markershape.editor.ui.Panel;
import markershape.editor.ui.UIResources;

/**
 * Tool palette dropdown under the "Outils" button: selection/creation modes
 * plus the one-shot editing tools (split, extrude, fill, weld, duplicate,
 * copy/paste, clean, help). Uses the same row pattern as NewMenu.
 */
public class ToolPalette extends Panel {
    private boolean open;
    private int activeMode = -1; // -1=selection, 0=vertex, 1=edge, 2=trace

    public static final float PAL_W = 235;
    public static final float ITEM_H = 22;

    // Row codes (returned by clickItem). Values MUST stay aligned with LABELS/KEYS.
    public static final int TOOL_SELECT = 0;
    public static final int TOOL_SPLIT = 1;
    public static final int TOOL_EXTRUDE = 2;
    public static final int TOOL_FILL = 3;
    public static final int TOOL_CREATE_FACE = 4;
    public static final int TOOL_WELD = 5;
    public static final int TOOL_CLEAN = 6;
    public static final int TOOL_DUPLICATE = 7;
    public static final int TOOL_COPY = 8;
    public static final int TOOL_PASTE = 9;
    public static final int TOOL_HELP = 10;
    public static final int TOOL_GUIDE = 11;
    public static final int TOOL_CLEAR_GUIDES = 12;
    public static final int TOOL_CENTER_AXIS = 13;
    public static final int TOOL_PARAMS = 14;

    private static final String[] LABELS = {
        "Sélectionner",
        "Subdiviser une arête", "Extruder une arête", "Remplir un contour", "Créer une face (sélection)",
        "Fusionner des sommets", "Nettoyer la forme",
        "Dupliquer la sélection", "Copier", "Coller",
        "Aide raccourcis",
        "Ligne de construction", "Effacer les lignes du calque",
        "Sommet centre + placement axial", "Paramètres outils (dupli/primitives)"
    };

    private static final String[] KEYS = {
        "",
        "S", "E", "F", "N",
        "M", "K",
        "Ctrl+D", "Ctrl+C", "Ctrl+V",
        "H", "G", "", "B", "U"
    };

    // index of the last row of each group (a divider is drawn after it)
    private static final int[] GROUP_END = {0, 6, 9};

    /** Creates the palette dropdown, initially hidden. */
    public ToolPalette(UIResources res) {
        super(res);
        visible = false;
    }

    /** @return true if the palette is open. */
    public boolean isOpen() { return open; }
    /** Opens or closes the palette. */
    public void setOpen(boolean v) { open = v; visible = v; }
    /** Toggles the palette open/closed state. */
    public void toggle() { open = !open; visible = open; }
    /** Closes the palette. */
    public void close() { open = false; visible = false; }

    /** Sets the active mode, which highlights the matching row. */
    public void setActiveMode(int mode) { activeMode = mode; }

    /** Sets the window size used for rendering. */
    public void setSize(int w, int h) { res.setSize(w, h); }

    /** Positions the palette to the right of the side-bar button. */
    public void setBtnPos(float btnX, float btnY) {
        x = 284;
        y = btnY;
        w = PAL_W;
        h = LABELS.length * ITEM_H;
    }

    /** @return true if the point is inside the open palette. */
    @Override
    public boolean contains(float mx, float my) {
        return open && my >= y && my <= y + h && mx >= x && mx <= x + PAL_W;
    }

    /** Draws the palette's outer panel with a small border. */
    @Override
    protected void drawBackground() {
        float border = 1f;
        float[] c = res.menuColor();
        res.drawQuad(x - border, y - border, PAL_W + 2 * border, h + 2 * border,
            c[0], c[1], c[2], BlurBackground.panelAlpha());
    }

    /** @return true if a divider line is drawn after the given row. */
    private boolean isGroupEnd(int i) {
        for (int g : GROUP_END) if (g == i) return true;
        return false;
    }

    /** Highlights the active row and draws the group dividers. */
    @Override
    protected void renderContent() {
        float[] c = res.menuColor();
        for (int i = 0; i < LABELS.length; i++) {
            float iy = y + i * ITEM_H;
            if (i == 0 && activeMode == -1) {
                res.drawQuad(x, iy, PAL_W, ITEM_H,
                    Math.min(1f, c[0] + 0.15f), Math.min(1f, c[1] + 0.1f), Math.min(1f, c[2] + 0f), 0.85f);
            }
            if (isGroupEnd(i)) {
                res.drawQuad(x + 8, iy + ITEM_H, PAL_W - 16, 1f,
                    Math.min(1f, c[0] + 0.3f), Math.min(1f, c[1] + 0.3f), Math.min(1f, c[2] + 0.3f), 0.5f);
            }
        }
    }

    /** Draws the tool labels and their shortcut keys. */
    @Override
    protected void renderText() {
        float[] tc = res.textColor();
        float tR = tc[0], tG = tc[1], tB = tc[2];
        int activeRow = activeMode + 1;
        for (int i = 0; i < LABELS.length; i++) {
            float iy = y + i * ITEM_H;
            float scale = 1.2f;
            boolean active = i == activeRow;
            res.drawText((active ? "> " : "  ") + LABELS[i], x + 8, iy + 4, scale,
                active ? Math.min(1f, tR * 1.3f) : tR,
                active ? Math.min(1f, tG * 1.3f) : tG,
                active ? Math.min(1f, tB * 1.3f) : tB);
            if (!KEYS[i].isEmpty()) {
                float[] ext = res.getTextExtent(KEYS[i], 1.0f);
                res.drawText(KEYS[i], x + PAL_W - 8 - ext[0], iy + 5, 1.0f,
                    tR * 0.75f, tG * 0.75f, tB * 0.75f);
            }
        }
    }

    /** Returns the tool row code, or -1 if the click was outside the palette. */
    public int clickItem(float mx, float my) {
        if (!open) return -1;
        if (mx < x || mx > x + PAL_W || my < y || my > y + h) return -1;
        int idx = (int) ((my - y) / ITEM_H);
        if (idx < 0 || idx >= LABELS.length) return -1;
        close();
        return idx;
    }
}