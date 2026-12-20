package dev.doorsdabeater.axiomobile.editor;

import net.minecraft.core.BlockPos;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Immutable exact-block selection used by non-cuboid selection tools.
 *
 * <p>The lasso factory rasterizes a polygon on the X/Z plane and applies it
 * across an inclusive Y range. Block centers are tested with the even/odd
 * rule, so concave polygons are supported.</p>
 */
public final class SelectionMask {
    public static final int MAX_BLOCKS = 65_536;
    private static final long MAX_CANDIDATES = 1_000_000L;

    private final Set<BlockPos> blocks;
    private final BlockRegion bounds;

    private SelectionMask(Set<BlockPos> blocks, BlockRegion bounds) {
        this.blocks = Set.copyOf(blocks);
        this.bounds = bounds;
    }

    public static SelectionMask of(Collection<BlockPos> positions) {
        if (positions == null || positions.isEmpty()) {
            throw new IllegalArgumentException("A selection mask must contain at least one block");
        }
        if (positions.size() > MAX_BLOCKS) {
            throw new IllegalArgumentException("Selection exceeds the " + MAX_BLOCKS + " block safety limit");
        }

        Set<BlockPos> copy = new LinkedHashSet<>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos position : positions) {
            if (position == null) continue;
            BlockPos immutable = position.immutable();
            if (copy.add(immutable)) {
                minX = Math.min(minX, immutable.getX());
                minY = Math.min(minY, immutable.getY());
                minZ = Math.min(minZ, immutable.getZ());
                maxX = Math.max(maxX, immutable.getX());
                maxY = Math.max(maxY, immutable.getY());
                maxZ = Math.max(maxZ, immutable.getZ());
            }
        }
        if (copy.isEmpty()) throw new IllegalArgumentException("A selection mask must contain at least one block");
        return new SelectionMask(copy, BlockRegion.between(minX, minY, minZ, maxX, maxY, maxZ));
    }

    public static SelectionMask lasso(List<Point> polygon, int minY, int maxY) {
        if (polygon == null || polygon.size() < 3) {
            throw new IllegalArgumentException("A lasso requires at least three points");
        }
        if (minY > maxY) throw new IllegalArgumentException("minY must not exceed maxY");

        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (Point point : polygon) {
            if (point == null) throw new IllegalArgumentException("Lasso points cannot be null");
            minX = Math.min(minX, point.x());
            maxX = Math.max(maxX, point.x());
            minZ = Math.min(minZ, point.z());
            maxZ = Math.max(maxZ, point.z());
        }

        long candidates = ((long) maxX - minX + 1L)
            * ((long) maxZ - minZ + 1L)
            * ((long) maxY - minY + 1L);
        if (candidates > MAX_CANDIDATES) {
            throw new IllegalArgumentException("Lasso area exceeds the rasterization safety limit");
        }

        Set<BlockPos> selected = new LinkedHashSet<>();
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (containsPoint(polygon, x + 0.5, z + 0.5)) {
                        if (selected.size() == MAX_BLOCKS) {
                            throw new IllegalArgumentException("Lasso exceeds the " + MAX_BLOCKS + " block safety limit");
                        }
                        selected.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        if (selected.isEmpty()) throw new IllegalArgumentException("Lasso did not cover any block centers");
        return of(selected);
    }

    private static boolean containsPoint(List<Point> polygon, double x, double z) {
        boolean inside = false;
        for (int i = 0, j = polygon.size() - 1; i < polygon.size(); j = i++) {
            Point a = polygon.get(i), b = polygon.get(j);
            boolean crosses = (a.z() > z) != (b.z() > z);
            if (crosses) {
                double crossingX = (double) (b.x() - a.x()) * (z - a.z())
                    / (double) (b.z() - a.z()) + a.x();
                if (x < crossingX) inside = !inside;
            }
        }
        return inside;
    }

    public boolean contains(int x, int y, int z) {
        return blocks.contains(new BlockPos(x, y, z));
    }

    public Set<BlockPos> blocks() { return blocks; }
    public BlockRegion bounds() { return bounds; }
    public int size() { return blocks.size(); }

    public record Point(int x, int z) {}
}
