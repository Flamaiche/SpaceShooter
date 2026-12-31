package markershape.editor.ui.control;

import markershape.editor.Context;
import markershape.editor.ui.Panel;
import markershape.editor.ui.UIResources;
import markershape.editor.ui.menu.BlurBackground;

import java.util.ArrayList;
import java.util.List;

/** Side-bar panel listing currently selected entities with checkboxes to remove or clear them. */
public final class MultiSelectionPanel extends Panel {
    private static final float W = 260f;
    private static final float HEADER = 20f;
    private static final float ROW_H = 16f;
    private static final int MAX_ROWS = 7;

    private Context ctx;
    private final List<int[]> rows = new ArrayList<>();
    private float x0, y0;

    /** Creates the multi-selection panel. */
    public MultiSelectionPanel(UIResources res) { super(res); visible = false; }

    /** Binds the editor context. */
    public void bind(Context ctx) { this.ctx = ctx; }

    /** Positions the panel below the layer panel. */
    public void setPosition(float px, float py) {
        x0 = px; y0 = py;
        x = px; y = py; w = W;
        rows.clear();
        if (ctx != null) {
            for (int id : ctx.selection.multiVertices) rows.add(new int[] { 0, id });
            for (int id : ctx.selection.multiEdges) rows.add(new int[] { 1, id });
        }
        h = HEADER + Math.max(1, Math.min(MAX_ROWS, rows.size())) * ROW_H + 6f;
        visible = !rows.isEmpty();
    }

    /** @return true if the point is inside the visible panel. */
    @Override
    public boolean contains(float mx, float my) {
        return visible && mx >= x && mx <= x + W && my >= y && my <= y + h;
    }

    /** Handles a click on the Clear button or on one of the entity checkboxes. */
    public boolean click(float mx, float my) {
        if (!contains(mx, my) || ctx == null) return false;
        float ly = my - y0;
        if (ly < HEADER) {
            ctx.selection.reset();
            ctx.selection.refreshSelectionVisual();
            return true;
        }
        int row = (int) ((ly - HEADER) / ROW_H);
        if (row >= 0 && row < Math.min(MAX_ROWS, rows.size())) {
            int[] e = rows.get(row);
            if (e[0] == 0) {
                ctx.selection.multiVertices.remove(e[1]);
                if (ctx.selection.selectedVertex == e[1]) {
                    ctx.selection.selectedVertex = ctx.selection.multiVertices.isEmpty()
                        ? -1 : ctx.selection.multiVertices.first();
                }
            } else {
                ctx.selection.multiEdges.remove(e[1]);
                if (ctx.selection.selectedEdge == e[1]) {
                    ctx.selection.selectedEdge = ctx.selection.multiEdges.isEmpty()
                        ? -1 : ctx.selection.multiEdges.first();
                }
            }
            ctx.selection.refreshSelectionVisual();
            return true;
        }
        return false;
    }

    @Override
    protected void renderContent() {
        if (!visible) return;
        float[] c = res.menuColor();
        res.drawQuad(x, y, w, h, c[0], c[1], c[2], BlurBackground.panelAlpha());
    }

    @Override
    protected void renderText() {
        if (!visible) return;
        float[] tc = res.textColor();
        float r = tc[0], g = tc[1], b = tc[2];
        res.drawText("SÉLECTION MULTIPLE  [Vider]", x0 + 6, y0 + 3, 0.9f, r, g, b);
        for (int i = 0; i < Math.min(MAX_ROWS, rows.size()); i++) {
            int[] e = rows.get(i);
            String label = e[0] == 0 ? "[x] Sommet #" + e[1] : "[x] Arête #" + e[1];
            res.drawText(label, x0 + 10, y0 + HEADER + i * ROW_H + 2, 0.95f, r, g, b);
        }
        if (rows.size() > MAX_ROWS) {
            res.drawText("+ " + (rows.size() - MAX_ROWS) + " autres", x0 + 10,
                y0 + HEADER + MAX_ROWS * ROW_H + 2, 0.85f, r * 0.7f, g * 0.7f, b * 0.7f);
        }
    }
}
