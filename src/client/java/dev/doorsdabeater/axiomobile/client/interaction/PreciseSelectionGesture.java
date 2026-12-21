package dev.doorsdabeater.axiomobile.client.interaction;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Converts screen-space freehand and lasso gestures into sets of hit blocks. */
public final class PreciseSelectionGesture {
    public enum Mode { NONE, FREEHAND, LASSO }
    private static final int MAX_SELECTED_BLOCKS = 4096;
    private static final int MAX_LASSO_SAMPLES = 12000;
    private static final double SAMPLE_SPACING = 3.0;
    private final List<ScreenPoint> path = new ArrayList<>();
    private final LinkedHashSet<BlockPos> selected = new LinkedHashSet<>();
    private Mode mode = Mode.NONE;

    public void begin(Mode nextMode, double x, double y) {
        cancel();
        if (nextMode == null || nextMode == Mode.NONE) return;
        mode = nextMode;
        addPoint(x, y);
        if (mode == Mode.FREEHAND) sample(x, y);
    }

    public void move(double x, double y) {
        if (mode == Mode.NONE) return;
        ScreenPoint previous = path.isEmpty() ? new ScreenPoint(x, y) : path.get(path.size() - 1);
        double distance = Math.hypot(x - previous.x(), y - previous.y());
        int steps = Math.max(1, Math.min(128, (int) Math.ceil(distance / SAMPLE_SPACING)));
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double sx = previous.x() + (x - previous.x()) * t;
            double sy = previous.y() + (y - previous.y()) * t;
            addPoint(sx, sy);
            if (mode == Mode.FREEHAND) sample(sx, sy);
        }
    }

    public Set<BlockPos> finish(Minecraft client, RaycastEngine raycast, long tick) {
        if (mode == Mode.LASSO && path.size() >= 3 && client != null && raycast != null) {
            var raw = path.stream().map(p -> new LassoGeometry.Point(p.x(), p.y())).toList();
            var polygon = LassoGeometry.simplify(raw, 1.0);
            double width = Math.max(1, client.getWindow().getGuiScaledWidth());
            double height = Math.max(1, client.getWindow().getGuiScaledHeight());
            double minY = Math.max(0, polygon.stream().mapToDouble(LassoGeometry.Point::y).min().orElse(0));
            double maxY = Math.min(height - 1, polygon.stream().mapToDouble(LassoGeometry.Point::y).max().orElse(0));
            int samples = 0;
            double area = width * Math.max(0, maxY - minY);
            double spacing = Math.max(4.0, Math.sqrt(area / (MAX_LASSO_SAMPLES * 0.75)));
            outer: for (double y = minY; y <= maxY; y += spacing) {
                for (var span : LassoGeometry.scanlineSpans(polygon, y)) {
                    double left = Math.max(0, span.left());
                    double right = Math.min(width - 1, span.right());
                    if (left > right) continue;
                    for (double x = left; x <= right; x += spacing) {
                        if (samples >= MAX_LASSO_SAMPLES || selected.size() >= MAX_SELECTED_BLOCKS) break outer;
                        samples++;
                        RaycastResult hit = raycast.updateAtScreenPos(client, ++tick, x, y, width, height,
                            client.options.fov().get());
                        if (hit.hit() && hit.blockPos() != null) addBlock(hit.blockPos());
                    }
                }
            }
            for (int i=0; i<polygon.size() && samples<MAX_LASSO_SAMPLES && selected.size()<MAX_SELECTED_BLOCKS; i++) {
                var a = polygon.get(i); var b = polygon.get((i+1)%polygon.size());
                int n = Math.max(1, (int)Math.ceil(Math.hypot(b.x()-a.x(), b.y()-a.y())/spacing));
                for (int j=0; j<=n && samples<MAX_LASSO_SAMPLES && selected.size()<MAX_SELECTED_BLOCKS; j++) {
                    double t=(double)j/n, x=a.x()+(b.x()-a.x())*t, y=a.y()+(b.y()-a.y())*t;
                    if (x<0 || y<0 || x>=width || y>=height) continue;
                    samples++;
                    RaycastResult hit = raycast.updateAtScreenPos(client, ++tick, x, y, width, height,
                        client.options.fov().get());
                    if (hit.hit() && hit.blockPos()!=null) addBlock(hit.blockPos());
                }
            }
        }
        Set<BlockPos> result = Set.copyOf(selected);
        cancel();
        return result;
    }

    public void cancel() {
        mode = Mode.NONE;
        path.clear();
        selected.clear();
    }
    public Mode mode() { return mode; }
    public List<ScreenPoint> path() { return List.copyOf(path); }
    public Set<BlockPos> previewBlocks() { return Set.copyOf(selected); }

    private void sample(double x, double y) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;
        double width = Math.max(1, client.getWindow().getGuiScaledWidth());
        double height = Math.max(1, client.getWindow().getGuiScaledHeight());
        RaycastResult hit = EditorInteractionController.getInstance().raycastEngine()
            .updateAtScreenPos(client, System.nanoTime(), x, y, width, height, client.options.fov().get());
        if (hit.hit() && hit.blockPos() != null) addBlock(hit.blockPos());
    }

    private void addBlock(BlockPos pos) {
        if (selected.size() < MAX_SELECTED_BLOCKS) selected.add(pos.immutable());
    }
    private void addPoint(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) return;
        ScreenPoint point = new ScreenPoint(x, y);
        if (path.isEmpty() || Math.hypot(path.get(path.size() - 1).x() - x,
            path.get(path.size() - 1).y() - y) >= 2.0) path.add(point);
    }
    public record ScreenPoint(double x, double y) {}
}
