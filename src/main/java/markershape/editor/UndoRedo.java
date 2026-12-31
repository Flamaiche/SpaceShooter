package markershape.editor;

import java.util.ArrayDeque;
import markershape.editor.layer.LayerStack;
import learngl.LogFile;

/** Stack-based undo/redo history over whole layer stacks (bounded to 50 snapshots each). */
public class UndoRedo {
    private final ArrayDeque<LayerStack.Snapshot> undoStack = new ArrayDeque<>();
    private final ArrayDeque<LayerStack.Snapshot> redoStack = new ArrayDeque<>();
    private static final int MAX_UNDO = 50;
    private static final int MAX_REDO = 50;

    /** Stores a deep snapshot of the layers as an undo point and clears the redo stack. */
    public void snapshot(LayerStack layers) {
        if (layers == null) return;
        undoStack.push(layers.snapshot());
        if (undoStack.size() > MAX_UNDO) undoStack.removeLast();
        redoStack.clear();
    }

    /** Restores the previous layer snapshot and pushes the current state for redo. */
    public boolean undo(LayerStack layers) {
        if (layers == null || undoStack.isEmpty()) return false;
        redoStack.push(layers.snapshot());
        if (redoStack.size() > MAX_REDO) redoStack.removeLast();
        layers.restore(undoStack.pop());
        LogFile.log("[MarkerShape] undo");
        return true;
    }

    /** Restores the next redo snapshot and pushes the current state for undo. */
    public boolean redo(LayerStack layers) {
        if (layers == null || redoStack.isEmpty()) return false;
        undoStack.push(layers.snapshot());
        if (undoStack.size() > MAX_UNDO) undoStack.removeLast();
        layers.restore(redoStack.pop());
        LogFile.log("[MarkerShape] redo");
        return true;
    }

    /** Drops the most recent undo snapshot (used when an action is cancelled). */
    public void discardLastSnapshot() {
        if (!undoStack.isEmpty()) undoStack.pop();
    }

    /** @return true if an undo snapshot is available. */
    public boolean canUndo() { return !undoStack.isEmpty(); }
    /** @return true if a redo snapshot is available. */
    public boolean canRedo() { return !redoStack.isEmpty(); }
}
