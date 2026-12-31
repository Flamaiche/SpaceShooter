package markershape.editor.input;

import markershape.editor.Context;
import markershape.editor.action.*;
import markershape.editor.ui.control.EntityListPanel;
import markershape.shape.ShapeData;
import org.lwjgl.glfw.GLFW;

/** Handles mouse click dispatching to the appropriate editor action (view, UI, confirm dialog, or tool). */
public class ClickHandler {
    private final Context ctx;
    private final HoverManager hover;
    private final VertexAction vertex;
    private final EdgeAction edge;
    private final DeleteAction del;
    private final ShapeIO io;
    private final ShapeTools tools;

    /** Constructor without shape tools (keyboard shortcuts requiring tools are unavailable). */
    public ClickHandler(Context ctx, HoverManager hover, VertexAction vertex,
                        EdgeAction edge, DeleteAction del, ShapeIO io) {
        this(ctx, hover, vertex, edge, del, io, null);
    }

    /**
     * Full constructor for the click handler.
     *
     * @param ctx   the shared editor context
     * @param hover the hover manager
     * @param vertex vertex action
     * @param edge   edge action
     * @param del    delete action
     * @param io     shape I/O
     * @param tools  shape tools (may be null)
     */
    public ClickHandler(Context ctx, HoverManager hover, VertexAction vertex,
                        EdgeAction edge, DeleteAction del, ShapeIO io, ShapeTools tools) {
        this.ctx = ctx;
        this.hover = hover;
        this.vertex = vertex;
        this.edge = edge;
        this.del = del;
        this.io = io;
        this.tools = tools;
    }

    /** Returns whether either Ctrl key is currently held down. */
    private boolean isCtrlDown() {
        return GLFW.glfwGetKey(ctx.window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
            || GLFW.glfwGetKey(ctx.window, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
    }

    /** Returns whether either Shift key is currently held down. */
    private boolean isShiftDown() {
        return GLFW.glfwGetKey(ctx.window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
            || GLFW.glfwGetKey(ctx.window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    /**
     * Dispatches a mouse click: confirm dialogs first, then UI, overlays,
     * record the sibling picker, and finally the 3D view.
     *
     * @param mx mouse X in screen coordinates
     * @param my mouse Y in screen coordinates
     */
    public void mouseClicked(float mx, float my) {
        if (ctx.ui.isConfirmSaveVisible()) {
            int cs = ctx.ui.clickConfirmSave(mx, my);
            if (cs == 1) {
                ctx.ui.closeConfirmSave();
                Runnable action = ctx.ui.getConfirmSaveAction();
                if (action != null) action.run();
                else io.save();
            } else if (cs == 2) {
                ctx.ui.closeConfirmSave();
                if (ctx.onGoToMenu != null) ctx.onGoToMenu.run();
            }
            return;
        }
        if (ctx.ui.isConfirmDeleteVisible()) {
            int cs = ctx.ui.clickConfirmDelete(mx, my);
            if (cs == 1) {
                ctx.ui.closeConfirmDelete();
                Runnable action = ctx.ui.getConfirmDeleteAction();
                if (action != null) action.run();
            } else if (cs == 2) {
                ctx.ui.closeConfirmDelete();
            }
            return;
        }
        if (ctx.ui.isOverUI(mx, my)) {
            handleUIClick(mx, my);
            return;
        }
        if (ctx.selection.isOverOverlay(mx, my)) {
            ctx.selection.vertexOverlay.clickField(mx, my);
            ctx.selection.edgeOverlay.clickField(mx, my);
            return;
        }
        if (ctx.selection.siblingPicker.isVisible()) {
            int picked = ctx.selection.siblingPicker.clickItem(mx, my);
            if (picked >= 0) {
                if (ctx.creatingEdge) edge.onVertexPicked(picked);
                else ctx.selection.selectVertex(picked);
                return;
            }
            return;
        }
        handleViewClick(mx, my);
    }

    /** Routes clicks on the top bar UI: save, quit, new, filter, origin, tools, and entity list. */
    private void handleUIClick(float mx, float my) {
        if (ctx.ui.prefabs.contains(mx, my)) { ctx.ui.prefabs.click(mx, my); return; }
        if (ctx.ui.toolParams.contains(mx, my)) { ctx.ui.toolParams.click(mx, my); return; }
        if (ctx.ui.layerPanel.contains(mx, my)) { ctx.ui.layerPanel.click(mx, my); return; }
        if (ctx.ui.multiSelection.contains(mx, my)) { ctx.ui.multiSelection.click(mx, my); return; }
        if (ctx.ui.isSaveClicked(mx, my)) { io.save(); return; }
        if (ctx.ui.isQuitClicked(mx, my)) {
            ctx.ui.showConfirmSave();
            ctx.ui.setConfirmSaveAction(() -> { io.save(); if (ctx.onGoToMenu != null) ctx.onGoToMenu.run(); });
            return;
        }
        int newResult = ctx.ui.clickNew(mx, my);
        if (newResult == 0) { onNewDraw(); return; }
        else if (newResult == 1) { onNewFaceTool(); return; }
        else if (newResult == -2) return;

        if (ctx.ui.clickColor(mx, my) == 1) return;

        ctx.ui.clickFilter(mx, my);

        int originResult = ctx.ui.clickOrigin(mx, my);
        if (originResult != 0) {
            if (ctx.renderer.getShapeData() != null && !ctx.renderer.getShapeData().vertices.isEmpty()) {
                float step = markershape.editor.ui.control.OriginPanel.STEP;
                float sign = originResult > 0 ? step : -step;
                int axis = Math.abs(originResult) - 1;
                float dx = axis == 0 ? sign : 0f;
                float dy = axis == 1 ? sign : 0f;
                float dz = axis == 2 ? sign : 0f;
                ctx.ui.origin.addOffset(dx, dy, dz);
                tools.translateAll(dx, dy, dz);
            }
            return;
        }

        int toolResult = ctx.ui.clickTools(mx, my);
        if (toolResult == -2) return;
        if (toolResult >= 0) { handleTool(toolResult); return; }

        int elResult = ctx.ui.clickEntityList(mx, my);
        if (elResult == -2) return;
        if (elResult >= 0) {
            if (ctx.creatingFace) {
                if (ctx.ui.entityList.getActiveMode() == EntityListPanel.MODE_VERTEX) appendFaceVertex(elResult);
                else appendFaceEdge(elResult);
                return;
            }
            if (ctx.ui.entityList.getActiveMode() == EntityListPanel.MODE_VERTEX) {
                ctx.selection.selectVertex(elResult);
            } else {
                ctx.selection.selectEdge(elResult);
            }
            return;
        }
    }

    /**
     * Routes a click in the 3D viewport: vertex/edge creation, selection,
     * face tracing, and multi-selection handling.
     *
     * @param mx mouse X in screen coordinates
     * @param my mouse Y in screen coordinates
     */
    private void handleViewClick(float mx, float my) {
        if (ctx.renderer.getShapeData() == null) return;

        if (ctx.blueprintActive) {
            if (ctx.onBlueprintStamp != null) ctx.onBlueprintStamp.run();
            return;
        }

        if (ctx.creatingGuide) {
            org.joml.Vector3f pos = ctx.resolvePlacement(mx, my);
            if (ctx.guideFirst == null) {
                ctx.guideFirst = pos;
                ctx.guidePreview = pos;
            } else if (ctx.guideFirst.distanceSquared(pos) > 1e-8f) {
                markershape.editor.layer.Layer active = ctx.layers.active();
                active.constructionLines.add(new markershape.editor.layer.ConstructionLine(
                    ctx.guideFirst.x, ctx.guideFirst.y, ctx.guideFirst.z,
                    pos.x, pos.y, pos.z));
                ctx.renderer.setConstructionLines(active.constructionLines);
                ctx.renderer.rebuildConstructionLines();
                ctx.guideFirst = pos;
                ctx.guidePreview = pos;
            }
            return;
        }

        if (ctx.creatingFace) {
            int v = ctx.pick.findVisibleVertexAt(mx, my);
            if (v >= 0) { appendFaceVertex(v); return; }
            int e = ctx.pick.pickVisibleEdge(mx, my);
            if (e >= 0) { appendFaceEdge(e); return; }
            float radius = ctx.ui != null && ctx.ui.isMagnetEnabled() ? ctx.ui.getMagnetRadius() : 8f;
            markershape.shape.Vertex near = ctx.pick.findVertexNearCursor(mx, my, radius);
            if (near != null) { appendFaceVertex(near.id); return; }
            // clic vide: ne crée rien (on sélectionne uniquement l'existant)
            return;
        }

        if (ctx.creatingVertex) {
            int vertId = ctx.pick.findVisibleVertexAt(mx, my);
            if (vertId < 0) {
                markershape.shape.Vertex near = ctx.pick.findVertexNearCursor(mx, my,
                    (ctx.ui != null && ctx.ui.isMagnetEnabled()) ? ctx.ui.getMagnetRadius() : 8f);
                if (near != null) vertId = near.id;
            }
            boolean extend = isShiftDown() || ctx.chainStep < 2;
            // step 2 and no shift => start a fresh segment (new first point)
            if (ctx.chainStep >= 2 && !isShiftDown()) {
                ctx.edgeFirstVertex = -1;
                ctx.chainStartVertex = -1;
                ctx.chainEdgesCreated = 0;
                ctx.chainStep = 0;
            }
            if (vertId >= 0) {
                // connect or set as first
                if (ctx.chainLocked && ctx.edgeFirstVertex >= 0 && ctx.edgeFirstVertex != vertId) {
                    edge.create(ctx.edgeFirstVertex, vertId);
                    ctx.chainEdgesCreated++;
                    ctx.edgeFirstVertex = vertId;
                    ctx.chainStep = 2;
                } else {
                    ctx.edgeFirstVertex = vertId;
                    if (ctx.chainStartVertex < 0) ctx.chainStartVertex = vertId;
                    ctx.chainStep = Math.max(ctx.chainStep, 1);
                }
                ctx.selection.selectVertex(vertId);
                return;
            }
            vertex.create(mx, my);
            if (ctx.chainStartVertex < 0) ctx.chainStartVertex = ctx.selection.selectedVertex;
            if (ctx.chainLocked && ctx.edgeFirstVertex >= 0 && ctx.selection.selectedVertex >= 0
                && ctx.selection.selectedVertex != ctx.edgeFirstVertex) {
                edge.create(ctx.edgeFirstVertex, ctx.selection.selectedVertex);
                ctx.chainEdgesCreated++;
                ctx.chainStep = 2;
            } else {
                ctx.chainStep = 1;
            }
            ctx.edgeFirstVertex = ctx.selection.selectedVertex;
            return;
        }

        // 1. Pick visible vertex (depth-checked)
        int vertId2 = ctx.pick.findVisibleVertexAt(mx, my);
        if (vertId2 >= 0) {
            if (ctx.creatingEdge) {
                vertex.handleClick(mx, my, vertId2, picked -> edge.onVertexPicked(picked));
                return;
            }
            if (isCtrlDown()) {
                ctx.selection.toggleVertexMulti(vertId2);
                return;
            }
            if (ctx.selection.multiVertices.contains(vertId2)) {
                vertex.handleClick(mx, my, vertId2, picked -> ctx.selection.makePrimaryVertex(picked));
                return;
            }
            vertex.handleClick(mx, my, vertId2, picked -> ctx.selection.selectVertex(picked));
            return;
        }

        // 2. Pick visible edge (depth-checked)
        int edgeId = ctx.pick.pickVisibleEdge(mx, my);
        if (edgeId >= 0) {
            if (isCtrlDown()) {
                ctx.selection.toggleEdgeMulti(edgeId);
                return;
            }
            if (ctx.selection.multiEdges.contains(edgeId)) {
                ctx.selection.makePrimaryEdge(edgeId);
                return;
            }
            ctx.selection.selectEdge(edgeId);
            return;
        }

        // 3. Empty space: clear the selection
        ctx.selection.reset();
    }

    /** Cancels the current modal state (dialog, menu, mode, or selection) step by step. */
    public void handleEscape() {
        if (ctx.blueprintActive) { if (ctx.onBlueprintToggle != null) ctx.onBlueprintToggle.run(); return; }
        if (ctx.ui.isConfirmSaveVisible()) { ctx.ui.closeConfirmSave(); return; }
        if (ctx.ui.isConfirmDeleteVisible()) { ctx.ui.closeConfirmDelete(); return; }
        if (ctx.help != null && ctx.help.isVisible()) { ctx.help.hide(); return; }
        if (ctx.ui.newMenu.isOpen()) { ctx.ui.newMenu.close(); return; }
        if (ctx.ui.isToolsOpen()) { ctx.ui.closeToolsPal(); return; }
        if (ctx.ui.filter.isOpen()) { ctx.ui.filter.setOpen(false); return; }
        if (ctx.ui.isOriginOpen()) { ctx.ui.closeOrigin(); return; }
        if (ctx.ui.toolParams.isOpen() || ctx.ui.prefabs.isOpen()) { ctx.ui.closeToolPopups(); return; }
        if (ctx.creatingGuide) { ctx.exitModes(); return; }
        if (ctx.faceSelectPending) { tools.cancelFaceFromSelection(); return; }
        if (ctx.creatingVertex || ctx.creatingEdge || ctx.creatingFace) {
            // Annule le point de départ s'il n'a pas été relié
            if (ctx.chainStartVertex >= 0 && ctx.chainEdgesCreated == 0) {
                ShapeData data = ctx.renderer.getShapeData();
                if (data != null && data.vertices.get(ctx.chainStartVertex) != null) {
                    ctx.undoredo.snapshot(ctx.layers);
                    data.removeVertex(ctx.chainStartVertex);
                    ctx.renderer.rebuild();
                }
            }
            ctx.exitModes(); ctx.ui.setActiveMode(-1); ctx.renderer.setTracePreview(null); return; }

        if (ctx.selection.selectedVertex >= 0 || ctx.selection.selectedEdge >= 0) {
            ctx.selection.reset();
            ctx.hoveredVertexId = -1;
            ctx.hoveredEdgeId = -1;
            return;
        }
    }

    /** Saves the current shape to disk. */
    public void save() { io.save(); }

    /** Deletes the currently selected vertices or edges. */
    public void deleteSelected() { del.deleteSelected(); }

    /** Applies one undo step, restoring the previous layer stack and selection. */
    public void undo() {
        int sv = ctx.selection.selectedVertex, se = ctx.selection.selectedEdge;
        if (ctx.undoredo.undo(ctx.layers)) {
            io.syncActiveLayer();
            ctx.selection.reset();
            restoreSelection(sv, se);
        }
    }

    /** Applies one redo step, restoring the next layer stack and selection. */
    public void redo() {
        int sv = ctx.selection.selectedVertex, se = ctx.selection.selectedEdge;
        if (ctx.undoredo.redo(ctx.layers)) {
            io.syncActiveLayer();
            ctx.selection.reset();
            restoreSelection(sv, se);
        }
    }

    /** Restores the given vertex (or fallback edge) selection after an undo/redo, if it still exists. */
    private void restoreSelection(int sv, int se) {
        if (sv >= 0 && ctx.renderer.getShapeData().vertices.containsKey(sv)) {
            ctx.selection.selectVertex(sv);
        } else if (se >= 0 && ctx.renderer.getShapeData().edges.containsKey(se)) {
            ctx.selection.selectEdge(se);
        }
    }

    /** Enters the vertex creation mode and resets the UI state. */
    private void onNewVertex() {
        ctx.exitModes();
        ctx.creatingVertex = true; ctx.ui.setActiveMode(0);
        ctx.ui.closeNewMenu(); ctx.selection.hideOverlays();
        ctx.selection.reset();
    }

    /** Enters the edge creation mode and resets the UI state. */
    private void onNewEdge() {
        ctx.exitModes();
        ctx.creatingEdge = true; ctx.ui.setActiveMode(1);
        ctx.ui.closeNewMenu(); ctx.selection.hideOverlays();
        ctx.selection.reset();
    }

    /** Enters draw mode: place points, connect to previous (L toggles lock). */
    public void onNewDraw() {
        ctx.exitModes();
        ctx.creatingVertex = true;
        ctx.chainLocked = true;
        ctx.ui.setActiveMode(0);
        ctx.ui.closeNewMenu(); ctx.selection.hideOverlays();
        ctx.selection.reset();
    }

    /** Face tool: click vertices in order, OK builds the face (adds missing vertices/edges). */
    public void onNewFaceTool() {
        ctx.exitModes();
        ctx.creatingFace = true;
        ctx.chainLocked = true;
        ctx.ui.setActiveMode(1);
        ctx.ui.closeNewMenu(); ctx.selection.hideOverlays();
        ctx.selection.reset();
    }

    /** Closes the traced loop, fills it with faces and exits the mode. */
    public void closeTrace() {
        if (ctx.renderer.getShapeData() == null) return;
        if (ctx.traceVertices.size() < 3) { ctx.exitModes(); ctx.ui.setActiveMode(-1); return; }
        ctx.undoredo.snapshot(ctx.layers);
        int added = tools.closeTraceLoop(ctx.traceVertices);
        ctx.renderer.rebuild();
        int n = ctx.traceVertices.size();
        ctx.exitModes();
        ctx.ui.setActiveMode(-1);
        ctx.renderer.setTracePreview(null);
        System.out.println("[MarkerShape] Trace cloturee : " + n + " sommets, " + added + " faces");
    }

    /** Adds a traced point (reusing an existing vertex) to the current face loop,
     *  connecting it to the previous one. Closes the loop when the first vertex
     *  is clicked again with 3+ points. */
    /** Ajoute un sommet EXISTANT au contour de face (aucune création). */
    private void appendFaceVertex(int vid) {
        if (vid < 0) return;
        if (ctx.traceVertices.contains(vid)) return; // déjà pris
        ctx.traceVertices.add(vid);
        if (ctx.chainStartVertex < 0) ctx.chainStartVertex = vid;
        ctx.selection.addVertexToMulti(vid);
        ctx.renderer.setFaceSelectPreview(ctx.traceVertices);
        ctx.renderer.rebuild();
    }

    /** Ajoute une arête existante: insère ses 2 sommets dans le contour. */
    private void appendFaceEdge(int edgeId) {
        ShapeData data = ctx.renderer.getShapeData();
        if (data == null) return;
        markershape.shape.Edge e = data.edges.get(edgeId);
        if (e == null) return;
        ctx.selection.addEdgeToMulti(edgeId);
        // aussi surligner les 2 sommets de l'arête (sans effacer la surbrillance d'arête)
        ctx.selection.multiVertices.add(e.a);
        ctx.selection.multiVertices.add(e.b);
        ctx.renderer.setMultiVertexHighlight(ctx.selection.multiVertices);
        ctx.selection.selectedEdge = edgeId;
        if (ctx.traceVertices.isEmpty()) {
            ctx.traceVertices.add(e.a);
            ctx.traceVertices.add(e.b);
        } else {
            int last = ctx.traceVertices.get(ctx.traceVertices.size() - 1);
            if (last == e.a) { if (!ctx.traceVertices.contains(e.b)) ctx.traceVertices.add(e.b); }
            else if (last == e.b) { if (!ctx.traceVertices.contains(e.a)) ctx.traceVertices.add(e.a); }
            else {
                if (!ctx.traceVertices.contains(e.a)) ctx.traceVertices.add(e.a);
                if (!ctx.traceVertices.contains(e.b)) ctx.traceVertices.add(e.b);
            }
        }
        ctx.renderer.setFaceSelectPreview(ctx.traceVertices);
        ctx.renderer.rebuild();
    }

    /** Valide l'outil face: crée arêtes manquantes + triangles à partir des sommets sélectionnés. */
    public void confirmFaceTool() {
        ShapeData data = ctx.renderer.getShapeData();
        if (data == null || ctx.traceVertices.size() < 3) return;
        ctx.undoredo.snapshot(ctx.layers);
        int n = ctx.traceVertices.size();
        // créer les arêtes manquantes entre sommets consécutifs
        for (int i = 0; i < n; i++) {
            int a = ctx.traceVertices.get(i);
            int b = ctx.traceVertices.get((i + 1) % n);
            if (!faceUtilsConnected(data, a, b)) {
                data.addEdge(new markershape.shape.Edge(nextEdgeId(data), a, b, "stun", 0.02f,
                    markershape.config.ConfigParametres.get().getFloat("createColorR"),
                    markershape.config.ConfigParametres.get().getFloat("createColorG"),
                    markershape.config.ConfigParametres.get().getFloat("createColorB")));
            }
        }
        int added = 0;
        int v0 = ctx.traceVertices.get(0);
        for (int i = 1; i + 1 < n; i++) {
            int a = ctx.traceVertices.get(i), b = ctx.traceVertices.get(i + 1);
            if (!triExists(data, v0, a, b)) {
                data.faces.add(new markershape.shape.Face(v0, a, b,
                    markershape.config.ConfigParametres.get().getFloat("createColorR"),
                    markershape.config.ConfigParametres.get().getFloat("createColorG"),
                    markershape.config.ConfigParametres.get().getFloat("createColorB")));
                added++;
            }
        }
        ctx.renderer.rebuild();
        if (ctx.ui != null) ctx.ui.recordCreateColor();
        System.out.println("[MarkerShape] Face creee : " + n + " sommets, " + added + " triangles");
        ctx.traceVertices.clear();
        ctx.chainStartVertex = -1;
        ctx.renderer.setFaceSelectPreview(null);
    }

    private boolean faceUtilsConnected(ShapeData d, int a, int b) {
        for (markershape.shape.Edge e : d.edges.values()) {
            if ((e.a == a && e.b == b) || (e.a == b && e.b == a)) return true;
        }
        return false;
    }
    private boolean triExists(ShapeData d, int a, int b, int c) {
        for (markershape.shape.Face f : d.faces) {
            if (f.contains(a) && f.contains(b) && f.contains(c)) return true;
        }
        return false;
    }
    private int nextEdgeId(ShapeData d) {
        int max = -1; for (int id : d.edges.keySet()) if (id > max) max = id; return max + 1;
    }

    /** Returns whether any vertex (single or multi) is currently selected. */
    private boolean hasVertexSelection() {
        return ctx.selection.selectedVertex >= 0 || !ctx.selection.multiVertices.isEmpty();
    }

    /** Returns whether any edge (single or multi) is currently selected. */
    private boolean hasEdgeSelection() {
        return ctx.selection.selectedEdge >= 0 || !ctx.selection.multiEdges.isEmpty();
    }

    /** Toggles construction-line placement mode (G shortcut). */
    public void toggleGuideMode() {
        if (ctx.creatingGuide) ctx.exitModes();
        else handleTool(markershape.editor.ui.menu.ToolPalette.TOOL_GUIDE);
    }

    /** Dispatches a tool palette row to the corresponding action. */
    private void handleTool(int tool) {
        if (ctx.renderer.getShapeData() == null) return;
        if (ctx.faceSelectPending && tool != markershape.editor.ui.menu.ToolPalette.TOOL_CREATE_FACE) {
            tools.cancelFaceFromSelection();
        }
        switch (tool) {
            case markershape.editor.ui.menu.ToolPalette.TOOL_SELECT -> {
                ctx.exitModes();
                ctx.ui.setActiveMode(-1);
                ctx.ui.closeNewMenu();
            }
            case markershape.editor.ui.menu.ToolPalette.TOOL_SPLIT -> {
                if (hasEdgeSelection()) {
                    tools.splitEdge(ctx.selection.selectedEdge >= 0
                        ? ctx.selection.selectedEdge : ctx.selection.multiEdges.first());
                } else {
                    System.out.println("[MarkerShape] Subdiviser demande une arete selectionnee");
                }
            }
            case markershape.editor.ui.menu.ToolPalette.TOOL_EXTRUDE -> tools.extrudeSelectedEdge();
            case markershape.editor.ui.menu.ToolPalette.TOOL_FILL -> tools.fillSelection();
            case markershape.editor.ui.menu.ToolPalette.TOOL_CREATE_FACE -> tools.prepareFaceFromSelection();
            case markershape.editor.ui.menu.ToolPalette.TOOL_WELD -> tools.weldSelected();
            case markershape.editor.ui.menu.ToolPalette.TOOL_DUPLICATE -> tools.duplicateSelected();
            case markershape.editor.ui.menu.ToolPalette.TOOL_COPY -> tools.copySelected();
            case markershape.editor.ui.menu.ToolPalette.TOOL_PASTE -> tools.pasteSelected();
            case markershape.editor.ui.menu.ToolPalette.TOOL_CLEAN ->
                System.out.println("[MarkerShape] " + tools.cleanupShape());
            case markershape.editor.ui.menu.ToolPalette.TOOL_HELP -> ctx.help.toggle();
            case markershape.editor.ui.menu.ToolPalette.TOOL_GUIDE -> {
                ctx.exitModes();
                ctx.creatingGuide = true;
                ctx.guideFirst = null;
                ctx.guidePreview = null;
                ctx.renderer.setConstructionPreview(null);
                ctx.ui.setActiveMode(-1);
            }
            case markershape.editor.ui.menu.ToolPalette.TOOL_CENTER_AXIS -> tools.createCenterVertexOnAxis();
            case markershape.editor.ui.menu.ToolPalette.TOOL_PARAMS -> {
                boolean wasOpen = ctx.ui.toolParams.isOpen() || ctx.ui.prefabs.isOpen();
                ctx.ui.newMenu.close(); ctx.ui.closeToolsPal();
                ctx.ui.filter.setOpen(false); ctx.ui.closeOrigin();
                ctx.ui.prefabs.close();
                ctx.ui.toolParams.setOpen(!wasOpen);
            }
            case markershape.editor.ui.menu.ToolPalette.TOOL_CLEAR_GUIDES -> {
                markershape.editor.layer.Layer active = ctx.layers.active();
                active.constructionLines.clear();
                ctx.guideFirst = null;
                ctx.renderer.setConstructionLines(active.constructionLines);
                ctx.renderer.setConstructionPreview(null);
                ctx.renderer.rebuildConstructionLines();
            }
            default -> { }
        }
    }
}
