package markershape.editor.ui.control;

import markershape.config.ConfigParametres;
import markershape.editor.measure.Measurements;
import markershape.editor.ui.Panel;
import markershape.editor.ui.UIResources;
import markershape.editor.ui.menu.BlurBackground;

/**
 * Panel listing the view/filter toggles (checkboxes) and the display sliders,
 * opened below the filter button.
 */
public class FilterPanel extends Panel {
    private boolean filterOpen;

    public String[] filterLabels = {"Faces", "Arêtes", "Sommets", "Axe X", "Axe Y", "Axe Z", "Aimanter aux sommets", "Flèche de direction", "Sol (plan de référence)", "Grille", "Diagnostics (bbox/centre)"};
    public boolean[] filterValues = {true, true, true, true, true, true, false, true,
        ConfigParametres.get().getBool("floorVisible"),
        ConfigParametres.get().getBool("gridVisible"), false};

    public String[] sliderLabels = {"Taille des points", "Épaisseur des lignes", "Opacité des faces", "Pas de la grille (spd)"};
    public float[] sliderValues = {5f, 3f, 1f, Measurements.stepUnits()};
    private float[] sliderMin = {1f, 1f, 0f, 64f};
    private float[] sliderMax = {20f, 10f, 1f, 512f};
    private float[] sliderStep = {1f, 0.5f, 0.05f, 64f};

    public static final int CHECKBOX_H = 20;
    public static final int SLIDER_H = 36;
    public static final int PANEL_GAP = 4;
    public static final int SECTION_H = 16;
    private static final String[] SECTIONS = {"Affichage", "Repères", "Placement"};
    private static final int[] SECTION_START = {0, 3, 6}; // index in filterLabels
    public static final float PANEL_W = 240;
    public static final float VAL_X = 14;
    public static final float MINUS_X = 180;
    public static final float PLUS_X = 205;
    public static final float BTN_SM_W = 22;
    public static final int SLIDER_DECIMALS = 1;

    private Runnable filterCallback;

    /** Creates the filter panel, initially hidden. */
    public FilterPanel(UIResources res) {
        super(res);
        visible = false;
    }

    /** Sets the window size used for rendering. */
    public void setSize(int w, int h) {
        res.setSize(w, h);
    }

    /** @return true if the panel is open. */
    public boolean isOpen() { return filterOpen; }
    /** Opens or closes the panel. */
    public void setOpen(boolean v) { filterOpen = v; visible = v; }
    /** Toggles the panel open/closed state. */
    public void toggle() { filterOpen = !filterOpen; visible = filterOpen; }

    /** Sets the callback fired whenever a filter or slider value changes. */
    public void setFilterCallback(Runnable cb) { filterCallback = cb; }

    private int sectionForIndex(int i) {
        int s = 0;
        for (int k = 0; k < SECTION_START.length; k++) if (i >= SECTION_START[k]) s = k;
        return s;
    }

    private float checkboxY(int i) {
        float cur = y;
        for (int s = 0; s < SECTIONS.length; s++) {
            cur += SECTION_H;
            int start = SECTION_START[s];
            int end = (s + 1 < SECTION_START.length) ? SECTION_START[s + 1] : filterLabels.length;
            for (int j = start; j < end; j++) {
                if (j == i) return cur;
                cur += CHECKBOX_H;
            }
        }
        return cur;
    }

    /** @return the total panel height for the checkboxes and sliders. */
    public float panelHeight() {
        return SECTIONS.length * SECTION_H + filterLabels.length * CHECKBOX_H + SECTION_H + PANEL_GAP + sliderLabels.length * SLIDER_H;
    }

    /** @return the Y offset of the given slider row. */
    public float sliderItemY(int i) {
        return y + SECTIONS.length * SECTION_H + filterLabels.length * CHECKBOX_H + SECTION_H + PANEL_GAP + i * SLIDER_H;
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

    /** No extra content is drawn for this panel. */
    @Override
    protected void renderContent() {
    }

    /** Draws the checkbox labels and the slider labels/values. */
    @Override
    protected void renderText() {
        float[] tc = res.textColor();
        float tR = tc[0], tG = tc[1], tB = tc[2];

        for (int s = 0; s < SECTIONS.length; s++) {
            int start = SECTION_START[s];
            float sy = checkboxY(start) - SECTION_H;
            res.drawText(SECTIONS[s], x + 6, sy + 2, 1.0f, tR * 0.75f, tG * 0.75f, tB * 0.75f);
        }

        for (int i = 0; i < filterLabels.length; i++) {
            float iy = checkboxY(i);
            String prefix = filterValues[i] ? "[x] " : "[ ] ";
            float brightness = filterValues[i] ? 1f : 0.6f;
            res.drawText(prefix + filterLabels[i],
                x + 10, iy + 3, 1.2f, tR * brightness, tG * brightness, tB * brightness);
        }

        float regY = sliderItemY(0) - SECTION_H;
        res.drawText("Réglages", x + 6, regY + 2, 1.0f, tR * 0.75f, tG * 0.75f, tB * 0.75f);

        for (int i = 0; i < sliderLabels.length; i++) {
            float iy = sliderItemY(i);
            String valStr = i == 3 ? String.format("%d spd", (long) sliderValues[i])
                : String.format("%." + SLIDER_DECIMALS + "f", sliderValues[i]);
            res.drawText(sliderLabels[i], x + 10, iy + 2, 1.1f, tR, tG, tB);
            res.drawText(valStr, x + VAL_X, iy + 18, 1.1f, tR, tG, tB);
            res.drawText("[-]", x + MINUS_X, iy + 18, 1.1f, tR, tG, tB);
            res.drawText("[+]", x + PLUS_X, iy + 18, 1.1f, tR, tG, tB);
        }
    }

    /**
     * Handles a click on a checkbox or slider.
     * @return the checkbox index (0-7) or 3 + the slider index (3-6),
     *         or -1 if nothing was hit.
     */
    public int clickFilter(float mx, float my) {
        if (!visible) return -1;

        for (int i = 0; i < sliderLabels.length; i++) {
            float iy = sliderItemY(i);
            if (my >= iy && my <= iy + SLIDER_H) {
                float by = iy + 16;
                if (my >= by && my <= by + 18) {
                    if (mx >= x + MINUS_X && mx <= x + MINUS_X + BTN_SM_W) {
                        sliderValues[i] = Math.max(sliderMin[i], sliderValues[i] - sliderStep[i]);
                        fireCallback();
                        return 3 + i;
                    }
                    if (mx >= x + PLUS_X && mx <= x + PLUS_X + BTN_SM_W) {
                        sliderValues[i] = Math.min(sliderMax[i], sliderValues[i] + sliderStep[i]);
                        fireCallback();
                        return 3 + i;
                    }
                }
                return 3 + i;
            }
        }

        for (int i = 0; i < filterLabels.length; i++) {
            float iy = checkboxY(i);
            if (mx >= x && mx <= x + PANEL_W
                && my >= iy && my <= iy + CHECKBOX_H) {
                filterValues[i] = !filterValues[i];
                fireCallback();
                return i;
            }
        }
        return -1;
    }

    /** @return the grid spacing in world units. */
    public float getGridStep() { return Measurements.toWorld(sliderValues[3]); }
    /** Sets the grid spacing from world units. */
    public void setGridStep(float v) {
        sliderValues[3] = Math.max(sliderMin[3], Math.min(sliderMax[3],
            Math.round(Measurements.toUnits(v) / sliderStep[3]) * sliderStep[3]));
    }
    /** @return true if the reference floor is shown. */
    public boolean isFloorVisible() { return filterValues[8]; }
    /** Shows/hides the reference floor. */
    public void setFloorVisible(boolean v) { filterValues[8] = v; }
    /** @return true if diagnostics are shown. */
    public boolean isDiagnosticsVisible() { return filterValues[10]; }
    /** @return true if the grid is shown. */
    public boolean isGridVisible() { return filterValues[9]; }
    /** Shows/hides the grid. */
    public void setGridVisible(boolean v) { filterValues[9] = v; }
    /** @return true if vertex magnet capture is enabled. */
    public boolean isMagnetEnabled() { return filterValues[6]; }
    /** Enables or disables vertex magnet capture. */
    public void setMagnetEnabled(boolean v) { filterValues[6] = v; }
    /** @return the magnet capture radius. */
    public float getMagnetRadius() { return magnetRadius; }
    /** Sets the magnet capture radius. */
    public void setMagnetRadius(float v) { magnetRadius = v; }
    private float magnetRadius = 14f;
    /** @return true if the front arrow is displayed. */
    public boolean isFrontArrowEnabled() { return filterValues[7]; }
    /** Shows or hides the front arrow. */
    public void setFrontArrowEnabled(boolean v) { filterValues[7] = v; }

    /** Runs the filter callback when one is set. */
    private void fireCallback() { if (filterCallback != null) filterCallback.run(); }
}