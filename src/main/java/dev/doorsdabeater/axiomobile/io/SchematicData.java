package dev.doorsdabeater.axiomobile.io;

import java.util.List;

/** Normalized, format-independent schematic representation. Coordinates are relative to origin. */
public record SchematicData(int width, int height, int length, List<Block> blocks, String sourceFormat) {
    public SchematicData {
        if (width < 1 || height < 1 || length < 1) throw new IllegalArgumentException("Invalid schematic dimensions");
        long volume = (long) width * height * length;
        if (volume > 16_777_216L) throw new IllegalArgumentException("Schematic exceeds the 16,777,216 block safety limit");
        blocks = List.copyOf(blocks);
    }

    public record Block(int x, int y, int z, String state) {
        public Block {
            if (state == null || state.isBlank()) throw new IllegalArgumentException("Block state is empty");
        }
    }

    public long volume() { return (long) width * height * length; }
}
