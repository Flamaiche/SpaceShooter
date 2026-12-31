package markershape.editor;

import markershape.shape.render.ShapeRenderer;
import markershape.editor.layer.LayerStack;
import markershape.editor.ui.EditorUI;
import markershape.editor.ui.overlay.HelpOverlay;
import org.joml.Vector3f;

/** Shared mutable state for the editor: renderer, selection, picking, interaction modes, and undo/redo. */
public class Context {
    public final ShapeRenderer renderer;
    public EditorUI ui;
    public HelpOverlay help;
    public final UndoRedo undoredo;
    public final SelectionManager selection;
    public final PickUtils pick;
    public final LayerStack layers = new LayerStack();
    public final markershape.editor.tool.ToolSettings toolSettings = new markershape.editor.tool.ToolSettings();

    public long window;
    public int windowWidth, windowHeight;

    public int hoveredVertexId = -1;
    public int hoveredEdgeId = -1;
    public java.util.Set<Integer> hoveredPositionIds = new java.util.HashSet<>();

    public String currentFilename;

    public boolean creatingVertex;
    public boolean creatingEdge;
    public boolean creatingFace;
    public int edgeFirstVertex = -1;
    /** Vertex ids placed during a "Tracé (face)" session, in placement order. */
    public final java.util.ArrayList<Integer> traceVertices = new java.util.ArrayList<>();
    /** When true, placing a new point connects it to the previous one (draw chain). */
    public boolean chainLocked = true;
    /** First vertex of the current chain (to allow cancel on Esc if no edge traced). */
    public int chainStartVertex = -1;
    /** Number of edges created in the current chain session. */
    public int chainEdgesCreated = 0;
    /** 0=none, 1=first point placed (next makes a line), 2=line made (shift to continue). */
    public int chainStep = 0;

    /** Ordered contour of a pending "face by selection" creation, awaiting validation. */
    public final java.util.ArrayList<Integer> faceSelectLoop = new java.util.ArrayList<>();
    public boolean faceSelectPending;

    /** Construction-line placement state (non-affective guide on the active layer). */
    public boolean creatingGuide;
    public Vector3f guideFirst;
    public Vector3f guidePreview;

    /** Axis constraint mask (bit1=X, bit2=Y, bit4=Z). 0 or 7 = free. */
    public int axisMask = 0;

    public boolean blueprintActive;
    public Runnable onBackgroundChange;
    public Runnable onBlueprintToggle;
    public Runnable onBlueprintUpdate;
    public Runnable onBlueprintStamp;

    public Runnable onGoToMenu;

    /** Stores the shared collaborators of the editor. */
    public Context(ShapeRenderer renderer, EditorUI ui, UndoRedo undoredo,
                   SelectionManager selection, PickUtils pick) {
        this.renderer = renderer;
        this.ui = ui;
        this.undoredo = undoredo;
        this.selection = selection;
        this.pick = pick;
    }

    /** Leaves every creation mode and clears their pending state. */
    public void exitModes() {
        creatingVertex = false;
        creatingEdge = false;
        creatingFace = false;
        edgeFirstVertex = -1;
        traceVertices.clear();
        chainLocked = true;
        chainStartVertex = -1;
        chainEdgesCreated = 0;
        chainStep = 0;
        faceSelectPending = false;
        faceSelectLoop.clear();
        creatingGuide = false;
        guideFirst = null;
        guidePreview = null;
        renderer.setConstructionPreview(null);
        renderer.clearFaceSelectPreview();
    }

    /** Returns whether a vertex/edge/face creation mode is active. */
    public boolean isInMode() { return creatingVertex || creatingEdge || creatingFace || creatingGuide; }

    /**
     * Resolves the world position for a new point under the cursor: magnetic
     * snap wins, otherwise the active axis constraint is applied.
     */
    public Vector3f resolvePlacement(float mx, float my) {
        Vector3f pos = pick.getClickWorldPos(mx, my);
        if (magnetIfEnabled(pos, mx, my)) return pos;
        int m = axisMask & 7;
        if (m != 0 && m != 7) {
            Vector3f ref = axisRef();
            Vector3f constrained = pick.constrainRayToAxes(mx, my, m, ref);
            if (constrained != null) return constrained;
            constrainToAxes(pos, ref);
        }
        return pos;
    }

    /** Magnetic snap: snaps pos to the nearest existing vertex near the cursor. @return true if snapped. */
    public boolean magnetIfEnabled(Vector3f pos, float mx, float my) {
        if (ui == null || !ui.isMagnetEnabled()) return false;
        float radius = ui.getMagnetRadius();
        markershape.editor.PickUtils.MagnetTarget target = pick.findMagnetTarget(mx, my, radius);
        if (target != null) {
            pos.set(target.pos);
            return true;
        }
        return false;
    }

    /** Toggles an axis bit and normalizes (all-3 => free). */
    public void toggleAxis(int bit) {
        axisMask ^= bit;
        axisMask &= 7;
        if (axisMask == 7) axisMask = 0;
    }

    /** Constrains pos to the active axis/plane relative to ref. */
    public void constrainToAxes(Vector3f pos, Vector3f ref) {
        int m = axisMask & 7;
        if (m == 0 || m == 7 || ref == null) return;
        if ((m & 1) == 0) pos.x = ref.x;
        if ((m & 2) == 0) pos.y = ref.y;
        if ((m & 4) == 0) pos.z = ref.z;
    }

    /** Reference point for axis-constrained placement. */
    public Vector3f axisRef() {
        markershape.shape.ShapeData d = renderer.getShapeData();
        if (d != null) {
            if (creatingFace && !traceVertices.isEmpty()) {
                markershape.shape.Vertex v = d.vertices.get(traceVertices.get(traceVertices.size() - 1));
                if (v != null) return new Vector3f(v.x, v.y, v.z);
            }
            if (edgeFirstVertex >= 0) {
                markershape.shape.Vertex v = d.vertices.get(edgeFirstVertex);
                if (v != null) return new Vector3f(v.x, v.y, v.z);
            }
            if (selection.selectedVertex >= 0) {
                markershape.shape.Vertex v = d.vertices.get(selection.selectedVertex);
                if (v != null) return new Vector3f(v.x, v.y, v.z);
            }
        }
        return new Vector3f(0, 0, 0);
    }
}
