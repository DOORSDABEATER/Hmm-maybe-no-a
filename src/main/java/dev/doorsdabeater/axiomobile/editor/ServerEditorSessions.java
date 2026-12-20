package dev.doorsdabeater.axiomobile.editor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;\nimport java.util.ArrayList;\nimport java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/** Per-player server-authoritative editing state. */
public final class ServerEditorSessions {
    private static final ConcurrentHashMap<UUID, State> STATES = new ConcurrentHashMap<>();
    private ServerEditorSessions() {}

    public static State get(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), ignored -> new State());
    }

    public static final class State {
        private BlockPos first;
        private BlockPos second;
        private BlockClipboard clipboard;\n        private final List<SelectionMask.Point> lassoPoints = new ArrayList<>();\n        private SelectionMask selectionMask;
        private final EditorHistory history = new EditorHistory(100);

        public void markFirst(BlockPos pos) { first = pos == null ? null : pos.immutable(); selectionMask = null; }
        public void markSecond(BlockPos pos) { second = pos == null ? null : pos.immutable(); selectionMask = null; }
        public BlockPos first() { return first; }
        public BlockPos second() { return second; }
        public BlockRegion selection() {
            if (first == null || second == null) throw new IllegalStateException("Mark both selection corners first");
            return BlockRegion.between(first.getX(), first.getY(), first.getZ(),
                second.getX(), second.getY(), second.getZ());
        }
        public BlockClipboard clipboard() { return clipboard; }
        public void setClipboard(BlockClipboard clipboard) { this.clipboard = clipboard; }
        public EditorHistory history() { return history; }
    }
}
