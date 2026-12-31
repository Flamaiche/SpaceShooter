package markershape.editor.input.keys;

import markershape.editor.Context;
import markershape.editor.action.DragAction;

/** Context-aware key action registry: an action fires only when its key combo and situation match. */
public final class KeyBindSystem {
    private final KeyBindRegistry registry = new KeyBindRegistry();
    private final Context ctx;
    private final DragAction drag;
    private boolean placementContinu;

    /** Creates the system for the given editor context and drag action. */
    public KeyBindSystem(Context ctx, DragAction drag) {
        this.ctx = ctx;
        this.drag = drag;
    }

    /** @return the underlying mutable registry. */
    public KeyBindRegistry registry() { return registry; }

    /** @return true when continuous placement is active. */
    public boolean isPlacementContinu() { return placementContinu; }
    /** Enables or disables continuous placement. */
    public void setPlacementContinu(boolean v) { placementContinu = v; }

    /** Computes the situation flags for the current frame. */
    public Situation situation() { return Situation.from(ctx, drag, placementContinu); }

    /** Evaluates all bindings against the current situation. */
    public void update(long window) {
        registry.update(window, situation());
    }
}
