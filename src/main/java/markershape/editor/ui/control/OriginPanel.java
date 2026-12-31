package markershape.editor.ui.control;

import markershape.config.ConfigParametres;
import markershape.editor.ui.Panel;
import markershape.editor.ui.UIResources;

/**
 * Small panel with X / Y / Z rows, each row showing the accumulated offset
 * with [-] and [+] buttons. Each click moves ALL the model's vertices by a
 * fixed step, i.e. moves the shape relative to the world origin.
 */
public class OriginPanel extends Panel {
    private boolean open;

    public static final float ROW_H = 26;
    public static final float ROW_GAP = 4;
    public static final float PANEL_W = 190;
    public static final float VAL_X = 44;
    public static final float MINUS_X = 130;
    public static final float PLUS_X = 158;
    public static final float BTN_SM_W = 26;
    public static final float STEP = 0.1f;

    private final String[] axisLabels = {"X", "Y", "Z"};
    private final float[] offsets = {0f, 0f, 0f};

    /** Creates the origin panel, initially hidden. */
    public OriginPanel(UIResources res) {
        super(res);
        visible = false;
    }

    /** @return true if the panel is open. */
    public boolean isOpen() { return open; }
    /** Opens or closes the panel. */
    public void setOpen(boolean v) { open = v; visible = v; }
    /** Toggles the panel open/closed state. */
    public void toggle() { open = !open; visible = open; }

    /** Tracks the accumulated translation (the displaced "origin"). */
    public void addOffset(float dx, float dy, float dz) {
        offsets[0] += dx;
        offsets[1] += dy;
        offsets[2] += dz;
    }

    /** Resets all accumulated offsets back to zero. */
    public void resetOffsets() {
        offsets[0] = 0f;
        offsets[1] = 0f;
        offsets[2] = 0f;
    }

    /** @return the total panel height for the three axis rows. */
    public float panelHeight() {
        return ROW_GAP + 14 + axisLabels.length * ROW_H;
    }

    /** @return true if the point is inside the visible panel. */
    @Override
    public boolean contains(float mx, float my) {
        return visible && mx >= x && mx <= x + PANEL_W
            && my >= y && my <= y + panelHeight();
    }

    /** Positions the panel to the right of the side-bar button. */
    public void setPosition(float btnX, float btnY) {
        x = 284;
        y = btnY;
        w = PANEL_W;
        h = panelHeight();
    }

    /** Draws the axis labels, offsets and [-]/[+] buttons. */
    @Override
    protected void renderText() {
        float[] tc = res.textColor();
        float tR = tc[0], tG = tc[1], tB = tc[2];
        res.drawText("Déplacer toute la forme", x + 8, y + 2, 1.0f, tR * 0.75f, tG * 0.75f, tB * 0.75f);
        float base = y + ROW_GAP + 14;
        for (int i = 0; i < axisLabels.length; i++) {
            float iy = base + i * ROW_H;
            String val = String.format("%+.2f", offsets[i]);
            res.drawText(axisLabels[i], x + 8, iy + 2, 1.2f, tR, tG, tB);
            res.drawText(val, x + VAL_X, iy + 2, 1.2f, tR, tG, tB);
            res.drawText("[-]", x + MINUS_X, iy + 2, 1.2f, tR, tG, tB);
            res.drawText("[+]", x + PLUS_X, iy + 2, 1.2f, tR, tG, tB);
        }
    }

    /**
     * Returns 0 if not clicked. Otherwise +/- (axis+1): X=1, Y=2, Z=3 with the
     * sign giving the direction (positive = [+], negative = [-]).
     */
    public int clickOrigin(float mx, float my) {
        if (!visible) return 0;
        float base = y + ROW_GAP + 14;
        for (int i = 0; i < axisLabels.length; i++) {
            float iy = base + i * ROW_H;
            if (my >= iy && my <= iy + ROW_H) {
                if (mx >= x + MINUS_X && mx <= x + MINUS_X + BTN_SM_W) return -(i + 1);
                if (mx >= x + PLUS_X && mx <= x + PLUS_X + BTN_SM_W) return (i + 1);
                return 0;
            }
        }
        return 0;
    }
}