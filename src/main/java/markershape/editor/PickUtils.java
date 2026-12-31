package markershape.editor;

import markershape.editor.layer.ConstructionLine;
import markershape.editor.layer.LayerStack;
import markershape.shape.Edge;
import markershape.shape.Face;
import markershape.shape.ShapeData;
import markershape.shape.Vertex;
import markershape.camera.EditorCamera;
import markershape.shape.render.ShapeRenderer;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.nio.FloatBuffer;
import org.lwjgl.BufferUtils;

import static org.lwjgl.opengl.GL11.*;

/** Mouse picking helpers: finds vertices/edges under the cursor and unprojects screen points to world space. */
public class PickUtils {
    private ShapeRenderer renderer;
    private EditorCamera camera;
    private LayerStack layers;
    private int width, height;

    private final FloatBuffer depthBuf = BufferUtils.createFloatBuffer(1);

    /** Sets the renderer used to access shape data. */
    public void setRenderer(ShapeRenderer r) { this.renderer = r; }
    /** Sets the camera used for view/projection transforms. */
    public void setCamera(EditorCamera c) { this.camera = c; }
    /** Sets the layer stack used to access construction guides. */
    public void setLayers(LayerStack stack) { this.layers = stack; }
    /** Sets the screen size in pixels used for coordinate conversions. */
    public void setSize(int w, int h) { width = w; height = h; }
    /** Returns the editor camera in use. */
    public EditorCamera getCamera() { return camera; }
    /** Returns the camera's projection matrix. */
    public Matrix4f getProjection() { return camera.getProjection(); }
    /** Returns the camera's view matrix. */
    public Matrix4f getView() { return camera.getViewMatrix(); }

    /** Finds the nearest vertex to the cursor, ignoring depth, or -1. */
    public int findVertexAt(float mx, float my) {
        return findVertexAtImpl(mx, my, false);
    }

    /** Finds the nearest vertex to the cursor that is not occluded, or -1. */
    public int findVisibleVertexAt(float mx, float my) {
        return findVertexAtImpl(mx, my, true);
    }

    /** Shared implementation of vertex picking; optionally checks occlusion against the depth buffer. */
    private int findVertexAtImpl(float mx, float my, boolean checkVisibility) {
        if (!renderer.hasShape()) return -1;
        ShapeData data = renderer.getShapeData();
        if (data == null || data.vertices.isEmpty()) return -1;

        Matrix4f mvp = new Matrix4f(camera.getProjection());
        mvp.mul(camera.getViewMatrix());

        float surfaceDepth = -1f;
        if (checkVisibility) {
            surfaceDepth = readDepth(mx, my);
        }

        float bestDist2 = 64f;
        int bestId = -1;
        Vector4f p = new Vector4f();

        for (Vertex v : data.vertices.values()) {
            p.set(v.x, v.y, v.z, 1f).mul(mvp);
            if (p.w <= 0) continue;
            float sx = (p.x / p.w * 0.5f + 0.5f) * width;
            float sy = (1f - (p.y / p.w * 0.5f + 0.5f)) * height;
            float dx = sx - mx;
            float dy = sy - my;
            float d2 = dx * dx + dy * dy;
            if (d2 < bestDist2) {
                if (!checkVisibility) {
                    bestDist2 = d2;
                    bestId = v.id;
                } else {
                    float ndcZ = p.z / p.w;
                    float myDepth = ndcZ * 0.5f + 0.5f;
                    if (myDepth <= surfaceDepth + 0.001f) {
                        bestDist2 = d2;
                        bestId = v.id;
                    }
                }
            }
        }

        return bestId;
    }

    /** Reads the depth-buffer value at the given screen pixel (1f if out of bounds). */
    private float readDepth(float mx, float my) {
        int px = Math.round(mx);
        int py = height - Math.round(my) - 1;
        if (px < 0 || px >= width || py < 0 || py >= height) return 1f;
        depthBuf.clear();
        glReadPixels(px, py, 1, 1, GL_DEPTH_COMPONENT, GL_FLOAT, depthBuf);
        return depthBuf.get(0);
    }

    /** Picks the edge nearest to the cursor, ignoring depth, or -1. */
    public int pickEdge(float mx, float my) {
        return pickEdgeImpl(mx, my, false);
    }

    /** Picks the edge nearest to the cursor that is not occluded, or -1. */
    public int pickVisibleEdge(float mx, float my) {
        return pickEdgeImpl(mx, my, true);
    }

    /** Shared implementation of edge picking; optionally checks occlusion against the depth buffer. */
    private int pickEdgeImpl(float mx, float my, boolean checkVisibility) {
        if (!renderer.hasShape()) return -1;
        ShapeData data = renderer.getShapeData();
        if (data == null || data.edges.isEmpty()) return -1;

        Matrix4f mvp = new Matrix4f(camera.getProjection());
        mvp.mul(camera.getViewMatrix());

        float surfaceDepth = -1f;
        if (checkVisibility) {
            surfaceDepth = readDepth(mx, my);
        }

        float bestDist = 14f;
        int bestId = -1;
        Vector4f pa = new Vector4f(), pb = new Vector4f(), pm = new Vector4f();

        for (Edge e : data.edges.values()) {
            Vertex va = data.vertices.get(e.a);
            Vertex vb = data.vertices.get(e.b);
            if (va == null || vb == null) continue;

            pa.set(va.x, va.y, va.z, 1f).mul(mvp);
            pb.set(vb.x, vb.y, vb.z, 1f).mul(mvp);
            if (pa.w <= 0 || pb.w <= 0) continue;

            float ax = (pa.x / pa.w * 0.5f + 0.5f) * width;
            float ay = (1f - (pa.y / pa.w * 0.5f + 0.5f)) * height;
            float bx = (pb.x / pb.w * 0.5f + 0.5f) * width;
            float by = (1f - (pb.y / pb.w * 0.5f + 0.5f)) * height;

            float d = pointToSegDist(mx, my, ax, ay, bx, by);
            if (d < bestDist) {
                if (!checkVisibility) {
                    bestDist = d;
                    bestId = e.id;
                } else {
                    pm.set(
                        (va.x + vb.x) * 0.5f,
                        (va.y + vb.y) * 0.5f,
                        (va.z + vb.z) * 0.5f,
                        1f
                    ).mul(mvp);
                    if (pm.w <= 0) continue;
                    float ndcZ = pm.z / pm.w;
                    float myDepth = ndcZ * 0.5f + 0.5f;
                    if (myDepth <= surfaceDepth + 0.001f) {
                        bestDist = d;
                        bestId = e.id;
                    }
                }
            }
        }

        return bestId;
    }

    /** Returns the distance in pixels from a point to the segment [a,b]. */
    private float pointToSegDist(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float lenSq = dx * dx + dy * dy;
        if (lenSq < 1e-8f) return (float) Math.hypot(px - ax, py - ay);
        float t = ((px - ax) * dx + (py - ay) * dy) / lenSq;
        t = Math.max(0f, Math.min(1f, t));
        return (float) Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
    }

    /** Fills rayOrig/rayDir with the normalized cursor ray in world space. */
    public void getClickRay(float mx, float my, Vector3f rayOrig, Vector3f rayDir) {
        Matrix4f invProjView = new Matrix4f(camera.getProjection());
        invProjView.mul(camera.getViewMatrix());
        invProjView.invert();

        float ndcX = (2f * mx) / width - 1f;
        float ndcY = 1f - (2f * my) / height;

        Vector4f nearP = new Vector4f(ndcX, ndcY, -1f, 1f).mul(invProjView);
        nearP.div(nearP.w);
        Vector4f farP = new Vector4f(ndcX, ndcY, 1f, 1f).mul(invProjView);
        farP.div(farP.w);

        rayOrig.set(nearP.x, nearP.y, nearP.z);
        rayDir.set(farP.x - nearP.x, farP.y - nearP.y, farP.z - nearP.z).normalize();
    }

    /**
     * Constrains the cursor ray to the world axis or plane selected by
     * {@code mask} and passing through {@code ref}. Unlike clamping an
     * already-unprojected point, this intersects the ray with the real
     * world-aligned plane (two free axes) or finds the closest point on the
     * world-aligned line (one free axis), so placement follows the grid axes.
     *
     * @return the constrained world position, or null if it cannot be resolved
     */
    public Vector3f constrainRayToAxes(float mx, float my, int mask, Vector3f ref) {
        mask &= 7;
        if (mask == 0 || mask == 7 || ref == null) return null;

        Vector3f orig = new Vector3f();
        Vector3f dir = new Vector3f();
        getClickRay(mx, my, orig, dir);

        int freeCount = 0;
        int freeAxis = -1;
        for (int i = 0; i < 3; i++) {
            if ((mask & (1 << i)) != 0) { freeCount++; freeAxis = i; }
        }

        if (freeCount == 2) {
            int locked = 0;
            for (int i = 0; i < 3; i++) if ((mask & (1 << i)) == 0) { locked = i; break; }
            float denom = dir.get(locked);
            if (Math.abs(denom) < 1e-6f) return null;
            float t = (ref.get(locked) - orig.get(locked)) / denom;
            if (t <= 1e-5f) return null;
            Vector3f hit = new Vector3f(dir).mul(t).add(orig);
            hit.setComponent(locked, ref.get(locked));
            return hit;
        }

        if (freeCount == 1) {
            Vector3f axisDir = new Vector3f();
            axisDir.setComponent(freeAxis, 1f);
            Vector3f w0 = new Vector3f(ref).sub(orig);
            float b = axisDir.dot(dir);
            float u = axisDir.dot(w0);
            float v = dir.dot(w0);
            float denom = 1f - b * b;
            if (denom < 1e-6f) return null;
            float s = (b * v - u) / denom;
            Vector3f p = new Vector3f(axisDir).mul(s).add(ref);
            for (int i = 0; i < 3; i++) if (i != freeAxis) p.setComponent(i, ref.get(i));
            return p;
        }

        return null;
    }

    /** Returns the world-space point under the cursor: a face intersection, or nearest point on the camera plane otherwise. */
    public Vector3f getClickWorldPos(float mx, float my) {
        Matrix4f invProjView = new Matrix4f(camera.getProjection());
        invProjView.mul(camera.getViewMatrix());
        invProjView.invert();

        float ndcX = (2f * mx) / width - 1f;
        float ndcY = 1f - (2f * my) / height;

        Vector4f nearP = new Vector4f(ndcX, ndcY, -1f, 1f).mul(invProjView);
        nearP.div(nearP.w);
        Vector4f farP = new Vector4f(ndcX, ndcY, 1f, 1f).mul(invProjView);
        farP.div(farP.w);

        Vector3f rayOrig = new Vector3f(nearP.x, nearP.y, nearP.z);
        Vector3f rayDir = new Vector3f(farP.x - nearP.x, farP.y - nearP.y, farP.z - nearP.z);
        rayDir.normalize();

        if (renderer.hasShape()) {
            ShapeData data = renderer.getShapeData();
            if (data != null && data.faces != null) {
                float bestT = Float.MAX_VALUE;
                Vector3f e1 = new Vector3f(), e2 = new Vector3f(), P = new Vector3f();
                Vector3f T = new Vector3f(), Q = new Vector3f();
                for (Face poly : data.faces) {
                    int[] tri = {poly.a, poly.b, poly.c};
                    for (int j = 0; j + 2 < tri.length; j += 3) {
                        Vertex va = data.vertices.get(tri[j]);
                        Vertex vb = data.vertices.get(tri[j + 1]);
                        Vertex vc = data.vertices.get(tri[j + 2]);
                        if (va == null || vb == null || vc == null) continue;
                        Vector3f a = new Vector3f(va.x, va.y, va.z);
                        Vector3f b = new Vector3f(vb.x, vb.y, vb.z);
                        Vector3f c = new Vector3f(vc.x, vc.y, vc.z);
                        e1.set(b).sub(a);
                        e2.set(c).sub(a);
                        P.set(rayDir).cross(e2);
                        float det = e1.dot(P);
                        if (Math.abs(det) < 1e-12f) continue;
                        float invDet = 1f / det;
                        T.set(rayOrig).sub(a);
                        float u = T.dot(P) * invDet;
                        if (u < 0 || u > 1) continue;
                        Q.set(T).cross(e1);
                        float w = rayDir.dot(Q) * invDet;
                        if (w < 0 || u + w > 1) continue;
                        float t = e2.dot(Q) * invDet;
                        if (t > 1e-5f && t < bestT) bestT = t;
                    }
                }
                if (bestT < Float.MAX_VALUE) {
                    return new Vector3f(rayDir).mul(bestT).add(rayOrig);
                }
            }
        }

        Vector3f target = camera.getTarget();
        Vector3f viewDir = new Vector3f(target).sub(camera.getPosition()).normalize();

        float denom = rayDir.dot(viewDir);
        if (Math.abs(denom) < 1e-6f) return new Vector3f(target);

        float t = (target.dot(viewDir) - rayOrig.dot(viewDir)) / denom;
        return new Vector3f(rayOrig).add(rayDir.mul(t));
    }

    /** Unprojects a screen point at a given NDC depth into world space. */
    public Vector3f unprojectAtDepth(float mx, float my, float ndcZ) {
        Matrix4f invProjView = new Matrix4f(camera.getProjection());
        invProjView.mul(camera.getViewMatrix());
        invProjView.invert();

        float ndcX = (2f * mx) / width - 1f;
        float ndcY = 1f - (2f * my) / height;

        Vector4f worldP = new Vector4f(ndcX, ndcY, ndcZ, 1f).mul(invProjView);
        worldP.div(worldP.w);
        return new Vector3f(worldP.x, worldP.y, worldP.z);
    }

    /**
     * Magnetic snap: returns an existing vertex's position if a vertex on screen
     * sits within {@code radiusPx} pixels of the cursor. Otherwise returns null.
     *
     * @param mx       cursor x in pixels
     * @param my       cursor y in pixels
     * @param radiusPx magnet radius in pixels
     */
    public Vertex findVertexNearCursor(float mx, float my, float radiusPx) {
        if (!renderer.hasShape()) return null;
        ShapeData data = renderer.getShapeData();
        if (data == null || data.vertices.isEmpty()) return null;

        Matrix4f mvp = new Matrix4f(camera.getProjection());
        mvp.mul(camera.getViewMatrix());

        float best = radiusPx * radiusPx;
        Vertex bestV = null;
        Vector4f p = new Vector4f();
        for (Vertex v : data.vertices.values()) {
            p.set(v.x, v.y, v.z, 1f).mul(mvp);
            if (p.w <= 0) continue;
            float sx = (p.x / p.w * 0.5f + 0.5f) * width;
            float sy = (1f - (p.y / p.w * 0.5f + 0.5f)) * height;
            float dx = sx - mx, dy = sy - my;
            float d2 = dx * dx + dy * dy;
            if (d2 < best) {
                best = d2;
                bestV = v;
            }
        }
        return bestV;
    }

    /** A magnetic snap target with its world position and human-readable kind. */
    public static final class MagnetTarget {
        public final Vector3f pos;
        public final String label;
        public MagnetTarget(Vector3f pos, String label) { this.pos = pos; this.label = label; }
    }

    /** Finds the nearest vertex, edge midpoint, face centre or construction guide within radiusPx. */
    public MagnetTarget findMagnetTarget(float mx, float my, float radiusPx) {
        if (!renderer.hasShape()) return null;
        ShapeData data = renderer.getShapeData();
        if (data == null) return null;
        Matrix4f mvp = new Matrix4f(camera.getProjection());
        mvp.mul(camera.getViewMatrix());
        Vector4f p = new Vector4f();
        float best = radiusPx * radiusPx;
        MagnetTarget hit = null;

        for (Vertex v : data.vertices.values()) {
            p.set(v.x, v.y, v.z, 1f).mul(mvp);
            if (p.w <= 0) continue;
            float sx = (p.x / p.w * 0.5f + 0.5f) * width;
            float sy = (1f - (p.y / p.w * 0.5f + 0.5f)) * height;
            float d = (sx - mx) * (sx - mx) + (sy - my) * (sy - my);
            if (d < best) { best = d; hit = new MagnetTarget(new Vector3f(v.x, v.y, v.z), "Sommet"); }
        }
        for (Edge e : data.edges.values()) {
            Vertex a = data.vertices.get(e.a), b = data.vertices.get(e.b);
            if (a == null || b == null) continue;
            float x = (a.x + b.x) * 0.5f, y = (a.y + b.y) * 0.5f, z = (a.z + b.z) * 0.5f;
            p.set(x, y, z, 1f).mul(mvp);
            if (p.w <= 0) continue;
            float sx = (p.x / p.w * 0.5f + 0.5f) * width;
            float sy = (1f - (p.y / p.w * 0.5f + 0.5f)) * height;
            float d = (sx - mx) * (sx - mx) + (sy - my) * (sy - my);
            if (d < best) { best = d; hit = new MagnetTarget(new Vector3f(x, y, z), "Milieu"); }
        }
        for (Face f : data.faces) {
            Vertex a = data.vertices.get(f.a), b = data.vertices.get(f.b), c = data.vertices.get(f.c);
            if (a == null || b == null || c == null) continue;
            float x = (a.x + b.x + c.x) / 3f, y = (a.y + b.y + c.y) / 3f, z = (a.z + b.z + c.z) / 3f;
            p.set(x, y, z, 1f).mul(mvp);
            if (p.w <= 0) continue;
            float sx = (p.x / p.w * 0.5f + 0.5f) * width;
            float sy = (1f - (p.y / p.w * 0.5f + 0.5f)) * height;
            float d = (sx - mx) * (sx - mx) + (sy - my) * (sy - my);
            if (d < best) { best = d; hit = new MagnetTarget(new Vector3f(x, y, z), "Centre"); }
        }
        if (layers != null) {
        for (ConstructionLine g : layers.active().constructionLines) {
            p.set(g.ax, g.ay, g.az, 1f).mul(mvp);
            if (p.w <= 0) continue;
            float ax = (p.x / p.w * 0.5f + 0.5f) * width;
            float ay = (1f - (p.y / p.w * 0.5f + 0.5f)) * height;
            p.set(g.bx, g.by, g.bz, 1f).mul(mvp);
            if (p.w <= 0) continue;
            float bx = (p.x / p.w * 0.5f + 0.5f) * width;
            float by = (1f - (p.y / p.w * 0.5f + 0.5f)) * height;
            float dx = bx - ax, dy = by - ay;
            float len2 = dx * dx + dy * dy;
            float u = len2 > 1e-6f ? Math.max(0f, Math.min(1f, ((mx - ax) * dx + (my - ay) * dy) / len2)) : 0f;
            float sx = ax + u * dx, sy = ay + u * dy;
            float d = (sx - mx) * (sx - mx) + (sy - my) * (sy - my);
            if (d < best) {
                best = d;
                hit = new MagnetTarget(new Vector3f(
                    g.ax + u * (g.bx - g.ax),
                    g.ay + u * (g.by - g.ay),
                    g.az + u * (g.bz - g.az)), "Guide");
            }
        }
        }
        return hit;
    }
}
