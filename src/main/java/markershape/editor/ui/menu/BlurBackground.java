package markershape.editor.ui.menu;

/**
 * Fixed UI colors/alpha values used by the editor/menu panels.
 */
public class BlurBackground {
    public static final boolean transparentUI = true;
    public static final float menuR = 0.12f, menuG = 0.12f, menuB = 0.18f;

    /** @return the alpha used for menu panels. */
    public static float panelAlpha() { return 0.35f; }
    /** @return the alpha used for highlighted/alternate rows inside panels. */
    public static float rowAlpha()   { return 0.40f; }
    /** @return the alpha used for buttons. */
    public static float btnAlpha()   { return 0.55f; }
    /** @return the alpha used for the dark overlay dimming the background. */
    public static float dimAlpha()   { return 0.45f; }
    /** @return the alpha used for modal message/confirm boxes. */
    public static float boxAlpha()   { return 0.72f; }
}
