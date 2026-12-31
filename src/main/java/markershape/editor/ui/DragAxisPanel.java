package markershape.editor.ui;

import markershape.config.ConfigParametres;
import markershape.editor.ui.menu.BlurBackground;

/**
 * Small floating panel that appears during a vertex drag, allowing the user
 * to set the movement axis by hovering (not clicking) one of the four buttons:
 * X, Y, Z, or Libre (free). Toggle: 1 axis = lock, 2 axes = plane. Keys X/Y/Z
 * do the same while dragging. Applied live while the LMB stays held down.
 */
public class DragAxisPanel extends UIElement {

    public static final float PANEL_W = 140;
    public static final float PANEL_H = 30;
    public static final float BTN_W = 28;
    public static final float BTN_H = 22;
    public static final float GAP = 4;
    public static final float PAD = 4;

    private int axisMask = 0;    // bit1=X, bit2=Y, bit4=Z (0 or 7 = free)
    private boolean active;

    private static final String[] LABELS = {"Libre", "X", "Y", "Z"};
    private static final int[] MASKS = {0, 1, 2, 4};

    /** @param res the shared UI resources used to render the panel */
    public DragAxisPanel(UIResources res) {
        super(res);
        visible = false;
        w = PANEL_W;
        h = PANEL_H;
    }

    /** Called each frame to position and show/hide the panel. */
    public void update(float mx, float my, boolean dragActive) {
        boolean wasActive = active;
        active = dragActive;
        if (!dragActive) { visible = false; return; }
        if (!wasActive) {
            x = mx + 18;
            y = my - PANEL_H - 8;
            if (x < 8) x = 8;
            if (y < 8) y = my + 18;
        }
        visible = true;
    }

    /** Positions the panel at a fixed screen location (used during placement mode). */
    public void setFixedPosition(float px, float py) {
        this.x = px;
        this.y = py;
        this.visible = true;
        this.active = true;
    }

    /** Keeps the panel inside the given screen bounds. */
    public void clamp(int screenW, int screenH) {
        if (!visible) return;
        if (x + PANEL_W > screenW - 8) x = screenW - PANEL_W - 8;
        if (y + PANEL_H > screenH - 8) y = screenH - PANEL_H - 8;
        if (x < 8) x = 8;
        if (y < 8) y = 8;
    }

    /** Sets the active axis mask (bit1=X, bit2=Y, bit4=Z). 7 => free. */
    public void setAxisMask(int mask) { mask &= 7; this.axisMask = (mask == 7) ? 0 : mask; }
    /** @return the active axis mask. */
    public int getAxisMask() { return axisMask; }

    /**
     * Returns the button index (0=Libre, 1=X, 2=Y, 3=Z) under the cursor,
     * or -1 if none. Called while dragging to apply the hover axis.
     */
    public int hoverAxis(float mx, float my) {
        if (!visible) return -1;
        for (int i = 0; i < LABELS.length; i++) {
            float bx = x + PAD + i * (BTN_W + GAP);
            float by = y + PAD;
            if (mx >= bx && mx <= bx + BTN_W && my >= by && my <= by + BTN_H)
                return i;
        }
        return -1;
    }

    /** Draws the panel background, the axis buttons (highlighting the active one), and the Axis label. */
    @Override
    public void render() {
        if (!visible) return;
        res.begin2D();

        // Panel background
        float mr = BlurBackground.menuR, mg = BlurBackground.menuG, mb = BlurBackground.menuB;
        float bgA = BlurBackground.transparentUI ? 0.85f : 1f;
        float bgR = Math.min(1f, mr + 0.15f), bgG = Math.min(1f, mg + 0.15f), bgB = Math.min(1f, mb + 0.15f);
        res.drawQuad(x, y, PANEL_W, PANEL_H, bgR, bgG, bgB, bgA);

        ConfigParametres cfg = ConfigParametres.get();
        float tR = cfg.getFloat("textR") / 255f, tG = cfg.getFloat("textG") / 255f, tB = cfg.getFloat("textB") / 255f;

        // Axis index mapping: 0=Libre(0), 1=X(1), 2=Y(2), 3=Z(3)
        for (int i = 0; i < LABELS.length; i++) {
            float bx = x + PAD + i * (BTN_W + GAP);
            float by = y + PAD;

            boolean selected = (i == 0) ? (axisMask == 0 || axisMask == 7) : (axisMask & MASKS[i]) != 0;
            float r, g, b;
            if (selected) {
                r = 0.4f; g = 0.85f; b = 0.5f;   // bright green for selected
            } else {
                r = Math.min(1f, mr + 0.45f); g = Math.min(1f, mg + 0.45f); b = Math.min(1f, mb + 0.45f);
            }
            float a = selected ? 0.95f : 0.7f;
            res.drawQuad(bx, by, BTN_W, BTN_H, r, g, b, a);

            float[] tc = res.textColor();
            float brightness = selected ? 1f : 0.8f;
            float tw = res.getTextExtent(LABELS[i], 1.1f)[0];
            float tx = bx + (BTN_W - tw) / 2;
            float ty = by + 3;
            res.drawText(LABELS[i], tx, ty, 1.1f,
                tc[0] * brightness, tc[1] * brightness, tc[2] * brightness);
        }

        // Label + active mode
        float[] tc = res.textColor();
        String mode = "Axe: " + modeLabel();
        res.drawText(mode, x + PAD, y - 3, 1.1f, tc[0], tc[1], tc[2]);
    }

    private String modeLabel() {
        if (axisMask == 0 || axisMask == 7) return "Libre";
        boolean xA = (axisMask & 1) != 0, yA = (axisMask & 2) != 0, zA = (axisMask & 4) != 0;
        int n = (xA?1:0)+(yA?1:0)+(zA?1:0);
        if (n == 1) return (xA?"X":yA?"Y":"Z") + " seul";
        return "Plan " + (xA?"X":"") + (yA?"Y":"") + (zA?"Z":"");
    }
}