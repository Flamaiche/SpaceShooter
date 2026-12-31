package markershape.editor.input.keys;

/** A key binding active only while a required situation flag set is satisfied. */
public final class ContextTouche extends Touche {
    private final SituationPredicate requiredSituation;

    /** Creates a binding requiring the given situation flags to be active. */
    public ContextTouche(int key, Runnable onPress, Runnable onRelease, Runnable onHold,
                         SituationPredicate requiredSituation) {
        super(key, onPress, onRelease, onHold);
        this.requiredSituation = requiredSituation;
    }

    /** Creates a mouse binding requiring the given situation flags to be active. */
    public ContextTouche(int button, boolean isMouse, Runnable onPress, Runnable onRelease,
                         Runnable onHold, SituationPredicate requiredSituation) {
        super(button, isMouse, onPress, onRelease, onHold);
        this.requiredSituation = requiredSituation;
    }

    /** @return true if the binding is enabled in the given situation. */
    public boolean isAllowed(Situation s) {
        return requiredSituation == null || requiredSituation.test(s);
    }

    @Override
    public boolean update(long window, Situation situation) {
        return update(window, situation, requiredSituation);
    }
}
