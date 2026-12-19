package dev.doorsdabeater.axiomobile.editor;

/** Tool identifiers for the editor palette. */
public enum EditorTool {
    SELECT("Select"),
    BOX_SELECT("Box Select"),
    FREEHAND("Freehand"),
    LASSO("Lasso"),
    MAGIC_SELECT("Magic Select"),
    MOVE("Move"),
    ROTATE("Rotate"),
    RESIZE("Resize"),
    STACK("Stack"),
    MIRROR("Mirror"),
    DUPLICATE("Duplicate"),
    COPY("Copy"),
    PASTE("Paste"),
    BRUSH("Brush"),
    PAINT("Paint"),
    EYEDROPPER("Eyedropper"),
    SCULPT("Sculpt"),
    SMOOTH("Smooth"),
    FILL("Fill"),
    REPLACE("Replace"),
    TERRAIN("Terrain"),
    BIOME("Biome"),
    PATH("Path"),
    MEASURE("Measure"),
    EYEDROPPER("Eyedropper"),
    ANNOTATE("Annotate"),
    UNDO("Undo"),
    REDO("Redo"),
    SCHEMATICS("Schematics"),
    SETTINGS("Settings");

    private final String displayName;

    EditorTool(String displayName) { this.displayName = displayName; }
    public String displayName() { return displayName; }
}
