package markershape.editor.ui.control;

import markershape.config.ConfigParametres;
import markershape.editor.ui.Panel;
import markershape.editor.ui.UIResources;

import java.util.ArrayList;
import java.util.List;

/**
 * Floating colour picker shown while placing new vertices, edges, or faces.
 * Its value drives the shared {@code createColorR/G/B} config used when
 * creating geometry, so the newly created elements take the right colour.
 * The swatch row shows the most recently used colours.
 */
public class ColorPanel extends Panel {
    public static final float PANEL_W = 240;
    public static final int RECENT_MAX = 8;

    private static final float PREVIEW_X = 10, PREVIEW_Y = 22, PREVIEW_W = 220, PREVIEW_H = 16;
    private static final float PRESET_Y = 46, PRESET_H = 20, SWATCH_W = 26, SWATCH_GAP = 2, PRESET_X0 = 9;
    private static final float RGB_Y = 74, ROW_H = 24;
    private static final float VAL_X = 40, MINUS_X = 168, PLUS_X = 198, BTN_SM_W = 24;
    private static final float COMPONENT_STEP = 0.05f;

    private static final float[][] DEFAULT_COLORS = {
        {1f, 1f, 1f}, {1f, 0.2f, 0.2f}, {0.2f, 1f, 0.2f}, {0.3f, 0.55f, 1f},
        {1f, 0.9f, 0.2f}, {0.2f, 1f, 1f}, {1f, 0.35f, 1f}, {1f, 0.6f, 0.15f}
    };
    private static final String[] AXIS = {"R", "G", "B"};

    private final List<float[]> recent = new ArrayList<>();

    /** Creates the colour panel, initially hidden. */
    public ColorPanel(UIResources res) {
        super(res);
        visible = false;
        loadRecent();
    }

    /** Sets the window size used for rendering. */
    public void setSize(int w, int h) { res.setSize(w, h); }

    /** @return the total panel height. */
    public float panelHeight() { return RGB_Y + 3 * ROW_H + 6; }

    /** Positions the floating panel at the given top-left corner. */
    public void setPosition(float px, float py) {
        x = px;
        y = py;
        w = PANEL_W;
        h = panelHeight();
    }

    /** Shows or hides the panel. */
    public void setShown(boolean v) { visible = v; }

    /** @return true if the point is inside the visible panel. */
    @Override
    public boolean contains(float mx, float my) {
        return visible && mx >= x && mx <= x + PANEL_W
            && my >= y && my <= y + panelHeight();
    }

    private float rowY(int i) { return y + RGB_Y + i * ROW_H; }
    private float swatchX(int i) { return x + PRESET_X0 + i * (SWATCH_W + SWATCH_GAP); }

    /** Records the current creation colour as the most recently used one. */
    public void recordCurrentColor() {
        ConfigParametres cfg = ConfigParametres.get();
        recordColor(cfg.getFloat("createColorR"),
            cfg.getFloat("createColorG"),
            cfg.getFloat("createColorB"));
    }

    private void recordColor(float r, float g, float b) {
        for (int i = 0; i < recent.size(); i++) {
            float[] c = recent.get(i);
            if (Math.abs(c[0] - r) < 0.03f && Math.abs(c[1] - g) < 0.03f
                && Math.abs(c[2] - b) < 0.03f) {
                recent.remove(i);
                break;
            }
        }
        recent.add(0, new float[]{r, g, b});
        while (recent.size() > RECENT_MAX) recent.remove(recent.size() - 1);
        saveRecent();
    }

    /** Reloads the recent-colour list from the configuration. */
    private void loadRecent() {
        recent.clear();
        ConfigParametres cfg = ConfigParametres.get();
        String stored = cfg.getString("recentColors");
        if (stored != null && !stored.isEmpty()) {
            for (String part : stored.split(";")) {
                float[] c = parseHex(part);
                if (c != null && recent.size() < RECENT_MAX) recent.add(c);
            }
        }
        if (recent.isEmpty()) {
            for (float[] c : DEFAULT_COLORS) recent.add(c.clone());
        }
    }

    private void saveRecent() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < recent.size(); i++) {
            if (i > 0) sb.append(';');
            sb.append(toHex(recent.get(i)));
        }
        ConfigParametres cfg = ConfigParametres.get();
        cfg.setString("recentColors", sb.toString());
        ConfigParametres.sauvegarder();
    }

    private static String toHex(float[] c) {
        return String.format("%02X%02X%02X",
            Math.round(clamp01(c[0]) * 255f),
            Math.round(clamp01(c[1]) * 255f),
            Math.round(clamp01(c[2]) * 255f));
    }

    private static float[] parseHex(String hex) {
        if (hex == null || hex.length() != 6) return null;
        try {
            int r = Integer.parseInt(hex.substring(0, 2), 16);
            int g = Integer.parseInt(hex.substring(2, 4), 16);
            int b = Integer.parseInt(hex.substring(4, 6), 16);
            return new float[]{r / 255f, g / 255f, b / 255f};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }

    /** Draws the colour preview, recent-colour swatches, and RGB rows. */
    @Override
    protected void renderContent() {
        ConfigParametres cfg = ConfigParametres.get();
        float r = cfg.getFloat("createColorR");
        float g = cfg.getFloat("createColorG");
        float b = cfg.getFloat("createColorB");

        res.drawQuad(x + PREVIEW_X, y + PREVIEW_Y, PREVIEW_W, PREVIEW_H, r, g, b, 1f);

        for (int i = 0; i < recent.size() && i < RECENT_MAX; i++) {
            float sx = swatchX(i);
            float[] c = recent.get(i);
            res.drawQuad(sx, y + PRESET_Y, SWATCH_W, PRESET_H, c[0], c[1], c[2], 1f);
            if (Math.abs(c[0] - r) < 0.02f && Math.abs(c[1] - g) < 0.02f && Math.abs(c[2] - b) < 0.02f) {
                drawFrame(sx - 1, y + PRESET_Y - 1, SWATCH_W + 2, PRESET_H + 2, 0f, 0f, 0f);
            }
        }
    }

    /** Draws the title, RGB labels/values, and the [-]/[+] buttons. */
    @Override
    protected void renderText() {
        ConfigParametres cfg = ConfigParametres.get();
        float tR = cfg.getFloat("textR") / 255f, tG = cfg.getFloat("textG") / 255f, tB = cfg.getFloat("textB") / 255f;

        res.drawText("Couleur de creation", x + 6, y + 3, 1.0f, tR * 0.75f, tG * 0.75f, tB * 0.75f);

        float r = cfg.getFloat("createColorR");
        float g = cfg.getFloat("createColorG");
        float b = cfg.getFloat("createColorB");
        float[] comps = {r, g, b};

        for (int i = 0; i < 3; i++) {
            float iy = rowY(i);
            res.drawText(AXIS[i], x + 10, iy + 3, 1.2f, tR, tG, tB);
            res.drawText(String.format("%.2f", comps[i]), x + VAL_X, iy + 3, 1.2f, tR, tG, tB);
            res.drawText("[-]", x + MINUS_X, iy + 3, 1.2f, tR, tG, tB);
            res.drawText("[+]", x + PLUS_X, iy + 3, 1.2f, tR, tG, tB);
        }
    }

    /**
     * Handles a click on the colour panel.
     *
     * @return 1 if the click was inside the panel, 0 otherwise
     */
    public int clickColor(float mx, float my) {
        if (!contains(mx, my)) return 0;

        for (int i = 0; i < recent.size() && i < RECENT_MAX; i++) {
            float sx = swatchX(i);
            if (mx >= sx && mx <= sx + SWATCH_W
                && my >= y + PRESET_Y && my <= y + PRESET_Y + PRESET_H) {
                float[] c = recent.get(i);
                setColor(c[0], c[1], c[2]);
                return 1;
            }
        }

        for (int i = 0; i < 3; i++) {
            float iy = rowY(i);
            if (my >= iy && my <= iy + ROW_H) {
                if (mx >= x + MINUS_X && mx <= x + MINUS_X + BTN_SM_W) {
                    adjust(i, -COMPONENT_STEP);
                    return 1;
                }
                if (mx >= x + PLUS_X && mx <= x + PLUS_X + BTN_SM_W) {
                    adjust(i, COMPONENT_STEP);
                    return 1;
                }
            }
        }
        return 1;
    }

    private void adjust(int component, float delta) {
        ConfigParametres cfg = ConfigParametres.get();
        String key = component == 0 ? "createColorR" : (component == 1 ? "createColorG" : "createColorB");
        float v = clamp01(cfg.getFloat(key) + delta);
        cfg.setFloat(key, v);
        ConfigParametres.sauvegarder();
    }

    private void setColor(float r, float g, float b) {
        ConfigParametres cfg = ConfigParametres.get();
        cfg.setFloat("createColorR", r);
        cfg.setFloat("createColorG", g);
        cfg.setFloat("createColorB", b);
        ConfigParametres.sauvegarder();
    }

    private void drawFrame(float fx, float fy, float fw, float fh, float r, float g, float b) {
        res.drawQuad(fx, fy, fw, 1, r, g, b, 1f);
        res.drawQuad(fx, fy + fh - 1, fw, 1, r, g, b, 1f);
        res.drawQuad(fx, fy, 1, fh, r, g, b, 1f);
        res.drawQuad(fx + fw - 1, fy, 1, fh, r, g, b, 1f);
    }
}
