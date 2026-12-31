package markershape.editor.ui.control;

import markershape.editor.layer.Layer;
import markershape.editor.layer.LayerStack;
import markershape.editor.ui.Panel;
import markershape.editor.ui.UIResources;
import markershape.editor.ui.menu.BlurBackground;

/** Side-bar panel listing layers with active/visibility/lock controls and row actions. */
public final class LayerPanel extends Panel {
    private static final float ROW_H = 22f;
    private static final float COL_VIS = 8f;
    private static final float COL_LOCK = 26f;
    private static final float COL_NAME = 48f;
    private static final float COL_UP = 216f;
    private static final float COL_DOWN = 232f;
    private static final int MAX_VISIBLE = 8;
    private int maxVisible = MAX_VISIBLE;

    private LayerStack stack;
    private Runnable onChange;
    private Runnable onBeforeChange;
    private java.util.function.Consumer<String> onAction;
    private boolean hasClipboard;
    private float x0, y0;

    /** Creates the layer panel. */
    public LayerPanel(UIResources res) { super(res); }

    /** Binds the layer stack, pre-mutation snapshot, post-mutation sync and extra action callback. */
    public void bind(LayerStack stack, Runnable onChange, Runnable onBeforeChange,
                     java.util.function.Consumer<String> onAction) {
        this.stack = stack;
        this.onChange = onChange;
        this.onBeforeChange = onBeforeChange;
        this.onAction = onAction;
    }

    /** Sets whether a layer clipboard is available (for the Paste button hint). */
    public void setHasClipboard(boolean v) { hasClipboard = v; }

    /** Caps the number of visible rows to fit the given available height. */
    public void setAvailableHeight(float avail) {
        int fit = (int) ((avail - 92f) / ROW_H);
        maxVisible = Math.max(1, Math.min(MAX_VISIBLE, fit));
        setPosition(x0, y0);
    }

    /** Positions the panel at the given top-left corner. */
    public void setPosition(float px, float py) {
        this.x0 = px;
        this.y0 = py;
        this.x = px;
        this.y = py;
        this.w = 260f;
        this.h = 26f + Math.min(maxVisible, stack == null ? 0 : stack.size()) * ROW_H + 96f;
    }

    /** @return the top Y of the given visible row. */
    private float rowY(int i) { return y0 + 26f + i * ROW_H; }

    @Override
    public boolean contains(float mx, float my) {
        return stack != null && mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    /** Handles clicks on layer rows and action buttons. @return true if consumed. */
    public boolean click(float mx, float my) {
        if (!contains(mx, my) || stack == null) return false;
        float ly = my - y0;
        if (ly < 26f) {
            return actionClick(mx, ly, null, -1);
        }
        int row = (int) ((ly - 26f) / ROW_H);
        if (row >= 0 && row < stack.size() && row < maxVisible) {
            return actionClick(mx, ly, stack.get(row), row);
        }
        float actionsY = 26f + Math.min(maxVisible, stack.size()) * ROW_H;
        if (ly >= actionsY) {
            float ay = actionsY + 8f;
            if (my >= y0 + ay && my <= y0 + ay + 18) {
                if (mx >= x0 + 8 && mx <= x0 + 62) { add(); return true; }
                if (mx >= x0 + 66 && mx <= x0 + 120) { remove(); return true; }
                if (mx >= x0 + 124 && mx <= x0 + 182) { duplicate(); return true; }
                if (mx >= x0 + 186 && mx <= x0 + 252) { renameActive(); return true; }
            }
            if (my >= y0 + ay + 26 && my <= y0 + ay + 44 && onAction != null) {
                if (mx >= x0 + 8 && mx <= x0 + 62) { onAction.accept("merge"); return true; }
                if (mx >= x0 + 66 && mx <= x0 + 120) { onAction.accept("copy"); return true; }
                if (mx >= x0 + 124 && mx <= x0 + 182) { onAction.accept("paste"); return true; }
                if (mx >= x0 + 186 && mx <= x0 + 252) { onAction.accept("translate"); return true; }
            }
        }
        return false;
    }

    private boolean actionClick(float mx, float ly, Layer rowLayer, int row) {
        if (mx >= x0 + COL_VIS && mx <= x0 + COL_LOCK && row >= 0) {
            beforeChange(); stack.toggleVisible(row); notifyChange(); return true;
        }
        if (mx >= x0 + COL_LOCK && mx <= x0 + COL_NAME && row >= 0) {
            beforeChange(); stack.toggleLocked(row); notifyChange(); return true;
        }
        if (mx >= x0 + COL_UP && mx <= x0 + COL_DOWN && row >= 0) {
            beforeChange(); stack.move(row, -1); setPosition(x0, y0); notifyChange(); return true;
        }
        if (mx >= x0 + COL_DOWN && mx <= x0 + COL_DOWN + 16 && row >= 0) {
            beforeChange(); stack.move(row, 1); setPosition(x0, y0); notifyChange(); return true;
        }
        if (row >= 0) {
            stack.setActive(row); notifyChange(); return true;
        }
        return false;
    }

    /** Adds a new empty layer. */
    public void add() {
        beforeChange(); stack.addLayer(); setPosition(x0, y0); notifyChange();
    }
    /** Removes the active layer (keeps at least one). */
    public void remove() {
        beforeChange(); stack.remove(stack.activeIndex()); setPosition(x0, y0); notifyChange();
    }
    /** Duplicates the active layer. */
    public void duplicate() {
        beforeChange(); stack.duplicate(stack.activeIndex()); setPosition(x0, y0); notifyChange();
    }
    /** Renames the active layer to a default incremental name (edit field via overlay not yet wired). */
    public void renameActive() {
        Layer a = stack.active();
        if (a == null) return;
        beforeChange();
        String base = a.name.replaceAll(" \\(\\d+\\)$", "");
        int n = 2;
        String candidate;
        do { candidate = base + " (" + n++ + ")"; }
        while (hasName(candidate));
        stack.rename(stack.activeIndex(), candidate);
        notifyChange();
    }

    private boolean hasName(String n) {
        for (Layer l : stack.layers()) if (n.equals(l.name)) return true;
        return false;
    }

    private void beforeChange() { if (onBeforeChange != null) onBeforeChange.run(); }
    private void notifyChange() { if (onChange != null) onChange.run(); }

    @Override
    protected void renderContent() {
        if (stack == null) return;
        float[] c = res.menuColor();
        float a = BlurBackground.panelAlpha();
        res.drawQuad(x, y, w, h, c[0], c[1], c[2], a);
    }

    @Override
    protected void renderText() {
        if (stack == null) return;
        float[] tc = res.textColor();
        float tr = tc[0], tg = tc[1], tb = tc[2];
        res.drawText("CALQUES", x0 + 8, y0 + 5, 1.0f, tr, tg, tb);

        int count = Math.min(maxVisible, stack.size());
        for (int i = 0; i < count; i++) {
            Layer l = stack.get(i);
            float ry = rowY(i);
            boolean active = i == stack.activeIndex();
            if (active) {
                res.drawQuad(x0 + 2, ry, w - 4, ROW_H - 1, 0.25f, 0.45f, 0.75f, 0.55f);
            }
            res.drawText(l.visible ? "O" : "X", x0 + COL_VIS, ry + 3, 1.0f, tr, tg, tb);
            res.drawText(l.locked ? "#" : "-", x0 + COL_LOCK, ry + 3, 1.0f, tr, tg, tb);
            res.drawText((active ? "> " : "  ") + l.name, x0 + COL_NAME, ry + 3, 1.0f, tr, tg, tb);
            res.drawText("^", x0 + COL_UP, ry + 3, 1.0f, tr, tg, tb);
            res.drawText("v", x0 + COL_DOWN, ry + 3, 1.0f, tr, tg, tb);
        }

        float ay = y0 + 26f + count * ROW_H + 8f;
        res.drawText("[+] Ajouter", x0 + 8, ay, 1.0f, tr, tg, tb);
        res.drawText("[-] Suppr", x0 + 66, ay, 1.0f, tr, tg, tb);
        res.drawText("[x2] Dupl", x0 + 124, ay, 1.0f, tr, tg, tb);
        res.drawText("[Ren] Nom", x0 + 186, ay, 1.0f, tr, tg, tb);
        res.drawText("Clic=actif  O=voir  #=verrou", x0 + 8, ay + 22, 0.85f,
            tr * 0.75f, tg * 0.75f, tb * 0.75f);
        res.drawText("[Fus] Fusion", x0 + 8, ay + 34, 1.0f, tr, tg, tb);
        res.drawText("[Cp] Copier", x0 + 66, ay + 34, 1.0f, tr, tg, tb);
        res.drawText(hasClipboard ? "[Co] Coller" : "[Co] --", x0 + 124, ay + 34, 1.0f,
            hasClipboard ? tr : tr * 0.5f, hasClipboard ? tg : tg * 0.5f, hasClipboard ? tb : tb * 0.5f);
        res.drawText("[->] Pas", x0 + 186, ay + 34, 1.0f, tr, tg, tb);
    }
}
