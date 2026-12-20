package dev.doorsdabeater.axiomobile.editor;

import dev.doorsdabeater.axiomobile.io.SchematicData;\nimport java.util.ArrayList;\nimport java.util.List;

/** Client-side editor state shared by the UI and world-editing tools. */
public final class EditorSession {
    private static final EditorSession INSTANCE = new EditorSession();

    private EditorTool activeTool = EditorTool.SELECT;
    private BlockRegion selection;\n    private SelectionMask selectionMask;
    private net.minecraft.core.BlockPos cornerA;
    private net.minecraft.core.BlockPos cornerB;
    private BlockClipboard clipboard;\n    private final List<SelectionMask.Point> lassoPoints = new ArrayList<>();\n    private int lassoMinY = Integer.MAX_VALUE;\n    private int lassoMaxY = Integer.MIN_VALUE;
    private final EditorHistory history = new EditorHistory(100);
    private SchematicData loadedSchematic;
    private int brushRadius = 3;
    private int terrainRadius = 3;
    private int transformDistance = 4;
    private int stackCount = 3;
    private boolean cubeBrush;
    private int blockPaletteIndex;
    private String sampledBlock;
    private static final String[] BLOCK_PALETTE = {"minecraft:stone", "minecraft:cobblestone", "minecraft:stone_bricks", "minecraft:oak_planks", "minecraft:glass", "minecraft:grass_block", "minecraft:dirt", "minecraft:sand", "minecraft:deepslate", "minecraft:bricks", "minecraft:quartz_block", "minecraft:glowstone"};

    private EditorSession() {}

    public static EditorSession getInstance() { return INSTANCE; }
    public EditorTool activeTool() { return activeTool; }
    public void setActiveTool(EditorTool tool) { activeTool = tool; }
    public BlockRegion selection() { return selection; }
    public void setSelection(BlockRegion selection) { this.selection = selection; this.selectionMask = null; }\n    public SelectionMask selectionMask() { return selectionMask; }\n    public void setSelectionMask(SelectionMask mask) { this.selectionMask = mask; this.selection = mask == null ? null : mask.bounds(); }
    public void markCorner(boolean first, net.minecraft.core.BlockPos position) {
        if (first) cornerA = position == null ? null : position.immutable();
        else cornerB = position == null ? null : position.immutable();
        selection = cornerA != null && cornerB != null
            ? BlockRegion.between(cornerA.getX(), cornerA.getY(), cornerA.getZ(),
                cornerB.getX(), cornerB.getY(), cornerB.getZ()) : null;
    }
    public net.minecraft.core.BlockPos cornerA() { return cornerA; }
    public net.minecraft.core.BlockPos cornerB() { return cornerB; }
    public void clearSelection() { selection = null; selectionMask = null; cornerA = null; cornerB = null; clearLasso(); }
    public void addLassoPoint(net.minecraft.core.BlockPos pos) {
        if (pos == null) return;
        if (lassoPoints.size() >= 256) throw new IllegalStateException("Lasso is limited to 256 points");
        SelectionMask.Point point = new SelectionMask.Point(pos.getX(), pos.getZ());
        if (lassoPoints.isEmpty() || !lassoPoints.get(lassoPoints.size() - 1).equals(point)) {
            lassoPoints.add(point);
        }
        lassoMinY = Math.min(lassoMinY, pos.getY());
        lassoMaxY = Math.max(lassoMaxY, pos.getY());
    }
    public List<SelectionMask.Point> lassoPoints() { return List.copyOf(lassoPoints); }
    public int lassoMinY() { return lassoMinY; }
    public int lassoMaxY() { return lassoMaxY; }
    public void clearLasso() {
        lassoPoints.clear();
        lassoMinY = Integer.MAX_VALUE;
        lassoMaxY = Integer.MIN_VALUE;
    }
    public BlockClipboard clipboard() { return clipboard; }
    public void setClipboard(BlockClipboard clipboard) { this.clipboard = clipboard; }
    public EditorHistory history() { return history; }
    public SchematicData loadedSchematic() { return loadedSchematic; }
    public void setLoadedSchematic(SchematicData schematic) { loadedSchematic = schematic; }
    public int brushRadius() { return brushRadius; }
    public void setBrushRadius(int radius) { brushRadius = Math.max(1, Math.min(24, radius)); }
    public int terrainRadius() { return terrainRadius; }
    public void setTerrainRadius(int radius) { terrainRadius = Math.max(1, Math.min(24, radius)); }
    public int transformDistance() { return transformDistance; }
    public void setTransformDistance(int distance) { transformDistance = Math.max(1, Math.min(64, distance)); }
    public boolean cubeBrush() { return cubeBrush; }
    public boolean cycleBrushShape() { cubeBrush = !cubeBrush; return cubeBrush; }
    public int stackCount() { return stackCount; }
    public void setStackCount(int count) { stackCount = Math.max(1, Math.min(32, count)); }
    public String brushBlock() { return sampledBlock != null ? sampledBlock : BLOCK_PALETTE[blockPaletteIndex]; }
    public void setBrushBlock(String blockId) {
        if (blockId == null || blockId.isBlank()) return;
        for (int i = 0; i < BLOCK_PALETTE.length; i++) {
            if (BLOCK_PALETTE[i].equals(blockId)) { blockPaletteIndex = i; sampledBlock = null; return; }
        }
        sampledBlock = blockId;
    }
    public String cycleBrushBlock() { sampledBlock = null; blockPaletteIndex = (blockPaletteIndex + 1) % BLOCK_PALETTE.length; return brushBlock(); }
}
