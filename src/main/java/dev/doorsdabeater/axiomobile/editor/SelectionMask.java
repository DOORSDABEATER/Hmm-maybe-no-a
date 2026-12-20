package dev.doorsdabeater.axiomobile.editor;

import net.minecraft.core.BlockPos;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Immutable exact-block selection for non-cuboid selection tools. */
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
        Set<BlockPos> copy = new LinkedHashSet<>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos position : positions) {
            if (position == null) continue;
            BlockPos immutable = position.immutable();
            if (copy.add(immutable)) {
                if (copy.size() > MAX_BLOCKS) {
                    throw new IllegalArgumentException("Selection exceeds the " + MAX_BLOCKS + " block safety limit");
                }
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

    /** Rasterizes a polygon on X/Z block coordinates through the inclusive Y range. */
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

        final long candidates;
        try {
            long width = Math.addExact(Math.subtractExact((long) maxX, minX), 1L);
            long depth = Math.addExact(Math.subtractExact((long) maxZ, minZ), 1L);
            long height = Math.addExact(Math.subtractExact((long) maxY, minY), 1L);
            candidates = Math.multiplyExact(Math.multiplyExact(width, depth), height);
        } catch (ArithmeticException overflow) {
            throw new IllegalArgumentException("Lasso area exceeds the rasterization safety limit", overflow);
        }
        if (candidates > MAX_CANDIDATES) {
            throw new IllegalArgumentException("Lasso area exceeds the rasterization safety limit");
        }

        Set<BlockPos> selected = new LinkedHashSet<>();
        for (long y = minY; y <= (long) maxY; y++) {
            for (long x = minX; x <= (long) maxX; x++) {
                for (long z = minZ; z <= (long) maxZ; z++) {
                    if (containsPoint(polygon, x + 0.5, z + 0.5)) {
                        selected.add(new BlockPos((int) x, (int) y, (int) z));
                        if (selected.size() > MAX_BLOCKS) {
                            throw new IllegalArgumentException("Lasso exceeds the " + MAX_BLOCKS + " block safety limit");
                        }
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
            if ((a.z() > z) != (b.z() > z)) {
                double crossingX = ((double) b.x() - a.x()) * (z - a.z())
                    / ((double) b.z() - a.z()) + a.x();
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
