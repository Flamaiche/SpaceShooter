package markershape.editor.action;

import markershape.editor.Context;
import markershape.shape.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Creates 3D primitives (plane, cube, circle, cylinder) at a world position, capped at 32 vertices. */
public final class PrimitiveFactory {
    public static final int MAX_VERTICES = 32;

    private final Context ctx;

    /** Creates the factory bound to the editor context. */
    public PrimitiveFactory(Context ctx) { this.ctx = ctx; }

    /** Creates the given primitive centered at pos with the given world size. */
    public boolean create(String kind, Vector3f pos, float size) {
        ShapeData data = ctx.renderer.getShapeData();
        if (data == null) return false;
        if (kind == null) return false;
        float half = size * 0.5f;
        List<float[]> pts = new ArrayList<>();
        List<int[]> edges = new ArrayList<>();
        List<int[]> faces = new ArrayList<>();

        switch (kind) {
            case "plane" -> {
                pts.add(new float[] { -half, 0, -half });
                pts.add(new float[] {  half, 0, -half });
                pts.add(new float[] {  half, 0,  half });
                pts.add(new float[] { -half, 0,  half });
                edges.add(new int[] { 0, 1 }); edges.add(new int[] { 1, 2 });
                edges.add(new int[] { 2, 3 }); edges.add(new int[] { 3, 0 });
                faces.add(new int[] { 0, 1, 2 }); faces.add(new int[] { 0, 2, 3 });
            }
            case "cube" -> {
                pts.add(new float[] { -half, -half, -half });
                pts.add(new float[] {  half, -half, -half });
                pts.add(new float[] {  half,  half, -half });
                pts.add(new float[] { -half,  half, -half });
                pts.add(new float[] { -half, -half,  half });
                pts.add(new float[] {  half, -half,  half });
                pts.add(new float[] {  half,  half,  half });
                pts.add(new float[] { -half,  half,  half });
                int[][] ed = { {0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7} };
                for (int[] e : ed) edges.add(e);
                int[][] fa = { {0,1,2},{0,2,3},{4,6,5},{4,7,6},{0,4,5},{0,5,1},
                               {3,2,6},{3,6,7},{0,3,7},{0,7,4},{1,5,6},{1,6,2} };
                for (int[] f : fa) faces.add(f);
            }
            case "circle" -> {
                int seg = 16;
                for (int i = 0; i < seg; i++) {
                    double a = 2.0 * Math.PI * i / seg;
                    pts.add(new float[] { (float) (Math.cos(a) * half), 0f, (float) (Math.sin(a) * half) });
                }
                for (int i = 0; i < seg; i++) edges.add(new int[] { i, (i + 1) % seg });
                for (int i = 1; i < seg - 1; i++) faces.add(new int[] { 0, i, i + 1 });
            }
            case "cylinder" -> {
                int seg = 16;
                for (int i = 0; i < seg; i++) {
                    double a = 2.0 * Math.PI * i / seg;
                    float px = (float) (Math.cos(a) * half), pz = (float) (Math.sin(a) * half);
                    pts.add(new float[] { px, -half, pz });
                    pts.add(new float[] { px,  half, pz });
                }
                for (int i = 0; i < seg; i++) {
                    int a = i * 2, b = ((i + 1) % seg) * 2;
                    edges.add(new int[] { a, a + 1 });
                    edges.add(new int[] { a, b });
                    edges.add(new int[] { a + 1, b + 1 });
                    if (i > 0 && i < seg - 1) {
                        faces.add(new int[] { 0, i * 2, (i + 1) * 2 });
                        faces.add(new int[] { 1, (i + 1) * 2 + 1, i * 2 + 1 });
                    }
                }
            }
            default -> { return false; }
        }
        if (pts.size() > MAX_VERTICES) return false;
        if (data.vertices.size() + pts.size() > MAX_VERTICES + 256) return false;

        ctx.undoredo.snapshot(ctx.layers);
        markershape.config.ConfigParametres cfg = markershape.config.ConfigParametres.get();
        float r = cfg.getFloat("createColorR"), g = cfg.getFloat("createColorG"), b = cfg.getFloat("createColorB");

        int baseVid = nextVertexId(data), baseEid = nextEdgeId(data);
        int[] vids = new int[pts.size()];
        for (int i = 0; i < pts.size(); i++) {
            float[] p = pts.get(i);
            vids[i] = baseVid + i;
            data.addVertex(new Vertex(vids[i], pos.x + p[0], pos.y + p[1], pos.z + p[2], r, g, b));
        }
        int eid = baseEid;
        for (int[] e : edges) {
            data.addEdge(new Edge(eid++, vids[e[0]], vids[e[1]], "stun", 0.02f, r, g, b));
        }
        for (int[] f : faces) {
            data.faces.add(new Face(vids[f[0]], vids[f[1]], vids[f[2]], r, g, b));
        }
        java.util.List<Integer> vidList = new ArrayList<>();
        for (int id : vids) vidList.add(id);
        ctx.selection.selectDuplicateVertices(vidList);
        ctx.renderer.rebuild();
        learngl.LogFile.logf("[MarkerShape] created primitive %s (%d vertices)", kind, vids.length);
        return true;
    }

    /** Merges a prefab ShapeData into the active layer at pos if within the 32-vertex cap. */
    public boolean importPrefab(ShapeData prefab, Vector3f pos) {
        if (prefab == null) return false;
        if (prefab.vertices.size() > MAX_VERTICES) {
            System.out.println("[MarkerShape] Prefab dépasse " + MAX_VERTICES + " sommets");
            return false;
        }
        ShapeData data = ctx.renderer.getShapeData();
        if (data == null) return false;
        ctx.undoredo.snapshot(ctx.layers);
        int baseVid = nextVertexId(data), baseEid = nextEdgeId(data);
        java.util.HashMap<Integer, Integer> map = new java.util.HashMap<>();
        for (Vertex v : prefab.vertices.values()) {
            int nid = baseVid + map.size();
            map.put(v.id, nid);
            data.addVertex(new Vertex(nid, pos.x + v.x, pos.y + v.y, pos.z + v.z, v.r, v.g, v.b));
        }
        int eid = baseEid;
        for (Edge e : prefab.edges.values()) {
            Integer a = map.get(e.a), b = map.get(e.b);
            if (a == null || b == null) continue;
            data.addEdge(new Edge(eid++, a, b, e.mode, e.thickness, e.r, e.g, e.bl));
        }
        for (Face f : prefab.faces) {
            Integer a = map.get(f.a), b = map.get(f.b), c = map.get(f.c);
            if (a != null && b != null && c != null) {
                data.faces.add(new Face(a, b, c, f.r, f.g, f.bl));
            }
        }
        ctx.selection.selectDuplicateVertices(map.values());
        ctx.renderer.rebuild();
        return true;
    }

    private int nextVertexId(ShapeData d) {
        int max = -1;
        for (int id : d.vertices.keySet()) if (id > max) max = id;
        return max + 1;
    }

    private int nextEdgeId(ShapeData d) {
        int max = -1;
        for (int id : d.edges.keySet()) if (id > max) max = id;
        return max + 1;
    }
}
