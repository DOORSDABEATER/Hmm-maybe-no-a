package dev.doorsdabeater.axiomobile.editor;

/** Immutable, inclusive cuboid selection in world block coordinates. */
public record BlockRegion(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    public BlockRegion {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("Region minimum must not exceed maximum");
        }
    }

    public static BlockRegion between(int x1, int y1, int z1, int x2, int y2, int z2) {
        return new BlockRegion(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
            Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
    }

    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public long volume() {
        return ((long) maxX - minX + 1L) * ((long) maxY - minY + 1L) * ((long) maxZ - minZ + 1L);
    }

    public BlockRegion translate(int dx, int dy, int dz) {
        return new BlockRegion(Math.addExact(minX, dx), Math.addExact(minY, dy), Math.addExact(minZ, dz),
            Math.addExact(maxX, dx), Math.addExact(maxY, dy), Math.addExact(maxZ, dz));
    }
}
