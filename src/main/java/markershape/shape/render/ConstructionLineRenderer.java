package markershape.shape.render;

import markershape.editor.layer.ConstructionLine;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

/** Renders per-layer non-affective construction lines as screen-constant-width guides. */
public final class ConstructionLineRenderer {
    private static final float LINE_PIXELS = 1.6f;
    private static final float PREVIEW_PIXELS = 2.2f;
    private static final float R = 0.95f, G = 0.72f, B = 0.25f;

    private final TriShape tri = new TriShape();
    private final Vector3f thick = new Vector3f();
    private List<ConstructionLine> lines;
    private List<ConstructionLine> alignment;
    private ConstructionLine preview;
    private Vector3f snapPoint;
    private List<ConstructionLine> blueprint;
    private Matrix4f lastView;
    private boolean dirty = true;

    /** Sets the construction lines of the currently active layer. */
    public void setLines(List<ConstructionLine> lines) {
        this.lines = lines;
        dirty = true;
    }

    /** Sets an in-progress preview line (from the first point to the cursor), or null. */
    public void setPreview(ConstructionLine preview) {
        this.preview = preview;
        dirty = true;
    }

    /** Sets transient axis-alignment guide segments. */
    public void setAlignmentLines(List<ConstructionLine> lines) {
        this.alignment = lines;
        dirty = true;
    }

    /** Sets the magnetic snap target marker, or null. */
    public void setSnapPoint(Vector3f p) {
        if (p == null) snapPoint = null;
        else if (snapPoint == null) snapPoint = new Vector3f(p);
        else snapPoint.set(p);
        dirty = true;
    }

    /** Sets the blueprint clone wireframe lines. */
    public void setBlueprintLines(List<ConstructionLine> lines) {
        this.blueprint = lines;
        dirty = true;
    }

    /** Marks the geometry dirty so it is rebuilt on the next render. */
    public void rebuild() { dirty = true; }

    private float halfPx(Cam cam, float x, float y, float z, float px) {
        float d = cam.viewDepth(x, y, z);
        return d > 1e-5f ? cam.halfSize(px, d) : 0f;
    }

    private void segment(TriBuilder b, Cam cam, ConstructionLine l, float px,
                         float r, float g, float bl) {
        float mx = (l.ax + l.bx) * 0.5f, my = (l.ay + l.by) * 0.5f, mz = (l.az + l.bz) * 0.5f;
        cam.thickness(l.ax, l.ay, l.az, l.bx, l.by, l.bz, thick);
        b.quad(l.ax, l.ay, l.az, l.bx, l.by, l.bz,
            thick.x, thick.y, thick.z, halfPx(cam, mx, my, mz, px), r, g, bl);
    }

    private void build(Cam cam) {
        TriBuilder b = new TriBuilder();
        if (lines != null) {
            for (ConstructionLine l : lines) segment(b, cam, l, LINE_PIXELS, R, G, B);
        }
        if (alignment != null) {
            for (ConstructionLine l : alignment) segment(b, cam, l, 1.2f, 0.35f, 0.85f, 1f);
        }
        if (preview != null) segment(b, cam, preview, PREVIEW_PIXELS, 0.45f, 0.95f, 0.55f);
        if (blueprint != null) {
            for (ConstructionLine l : blueprint) segment(b, cam, l, 2f, 0.35f, 0.95f, 0.85f);
        }
        if (snapPoint != null) {
            float h = halfPx(cam, snapPoint.x, snapPoint.y, snapPoint.z, 5f);
            b.pquad(snapPoint.x, snapPoint.y, snapPoint.z,
                cam.right.x, cam.right.y, cam.right.z,
                cam.up.x, cam.up.y, cam.up.z, h, 1f, 0.9f, 0.25f);
        }
        tri.rebuild(b.isEmpty() ? null : b.toFloats());
    }

    /** Renders the guides, rebuilding geometry when the view or lines changed. */
    public void render(Matrix4f view, Matrix4f projection, int screenW, int screenH) {
        if ((lines == null || lines.isEmpty())
            && (alignment == null || alignment.isEmpty()) && preview == null
            && snapPoint == null && (blueprint == null || blueprint.isEmpty())) {
            if (tri.hasGeometry()) { tri.release(); lastView = null; dirty = true; }
            return;
        }
        boolean viewChanged = lastView == null || !lastView.equals(view);
        if (viewChanged || dirty) {
            dirty = false;
            lastView = new Matrix4f(view);
            build(Cam.extract(view, projection, screenH));
        }
        if (tri.hasGeometry()) tri.render();
    }

    /** Releases the engine geometry. */
    public void cleanup() {
        tri.release();
        lastView = null;
        dirty = true;
    }
}
