package markershape.editor.layer;

import markershape.shape.ShapeData;
import markershape.shape.Vertex;
import markershape.shape.Edge;
import markershape.shape.Face;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Ordered stack of construction layers with an active layer and merge for game export. */
public final class LayerStack {
    private final List<Layer> layers = new ArrayList<>();
    private int activeIndex = 0;
    private int nextId = 1;

    /** Creates the stack with a single default layer. */
    public LayerStack() {
        addLayer("Layer 1", new ShapeData());
    }

    /** Creates the stack from an existing shape (legacy files without layers => single layer 0). */
    public LayerStack(ShapeData initial) {
        addLayer("Layer 1", initial != null ? initial : new ShapeData());
    }

    /** @return unmodifiable list of layers in stack order. */
    public List<Layer> layers() { return Collections.unmodifiableList(layers); }
    /** @return number of layers. */
    public int size() { return layers.size(); }
    /** @return index of the active layer. */
    public int activeIndex() { return activeIndex; }
    /** @return the active layer. */
    public Layer active() { return layers.get(activeIndex); }
    /** @return the active layer's shape data. */
    public ShapeData activeData() { return active().data; }
    /** @return the layer at the given index, or null. */
    public Layer get(int index) {
        return index >= 0 && index < layers.size() ? layers.get(index) : null;
    }

    /** Adds a new empty layer and makes it active. @return the new layer. */
    public Layer addLayer() { return addLayer("Layer " + nextId, new ShapeData()); }

    /** Adds a layer wrapping the given data and makes it active. */
    public Layer addLayer(String name, ShapeData data) {
        Layer l = new Layer(nextId++, name, data);
        layers.add(l);
        activeIndex = layers.size() - 1;
        return l;
    }

    /** Duplicates the layer at the given index, inserting right after and activating the copy. */
    public Layer duplicate(int index) {
        Layer src = get(index);
        if (src == null) return null;
        Layer c = src.copy(nextId++, src.name + " copie");
        layers.add(index + 1, c);
        activeIndex = index + 1;
        return c;
    }

    /** Removes the layer at the given index; keeps at least one layer. @return true if removed. */
    public boolean remove(int index) {
        if (index < 0 || index >= layers.size() || layers.size() <= 1) return false;
        layers.remove(index);
        if (activeIndex >= layers.size()) activeIndex = layers.size() - 1;
        else if (activeIndex > index) activeIndex--;
        return true;
    }

    /** Renames the layer at the given index. */
    public void rename(int index, String name) {
        Layer l = get(index);
        if (l != null && name != null && !name.trim().isEmpty()) l.name = name.trim();
    }

    /** Moves a layer up (-1) or down (+1) in the stack. */
    public boolean move(int index, int dir) {
        int target = index + dir;
        if (index < 0 || index >= layers.size() || target < 0 || target >= layers.size()) return false;
        Collections.swap(layers, index, target);
        activeIndex = target;
        return true;
    }

    /** Sets the active layer index, clamped to range. */
    public boolean setActive(int index) {
        if (index < 0 || index >= layers.size() || index == activeIndex) return false;
        activeIndex = index;
        return true;
    }

    /** Toggles visibility of the layer at the given index. */
    public void toggleVisible(int index) {
        Layer l = get(index);
        if (l != null) l.visible = !l.visible;
    }

    /** Toggles the edit lock of the layer at the given index. */
    public void toggleLocked(int index) {
        Layer l = get(index);
        if (l != null) l.locked = !l.locked;
    }

    /** @return true if the active layer is editable. */
    public boolean isActiveEditable() {
        Layer a = active();
        return a != null && a.visible && !a.locked;
    }

    /**
     * Merges all visible layers' geometry into one ShapeData for game export.
     * Construction lines are never included.
     */
    public ShapeData mergedForExport() {
        ShapeData out = new ShapeData();
        int nextVertex = 1, nextEdge = 1;
        java.util.HashMap<Integer, Integer> remap = new java.util.HashMap<>();
        for (Layer l : layers) {
            if (!l.visible || l.data == null) continue;
            for (Vertex v : l.data.vertices.values()) {
                Vertex nv = v.copy();
                nv.id = nextVertex++;
                remap.put(v.id, nv.id);
                out.addVertex(nv);
            }
        }
        for (Layer l : layers) {
            if (!l.visible || l.data == null) continue;
            for (Edge e : l.data.edges.values()) {
                Integer a = remap.get(e.a), b = remap.get(e.b);
                if (a == null || b == null) continue;
                Edge ne = e.copy();
                ne.id = nextEdge++;
                ne.a = a; ne.b = b;
                out.addEdge(ne);
            }
            for (Face f : l.data.faces) {
                Integer a = remap.get(f.a), b = remap.get(f.b), c = remap.get(f.c);
                if (a == null || b == null || c == null) continue;
                Face nf = f.copy();
                nf.a = a; nf.b = b; nf.c = c;
                out.faces.add(nf);
            }
        }
        return out;
    }

    /** Creates a deep snapshot of the whole stack for undo/redo. */
    public Snapshot snapshot() {
        Snapshot s = new Snapshot();
        s.activeIndex = activeIndex;
        s.nextId = nextId;
        for (Layer l : layers) s.layers.add(l.copy(l.id, l.name));
        return s;
    }

    /** Replaces the whole stack with a deep copy of the given snapshot. */
    public void restore(Snapshot s) {
        layers.clear();
        for (Layer l : s.layers) layers.add(l.copy(l.id, l.name));
        activeIndex = Math.max(0, Math.min(s.activeIndex, layers.size() - 1));
        nextId = s.nextId;
    }

    /** Deep snapshot of all layers, active index and id counter. */
    public static final class Snapshot {
        public final List<Layer> layers = new ArrayList<>();
        public int activeIndex;
        public int nextId;
    }

    /** Merges the source layer into the destination layer and removes the source. */
    public boolean merge(int source, int dest) {
        Layer src = get(source), dst = get(dest);
        if (src == null || dst == null || source == dest || src.data == null || dst.data == null) return false;
        int vOff = dst.data.vertices.isEmpty() ? 0
            : java.util.Collections.max(dst.data.vertices.keySet());
        int eOff = dst.data.edges.isEmpty() ? 0
            : java.util.Collections.max(dst.data.edges.keySet());
        for (Vertex v : src.data.vertices.values()) {
            Vertex nv = v.copy();
            nv.id = v.id + vOff;
            dst.data.addVertex(nv);
        }
        for (Edge e : src.data.edges.values()) {
            Edge ne = e.copy();
            ne.id = e.id + eOff;
            ne.a += vOff; ne.b += vOff;
            dst.data.addEdge(ne);
        }
        for (Face f : src.data.faces) {
            Face nf = f.copy();
            nf.a += vOff; nf.b += vOff; nf.c += vOff;
            dst.data.faces.add(nf);
        }
        for (ConstructionLine cl : src.constructionLines) {
            ConstructionLine nl = cl.copy();
            nl.ax += vOff; nl.bx += vOff;
            dst.constructionLines.add(nl);
        }
        remove(source);
        activeIndex = layers.indexOf(dst);
        return true;
    }

    /** Translates all vertices and construction lines of one layer. */
    public boolean translate(int index, float dx, float dy, float dz) {
        Layer l = get(index);
        if (l == null || l.data == null) return false;
        for (Vertex v : l.data.vertices.values()) {
            v.x += dx; v.y += dy; v.z += dz;
        }
        for (ConstructionLine cl : l.constructionLines) {
            cl.ax += dx; cl.ay += dy; cl.az += dz;
            cl.bx += dx; cl.by += dy; cl.bz += dz;
        }
        return true;
    }

    /** Resets to a single layer wrapping the given data. */
    public void resetSingle(ShapeData data) {
        layers.clear();
        nextId = 1;
        activeIndex = 0;
        addLayer("Layer 1", data != null ? data : new ShapeData());
    }
}
