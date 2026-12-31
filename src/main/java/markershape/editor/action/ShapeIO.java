package markershape.editor.action;

import markershape.editor.Context;
import markershape.shape.ShapeLoader;
import markershape.shape.ShapeData;
import markershape.shape.render.ShapeRenderer;

/** Loads and saves shape files, and applies shared render-filter settings. */
public class ShapeIO {
    private final Context ctx;

    /** Creates the shape I/O bound to the given editor context. */
    public ShapeIO(Context ctx) { this.ctx = ctx; }

    /** Applies the UI filter/slider settings to the renderer (shared by load paths). */
    public static void applyFilters(ShapeRenderer renderer, boolean[] fv, float[] sv) {
        renderer.setShowFaces(fv[0]);
        renderer.setShowEdges(fv[1]);
        renderer.setShowPoints(fv[2]);
        renderer.setShowAxisX(fv[3]);
        renderer.setShowAxisY(fv[4]);
        renderer.setShowAxisZ(fv[5]);
        renderer.setShowFrontArrow(fv[7]);
        renderer.setPointSize(sv[0]);
        renderer.setLineWidth(sv[1]);
        renderer.setFaceAlpha(sv[2]);
        renderer.setGridStep(markershape.editor.measure.Measurements.toWorld(sv[3]));
        renderer.setFloorVisible(fv.length > 8 ? fv[8] : true);
        renderer.setGridVisible(fv.length > 9 ? fv[9] : true);
        renderer.setDiagnosticsVisible(fv.length > 10 && fv[10]);
        renderer.setFloorAlpha(markershape.config.ConfigParametres.get().getFloat("floorAlpha"));
    }

    /** Saves all layers (editor format) under the context's current filename, if any. */
    public void save() {
        if (ctx.currentFilename == null || !ctx.renderer.hasShape()) return;
        ShapeData data = ctx.renderer.getShapeData();
        if (data == null) return;
        boolean ok = ShapeLoader.saveLayers(ctx.layers, ctx.currentFilename);
        System.out.println("[MarkerShape] Save: " + ctx.currentFilename + " " + (ok ? "OK" : "FAILED"));
        if (ok) learngl.LogFile.logf("[MarkerShape] saved: %s | layers=%d | vertices=%d edges=%d faces=%d",
            ctx.currentFilename, ctx.layers.size(), data.vertices.size(), data.edges.size(), data.faces.size());
    }

    /** Exports the merged game shape to data/markershape/exports/. */
    public void exportGame() {
        if (ctx.currentFilename == null) return;
        String base = ctx.currentFilename.replace(".json", "").replaceAll("[^A-Za-z0-9_.-]", "_");
        String out = (base.isEmpty() ? "shape" : base) + "_game.json";
        boolean ok = ShapeLoader.exportGame(ctx.layers, out);
        System.out.println("[MarkerShape] Export game " + out + ": " + (ok ? "OK" : "FAILED"));
    }

    /** Synchronizes the renderer with the active layer's geometry and construction lines. */
    public void syncActiveLayer() {
        markershape.editor.layer.Layer active = ctx.layers.active();
        ctx.renderer.setShapeData(active.data);
        ctx.renderer.setConstructionLines(active.constructionLines);
        ctx.renderer.rebuildConstructionLines();
        ctx.renderer.rebuild();
    }

    /** Switches the active layer and updates the renderer to show only that layer. */
    public void setActiveLayer(int index) {
        if (!ctx.layers.setActive(index)) return;
        syncActiveLayer();
        ctx.selection.reset();
        ctx.exitModes();
    }

    /** Loads an already-parsed shape into the active layer and resets the edit state. */
    public void loadShapeData(ShapeData data) {
        ctx.layers.active().data = data;
        syncActiveLayer();
        ctx.selection.reset();
        ctx.exitModes();
        ctx.ui.setActiveMode(-1);
    }

    /** Loads a shape from disk as layers and applies the current UI filter settings. */
    public void load(String filename) {
        ctx.currentFilename = filename;
        markershape.editor.layer.LayerStack stack = ShapeLoader.loadLayers(filename);
        if (stack == null) {
            System.err.println("[App] failed to load shape: " + filename);
            return;
        }
        ctx.layers.resetSingle(null);
        for (markershape.editor.layer.Layer l : stack.layers()) {
            markershape.editor.layer.Layer added = ctx.layers.addLayer(l.name, l.data);
            added.visible = l.visible;
            added.locked = l.locked;
            added.constructionLines.addAll(l.constructionLines);
        }
        ctx.layers.setActive(0);
        syncActiveLayer();
        boolean[] fv = ctx.ui.getFilterValues();
        float[] sv = ctx.ui.getSliderValues();
        applyFilters(ctx.renderer, fv, sv);
        ctx.selection.reset();
        ctx.exitModes();
    }
}
