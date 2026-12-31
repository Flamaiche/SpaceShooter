package markershape.editor.input.keys;

import markershape.editor.Context;
import markershape.editor.action.DragAction;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Immutable set of string flags describing the editor's current situation. */
public final class Situation {
    public static final String MODE_DRAW = "mode.draw";
    public static final String MODE_FACE = "mode.face";
    public static final String MODE_DRAG = "mode.drag";
    public static final String MODE_IDLE = "mode.idle";
    public static final String AXIS_ACTIVE = "axis.active";
    public static final String SEL_VERTEX = "sel.vertex";
    public static final String SEL_EDGE = "sel.edge";
    public static final String PLACEMENT_CONTINU = "placement.continu";

    private final Set<String> flags;

    /** Creates a situation from the given active flags. */
    public Situation(Set<String> flags) {
        this.flags = Collections.unmodifiableSet(new HashSet<>(flags));
    }

    /** Builds the situation flags for the current editor state. */
    public static Situation from(Context ctx, DragAction drag, boolean placementContinu) {
        Set<String> f = new HashSet<>();
        if (ctx.creatingVertex || ctx.creatingEdge) f.add(MODE_DRAW);
        if (ctx.creatingFace || ctx.faceSelectPending) f.add(MODE_FACE);
        if (drag != null && drag.isDragging()) f.add(MODE_DRAG);
        if (!ctx.isInMode() && (drag == null || !drag.isDragging())) f.add(MODE_IDLE);
        if (ctx.axisMask != 0) f.add(AXIS_ACTIVE);
        if (ctx.selection.selectedVertex >= 0 || !ctx.selection.multiVertices.isEmpty()) f.add(SEL_VERTEX);
        if (ctx.selection.selectedEdge >= 0 || !ctx.selection.multiEdges.isEmpty()) f.add(SEL_EDGE);
        if (placementContinu) f.add(PLACEMENT_CONTINU);
        return new Situation(f);
    }

    /** @return true if all required flags are active. */
    public boolean hasAll(Set<String> required) {
        return flags.containsAll(required);
    }

    /** @return true if any of the given flags is active. */
    public boolean hasAny(Set<String> candidates) {
        for (String s : candidates) if (flags.contains(s)) return true;
        return false;
    }

    /** @return true if the given flag is active. */
    public boolean has(String flag) { return flags.contains(flag); }

    /** @return an unmodifiable view of the active flags. */
    public Set<String> flags() { return flags; }

    @Override
    public String toString() { return flags.toString(); }
}
