package dev.doorsdabeater.axiomobile.editor;

import java.util.ArrayDeque;
import java.util.Deque;

/** Bounded undo/redo history. Operations are only recorded after apply succeeds. */
public final class EditorHistory {
    private final int capacity;
    private final Deque<EditorOperation> undo = new ArrayDeque<>();
    private final Deque<EditorOperation> redo = new ArrayDeque<>();

    public EditorHistory() {
        this(100);
    }

    public EditorHistory(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
    }

    public void execute(EditorOperation operation) {
        operation.apply();
        undo.addLast(operation);
        while (undo.size() > capacity) undo.removeFirst();
        redo.clear();
    }

    public boolean undo() {
        EditorOperation operation = undo.pollLast();
        if (operation == null) return false;
        operation.revert();
        redo.addLast(operation);
        return true;
    }

    public boolean redo() {
        EditorOperation operation = redo.pollLast();
        if (operation == null) return false;
        operation.apply();
        undo.addLast(operation);
        return true;
    }

    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }
    public int undoSize() { return undo.size(); }
    public int redoSize() { return redo.size(); }
    public void clear() { undo.clear(); redo.clear(); }
}
