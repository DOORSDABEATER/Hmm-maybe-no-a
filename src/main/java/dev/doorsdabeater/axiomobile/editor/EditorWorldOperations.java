package dev.doorsdabeater.axiomobile.editor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Rotation;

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


    /** Moves a region while preserving its original block states, including overlapping destinations. */
    public static void move(LevelAccessor level, BlockRegion region, int dx, int dy, int dz,
                            EditorHistory history) {
        checkSize(region);
        if (dx == 0 && dy == 0 && dz == 0) return;
        BlockRegion destination = region.translate(dx, dy, dz);
        checkSize(destination);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        Map<BlockPos, BlockState> captured = new LinkedHashMap<>();
        forEach(region, pos -> captured.put(pos, level.getBlockState(pos)));
        forEach(region, pos -> {
            before.put(pos, level.getBlockState(pos));
            after.put(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        });
        captured.forEach((pos, state) -> {
            BlockPos target = pos.offset(dx, dy, dz);
            before.putIfAbsent(target, level.getBlockState(target));
            after.put(target, state);
        });
        history.execute(new BlockSnapshotOperation(level, before, after, "Move " + region.volume() + " blocks"));
    }

    /** Rotates a cuboid 90 degrees clockwise around its minimum corner. */
    public static BlockRegion rotateClockwise(LevelAccessor level, BlockRegion region, EditorHistory history) {
        checkSize(region);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        Map<BlockPos, BlockState> captured = new LinkedHashMap<>();
        forEach(region, pos -> captured.put(pos, level.getBlockState(pos)));
        forEach(region, pos -> {
            before.put(pos, level.getBlockState(pos));
            after.put(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        });
        for (Map.Entry<BlockPos, BlockState> entry : captured.entrySet()) {
            BlockPos source = entry.getKey();
            int x = source.getX() - region.minX();
            int z = source.getZ() - region.minZ();
            BlockPos target = new BlockPos(region.minX() + (region.maxZ() - region.minZ() - z),
                source.getY(), region.minZ() + x);
            before.putIfAbsent(target, level.getBlockState(target));
            after.put(target, entry.getValue().rotate(Rotation.CLOCKWISE_90));
        }
        history.execute(new BlockSnapshotOperation(level, before, after, "Rotate selection 90 degrees"));
        return new BlockRegion(region.minX(), region.minY(), region.minZ(),
            region.minX() + (region.maxZ() - region.minZ()), region.maxY(),
            region.minZ() + (region.maxX() - region.minX()));
    }

    /** Captures a selection and clears it as one reversible operation. */
    public static BlockClipboard cut(LevelAccessor level, BlockRegion region, EditorHistory history) {
        BlockClipboard clipboard = copy(level, region);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        forEach(region, pos -> {
            before.put(pos, level.getBlockState(pos));
            after.put(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        });
        history.execute(new BlockSnapshotOperation(level, before, after, "Cut " + region.volume() + " blocks"));
        return clipboard;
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
