package markershape.editor.input.keys;

import org.lwjgl.glfw.GLFW;

/** A composite binding requiring a modifier key AND a secondary key plus a situation. */
public final class ComboTouche extends Touche {
    private final int modifierKey;
    private final SituationPredicate requiredSituation;

    /** Creates a combo binding (modifier + key) gated by the given situation predicate. */
    public ComboTouche(int modifierKey, int key, Runnable onPress, Runnable onRelease,
                       Runnable onHold, SituationPredicate requiredSituation) {
        super(key, onPress, onRelease, onHold);
        this.modifierKey = modifierKey;
        this.requiredSituation = requiredSituation;
    }

    /** @return true only when the modifier, the key, and the situation all match. */
    @Override
    public boolean isPressed(long window) {
        return super.isPressed(window) && GLFW.glfwGetKey(window, modifierKey) == GLFW.GLFW_PRESS;
    }

    @Override
    public boolean update(long window, Situation situation) {
        if (!isActive()) return false;
        boolean pressed = isPressed(window) && (situation == null || isAllowed(situation));
        boolean inAction = false;
        if (pressed) {
            if (!wasPressed && onPressAction != null) { onPressAction.run(); inAction = true; }
            if (onHoldAction != null) { onHoldAction.run(); inAction = true; }
        } else if (wasPressed && onReleaseAction != null) {
            onReleaseAction.run();
            inAction = true;
        }
        wasPressed = pressed;
        return inAction;
    }

    /** @return true if the binding is allowed in this situation. */
    public boolean isAllowed(Situation s) {
        return requiredSituation == null || requiredSituation.test(s);
    }
}
