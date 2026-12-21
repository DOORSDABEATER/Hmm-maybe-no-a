package dev.doorsdabeater.axiomobile.client.interaction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Screen-space geometry. Even-odd fill handles concave and self-crossing paths. */
public final class LassoGeometry {
    private LassoGeometry() {}
    public record Point(double x, double y) {}
    public record Span(double left, double right) {}

    private static double distanceSquared(Point p, Point a, Point b) {
        double dx = b.x-a.x, dy = b.y-a.y;
        double len = dx*dx + dy*dy;
        double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((p.x-a.x)*dx+(p.y-a.y)*dy)/len));
        double x = p.x-(a.x+t*dx), y = p.y-(a.y+t*dy);
        return x*x+y*y;
    }

    /** Iterative Ramer-Douglas-Peucker; preserves endpoints. */
    public static List<Point> simplify(List<Point> points, double tolerance) {
        if (points.size() < 3) return List.copyOf(points);
        boolean[] keep = new boolean[points.size()];
        keep[0] = keep[points.size()-1] = true;
        var stack = new java.util.ArrayDeque<int[]>();
        stack.push(new int[]{0, points.size()-1});
        double limit = Math.max(0, tolerance)*Math.max(0, tolerance);
        while (!stack.isEmpty()) {
            int[] range = stack.pop();
            int a = range[0], b = range[1], best = -1;
            double max = limit;
            for (int i=a+1; i<b; i++) {
                double d = distanceSquared(points.get(i), points.get(a), points.get(b));
                if (d > max) { max=d; best=i; }
            }
            if (best >= 0) {
                keep[best] = true;
                stack.push(new int[]{a,best}); stack.push(new int[]{best,b});
            }
        }
        var result = new ArrayList<Point>();
        for (int i=0; i<points.size(); i++) if (keep[i]) result.add(points.get(i));
        return List.copyOf(result);
    }

    /** Half-open edges prevent double counting vertices. Horizontal edges are ignored. */
    public static List<Span> scanlineSpans(List<Point> polygon, double y) {
        if (polygon.size()<3 || !Double.isFinite(y)) return List.of();
        var crossings = new ArrayList<Double>();
        Point a = polygon.get(polygon.size()-1);
        for (Point b : polygon) {
            if ((a.y > y) != (b.y > y))
                crossings.add(a.x + (y-a.y)*(b.x-a.x)/(b.y-a.y));
            a=b;
        }
        crossings.sort(Comparator.naturalOrder());
        var spans = new ArrayList<Span>();
        for (int i=0; i+1<crossings.size(); i+=2)
            spans.add(new Span(crossings.get(i), crossings.get(i+1)));
        return List.copyOf(spans);
    }

    /** Includes points within epsilon of any polygon edge. */
    public static boolean containsOrTouches(List<Point> polygon, double x, double y, double epsilon) {
        if (polygon.size()<3) return false;
        Point p = new Point(x,y), a = polygon.get(polygon.size()-1);
        double e = Math.max(0, epsilon);
        for (Point b : polygon) {
            if (distanceSquared(p,a,b) <= e*e) return true;
            a=b;
        }
        for (Span s : scanlineSpans(polygon,y)) if (x >= s.left && x <= s.right) return true;
        return false;
    }
}
