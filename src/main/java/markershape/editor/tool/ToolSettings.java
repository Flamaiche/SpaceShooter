package markershape.editor.tool;

import markershape.editor.measure.Measurements;

/** Shared parameters for modeling tools (dupli-translation, primitives, continuous placement). */
public final class ToolSettings {
    public int dupliAxis = 0;
    public int dupliSign = 1;
    public float dupliStepUnits = Measurements.STEP;
    public int dupliCount = 2;
    public float primitiveSizeUnits = 4 * Measurements.STEP;
    /** 0 = sélection, 1 = calque actif, 2 = tous les calques. */
    public int moveScope = 1;

    /** Returns the dupli-translation offset in world units for one step. */
    public float stepWorld() {
        return dupliStepUnits / Measurements.UNITS_PER_WORLD;
    }

    /** Returns the primitive size in world units. */
    public float primitiveSizeWorld() {
        return primitiveSizeUnits / Measurements.UNITS_PER_WORLD;
    }

    /** Returns the signed per-step translation vector. */
    public float[] dupliDelta() {
        float d = dupliSign * stepWorld();
        return new float[] { dupliAxis == 0 ? d : 0f, dupliAxis == 1 ? d : 0f, dupliAxis == 2 ? d : 0f };
    }

    /** Adjusts the dupli step by the given number of editor-unit steps. */
    public void addStep(int deltaSteps) {
        dupliStepUnits = Math.max(Measurements.STEP,
            dupliStepUnits + deltaSteps * Measurements.STEP);
    }

    /** Adjusts the dupli count, clamped to [1, 32]. */
    public void addCount(int delta) {
        dupliCount = Math.max(1, Math.min(32, dupliCount + delta));
    }
}
