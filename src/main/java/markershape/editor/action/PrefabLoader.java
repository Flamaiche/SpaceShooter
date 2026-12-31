package markershape.editor.action;

import com.google.gson.*;
import markershape.editor.action.PrimitiveFactory;
import markershape.shape.*;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;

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

    /** Saves a prefab (<=32 vertices) under data/markershape/prefabs/. @return true on success. */
    public static boolean save(String filename, ShapeData data) {
        if (data == null || data.vertices.size() > PrimitiveFactory.MAX_VERTICES || data.vertices.isEmpty()) return false;
        String name = filename == null ? "prefab.json" : filename.trim().replaceAll("[^A-Za-z0-9_.-]", "_");
        if (!name.endsWith(".json")) name += ".json";
        if (name.equals(".json") || name.contains("..")) return false;
        File dir = new File(PREFABS_DIR);
        if (!dir.exists() && !dir.mkdirs()) return false;
        JsonObject root = new JsonObject();
        root.addProperty("name", name.replace(".json", ""));
        root.addProperty("shader", data.shader != null ? data.shader : "default");
        JsonArray verts = new JsonArray();
        for (Vertex v : data.vertices.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", v.id);
            o.addProperty("x", v.x); o.addProperty("y", v.y); o.addProperty("z", v.z);
            JsonArray c = new JsonArray();
            c.add(v.r); c.add(v.g); c.add(v.b);
            o.add("color", c);
            verts.add(o);
        }
        root.add("vertices", verts);
        JsonArray edges = new JsonArray();
        for (Edge e : data.edges.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", e.id);
            o.addProperty("a", e.a); o.addProperty("b", e.b);
            o.addProperty("mode", e.mode != null ? e.mode : "stun");
            o.addProperty("thickness", e.thickness);
            JsonArray c = new JsonArray();
            c.add(e.r); c.add(e.g); c.add(e.bl);
            o.add("color", c);
            edges.add(o);
        }
        root.add("edges", edges);
        JsonArray faces = new JsonArray();
        for (Face f : data.faces) {
            JsonObject o = new JsonObject();
            JsonArray idx = new JsonArray();
            idx.add(f.a); idx.add(f.b); idx.add(f.c);
            o.add("indices", idx);
            JsonArray c = new JsonArray();
            c.add(f.r); c.add(f.g); c.add(f.bl);
            o.add("color", c);
            faces.add(o);
        }
        root.add("faces", faces);
        try (FileWriter w = new FileWriter(new File(PREFABS_DIR + name))) {
            new GsonBuilder().setPrettyPrinting().create().toJson(root, w);
            return true;
        } catch (Exception ex) {
            System.err.println("[PrefabLoader] save error: " + ex.getMessage());
            return false;
        }
    }
}
