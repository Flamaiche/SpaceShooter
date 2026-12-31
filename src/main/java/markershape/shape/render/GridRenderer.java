package markershape.shape.render;

import org.joml.Matrix4f;

import static org.lwjgl.opengl.GL11.glDepthMask;
import org.joml.Vector3f;

/** Renders the editor grid and axis lines as real triangles via the engine. */
public class GridRenderer {
    private static final float GRID_PIXELS = 1.2f;
    private static final float AXIS_PIXELS = 2.5f;
    private static final float CONSTRAINT_EXTENT = 10f;

    private final TriShape tri = new TriShape();
    private final TriShape floorTri = new TriShape();
    private boolean floorVisible = true;
    private float floorAlpha = 0.12f;
    private boolean showAxisX = true, showAxisY = true, showAxisZ = true;
    private boolean gridVisible = true;
    private float gridStep = 1.0f;
    private Matrix4f lastView;
    private boolean dirty = true;

    private boolean constraintActive;
    private int constraintMask;
    private final Vector3f constraintRef = new Vector3f();

    /** Shows/hides the reference floor plane. */
    public void setFloorVisible(boolean v) { floorVisible = v; dirty = true; }
    /** @return true if the reference floor is shown. */
    public boolean isFloorVisible() { return floorVisible; }
    /** Sets the floor tint intensity (0 = invisible). */
    public void setFloorAlpha(float v) { floorAlpha = Math.max(0f, Math.min(0.6f, v)); dirty = true; }
    /** @return the floor tint intensity. */
    public float getFloorAlpha() { return floorAlpha; }

    /** Shows/hides the grid. */
    public void setGridVisible(boolean v) { gridVisible = v; }
    /** Returns true if the grid is visible. */
    public boolean isGridVisible() { return gridVisible; }

    /** Shows/hides the axis-aligned X grid lines. */
    public void setShowAxisX(boolean v) { showAxisX = v; dirty = true; }
    /** Shows/hides the axis-aligned Y grid lines. */
    public void setShowAxisY(boolean v) { showAxisY = v; dirty = true; }
    /** Shows/hides the axis-aligned Z grid lines. */
    public void setShowAxisZ(boolean v) { showAxisZ = v; dirty = true; }
    /** Returns true if the X grid lines are shown. */
    public boolean isShowAxisX() { return showAxisX; }
    /** Returns true if the Y grid lines are shown. */
    public boolean isShowAxisY() { return showAxisY; }
    /** Returns true if the Z grid lines are shown. */
    public boolean isShowAxisZ() { return showAxisZ; }
    /** Returns true if at least one axis is set to be shown. */
    public boolean anyVisible() { return showAxisX || showAxisY || showAxisZ; }

    /** Sets the grid spacing (clamped to a minimum of 0.1). */
    public void setGridStep(float step) {
        if (step <= 0f) step = 0.1f;
        gridStep = step;
        dirty = true;
    }

    /** Marks the grid geometry dirty so it is rebuilt on the next render. */
    public void rebuild() {
        dirty = true;
    }

    /** Shows/hides a local grid on the active axis/plane constraint, through ref. */
    public void setConstraintGrid(boolean active, int mask, Vector3f ref) {
        int m = mask & 7;
        boolean on = active && m != 0 && m != 7 && ref != null;
        boolean changed = on != constraintActive || m != constraintMask;
        if (on) {
            if (constraintRef.distanceSquared(ref) > 1e-10f) changed = true;
            constraintRef.set(ref);
        }
        constraintActive = on;
        constraintMask = m;
        if (changed) dirty = true;
    }

    /** @return true if a constraint grid is currently displayed. */
    public boolean hasConstraintGrid() { return constraintActive; }

    /** Builds the triangle geometry for the visible grid lines and colored axes. */
    private void buildTriangles(Cam cam, float gridPx, float axisPx) {
        TriBuilder b = new TriBuilder();

        if (gridVisible && anyVisible()) {
            final float targetHalfSize = 10f;
            final float step = gridStep;
            int n = (int) (targetHalfSize / step);
            final float halfSize = n * step;
            float cR = 0.2f, cG = 0.2f, cB = 0.3f;

            // YZ plane at X=0 (Axe Z)
            if (showAxisZ) {
                for (int i = -n; i <= n; i++) {
                    float z = i * step;
                    b.quad(0, -halfSize, z, 0, halfSize, z, 0, 0, 1, halfPx(cam, 0, 0, z, gridPx), cR, cG, cB);
                }
                for (int i = -n; i <= n; i++) {
                    float y = i * step;
                    b.quad(0, y, -halfSize, 0, y, halfSize, 0, 1, 0, halfPx(cam, 0, y, 0, gridPx), cR, cG, cB);
                }
            }

            // XZ plane at Y=0 (Axe X)
            if (showAxisX) {
                for (int i = -n; i <= n; i++) {
                    float z = i * step;
                    b.quad(-halfSize, 0, z, halfSize, 0, z, 0, 0, 1, halfPx(cam, 0, 0, z, gridPx), cR, cG, cB);
                }
                for (int i = -n; i <= n; i++) {
                    float x = i * step;
                    b.quad(x, 0, -halfSize, x, 0, halfSize, 1, 0, 0, halfPx(cam, x, 0, 0, gridPx), cR, cG, cB);
                }
            }

            // XY plane at Z=0 (Axe Y)
            if (showAxisY) {
                for (int i = -n; i <= n; i++) {
                    float y = i * step;
                    b.quad(-halfSize, y, 0, halfSize, y, 0, 0, 1, 0, halfPx(cam, 0, y, 0, gridPx), cR, cG, cB);
                }
                for (int i = -n; i <= n; i++) {
                    float x = i * step;
                    b.quad(x, -halfSize, 0, x, halfSize, 0, 1, 0, 0, halfPx(cam, x, 0, 0, gridPx), cR, cG, cB);
                }
            }

            // Axis lines (thicker, colored)
            if (showAxisX) {
                b.quad(-halfSize, 0, 0, halfSize, 0, 0, 0, 1, 0, halfPx(cam, 0, 0, 0, axisPx), 1f, 0.2f, 0.2f);
            }
            if (showAxisY) {
                b.quad(0, -halfSize, 0, 0, halfSize, 0, 0, 0, 1, halfPx(cam, 0, 0, 0, axisPx), 0.2f, 1f, 0.2f);
            }
            if (showAxisZ) {
                b.quad(0, 0, -halfSize, 0, 0, halfSize, 0, 1, 0, halfPx(cam, 0, 0, 0, axisPx), 0.2f, 0.2f, 1f);
            }
        }

        if (constraintActive) buildConstraintGrid(b, cam, gridPx);

        TriBuilder fb = new TriBuilder();
        if (floorVisible && floorAlpha > 0f) {
            float half = Math.max(1f, (int) (10f / gridStep) * gridStep);
            float bias = -Math.max(0.005f, gridStep * 0.01f);
            float r = 0.30f * floorAlpha, g = 0.55f * floorAlpha, bl = 0.80f * floorAlpha;
            fb.tri(-half, bias, -half, half, bias, -half, half, bias, half, r, g, bl);
            fb.tri(-half, bias, -half, half, bias, half, -half, bias, half, r, g, bl);
        }
        floorTri.rebuild(fb.isEmpty() ? null : fb.toFloats());

        tri.rebuild(b.isEmpty() ? null : b.toFloats());
    }

    /**
     * Builds a highlighted local grid on the plane of the active constraint,
     * centered on the reference point. A two-axis constraint uses that exact
     * plane; a single-axis constraint shows both planes containing the axis.
     */
    private void buildConstraintGrid(TriBuilder b, Cam cam, float gridPx) {
        int mask = constraintMask & 7;
        int count = Integer.bitCount(mask);
        if (count == 2) {
            int axisA = -1, axisC = -1;
            for (int i = 0; i < 3; i++) {
                if ((mask & (1 << i)) != 0) {
                    if (axisA < 0) axisA = i; else axisC = i;
                }
            }
            buildConstraintPlane(b, cam, gridPx, axisA, axisC, 0.28f, 0.55f, 0.8f);
        } else if (count == 1) {
            int free = 0;
            for (int i = 0; i < 3; i++) if ((mask & (1 << i)) != 0) { free = i; break; }
            int o1 = (free + 1) % 3;
            int o2 = (free + 2) % 3;
            buildConstraintPlane(b, cam, gridPx, free, o1, 0.28f, 0.55f, 0.8f);
            buildConstraintPlane(b, cam, gridPx, free, o2, 0.22f, 0.45f, 0.68f);
        }
    }

    private void buildConstraintPlane(TriBuilder b, Cam cam, float gridPx,
                                      int axisA, int axisC, float r, float g, float bl) {
        int normal = 3 - axisA - axisC;
        float step = Math.max(0.05f, gridStep);
        int n = Math.max(1, (int) (CONSTRAINT_EXTENT / step));
        float half = n * step;
        float planeCoord = constraintRef.get(normal);
        float bias = Math.max(1e-4f, step * 0.002f);
        planeCoord += (cam.forward.get(normal) > 0f) ? -bias : bias;

        float baseA = constraintRef.get(axisA);
        float baseC = constraintRef.get(axisC);
        float[] p1 = new float[3], p2 = new float[3];

        for (int i = -n; i <= n; i++) {
            float off = i * step;

            p1[axisA] = baseA - half; p1[axisC] = baseC + off; p1[normal] = planeCoord;
            p2[axisA] = baseA + half; p2[axisC] = baseC + off; p2[normal] = planeCoord;
            float midA = (p1[0] + p2[0]) * 0.5f, midB = (p1[1] + p2[1]) * 0.5f, midC = (p1[2] + p2[2]) * 0.5f;
            float[] thick = new float[3];
            thick[axisC] = 1f;
            b.quad(p1[0], p1[1], p1[2], p2[0], p2[1], p2[2],
                thick[0], thick[1], thick[2], halfPx(cam, midA, midB, midC, gridPx), r, g, bl);

            p1[axisA] = baseA + off; p1[axisC] = baseC - half; p1[normal] = planeCoord;
            p2[axisA] = baseA + off; p2[axisC] = baseC + half; p2[normal] = planeCoord;
            midA = (p1[0] + p2[0]) * 0.5f; midB = (p1[1] + p2[1]) * 0.5f; midC = (p1[2] + p2[2]) * 0.5f;
            thick = new float[3];
            thick[axisA] = 1f;
            b.quad(p1[0], p1[1], p1[2], p2[0], p2[1], p2[2],
                thick[0], thick[1], thick[2], halfPx(cam, midA, midB, midC, gridPx), r, g, bl);
        }
    }

    /** World half-extent corresponding to the given on-screen pixels at a point. */
    private float halfPx(Cam cam, float mx, float my, float mz, float pixels) {
        float depth = cam.viewDepth(mx, my, mz);
        return depth > 1e-5f ? cam.halfSize(pixels, depth) : 0f;
    }

    /** Renders the grid, rebuilding the geometry when the view or grid state changed. */
    public void render(Matrix4f view, Matrix4f projection, int screenW, int screenH) {
        if ((!gridVisible || !anyVisible()) && !constraintActive && !floorVisible) return;
        boolean viewChanged = lastView == null || !lastView.equals(view);
        if (viewChanged || dirty) {
            dirty = false;
            lastView = new Matrix4f(view);
            Cam cam = Cam.extract(view, projection, screenH);
            buildTriangles(cam, GRID_PIXELS, AXIS_PIXELS);
        }
        if (floorTri.hasGeometry()) {
            glDepthMask(false);
            floorTri.render();
            glDepthMask(true);
        }
        if (!tri.hasGeometry()) return;
        tri.render();
    }

    /** Releases the grid geometry and resets the dirty state. */
    public void cleanup() {
        tri.release();
        floorTri.release();
        lastView = null;
        dirty = true;
    }
}