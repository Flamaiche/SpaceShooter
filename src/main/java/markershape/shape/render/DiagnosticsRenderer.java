package markershape.shape.render;

import markershape.shape.ShapeData;
import markershape.shape.Vertex;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;

/** Renders the active shape's bounding box, centre marker and RGB orientation triad. */
public final class DiagnosticsRenderer {
    private static final float MARKER_PX = 6f;
    private static final float TRIAD_WORLD = 0.8f;

    private final TriShape tri = new TriShape();
    private boolean visible;
    private Matrix4f lastView;
    private boolean dirty = true;

    /** Shows or hides the diagnostics overlay. */
    public void setVisible(boolean v) { visible = v; dirty = true; }
    /** @return true if diagnostics are shown. */
    public boolean isVisible() { return visible; }
    /** Marks geometry dirty so it is rebuilt on the next render. */
    public void rebuild() { dirty = true; }

    private float halfPx(Cam cam, float x, float y, float z, float px) {
        float d = cam.viewDepth(x, y, z);
        return d > 1e-5f ? cam.halfSize(px, d) : 0f;
    }

    private void segment(TriBuilder b, Cam cam, Vector3f a, Vector3f c,
                         float r, float g, float bl) {
        Vector3f t = new Vector3f();
        cam.thickness(a.x, a.y, a.z, c.x, c.y, c.z, t);
        float h = halfPx(cam, (a.x + c.x) * 0.5f, (a.y + c.y) * 0.5f, (a.z + c.z) * 0.5f, 1.1f);
        b.quad(a.x, a.y, a.z, c.x, c.y, c.z, t.x, t.y, t.z, h, r, g, bl);
    }

    private void build(Cam cam, ShapeData data) {
        TriBuilder b = new TriBuilder();
        if (visible && data != null && !data.vertices.isEmpty()) {
            float minX = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY;
            float minY = Float.POSITIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
            float minZ = Float.POSITIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;
            for (Vertex v : data.vertices.values()) {
                minX = Math.min(minX, v.x); maxX = Math.max(maxX, v.x);
                minY = Math.min(minY, v.y); maxY = Math.max(maxY, v.y);
                minZ = Math.min(minZ, v.z); maxZ = Math.max(maxZ, v.z);
            }
            Vector3f[] c = {
                new Vector3f(minX, minY, minZ), new Vector3f(maxX, minY, minZ),
                new Vector3f(maxX, maxY, minZ), new Vector3f(minX, maxY, minZ),
                new Vector3f(minX, minY, maxZ), new Vector3f(maxX, minY, maxZ),
                new Vector3f(maxX, maxY, maxZ), new Vector3f(minX, maxY, maxZ)
            };
            int[][] edges = {
                {0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},
                {0,4},{1,5},{2,6},{3,7}
            };
            for (int[] e : edges) segment(b, cam, c[e[0]], c[e[1]], 0.25f, 0.75f, 0.9f);
            Vector3f center = new Vector3f((minX + maxX) * 0.5f,
                (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f);
            float h = halfPx(cam, center.x, center.y, center.z, MARKER_PX);
            b.pquad(center.x, center.y, center.z,
                cam.right.x, cam.right.y, cam.right.z,
                cam.up.x, cam.up.y, cam.up.z, h, 1f, 0.9f, 0.2f);
            float s = TRIAD_WORLD;
            segment(b, cam, center, new Vector3f(center.x + s, center.y, center.z), 1f, 0.2f, 0.2f);
            segment(b, cam, center, new Vector3f(center.x, center.y + s, center.z), 0.2f, 1f, 0.2f);
            segment(b, cam, center, new Vector3f(center.x, center.y, center.z + s), 0.2f, 0.4f, 1f);
        }
        tri.rebuild(b.isEmpty() ? null : b.toFloats());
    }

    /** Renders diagnostics, rebuilding when the view or shape changed. */
    public void render(Matrix4f view, Matrix4f projection, int screenH, ShapeData data) {
        if (!visible) {
            if (tri.hasGeometry()) { tri.release(); lastView = null; dirty = true; }
            return;
        }
        boolean viewChanged = lastView == null || !lastView.equals(view);
        if (viewChanged || dirty) {
            dirty = false;
            lastView = new Matrix4f(view);
            build(Cam.extract(view, projection, screenH), data);
        }
        if (tri.hasGeometry()) tri.render();
    }

    /** Releases engine geometry. */
    public void cleanup() {
        tri.release();
        lastView = null;
        dirty = true;
    }
}
