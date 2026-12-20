package dev.doorsdabeater.axiomobile.editor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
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
        private BlockClipboard clipboard;
        private final List<SelectionMask.Point> lassoPoints = new ArrayList<>();
        private SelectionMask selectionMask;
        private final EditorHistory history = new EditorHistory(100);

        public void markFirst(BlockPos pos) { first = pos == null ? null : pos.immutable(); selectionMask = null; }
        public void markSecond(BlockPos pos) { second = pos == null ? null : pos.immutable(); selectionMask = null; }
        public void clearLassoPoints() { lassoPoints.clear(); selectionMask = null; }
        public void addLassoPoint(int x, int z) {
            if (lassoPoints.size() >= 256) throw new IllegalArgumentException("Lasso is limited to 256 points");
            SelectionMask.Point point = new SelectionMask.Point(x, z);
            if (lassoPoints.isEmpty() || !lassoPoints.get(lassoPoints.size() - 1).equals(point)) {
                lassoPoints.add(point);
            }
        }
        public void finishLasso(int minY, int maxY) {
            selectionMask = SelectionMask.lasso(List.copyOf(lassoPoints), minY, maxY);
            first = new BlockPos(selectionMask.bounds().minX(), selectionMask.bounds().minY(), selectionMask.bounds().minZ());
            second = new BlockPos(selectionMask.bounds().maxX(), selectionMask.bounds().maxY(), selectionMask.bounds().maxZ());
        }
        public SelectionMask selectionMask() { return selectionMask; }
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
