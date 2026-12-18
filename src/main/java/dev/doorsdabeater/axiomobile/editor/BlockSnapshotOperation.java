package dev.doorsdabeater.axiomobile.editor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/** Applies a captured set of block states and can restore the exact previous states. */
public final class BlockSnapshotOperation implements EditorOperation {
    private final LevelAccessor level;
    private final Map<BlockPos, BlockState> before;
    private final Map<BlockPos, BlockState> after;
    private final String description;

    public BlockSnapshotOperation(LevelAccessor level, Map<BlockPos, BlockState> before,
                                  Map<BlockPos, BlockState> after, String description) {
        this.level = level;
        this.before = Map.copyOf(before);
        this.after = Map.copyOf(after);
        this.description = description;
        if (!this.before.keySet().equals(this.after.keySet())) {
            throw new IllegalArgumentException("Before and after snapshots must cover the same positions");
        }
    }

    @Override
    public void apply() {
        after.forEach((pos, state) -> level.setBlock(pos, state, 3));
    }

    @Override
    public void revert() {
        before.forEach((pos, state) -> level.setBlock(pos, state, 3));
    }

    @Override
    public String description() { return description; }
}
