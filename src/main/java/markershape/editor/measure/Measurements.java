package markershape.editor.measure;

import markershape.editor.Context;
import markershape.shape.ShapeData;
import markershape.shape.Vertex;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Permanent CAD-style readouts in editor units (base 1024, multiples of 64). */
public final class Measurements {
    public static final float UNITS_PER_WORLD = 64f;
    public static final float BASE_UNIT = 1024f;
    public static final float STEP = 64f;

    private Measurements() {}

    /** @return configured units per world unit (defaults to 64). */
    public static float unitsPerWorld() {
        markershape.config.ConfigParametres cfg = markershape.config.ConfigParametres.get();
        float step = cfg.getFloat("unitStep");
        return step > 0f ? step : UNITS_PER_WORLD;
    }

    /** @return configured grid step in editor units (defaults to 64). */
    public static float stepUnits() {
        markershape.config.ConfigParametres cfg = markershape.config.ConfigParametres.get();
        float step = cfg.getFloat("unitStep");
        return step > 0f ? step : STEP;
    }

    /** @return configured precision sub-step in editor units (defaults to 64). */
    public static float subStepUnits() {
        markershape.config.ConfigParametres cfg = markershape.config.ConfigParametres.get();
        float step = cfg.getFloat("subStep");
        return step > 0f ? step : STEP;
    }

    /** @return configured base unit (defaults to 1024). */
    public static float baseUnit() {
        markershape.config.ConfigParametres cfg = markershape.config.ConfigParametres.get();
        float base = cfg.getFloat("unitBase");
        return base > 0f ? base : BASE_UNIT;
    }

    /** Rounds a world coordinate to editor units (multiples of the configured step). */
    public static long toUnits(float world) {
        float step = stepUnits();
        return Math.round(world * unitsPerWorld() / step) * (long) step;
    }

    /** Converts editor units to world units. */
    public static float toWorld(float units) {
        return units / unitsPerWorld();
    }

    /** Formats a coordinate/delta triple in editor units. */
    public static String fmt(float x, float y, float z) {
        return String.format("X %+d  Y %+d  Z %+d", toUnits(x), toUnits(y), toUnits(z));
    }

    /** Formats a distance in editor units. */
    public static String dist(float world) {
        return String.format("%d u", toUnits(world));
    }

    /**
     * Builds the permanent measurement lines for the right sidebar.
     *
     * @param ctx editor context
     * @param mx  cursor X in screen coordinates
     * @param my  cursor Y in screen coordinates
     * @return lines to render (never null)
     */
    public static List<String> lines(Context ctx, float mx, float my) {
        List<String> out = new ArrayList<>();
        if (ctx == null || ctx.pick == null || ctx.pick.getCamera() == null) return out;

        Vector3f cursor = ctx.isInMode() ? ctx.resolvePlacement(mx, my) : ctx.pick.getClickWorldPos(mx, my);
        if (cursor == null) cursor = new Vector3f();
        out.add("MESURES  (base " + (long) baseUnit() + " spd | pas " + (long) stepUnits() + " spd)");
        out.add("Curseur  " + fmt(cursor.x, cursor.y, cursor.z));

        ShapeData data = ctx.renderer.getShapeData();
        Vector3f ref = nearestReference(ctx, cursor, data);
        if (ref != null) {
            float d = cursor.distance(ref);
            out.add("Réf proche  " + fmt(ref.x, ref.y, ref.z) + "  |  d=" + dist(d));
        }
        Vector3f origin = new Vector3f();
        out.add("Origine  d=" + dist(cursor.distance(origin)));
        if (data != null && !data.vertices.isEmpty()) {
            float minX = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY;
            float minY = Float.POSITIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
            float minZ = Float.POSITIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;
            for (Vertex v : data.vertices.values()) {
                minX = Math.min(minX, v.x); maxX = Math.max(maxX, v.x);
                minY = Math.min(minY, v.y); maxY = Math.max(maxY, v.y);
                minZ = Math.min(minZ, v.z); maxZ = Math.max(maxZ, v.z);
            }
            out.add("Taille  " + dist(maxX - minX) + " x " + dist(maxY - minY) + " x " + dist(maxZ - minZ));
            out.add("Centre  " + fmt((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f));
        }

        if (ctx.creatingGuide && ctx.guideFirst != null) {
            Vector3f a = ctx.guideFirst;
            out.add("Guide  Δ " + fmt(cursor.x - a.x, cursor.y - a.y, cursor.z - a.z)
                + "  |  L=" + dist(a.distance(cursor)));
            out.add(axisRelation(a, cursor));
        }

        if (ctx.selection.multiVertices.size() > 1 && data != null) {
            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
            for (int id : ctx.selection.multiVertices) {
                Vertex v = data.vertices.get(id);
                if (v == null) continue;
                minX = Math.min(minX, v.x); maxX = Math.max(maxX, v.x);
                minY = Math.min(minY, v.y); maxY = Math.max(maxY, v.y);
                minZ = Math.min(minZ, v.z); maxZ = Math.max(maxZ, v.z);
            }
            if (minX <= maxX) {
                out.add("Sélection " + ctx.selection.multiVertices.size() + " sommets  |  étendue "
                    + fmt(maxX - minX, maxY - minY, maxZ - minZ));
            }
        } else if (ctx.selection.selectedVertex >= 0 && data != null) {
            Vertex v = data.vertices.get(ctx.selection.selectedVertex);
            if (v != null) {
                out.add("Sommet #" + v.id + "  " + fmt(v.x, v.y, v.z)
                    + "  |  Δ " + fmt(cursor.x - v.x, cursor.y - v.y, cursor.z - v.z));
            }
        } else if (ctx.selection.selectedEdge >= 0 && data != null) {
            markershape.shape.Edge e = data.edges.get(ctx.selection.selectedEdge);
            if (e != null) {
                Vertex a = data.vertices.get(e.a), b = data.vertices.get(e.b);
                if (a != null && b != null) {
                    float len = (float) Math.sqrt((a.x - b.x) * (a.x - b.x)
                        + (a.y - b.y) * (a.y - b.y) + (a.z - b.z) * (a.z - b.z));
                    out.add("Arête #" + e.id + "  L=" + dist(len)
                        + "  |  Δ " + fmt(Math.abs(a.x - b.x), Math.abs(a.y - b.y), Math.abs(a.z - b.z)));
                }
            }
        }
        return out;
    }

    /** Describes the dominant axis relation of a guide segment (parallel/perpendicular to X/Y/Z). */
    private static String axisRelation(Vector3f a, Vector3f b) {
        float dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) return "Axe  --";
        float[] v = { Math.abs(dx) / len, Math.abs(dy) / len, Math.abs(dz) / len };
        String[] names = { "X", "Y", "Z" };
        int best = 0;
        for (int i = 1; i < 3; i++) if (v[i] > v[best]) best = i;
        if (v[best] > 0.98f) return "Parallèle à " + names[best];
        if (v[best] < 0.02f) return "Perpendiculaire à " + names[best];
        return "Libre (dominante " + names[best] + ")";
    }

    /** Finds the closest reference point (vertex, edge midpoint or origin) to the cursor ray. */
    private static Vector3f nearestReference(Context ctx, Vector3f cursor, ShapeData data) {
        Vector3f best = null;
        float bestD = Float.MAX_VALUE;
        if (data != null) {
            for (Vertex v : data.vertices.values()) {
                Vector3f p = new Vector3f(v.x, v.y, v.z);
                float d = p.distanceSquared(cursor);
                if (d < bestD) { bestD = d; best = p; }
            }
            for (markershape.shape.Edge e : data.edges.values()) {
                Vertex a = data.vertices.get(e.a), b = data.vertices.get(e.b);
                if (a == null || b == null) continue;
                Vector3f p = new Vector3f((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f, (a.z + b.z) * 0.5f);
                float d = p.distanceSquared(cursor);
                if (d < bestD) { bestD = d; best = p; }
            }
        }
        float d0 = cursor.lengthSquared();
        if (d0 < bestD) { bestD = d0; best = new Vector3f(); }
        return best;
    }

    /** @return the target label of the active magnet/grid snap, or "Libre". */
    public static String snapLabel(markershape.editor.Context ctx, float mx, float my) {
        if (ctx.ui == null || !ctx.ui.isMagnetEnabled()) return "Libre";
        markershape.editor.PickUtils.MagnetTarget t = ctx.pick.findMagnetTarget(
            mx, my, ctx.ui.getMagnetRadius());
        return t != null ? t.label : "Grille";
    }

    /** @return the snapped target position (magnet or grid), or null. */
    public static org.joml.Vector3f snapTarget(markershape.editor.Context ctx, float mx, float my) {
        if (ctx.ui == null || !ctx.ui.isMagnetEnabled()) return null;
        markershape.editor.PickUtils.MagnetTarget t = ctx.pick.findMagnetTarget(
            mx, my, ctx.ui.getMagnetRadius());
        if (t != null) return t.pos;
        org.joml.Vector3f free = ctx.pick.getClickWorldPos(mx, my);
        float step = toWorld(stepUnits());
        return new org.joml.Vector3f(
            Math.round(free.x / step) * step,
            Math.round(free.y / step) * step,
            Math.round(free.z / step) * step);
    }

    /** Builds short alignment guide segments when the cursor shares a coordinate with the reference. */
    public static java.util.List<markershape.editor.layer.ConstructionLine> alignmentLines(
            markershape.editor.Context ctx, org.joml.Vector3f cursor) {
        java.util.List<markershape.editor.layer.ConstructionLine> out = new java.util.ArrayList<>();
        if (cursor == null) return out;
        org.joml.Vector3f ref = ctx.axisRef();
        float tol = Math.max(0.02f, toWorld(stepUnits()) * 0.08f);
        if (Math.abs(cursor.x - ref.x) < tol
            && (Math.abs(cursor.y - ref.y) > tol || Math.abs(cursor.z - ref.z) > tol)) {
            out.add(new markershape.editor.layer.ConstructionLine(
                ref.x, cursor.y, cursor.z, cursor.x, cursor.y, cursor.z));
        }
        if (Math.abs(cursor.y - ref.y) < tol
            && (Math.abs(cursor.x - ref.x) > tol || Math.abs(cursor.z - ref.z) > tol)) {
            out.add(new markershape.editor.layer.ConstructionLine(
                cursor.x, ref.y, cursor.z, cursor.x, cursor.y, cursor.z));
        }
        if (Math.abs(cursor.z - ref.z) < tol
            && (Math.abs(cursor.x - ref.x) > tol || Math.abs(cursor.y - ref.y) > tol)) {
            out.add(new markershape.editor.layer.ConstructionLine(
                cursor.x, cursor.y, ref.z, cursor.x, cursor.y, cursor.z));
        }
        return out;
    }
}
