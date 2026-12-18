package dev.doorsdabeater.axiomobile.editor;

/** Reversible operation contract used by the bounded editor history. */
public interface EditorOperation {
    void apply();
    void revert();
    String description();
}
