package markershape.shape;

import com.google.gson.*;
import markershape.shape.*;

import java.io.*;
import java.util.*;

/**
 * Handles loading, saving, and listing shapes as JSON files.
 * Shapes are stored in {@code data/markershape/shapes/}.
 */
public class ShapeLoader {
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final String SHAPES_DIR = System.getProperty("user.dir")
        + File.separator + "data" + File.separator + "markershape" + File.separator + "shapes" + File.separator;

    /**
     * Loads a shape from a JSON file.
     *
     * @param filename the shape file name (must end with .json)
     * @return the loaded shape data, or null on failure
     */
    public static ShapeData load(String filename) {
        File file = new File(SHAPES_DIR + filename);
        if (!file.exists()) return null;
        try (FileReader reader = new FileReader(file)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            ShapeData data = new ShapeData();
            data.name = root.get("name").getAsString();
            data.shader = root.has("shader") ? root.get("shader").getAsString() : "default";

            JsonArray verts = root.getAsJsonArray("vertices");
            for (JsonElement e : verts) {
                JsonObject o = e.getAsJsonObject();
                Vertex v = new Vertex();
                v.id = o.get("id").getAsInt();
                v.x = o.get("x").getAsFloat();
                v.y = o.get("y").getAsFloat();
                v.z = o.get("z").getAsFloat();
                if (o.has("color")) {
                    JsonArray c = o.getAsJsonArray("color");
                    v.r = c.get(0).getAsFloat();
                    v.g = c.get(1).getAsFloat();
                    v.b = c.get(2).getAsFloat();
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
                        edge.r = c.get(0).getAsFloat();
                        edge.g = c.get(1).getAsFloat();
                        edge.bl = c.get(2).getAsFloat();
                    } else {
                        // Migration: derive from the two endpoint vertices (old format).
                        Vertex va = data.vertices.get(edge.a);
                        Vertex vb = data.vertices.get(edge.b);
                        if (va != null && vb != null) {
                            edge.r = (va.r + vb.r) * 0.5f;
                            edge.g = (va.g + vb.g) * 0.5f;
                            edge.bl = (va.b + vb.b) * 0.5f;
                        }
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
                        face.r = c.get(0).getAsFloat();
                        face.g = c.get(1).getAsFloat();
                        face.bl = c.get(2).getAsFloat();
                    } else {
                        // Migration: average of the three vertex colors (old format).
                        Vertex va = data.vertices.get(face.a);
                        Vertex vb = data.vertices.get(face.b);
                        Vertex vc = data.vertices.get(face.c);
                        if (va != null) { face.r = va.r; face.g = va.g; face.bl = va.b; }
                        if (vb != null) { face.r += vb.r; face.g += vb.g; face.bl += vb.b; }
                        if (vc != null) { face.r += vc.r; face.g += vc.g; face.bl += vc.b; }
                        face.r /= 3f; face.g /= 3f; face.bl /= 3f;
                    }
                    data.faces.add(face);
                }
            }
            return data;
        } catch (IOException e) {
            System.err.println("[ShapeLoader] load error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Saves shape data to a JSON file.
     *
     * @param data     the shape data to save
     * @param filename the target file name
     * @return true if the save succeeded
     */
    public static boolean save(ShapeData data, String filename) {
        JsonObject root = new JsonObject();
        root.addProperty("name", data.name);
        root.addProperty("shader", data.shader);

        JsonArray verts = new JsonArray();
        for (Vertex v : data.vertices.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", v.id);
            o.addProperty("x", v.x);
            o.addProperty("y", v.y);
            o.addProperty("z", v.z);
            JsonArray c = new JsonArray();
            c.add(v.r);
            c.add(v.g);
            c.add(v.b);
            o.add("color", c);
            verts.add(o);
        }
        root.add("vertices", verts);

        JsonArray edges = new JsonArray();
        for (Edge e : data.edges.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", e.id);
            o.addProperty("a", e.a);
            o.addProperty("b", e.b);
            o.addProperty("mode", e.mode);
            o.addProperty("thickness", e.thickness);
            JsonArray c = new JsonArray();
            c.add(e.r);
            c.add(e.g);
            c.add(e.bl);
            o.add("color", c);
            edges.add(o);
        }
        root.add("edges", edges);

        JsonArray faces = new JsonArray();
        for (Face f : data.faces) {
            JsonObject o = new JsonObject();
            JsonArray idx = new JsonArray();
            idx.add(f.a);
            idx.add(f.b);
            idx.add(f.c);
            o.add("indices", idx);
            JsonArray c = new JsonArray();
            c.add(f.r);
            c.add(f.g);
            c.add(f.bl);
            o.add("color", c);
            faces.add(o);
        }
        root.add("faces", faces);

        File dir = new File(SHAPES_DIR);
        if (!dir.exists()) dir.mkdirs();

        try (FileWriter w = new FileWriter(SHAPES_DIR + filename)) {
            gson.toJson(root, w);
            return true;
        } catch (IOException e) {
            System.err.println("[ShapeLoader] save error: " + e.getMessage());
            return false;
        }
    }

    /** Serializes a ShapeData into its JSON object (vertices, edges, faces). */
    private static JsonObject toJson(ShapeData data) {
        JsonObject root = new JsonObject();
        root.addProperty("name", data.name);
        root.addProperty("shader", data.shader);

        JsonArray verts = new JsonArray();
        for (Vertex v : data.vertices.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", v.id);
            o.addProperty("x", v.x);
            o.addProperty("y", v.y);
            o.addProperty("z", v.z);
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
            o.addProperty("a", e.a);
            o.addProperty("b", e.b);
            o.addProperty("mode", e.mode);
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
        return root;
    }

    /** Parses a ShapeData from its JSON object (vertices/edges/faces optional). */
    private static ShapeData fromJson(JsonObject root) {
        ShapeData data = new ShapeData();
        data.name = root.has("name") ? root.get("name").getAsString() : null;
        data.shader = root.has("shader") ? root.get("shader").getAsString() : "default";
        JsonArray verts = root.getAsJsonArray("vertices");
        if (verts != null) {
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
                } else {
                    Vertex va = data.vertices.get(edge.a), vb = data.vertices.get(edge.b);
                    if (va != null && vb != null) {
                        edge.r = (va.r + vb.r) * 0.5f; edge.g = (va.g + vb.g) * 0.5f; edge.bl = (va.b + vb.b) * 0.5f;
                    }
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
                } else {
                    Vertex va = data.vertices.get(face.a), vb = data.vertices.get(face.b), vc = data.vertices.get(face.c);
                    if (va != null) { face.r = va.r; face.g = va.g; face.bl = va.b; }
                    if (vb != null) { face.r += vb.r; face.g += vb.g; face.bl += vb.b; }
                    if (vc != null) { face.r += vc.r; face.g += vc.g; face.bl += vc.b; }
                    face.r /= 3f; face.g /= 3f; face.bl /= 3f;
                }
                data.faces.add(face);
            }
        }
        return data;
    }

    /** Saves all layers (editor format, version 2), including construction lines. */
    public static boolean saveLayers(markershape.editor.layer.LayerStack stack, String filename) {
        JsonObject root = toJson(stack.mergedForExport());
        root.addProperty("formatVersion", 2);
        root.addProperty("unitBase", markershape.editor.measure.Measurements.baseUnit());
        root.addProperty("unitStep", markershape.editor.measure.Measurements.stepUnits());
        JsonArray layers = new JsonArray();
        for (markershape.editor.layer.Layer l : stack.layers()) {
            JsonObject lo = toJson(l.data);
            lo.addProperty("layerName", l.name);
            lo.addProperty("layerVisible", l.visible);
            lo.addProperty("layerLocked", l.locked);
            JsonArray lines = new JsonArray();
            for (markershape.editor.layer.ConstructionLine cl : l.constructionLines) {
                JsonArray coords = new JsonArray();
                coords.add(cl.ax); coords.add(cl.ay); coords.add(cl.az);
                coords.add(cl.bx); coords.add(cl.by); coords.add(cl.bz);
                lines.add(coords);
            }
            lo.add("constructionLines", lines);
            layers.add(lo);
        }
        root.add("layers", layers);
        File dir = new File(SHAPES_DIR);
        if (!dir.exists()) dir.mkdirs();
        try (FileWriter w = new FileWriter(SHAPES_DIR + filename)) {
            gson.toJson(root, w);
            return true;
        } catch (IOException e) {
            System.err.println("[ShapeLoader] saveLayers error: " + e.getMessage());
            return false;
        }
    }

    /** Exports the merged visible geometry (no layers, no construction lines) for the game. */
    public static boolean exportGame(markershape.editor.layer.LayerStack stack, String filename) {
        JsonObject root = toJson(stack.mergedForExport());
        root.addProperty("formatVersion", 2);
        root.addProperty("exported", true);
        root.addProperty("unitBase", markershape.editor.measure.Measurements.baseUnit());
        root.addProperty("unitStep", markershape.editor.measure.Measurements.stepUnits());
        String dirPath = SHAPES_DIR + "exports" + File.separator;
        File dir = new File(dirPath);
        if (!dir.exists() && !dir.mkdirs()) return false;
        String name = filename == null ? "shape_game.json" : filename;
        if (!name.endsWith(".json")) name += ".json";
        try (FileWriter w = new FileWriter(dirPath + name)) {
            gson.toJson(root, w);
            return true;
        } catch (IOException e) {
            System.err.println("[ShapeLoader] exportGame error: " + e.getMessage());
            return false;
        }
    }

    /** Loads a shape file as a layer stack; files without "layers" load as a single layer 0. */
    public static markershape.editor.layer.LayerStack loadLayers(String filename) {
        File file = new File(SHAPES_DIR + filename);
        if (!file.exists()) return null;
        try (FileReader reader = new FileReader(file)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray layersArr = root.getAsJsonArray("layers");
            if (layersArr == null || layersArr.size() == 0) {
                return new markershape.editor.layer.LayerStack(fromJson(root));
            }
            markershape.editor.layer.LayerStack stack = new markershape.editor.layer.LayerStack();
            stack.resetSingle(null);
            for (JsonElement le : layersArr) {
                JsonObject lo = le.getAsJsonObject();
                String name = lo.has("layerName") ? lo.get("layerName").getAsString() : "Layer";
                markershape.editor.layer.Layer l = stack.addLayer(name, fromJson(lo));
                if (lo.has("layerVisible")) l.visible = lo.get("layerVisible").getAsBoolean();
                if (lo.has("layerLocked")) l.locked = lo.get("layerLocked").getAsBoolean();
                JsonArray lines = lo.getAsJsonArray("constructionLines");
                if (lines != null) {
                    for (JsonElement lineEl : lines) {
                        JsonArray c = lineEl.getAsJsonArray();
                        if (c.size() < 6) continue;
                        l.constructionLines.add(new markershape.editor.layer.ConstructionLine(
                            c.get(0).getAsFloat(), c.get(1).getAsFloat(), c.get(2).getAsFloat(),
                            c.get(3).getAsFloat(), c.get(4).getAsFloat(), c.get(5).getAsFloat()));
                    }
                }
            }
            stack.setActive(0);
            return stack;
        } catch (IOException e) {
            System.err.println("[ShapeLoader] loadLayers error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Lists all available shape files in the shapes directory.
     *
     * @return an array of .json file names
     */
    public static String[] listShapes() {
        File dir = new File(SHAPES_DIR);
        if (!dir.exists()) return new String[0];
        return dir.list((d, name) -> name.endsWith(".json"));
    }
}
