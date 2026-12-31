package markershape.editor.layer;

import markershape.shape.ShapeData;

import java.util.ArrayList;
import java.util.List;

/** A single construction layer: name, flags, geometry data, and non-affective construction lines. */
public final class Layer {
    public int id;
    public String name;
    public boolean visible = true;
    public boolean locked = false;
    public ShapeData data;
    public final List<ConstructionLine> constructionLines = new ArrayList<>();

    /** Creates a layer with its own empty shape data. */
    public Layer(int id, String name) {
        this.id = id;
        this.name = name;
        this.data = new ShapeData();
    }

    /** Creates a layer wrapping existing shape data. */
    public Layer(int id, String name, ShapeData data) {
        this.id = id;
        this.name = name;
        this.data = data != null ? data : new ShapeData();
    }

    /** Returns a deep copy of this layer, including its construction lines. */
    public Layer copy(int newId, String newName) {
        Layer c = new Layer(newId, newName, data.copy());
        c.visible = visible;
        c.locked = locked;
        for (ConstructionLine l : constructionLines) c.constructionLines.add(l.copy());
        return c;
    }
}
