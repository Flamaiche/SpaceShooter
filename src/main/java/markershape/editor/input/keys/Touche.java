package markershape.editor.input.keys;

import org.lwjgl.glfw.GLFW;

/** A key/mouse binding with press/release/hold callbacks and situation gating. */
public class Touche {
    protected final int keyOrButton;
    protected final boolean isMouse;
    protected final Runnable onPressAction;
    protected final Runnable onReleaseAction;
    protected final Runnable onHoldAction;
    protected boolean wasPressed;
    private boolean active = true;
    private boolean ignoreNextPress;

    /** Creates a keyboard binding for the given GLFW key constant. */
    public Touche(int key, Runnable onPressAction, Runnable onReleaseAction, Runnable onHoldAction) {
        this(key, false, onPressAction, onReleaseAction, onHoldAction);
    }

    /** Creates a keyboard or mouse binding. */
    public Touche(int keyOrButton, boolean isMouse, Runnable onPressAction,
                  Runnable onReleaseAction, Runnable onHoldAction) {
        this.keyOrButton = keyOrButton;
        this.isMouse = isMouse;
        this.onPressAction = onPressAction;
        this.onReleaseAction = onReleaseAction;
        this.onHoldAction = onHoldAction;
    }

    /** @return true if the raw key/button is currently down. */
    protected boolean rawPressed(long window) {
        if (!active) return false;
        return isMouse
            ? GLFW.glfwGetMouseButton(window, keyOrButton) == GLFW.GLFW_PRESS
            : GLFW.glfwGetKey(window, keyOrButton) == GLFW.GLFW_PRESS;
    }

    /** @return true if this binding is currently active. */
    public boolean isPressed(long window) { return rawPressed(window); }

    /** Updates the binding state, firing callbacks whose situation predicate passes. */
    public boolean update(long window, Situation situation) {
        return update(window, situation, s -> true);
    }

    /** Updates the binding state, gating callbacks on both situation and an extra predicate. */
    public boolean update(long window, Situation situation, SituationPredicate gate) {
        if (!active) return false;
        boolean pressed = rawPressed(window) && (situation == null || gate.test(situation));
        boolean inAction = false;
        if (ignoreNextPress) {
            wasPressed = pressed;
            ignoreNextPress = false;
            return false;
        }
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

    /** Resets the pressed-state tracking. */
    public void reset() { wasPressed = false; }

    /** @return the bound key or button code. */
    public int getKey() { return keyOrButton; }

    /** Enables or disables this binding. */
    public void setActive(boolean active) { this.active = active; }
    /** @return true if enabled. */
    public boolean isActive() { return active; }
    /** @return true if it was pressed on the previous update. */
    public boolean wasPressed() { return wasPressed; }
    /** Skips the next press detection (used during mode switches). */
    public void setIgnoreNextPress(boolean v) { ignoreNextPress = v; }
}
