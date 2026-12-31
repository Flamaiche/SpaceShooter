package markershape.editor.input.keys;

import java.util.ArrayList;
import java.util.List;

/** Registry of key bindings evaluated each frame against the current situation. */
public final class KeyBindRegistry {
    private final List<Touche> bindings = new ArrayList<>();

    /** Registers a binding and returns it for later enable/disable control. */
    public Touche register(Touche binding) {
        bindings.add(binding);
        return binding;
    }

    /** @return an unmodifiable view of registered bindings. */
    public List<Touche> bindings() { return java.util.Collections.unmodifiableList(bindings); }

    /** Updates every enabled binding for the given window and situation. */
    public void update(long window, Situation situation) {
        for (Touche t : bindings) t.update(window, situation);
    }

    /** Resets the pressed-state tracking of all bindings. */
    public void reset() {
        for (Touche t : bindings) t.reset();
    }
}
