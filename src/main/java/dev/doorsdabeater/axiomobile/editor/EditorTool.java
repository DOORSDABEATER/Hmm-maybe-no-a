package dev.doorsdabeater.axiomobile.editor;

public enum EditorTool {
    SELECT("Select"),
    MOVE("Move"),
    ROTATE("Rotate"),
    RESIZE("Resize"),
    COPY("Copy"),
    PASTE("Paste"),
    TERRAIN("Terrain"),
    PAINT("Paint"),
    UNDO("Undo"),
    REDO("Redo"),
    SCHEMATICS("Schematics"),
    SETTINGS("Settings");

    private final String displayName;

    EditorTool(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
