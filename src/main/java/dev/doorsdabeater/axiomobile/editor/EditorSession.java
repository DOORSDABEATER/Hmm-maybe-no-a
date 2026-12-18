package dev.doorsdabeater.axiomobile.editor;

import dev.doorsdabeater.axiomobile.io.SchematicData;

/** Client-side editor state shared by the UI and world-editing tools. */
public final class EditorSession {
    private static final EditorSession INSTANCE = new EditorSession();

    private EditorTool activeTool = EditorTool.SELECT;
    private BlockRegion selection;
    private BlockClipboard clipboard;
    private final EditorHistory history = new EditorHistory(100);\n    private SchematicData loadedSchematic;

    private EditorSession() {}

    public static EditorSession getInstance() { return INSTANCE; }
    public EditorTool activeTool() { return activeTool; }
    public void setActiveTool(EditorTool tool) { activeTool = tool; }
    public BlockRegion selection() { return selection; }
    public void setSelection(BlockRegion selection) { this.selection = selection; }
    public void clearSelection() { selection = null; }
    public BlockClipboard clipboard() { return clipboard; }
    public void setClipboard(BlockClipboard clipboard) { this.clipboard = clipboard; }
    public EditorHistory history() { return history; }\n    public SchematicData loadedSchematic() { return loadedSchematic; }\n    public void setLoadedSchematic(SchematicData schematic) { loadedSchematic = schematic; }
}
