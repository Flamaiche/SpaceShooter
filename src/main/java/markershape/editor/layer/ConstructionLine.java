package markershape.editor.layer;

/** A non-affective guide line belonging to a single layer (never exported to game geometry). */
public final class ConstructionLine {
    public float ax, ay, az;
    public float bx, by, bz;

    /** Creates a construction line between two 3D points. */
    public ConstructionLine(float ax, float ay, float az, float bx, float by, float bz) {
        this.ax = ax; this.ay = ay; this.az = az;
        this.bx = bx; this.by = by; this.bz = bz;
    }

    /** Returns a copy of this line. */
    public ConstructionLine copy() {
        return new ConstructionLine(ax, ay, az, bx, by, bz);
    }
}
