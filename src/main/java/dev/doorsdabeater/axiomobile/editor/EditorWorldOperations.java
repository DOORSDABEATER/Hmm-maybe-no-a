package dev.doorsdabeater.axiomobile.editor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.levelgen.Heightmap;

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
        checkSize(region);
        return BlockClipboard.capture(level, region);
    }

    public static void fill(LevelAccessor level, SelectionMask mask, BlockState replacement,
                            EditorHistory history) {
        if (mask.size() > MAX_BLOCKS_PER_OPERATION) throw new IllegalArgumentException("Selection mask exceeds the operation safety limit");
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        for (BlockPos pos : mask.blocks()) {
            before.put(pos, level.getBlockState(pos));
            after.put(pos, replacement);
        }
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Fill " + before.size() + " lasso-selected blocks"));
    }

    public static int replace(LevelAccessor level, SelectionMask mask, BlockState target,
                              BlockState replacement, EditorHistory history) {
        if (mask.size() > MAX_BLOCKS_PER_OPERATION) throw new IllegalArgumentException("Selection mask exceeds the operation safety limit");
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        for (BlockPos pos : mask.blocks()) {
            BlockState current = level.getBlockState(pos);
            if (current.equals(target)) {
                before.put(pos, current);
                after.put(pos, replacement);
            }
        }
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Replace " + before.size() + " lasso-selected blocks"));
        return before.size();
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
        checkSize(region);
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


    /** Duplicates a selected cuboid at an offset without clearing the source. */
    public static void duplicate(LevelAccessor level, BlockRegion region, int dx, int dy, int dz,
                                 EditorHistory history) {
        checkSize(region);
        BlockRegion destination = region.translate(dx, dy, dz);
        checkSize(destination);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        Map<BlockPos, BlockState> captured = new LinkedHashMap<>();
        forEach(region, pos -> captured.put(pos, level.getBlockState(pos)));
        captured.forEach((pos, state) -> {
            BlockPos target = pos.offset(dx, dy, dz);
            before.put(target, level.getBlockState(target));
            after.put(target, state);
        });
        history.execute(new BlockSnapshotOperation(level, before, after,
            "Duplicate " + region.volume() + " blocks"));
    }

    /** Creates repeated copies as one atomic, undoable operation. */
    public static void stack(LevelAccessor level, BlockRegion region, int count, int dx, int dy, int dz,
                             EditorHistory history) {
        checkSize(region);
        if (count < 1 || count > 32) throw new IllegalArgumentException("Stack count must be 1-32");
        long total = region.volume() * (long) count;
        if (total > 250_000L) throw new IllegalArgumentException("Stack exceeds the 250,000 block safety limit");
        if (dx == 0 && dy == 0 && dz == 0) throw new IllegalArgumentException("Stack offset cannot be zero");
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        Map<BlockPos, BlockState> captured = new LinkedHashMap<>();
        forEach(region, pos -> captured.put(pos, level.getBlockState(pos)));
        for (int i = 1; i <= count; i++) {
            final int ox, oy, oz;
            try {
                ox = Math.multiplyExact(dx, i);
                oy = Math.multiplyExact(dy, i);
                oz = Math.multiplyExact(dz, i);
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException("Stack offset is out of range");
            }
            for (Map.Entry<BlockPos, BlockState> entry : captured.entrySet()) {
                BlockPos source = entry.getKey();
                BlockPos target;
                try {
                    target = new BlockPos(Math.addExact(source.getX(), ox),
                        Math.addExact(source.getY(), oy), Math.addExact(source.getZ(), oz));
                } catch (ArithmeticException ex) {
                    throw new IllegalArgumentException("Stack destination is out of range");
                }
                before.putIfAbsent(target, level.getBlockState(target));
                after.put(target, entry.getValue());
            }
        }
        if (!after.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Stack " + count + " copies (" + after.size() + " blocks)"));
    }

    /** Mirrors a selected cuboid around its X or Z centre while preserving block orientation. */
    public static void mirror(LevelAccessor level, BlockRegion region, boolean alongX,
                              EditorHistory history) {
        checkSize(region);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        Map<BlockPos, BlockState> captured = new LinkedHashMap<>();
        forEach(region, pos -> captured.put(pos, level.getBlockState(pos)));
        captured.forEach((pos, state) -> {
            before.put(pos, state);
            int x = alongX ? region.minX() + region.maxX() - pos.getX() : pos.getX();
            int z = alongX ? pos.getZ() : region.minZ() + region.maxZ() - pos.getZ();
            BlockPos target = new BlockPos(x, pos.getY(), z);
            after.put(target, state.mirror(alongX ? Mirror.LEFT_RIGHT : Mirror.FRONT_BACK));
        });
        history.execute(new BlockSnapshotOperation(level, before, after,
            "Mirror selection along " + (alongX ? "X" : "Z")));
    }

    /** Paints a filled spherical brush, recording all affected states for undo. */
    public static int paintSphere(LevelAccessor level, BlockPos center, int radius, BlockState paint,
                                  EditorHistory history) {
        if (radius < 1 || radius > 24) throw new IllegalArgumentException("Brush radius must be 1-24");
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        int squared = radius * radius;
        for (int y = -radius; y <= radius; y++) {
            for (int z = -radius; z <= radius; z++) {
                for (int x = -radius; x <= radius; x++) {
                    if (x*x + y*y + z*z > squared) continue;
                    BlockPos pos = center.offset(x, y, z);
                    BlockState old = level.getBlockState(pos);
                    if (old.equals(paint)) continue;
                    if (before.size() >= MAX_BLOCKS_PER_OPERATION) throw new IllegalArgumentException("Brush exceeds the operation safety limit");
                    before.put(pos, old);
                    after.put(pos, paint);
                }
            }
        }
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Brush paint " + before.size() + " blocks"));
        return before.size();
    }

    /** Replaces blocks in a spherical brush only when they match the requested source state. */
    public static int replaceSphere(LevelAccessor level, BlockPos center, int radius, BlockState from,
                                    BlockState to, EditorHistory history) {
        if (radius < 1 || radius > 24) throw new IllegalArgumentException("Brush radius must be 1-24");
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        int squared = radius * radius;
        for (int y = -radius; y <= radius; y++) {
            for (int z = -radius; z <= radius; z++) {
                for (int x = -radius; x <= radius; x++) {
                    if (x*x + y*y + z*z > squared) continue;
                    BlockPos pos = center.offset(x, y, z);
                    BlockState old = level.getBlockState(pos);
                    if (!old.equals(from)) continue;
                    if (before.size() >= MAX_BLOCKS_PER_OPERATION) throw new IllegalArgumentException("Brush exceeds the operation safety limit");
                    before.put(pos, old);
                    after.put(pos, to);
                }
            }
        }
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Brush replace " + before.size() + " blocks"));
        return before.size();
    }


    /** Paints a cube brush centered on the target block. */
    public static int paintCube(LevelAccessor level, BlockPos center, int radius, BlockState paint,
                                EditorHistory history) {
        if (radius < 1 || radius > 15) throw new IllegalArgumentException("Cube brush radius must be 1-15");
        long volume = (long) (radius * 2 + 1) * (radius * 2 + 1) * (radius * 2 + 1);
        if (volume > MAX_BLOCKS_PER_OPERATION) throw new IllegalArgumentException("Cube brush exceeds the operation safety limit");
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        for (int y = -radius; y <= radius; y++) {
            for (int z = -radius; z <= radius; z++) {
                for (int x = -radius; x <= radius; x++) {
                    BlockPos pos = center.offset(x, y, z);
                    BlockState old = level.getBlockState(pos);
                    if (old.equals(paint)) continue;
                    before.put(pos, old);
                    after.put(pos, paint);
                }
            }
        }
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Cube brush paint " + before.size() + " blocks"));
        return before.size();
    }

    /** Replaces only matching blocks inside a cube brush. */
    public static int replaceCube(LevelAccessor level, BlockPos center, int radius, BlockState from,
                                  BlockState to, EditorHistory history) {
        if (radius < 1 || radius > 15) throw new IllegalArgumentException("Cube brush radius must be 1-15");
        long volume = (long) (radius * 2 + 1) * (radius * 2 + 1) * (radius * 2 + 1);
        if (volume > MAX_BLOCKS_PER_OPERATION) throw new IllegalArgumentException("Cube brush exceeds the operation safety limit");
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        for (int y = -radius; y <= radius; y++) {
            for (int z = -radius; z <= radius; z++) {
                for (int x = -radius; x <= radius; x++) {
                    BlockPos pos = center.offset(x, y, z);
                    BlockState old = level.getBlockState(pos);
                    if (!old.equals(from)) continue;
                    before.put(pos, old);
                    after.put(pos, to);
                }
            }
        }
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Cube brush replace " + before.size() + " blocks"));
        return before.size();
    }


    /** Raises or lowers a circular patch of terrain by one block per affected column. */
    public static int terrainAdjust(LevelAccessor level, BlockPos center, int radius, int direction,
                                    BlockState fill, EditorHistory history) {
        if (radius < 1 || radius > 24) throw new IllegalArgumentException("Terrain radius must be 1-24");
        if (direction != -1 && direction != 1) throw new IllegalArgumentException("Terrain direction must be -1 or 1");
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        int radiusSquared = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x*x + z*z > radiusSquared) continue;
                int worldX = center.getX() + x;
                int worldZ = center.getZ() + z;
                int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, worldX, worldZ);
                BlockPos target = direction > 0
                    ? new BlockPos(worldX, surfaceY, worldZ)
                    : new BlockPos(worldX, surfaceY - 1, worldZ);
                BlockState old = level.getBlockState(target);
                before.put(target, old);
                after.put(target, direction > 0 ? fill : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
        }
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            (direction > 0 ? "Raise" : "Lower") + " terrain"));
        return before.size();
    }


    /** Flattens a circular terrain area to the surface height at its centre. */
    public static int terrainFlatten(LevelAccessor level, BlockPos center, int radius, BlockState fill,
                                     EditorHistory history) {
        if (radius < 1 || radius > 24) throw new IllegalArgumentException("Terrain radius must be 1-24");
        int targetY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.getX(), center.getZ()) - 1;
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        int radiusSquared = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radiusSquared) continue;
                int worldX = center.getX() + x;
                int worldZ = center.getZ() + z;
                int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, worldX, worldZ) - 1;
                int low = Math.min(surfaceY, targetY);
                int high = Math.max(surfaceY, targetY);
                if (high - low > 64) throw new IllegalArgumentException("Flatten height difference exceeds 64 blocks");
                if (surfaceY > targetY) {
                    for (int y = targetY + 1; y <= surfaceY; y++) {
                        BlockPos pos = new BlockPos(worldX, y, worldZ);
                        before.put(pos, level.getBlockState(pos));
                        after.put(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    }
                } else if (surfaceY < targetY) {
                    for (int y = surfaceY + 1; y <= targetY; y++) {
                        BlockPos pos = new BlockPos(worldX, y, worldZ);
                        before.put(pos, level.getBlockState(pos));
                        after.put(pos, fill);
                    }
                }
                if (before.size() > MAX_BLOCKS_PER_OPERATION) throw new IllegalArgumentException("Flatten exceeds the operation safety limit");
            }
        }
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Flatten terrain (" + before.size() + " blocks)"));
        return before.size();
    }


    /** Smooths terrain height using a captured eight-neighbour average; all edits are one undo step. */
    public static int terrainSmooth(LevelAccessor level, BlockPos center, int radius, BlockState fill,
                                    EditorHistory history) {
        if (radius < 1 || radius > 24) throw new IllegalArgumentException("Terrain radius must be 1-24");
        Map<Long, Integer> heights = new LinkedHashMap<>();
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                int wx = center.getX() + x;
                int wz = center.getZ() + z;
                heights.put((((long) wx) << 32) ^ (wz & 0xffffffffL),
                    level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz) - 1);
            }
        }
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        int radiusSquared = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radiusSquared) continue;
                int wx = center.getX() + x;
                int wz = center.getZ() + z;
                int sum = 0;
                for (int ox = -1; ox <= 1; ox++) {
                    for (int oz = -1; oz <= 1; oz++) {
                        long key = (((long) (wx + ox)) << 32) ^ ((wz + oz) & 0xffffffffL);
                        sum += heights.get(key);
                    }
                }
                int targetY = Math.round(sum / 9.0f);
                int currentY = heights.get((((long) wx) << 32) ^ (wz & 0xffffffffL));
                if (Math.abs(targetY - currentY) > 32) throw new IllegalArgumentException("Terrain smoothing exceeds 32 blocks per column");
                int low = Math.min(targetY, currentY);
                int high = Math.max(targetY, currentY);
                if (currentY > targetY) {
                    for (int y = targetY + 1; y <= currentY; y++) {
                        BlockPos pos = new BlockPos(wx, y, wz);
                        before.put(pos, level.getBlockState(pos));
                        after.put(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    }
                } else if (currentY < targetY) {
                    for (int y = currentY + 1; y <= targetY; y++) {
                        BlockPos pos = new BlockPos(wx, y, wz);
                        before.put(pos, level.getBlockState(pos));
                        after.put(pos, fill);
                    }
                }
                if (before.size() > MAX_BLOCKS_PER_OPERATION) throw new IllegalArgumentException("Terrain smoothing exceeds the operation safety limit");
            }
        }
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Smooth terrain (" + before.size() + " blocks)"));
        return before.size();
    }

    /** Applies a conservative six-neighbour majority smoothing pass inside a selection. */
    public static int smooth(LevelAccessor level, BlockRegion region, EditorHistory history) {
        checkSize(region);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        Map<BlockPos, BlockState> after = new LinkedHashMap<>();
        forEach(region, pos -> {
            BlockState current = level.getBlockState(pos);
            Map<BlockState, Integer> counts = new LinkedHashMap<>();
            BlockPos[] neighbours = {pos.north(), pos.south(), pos.east(), pos.west(), pos.above(), pos.below()};
            for (BlockPos neighbour : neighbours) {
                BlockState candidate = level.getBlockState(neighbour);
                counts.merge(candidate, 1, Integer::sum);
            }
            BlockState majority = current;
            int best = 3;
            for (Map.Entry<BlockState, Integer> entry : counts.entrySet()) {
                if (entry.getValue() > best) {
                    best = entry.getValue();
                    majority = entry.getKey();
                }
            }
            if (!majority.equals(current)) {
                before.put(pos, current);
                after.put(pos, majority);
            }
        });
        if (!before.isEmpty()) history.execute(new BlockSnapshotOperation(level, before, after,
            "Smooth " + before.size() + " blocks"));
        return before.size();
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
