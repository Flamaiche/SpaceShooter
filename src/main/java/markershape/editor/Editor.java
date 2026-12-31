package markershape.editor;

import learngl.LogFile;
import markershape.camera.EditorCamera;
import markershape.editor.action.*;
import markershape.editor.input.*;
import markershape.shape.*;
import markershape.shape.render.ShapeRenderer;
import markershape.editor.ui.EditorUI;
import markershape.editor.ui.UIResources;
import markershape.editor.ui.menu.MenuUI;
import markershape.editor.ui.overlay.EdgeOverlay;
import markershape.editor.ui.overlay.SiblingPicker;
import markershape.editor.ui.overlay.VertexOverlay;
import org.joml.Matrix4f;

/**
 * Central editor class that owns the renderer, camera, UI, and all editing actions.
 * Coordinates shape loading, rendering, input handling, and undo/redo.
 */
public class Editor {
    public EditorCamera camera;
    public ShapeRenderer renderer;
    public EditorUI editorUI;
    public MenuUI menuUI;

    public final Context ctx;
    public final FaceUtils faceUtils;
    public final EdgeAction edge;
    public final VertexAction vertex;
    public final DeleteAction del;
    public final ShapeIO io;
    public final ShapeTools tools;
    public final PrimitiveFactory primitives;
    public final HoverManager hover;
    public final InputManager input;

    public int width, height;
    public long window;
    public String currentFile;
    private final UIResources uiResources;

    /** Wires up camera, renderer, picker, selection, actions and UI for a new window. */
    public Editor(long window, int w, int h, UIResources uiResources) {
        this.window = window;
        this.width = w;
        this.height = h;
        this.uiResources = uiResources;

        camera = new EditorCamera();
        renderer = new ShapeRenderer();
        renderer.setScreenSize(w, h);
        PickUtils pick = new PickUtils();
        pick.setRenderer(renderer);
        pick.setCamera(camera);
        pick.setSize(w, h);

        VertexOverlay vertexOverlay = new VertexOverlay(uiResources);
        EdgeOverlay edgeOverlay = new EdgeOverlay(uiResources);
        SiblingPicker siblingPicker = new SiblingPicker(uiResources);
        SelectionManager selection = new SelectionManager(vertexOverlay, edgeOverlay, siblingPicker);
        selection.setRenderer(renderer);

        UndoRedo undoredo = new UndoRedo();

        ctx = new Context(renderer, null, undoredo, selection, pick);
        ctx.window = window;
        ctx.windowWidth = w;
        ctx.windowHeight = h;

        io = new ShapeIO(ctx);

        editorUI = new EditorUI(uiResources, w, h,
            () -> io.save(),
            () -> org.lwjgl.glfw.GLFW.glfwSetWindowShouldClose(window, true));
        editorUI.setFilterCallback(this::applyFilterSettings);
        ctx.ui = editorUI;
        editorUI.multiSelection.bind(ctx);
        pick.setLayers(ctx.layers);
        editorUI.layerPanel.bind(ctx.layers, this::onLayersChanged,
            () -> ctx.undoredo.snapshot(ctx.layers), this::onLayerAction);

        faceUtils = new FaceUtils();
        edge = new EdgeAction(ctx, faceUtils);
        vertex = new VertexAction(ctx);
        del = new DeleteAction(ctx, faceUtils);
        tools = new ShapeTools(ctx, faceUtils);
        primitives = new PrimitiveFactory(ctx);
        hover = new HoverManager(ctx);
        ctx.help = new markershape.editor.ui.overlay.HelpOverlay(uiResources);
        input = new InputManager(ctx, hover, vertex, edge, del, io, tools, camera, uiResources);
        ctx.onBlueprintToggle = () -> {
            if (ctx.blueprintActive) tools.cancelBlueprint();
            else tools.toggleBlueprint(input.getMouseX(), input.getMouseY());
        };
        ctx.onBlueprintUpdate = () -> tools.updateBlueprint(input.getMouseX(), input.getMouseY());
        ctx.onBlueprintStamp = () -> tools.stampBlueprint();

        editorUI.toolParams.bindSettings(ctx.toolSettings);
        editorUI.setPrefabSaveCallback(this::saveSelectionPrefab);
        editorUI.setExportCallback(() -> io.exportGame());
        editorUI.setFlattenCallback(axis -> tools.flatten(axis));
        editorUI.setBackgroundChangeCallback(() -> {
            if (ctx.onBackgroundChange != null) ctx.onBackgroundChange.run();
        });
        editorUI.setToolCallbacks(this::applyDupli, this::applyMove, this::applyPrimitive, this::applyPrefab);

        vertexOverlay.setPreEditCallback(() -> ctx.undoredo.snapshot(ctx.layers));
        edgeOverlay.setPreEditCallback(() -> ctx.undoredo.snapshot(ctx.layers));
        vertexOverlay.setEditCallback(() -> {
            renderer.rebuild();
            if (selection.selectedVertex >= 0) {
                Vertex v = renderer.getShapeData().vertices.get(selection.selectedVertex);
                if (v != null) {
                    selection.crosshairPos.set(v.x, v.y, v.z);
                    selection.crosshairValid = true;
                }
            }
        });
        vertexOverlay.setDeleteCallback(() -> del.deleteVertexFromOverlay());
        edgeOverlay.setEditCallback(() -> renderer.rebuild());
        edgeOverlay.setDeleteCallback(() -> del.deleteEdgeFromOverlay());
    }

    private org.joml.Vector3f cursorWorld() {
        return ctx.resolvePlacement(input.getMouseX(), input.getMouseY());
    }

    private void applyDupli() {
        java.util.List<Integer> verts = new java.util.ArrayList<>(tools.activeVertices());
        float[] d = ctx.toolSettings.dupliDelta();
        tools.dupliTranslate(verts, d[0], d[1], d[2], ctx.toolSettings.dupliCount);
    }

    private void applyMove() {
        float[] d = ctx.toolSettings.dupliDelta();
        tools.translateAll(d[0], d[1], d[2]);
    }

    private void applyPrimitive(String kind) {
        primitives.create(kind, cursorWorld(), ctx.toolSettings.primitiveSizeWorld());
    }

    private void applyPrefab(String name) {
        primitives.importPrefab(PrefabLoader.load(name), cursorWorld());
    }

    /** Synchronizes the renderer with the active layer whenever the layer stack changes. */
    private void onLayersChanged() {
        io.syncActiveLayer();
        ctx.selection.reset();
        ctx.exitModes();
        editorUI.setActiveMode(-1);
        editorUI.entityList.setData(ctx.renderer.getShapeData());
        editorUI.origin.resetOffsets();
    }

    private markershape.editor.layer.Layer layerClipboard;

    /** Handles extra layer-panel operations (merge, copy, paste, step translation). */
    private void onLayerAction(String action) {
        int idx = ctx.layers.activeIndex();
        if ("copy".equals(action)) {
            layerClipboard = ctx.layers.active().copy(ctx.layers.active().id, ctx.layers.active().name);
            editorUI.layerPanel.setHasClipboard(true);
            return;
        }
        if ("paste".equals(action)) {
            if (layerClipboard == null) return;
            ctx.undoredo.snapshot(ctx.layers);
            markershape.editor.layer.Layer pasted = layerClipboard.copy(
                ctx.layers.layers().stream().mapToInt(l -> l.id).max().orElse(0) + 1,
                layerClipboard.name + " collé");
            ctx.layers.addLayer(pasted.name, pasted.data);
            markershape.editor.layer.Layer added = ctx.layers.active();
            added.visible = pasted.visible;
            added.locked = pasted.locked;
            for (markershape.editor.layer.ConstructionLine cl : pasted.constructionLines) {
                added.constructionLines.add(cl.copy());
            }
            onLayersChanged();
            return;
        }
        if ("merge".equals(action)) {
            if (ctx.layers.size() <= 1) return;
            int target = idx > 0 ? idx - 1 : 1;
            int source = idx > 0 ? idx : 0;
            ctx.undoredo.snapshot(ctx.layers);
            ctx.layers.merge(source, target);
            onLayersChanged();
            return;
        }
        if ("translate".equals(action)) {
            ctx.undoredo.snapshot(ctx.layers);
            float step = editorUI.getGridStep();
            int m = ctx.axisMask & 7;
            float dx = (m == 0 || m == 7 || (m & 1) != 0) ? step : 0f;
            float dy = (m == 0 || m == 7 || (m & 2) != 0) ? step : 0f;
            float dz = (m == 0 || m == 7 || (m & 4) != 0) ? step : 0f;
            ctx.layers.translate(idx, dx, dy, dz);
            onLayersChanged();
        }
    }

    /** Saves the selected geometry (or whole active layer) as a <=32-vertex prefab. */
    private void saveSelectionPrefab() {
        markershape.shape.ShapeData src = ctx.renderer.getShapeData();
        if (src == null || src.vertices.isEmpty()) return;
        java.util.Set<Integer> vIds = new java.util.TreeSet<>(ctx.selection.multiVertices);
        java.util.Set<Integer> eIds = new java.util.TreeSet<>(ctx.selection.multiEdges);
        if (vIds.isEmpty() && eIds.isEmpty()) {
            vIds.addAll(src.vertices.keySet());
            eIds.addAll(src.edges.keySet());
        } else {
            for (int eid : eIds) {
                markershape.shape.Edge e = src.edges.get(eid);
                if (e != null) { vIds.add(e.a); vIds.add(e.b); }
            }
        }
        if (vIds.size() > markershape.editor.action.PrimitiveFactory.MAX_VERTICES) {
            System.out.println("[MarkerShape] Prefab save refused: >32 vertices");
            return;
        }
        markershape.shape.ShapeData out = new markershape.shape.ShapeData();
        out.shader = src.shader;
        java.util.HashMap<Integer, Integer> map = new java.util.HashMap<>();
        int vid = 1;
        for (int id : vIds) {
            markershape.shape.Vertex v = src.vertices.get(id);
            if (v == null) continue;
            markershape.shape.Vertex nv = v.copy();
            nv.id = vid;
            out.addVertex(nv);
            map.put(id, vid++);
        }
        int eid = 1;
        for (int id : eIds) {
            markershape.shape.Edge e = src.edges.get(id);
            if (e == null) continue;
            Integer a = map.get(e.a), b = map.get(e.b);
            if (a == null || b == null) continue;
            markershape.shape.Edge ne = e.copy();
            ne.id = eid++; ne.a = a; ne.b = b;
            out.addEdge(ne);
        }
        for (markershape.shape.Face f : src.faces) {
            Integer a = map.get(f.a), b = map.get(f.b), c = map.get(f.c);
            if (a == null || b == null || c == null) continue;
            markershape.shape.Face nf = f.copy();
            nf.a = a; nf.b = b; nf.c = c;
            out.faces.add(nf);
        }
        String[] existing = markershape.editor.action.PrefabLoader.listPrefabs();
        String name = "prefab_" + (existing.length + 1) + ".json";
        while (java.util.Arrays.asList(existing).contains(name)) {
            name = "prefab_" + (Integer.parseInt(name.replace("prefab_", "").replace(".json", "")) + 1) + ".json";
        }
        boolean ok = markershape.editor.action.PrefabLoader.save(name, out);
        System.out.println("[MarkerShape] Prefab save " + name + ": " + (ok ? "OK" : "FAILED"));
        editorUI.prefabs.refresh();
    }

    /** Mirrors the current selection (or whole active layer) across an axis or centre. */
    private void applyMirror(int axis, boolean weld) {
        tools.mirror(axis, weld);
        onLayersChanged();
    }

    /** Applies the current UI filter and slider values to the rendered shape. */
    private void applyFilterSettings() {
        boolean[] fv = editorUI.getFilterValues();
        float[] sv = editorUI.getSliderValues();
        ShapeIO.applyFilters(renderer, fv, sv);
        markershape.config.ConfigParametres cfg = markershape.config.ConfigParametres.get();
        cfg.setBool("floorVisible", editorUI.filter.isFloorVisible());
        cfg.setBool("gridVisible", editorUI.filter.isGridVisible());
        cfg.setFloat("unitStep", sv[3]);
    }

    /** Builds the compact bottom status line from the current editor state. */
    private String buildStatusLine(boolean inDraw) {
        String mode = ctx.creatingGuide ? "Guides"
            : ctx.creatingFace ? "Face"
            : ctx.creatingEdge ? "Relier"
            : ctx.creatingVertex ? "Dessiner" : "Sélection";
        markershape.editor.layer.Layer active = ctx.layers.active();
        String layer = active.name + " [" + (ctx.layers.activeIndex() + 1) + "/" + ctx.layers.size() + "]";
        int m = ctx.axisMask & 7;
        String constraint = (m == 0 || m == 7) ? "Libre"
            : (m == 1 ? "Axe X" : m == 2 ? "Axe Y" : m == 4 ? "Axe Z"
            : m == 3 ? "Plan XY" : m == 5 ? "Plan XZ" : "Plan YZ");
        String snap = editorUI.filter.isMagnetEnabled()
            ? "Snap: " + markershape.editor.measure.Measurements.snapLabel(ctx, input.getMouseX(), input.getMouseY())
            : "Snap: Libre";
        String sel = ctx.selection.multiVertices.size() + " S / " + ctx.selection.multiEdges.size() + " A";
        String unit = "base " + (long) markershape.editor.measure.Measurements.baseUnit()
            + " spd | pas " + (long) markershape.editor.measure.Measurements.stepUnits() + " spd";
        org.joml.Vector3f c = cursorWorld();
        String cursor = markershape.editor.measure.Measurements.fmt(c.x, c.y, c.z) + " spd";
        return mode + "  |  " + layer + "  |  " + constraint + "  |  " + snap
            + "  |  " + sel + "  |  " + unit + "  |  " + cursor;
    }

    /** Updates the window size in the editor, picker, renderer, and UI. */
    public void setSize(int w, int h) {
        width = w;
        height = h;
        ctx.pick.setSize(w, h);
        renderer.setScreenSize(w, h);
        editorUI.setSize(w, h);
        if (menuUI != null) menuUI.setSize(w, h);
        ctx.windowWidth = w;
        ctx.windowHeight = h;
    }

    /** Loads a shape file, resets the edit state, applies filters, and frames it. */
    public void loadShape(String filename) {
        ctx.currentFilename = filename;
        ctx.exitModes();
        ctx.selection.reset();
        ctx.hoveredVertexId = -1;
        ctx.hoveredEdgeId = -1;
        ctx.hoveredPositionIds = new java.util.HashSet<>();
        renderer.setHoveredVertex(-1);
        renderer.setHoveredEdge(-1);
        renderer.setHoveredPositionIds(ctx.hoveredPositionIds);
        renderer.clearRubberBand();
        renderer.setMarquee(false, 0f, 0f, 0f, 0f);
        renderer.setTracePreview(null);
        io.load(filename);
        boolean[] fv = editorUI.getFilterValues();
        float[] sv = editorUI.getSliderValues();
        ShapeIO.applyFilters(renderer, fv, sv);
        frameToShape();
    }

    /**
     * Frames the camera onto the loaded shape using the fixed default camera
     * vector (front): the camera always starts placed at the same base vector,
     * whatever the shape. This is also where the game will place its camera.
     */
    public void frameToShape() {
        if (renderer.getShapeData() == null || renderer.getShapeData().vertices.isEmpty()) return;
        float[] bb = bounds(renderer.getShapeData());
        org.joml.Vector3f center = new org.joml.Vector3f(
            (bb[0] + bb[3]) / 2f, (bb[1] + bb[4]) / 2f, (bb[2] + bb[5]) / 2f);
        float size = Math.max(bb[3] - bb[0], Math.max(bb[4] - bb[1], bb[5] - bb[2]));
        camera.resetToFront(center, size);
    }

/** Returns the axis-aligned bounding box of the shape: {minX, minY, minZ, maxX, maxY, maxZ}. */
private float[] bounds(markershape.shape.ShapeData data) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        for (markershape.shape.Vertex v : data.vertices.values()) {
            minX = Math.min(minX, v.x); maxX = Math.max(maxX, v.x);
            minY = Math.min(minY, v.y); maxY = Math.max(maxY, v.y);
            minZ = Math.min(minZ, v.z); maxZ = Math.max(maxZ, v.z);
        }
        return new float[]{minX, minY, minZ, maxX, maxY, maxZ};
    }

    /** Updates the front-direction arrow overlay relative to the current shape. */
    private void updateFrontArrow() {
        org.joml.Vector3f center = null;
        float size = 0f;
        if (renderer.getShapeData() != null && !renderer.getShapeData().vertices.isEmpty()) {
            float[] bb = bounds(renderer.getShapeData());
            center = new org.joml.Vector3f(
                (bb[0] + bb[3]) / 2f, (bb[1] + bb[4]) / 2f, (bb[2] + bb[5]) / 2f);
            size = Math.max(bb[3] - bb[0], Math.max(bb[4] - bb[1], bb[5] - bb[2]));
        }
        boolean show = center != null;
        float arrowLen = show ? Math.max(size * 0.35f, 0.5f) : 1f;
        renderer.setFrontArrow(show, center == null ? new org.joml.Vector3f() : center,
            camera.getFrontDirection(), arrowLen);
    }

    /** Renders the scene, UI overlays, and editor widgets. */
    public void render(Matrix4f view, Matrix4f projection) {
        updateFrontArrow();
        renderer.render(view, projection);
        input.getDragPanel().render();

        editorUI.setLodStats(renderer.getLodLevel(), renderer.getLodDistance(),
            renderer.getRenderedFaceCount(), renderer.getTotalFaceCount());

        // status du mode dessin (verrouillage de la chaîne)
        boolean inDraw = ctx.creatingVertex || ctx.creatingEdge || ctx.creatingFace;
        editorUI.modeStatusVisible = inDraw;
        editorUI.setColorPanelVisible(inDraw);
        if (inDraw) {
            String lock = ctx.chainLocked ? "VERROUILLÉ (L pour poser un point seul)" : "LIBRE (L pour relier)";
            String hint = ctx.creatingEdge ? "Mode Relier 2 sommets" : "Mode Dessiner";
            editorUI.modeStatus = hint + " | " + lock + " | Échap = annuler";
        } else {
            editorUI.modeStatus = "";
        }

        org.joml.Vector3f cur = cursorWorld();
        renderer.setAlignmentLines(markershape.editor.measure.Measurements.alignmentLines(ctx, cur));
        renderer.setSnapPoint(markershape.editor.measure.Measurements.snapTarget(
            ctx, input.getMouseX(), input.getMouseY()));
        editorUI.setStatusLine(buildStatusLine(inDraw));
        editorUI.setMeasureLines(markershape.editor.measure.Measurements.lines(
            ctx, input.getMouseX(), input.getMouseY()));
        editorUI.entityList.setData(ctx.renderer.getShapeData());
        editorUI.multiSelection.setPosition(markershape.editor.ui.EditorUI.PAD,
            editorUI.layerPanel.y + editorUI.layerPanel.h + 6);
        editorUI.render(currentFile);

        if (ctx.selection.vertexOverlay.isVisible()) {
            ctx.selection.vertexOverlay.render();
        }

        if (ctx.selection.edgeOverlay.isVisible()) {
            ctx.selection.edgeOverlay.render();
        }

        if (ctx.selection.siblingPicker.isVisible()) {
            ctx.selection.siblingPicker.render();
        }

        if (ctx.help != null && ctx.help.isVisible()) {
            ctx.help.render();
        }

        editorUI.renderEntityList();
    }

    /** Exits all edit modes and returns to the main menu. */
    public void goToMenu() {
        currentFile = null;
        ctx.currentFilename = null;
        ctx.exitModes();
        ctx.selection.reset();
        ctx.hoveredVertexId = -1;
        ctx.hoveredEdgeId = -1;
        ctx.selection.hideOverlays();
        ctx.ui.closeNewMenu();
        ctx.ui.closeToolsPal();
        ctx.ui.closeOrigin();
        ctx.ui.closeConfirmSave();
        ctx.ui.closeConfirmDelete();
        ctx.ui.setActiveMode(-1);
        if (ctx.help != null) ctx.help.hide();
        renderer.clearRubberBand();
        renderer.setMarquee(false, 0f, 0f, 0f, 0f);
        renderer.setTracePreview(null);
        if (menuUI != null) menuUI.refresh();
    }

    /** Feeds mouse-position input to the input manager. */
    public void processInput(float mx, float my) {
        input.process(mx, my);
    }

    /** Records a key press/release state for the input manager. */
    public void setKeyState(int key, int action) {
        input.setKeyState(key, action);
    }

    /** Returns whether a text field of an overlay is currently being typed in. */
    public boolean isTyping() {
        return ctx.selection.vertexOverlay.isTyping() || ctx.selection.edgeOverlay.isTyping();
    }

    /** Routes a typed character to the overlay currently in edit mode. */
    public void handleChar(int codepoint) {
        if (ctx.selection.vertexOverlay.isTyping()) ctx.selection.vertexOverlay.charTyped(codepoint);
        if (ctx.selection.edgeOverlay.isTyping()) ctx.selection.edgeOverlay.charTyped(codepoint);
    }

    /** Processes per-frame input logic (held keys, continuous actions). */
    public void processKeys() {
        input.processFrameKeys();
    }

    /** Routes a mouse-button event to the input manager. */
    public void onMouseButton(int btn, int action, float mx, float my) {
        input.onMouseButton(btn, action, mx, my);
    }

    /** Routes a key event to overlays or the input manager, whichever is active. */
    public void handleKey(int key, int scancode, int action, int mods) {
        if (ctx.selection.vertexOverlay.isTyping()) {
            ctx.selection.vertexOverlay.keyTyped(key, action);
            return;
        }
        if (ctx.selection.edgeOverlay.isTyping()) {
            ctx.selection.edgeOverlay.keyTyped(key, action);
            return;
        }
        input.handleKey(key, scancode, action, mods);
    }

    /** Releases all GPU resources held by the renderer and text subsystem. */
    public void cleanup() {
        renderer.cleanup();
        gamegl.gestion.texte.Text.cleanup();
    }
}
