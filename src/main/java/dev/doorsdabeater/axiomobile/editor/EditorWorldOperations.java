package dev.doorsdabeater.axiomobile.editor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Core region-editing operations. Call on the owning level's game thread;
 * callers must supply an authoritative level (the logical server for world edits).
 */
public final class EditorWorldOperations {
    public static final int MAX_BLOCKS_PER_OPERATION = 32_768;

    private EditorWorldOperations() {}

    public static void checkSize(BlockRegion region) {
        if (region.volume() > MAX_BLOCKS_PER_OPERATION) {
            throw new IllegalArgumentException("Selection is too large (limit: "
                + MAX_BLOCKS_PER_OPERATION + " blocks)");
        }
    }

    public static BlockClipboard copy(LevelAccessor level, BlockRegion region) {
        return BlockClipboard.capture(level, region);
    }

    public static void fill(LevelAccessor level, BlockRegion region, BlockState replacement,
                            EditorHistory history) {
        checkSize(region);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        forEach(region, pos -> {
            before.put(pos, level.getBlockState(pos));
            after.put(pos, replacement);
        });
        history.execute(new BlockSnapshotOperation(level, before, after, "Fill " + region.volume() + " blocks"));
    }

    public static int replace(LevelAccessor level, BlockRegion region, BlockState target,
                              BlockState replacement, EditorHistory history) {
        checkSize(region);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        forEach(region, pos -> {
            BlockState current = level.getBlockState(pos);
            if (current.equals(target)) {
                before.put(pos, current);
                after.put(pos, replacement);
            }
        });
        if (!before.isEmpty()) {
            history.execute(new BlockSnapshotOperation(level, before, after,
                "Replace " + before.size() + " blocks"));
        }
        return before.size();
    }

    public static void paste(LevelAccessor level, BlockClipboard clipboard, BlockPos target,
                             EditorHistory history) {
        if (clipboard == null || clipboard.isEmpty()) {
            throw new IllegalArgumentException("Clipboard is empty");
        }
        if ((long) clipboard.width() * clipboard.height() * clipboard.depth() > MAX_BLOCKS_PER_OPERATION) {
            throw new IllegalArgumentException("Clipboard is too large");
        }
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        for (BlockClipboard.Entry entry : clipboard.entries()) {
            BlockPos destination = target.offset(entry.x(), entry.y(), entry.z());
            before.put(destination, level.getBlockState(destination));
            after.put(destination, entry.state());
        }
        history.execute(new BlockSnapshotOperation(level, before, after,
            "Paste " + clipboard.entries().size() + " blocks"));
    }

    private static void forEach(BlockRegion region, java.util.function.Consumer<BlockPos> action) {
        for (int y = region.minY(); y <= region.maxY(); y++) {
            for (int z = region.minZ(); z <= region.maxZ(); z++) {
                for (int x = region.minX(); x <= region.maxX(); x++) {
                    action.accept(new BlockPos(x, y, z));
                }
            }
        }
    }
}
