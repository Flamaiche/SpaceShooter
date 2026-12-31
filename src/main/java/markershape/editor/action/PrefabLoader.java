package markershape.editor.action;

import com.google.gson.*;
import markershape.editor.action.PrimitiveFactory;
import markershape.shape.*;

import java.io.File;
import java.io.FileReader;

/** Lists and loads editor prefabs (.json, max 32 vertices) from data/markershape/prefabs/. */
public final class PrefabLoader {
    private static final String PREFABS_DIR = System.getProperty("user.dir")
        + File.separator + "data" + File.separator + "markershape" + File.separator + "prefabs" + File.separator;

    private PrefabLoader() {}

    /** @return sorted prefab file names, or an empty array if none. */
    public static String[] listPrefabs() {
        File dir = new File(PREFABS_DIR);
        if (!dir.exists() || !dir.isDirectory()) return new String[0];
        String[] names = dir.list((d, n) -> n.endsWith(".json"));
        if (names == null) return new String[0];
        java.util.Arrays.sort(names);
        return names;
    }

    /** Loads a prefab if it contains at most 32 vertices, else returns null. */
    public static ShapeData load(String filename) {
        File file = new File(PREFABS_DIR + filename);
        if (!file.exists()) return null;
        try (FileReader reader = new FileReader(file)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            ShapeData data = new ShapeData();
            data.name = root.has("name") ? root.get("name").getAsString() : filename;
            data.shader = root.has("shader") ? root.get("shader").getAsString() : "default";
            JsonArray verts = root.getAsJsonArray("vertices");
            if (verts == null || verts.size() > PrimitiveFactory.MAX_VERTICES) return null;
            for (JsonElement e : verts) {
                JsonObject o = e.getAsJsonObject();
                Vertex v = new Vertex();
                v.id = o.get("id").getAsInt();
                v.x = o.get("x").getAsFloat();
                v.y = o.get("y").getAsFloat();
                v.z = o.get("z").getAsFloat();
                if (o.has("color")) {
                    JsonArray c = o.getAsJsonArray("color");
                    v.r = c.get(0).getAsFloat(); v.g = c.get(1).getAsFloat(); v.b = c.get(2).getAsFloat();
                }
                data.addVertex(v);
            }
            JsonArray edges = root.getAsJsonArray("edges");
            if (edges != null) {
                for (JsonElement e : edges) {
                    JsonObject o = e.getAsJsonObject();
                    Edge edge = new Edge();
                    edge.id = o.get("id").getAsInt();
                    edge.a = o.get("a").getAsInt();
                    edge.b = o.get("b").getAsInt();
                    edge.mode = o.has("mode") ? o.get("mode").getAsString() : "stun";
                    edge.thickness = o.has("thickness") ? o.get("thickness").getAsFloat() : 0.02f;
                    if (o.has("color")) {
                        JsonArray c = o.getAsJsonArray("color");
                        edge.r = c.get(0).getAsFloat(); edge.g = c.get(1).getAsFloat(); edge.bl = c.get(2).getAsFloat();
                    }
                    data.addEdge(edge);
                }
            }
            JsonArray faces = root.getAsJsonArray("faces");
            if (faces != null) {
                for (JsonElement e : faces) {
                    JsonObject o = e.getAsJsonObject();
                    JsonArray idx = o.getAsJsonArray("indices");
                    Face face = new Face();
                    face.a = idx.get(0).getAsInt();
                    face.b = idx.get(1).getAsInt();
                    face.c = idx.size() > 2 ? idx.get(2).getAsInt() : face.b;
                    if (o.has("color")) {
                        JsonArray c = o.getAsJsonArray("color");
                        face.r = c.get(0).getAsFloat(); face.g = c.get(1).getAsFloat(); face.bl = c.get(2).getAsFloat();
                    }
                    data.faces.add(face);
                }
            }
            return data;
        } catch (Exception ex) {
            System.err.println("[PrefabLoader] error: " + ex.getMessage());
            return null;
        }
    }
}
