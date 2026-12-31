package markershape.editor.input.keys;

/** Predicate on the current situation, used to gate a binding's actions. */
@FunctionalInterface
public interface SituationPredicate {
    /** @return true if the binding is allowed in this situation. */
    boolean test(Situation situation);
}
