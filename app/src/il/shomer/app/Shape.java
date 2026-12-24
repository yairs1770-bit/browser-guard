package il.shomer.app;
import java.util.ArrayList;
import java.util.List;
/** Rectangle arithmetic for the shield. Each rectangle is {left, top, right, bottom}. */
final class Shape {
    private Shape() {}
    /** The card, grown up and down by pad, kept inside the scrolling area, minus buttons that lie on top of it. */
    static List<int[]> shield(int[] card, int pad, int[] area, List<int[]> holes) {
        List<int[]> out = new ArrayList<int[]>();
        int[] r = {Math.max(card[0], area[0]), Math.max(card[1] - pad, area[1]), Math.min(card[2], area[2]), Math.min(card[3] + pad, area[3])};
        if (r[2] <= r[0] || r[3] <= r[1]) return out;
        out.add(r);
        for (int[] h : holes) {
            List<int[]> next = new ArrayList<int[]>();
            for (int[] x : out) cut(x, h, next);
            if (next.size() > 6) break;
            out = next;
        }
        return out;
    }
    static void cut(int[] a, int[] h, List<int[]> to) {
        if (h[0] >= a[2] || h[2] <= a[0] || h[1] >= a[3] || h[3] <= a[1]) { to.add(a); return; }
        if (h[1] > a[1]) to.add(new int[]{a[0], a[1], a[2], h[1]});
        if (h[3] < a[3]) to.add(new int[]{a[0], h[3], a[2], a[3]});
        int t = Math.max(a[1], h[1]), b = Math.min(a[3], h[3]);
        if (h[0] > a[0]) to.add(new int[]{a[0], t, h[0], b});
        if (h[2] < a[2]) to.add(new int[]{h[2], t, a[2], b});
    }
}
