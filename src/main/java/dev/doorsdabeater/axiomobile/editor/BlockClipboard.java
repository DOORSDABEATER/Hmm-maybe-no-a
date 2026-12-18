package dev.doorsdabeater.axiomobile.editor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Immutable block-state clipboard stored relative to the copied region's minimum corner. */
public final class BlockClipboard {
    public record Entry(int x, int y, int z, BlockState state) {}

    private final List<Entry> entries;
    private final int width;
    private final int height;
    private final int depth;

    private BlockClipboard(List<Entry> entries, int width, int height, int depth) {
        this.entries = List.copyOf(entries);
        this.width = width;
        this.height = height;
        this.depth = depth;
    }

    public static BlockClipboard capture(LevelAccessor level, BlockRegion region) {
        EditorWorldOperations.checkSize(region);
        List<Entry> entries = new ArrayList<>((int) region.volume());
        for (int y = region.minY(); y <= region.maxY(); y++) {
            for (int z = region.minZ(); z <= region.maxZ(); z++) {
                for (int x = region.minX(); x <= region.maxX(); x++) {
                    BlockState state = level.getBlockState(new BlockPos(x, y, z));
                    entries.add(new Entry(x - region.minX(), y - region.minY(),
                        z - region.minZ(), state));
                }
            }
        }
        return new BlockClipboard(entries, region.maxX() - region.minX() + 1,
            region.maxY() - region.minY() + 1, region.maxZ() - region.minZ() + 1);
    }

    public List<Entry> entries() { return entries; }
    public int width() { return width; }
    public int height() { return height; }
    public int depth() { return depth; }
    public boolean isEmpty() { return entries.isEmpty(); }
}
