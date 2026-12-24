package il.shomer.app;
import android.accessibilityservice.AccessibilityService;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Puts an opaque, touch-eating cover over "Take control" in the Claude app. */
public class GuardService extends AccessibilityService {
    private static final String CLAUDE = "com.anthropic.claude";
    private static final int MAX_NODES = 4000;
    private static final long GAP = 120, POLL = 250;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final List<Cover> covers = new ArrayList<Cover>();
    private WindowManager wm;
    private boolean queued, inBrowser, claudeUp;
    private long lastScan, lastBack;
    private int backTries, seen;
    private boolean holds;
    private long lastExit;
    private final Runnable minute = new Runnable() { public void run() { holds = Store.lock(GuardService.this, 0).holds(); h.postDelayed(this, 60000); } };

    private static final class Cover { TextView v; WindowManager.LayoutParams lp; Rect want = new Rect(); }

    private final Runnable scan = new Runnable() { public void run() { h.removeCallbacks(this); queued = false; safeScan(); } };

    @Override protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        Store.serviceOn = true; live = this;
        minute.run();
        queue(0);
    }
    @Override public void onInterrupt() {}
    @Override public boolean onUnbind(android.content.Intent i) { stop(); return super.onUnbind(i); }
    @Override public void onDestroy() { stop(); super.onDestroy(); }
    private void stop() { Store.serviceOn = false; live = null; h.removeCallbacksAndMessages(null); trim(0); }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null) return;
        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && SystemClock.elapsedRealtime() < Store.diagUntil
                && e.getPackageName() != null && CLAUDE.contentEquals(e.getPackageName()) && e.getClassName() != null) {
            String n = e.getClassName().toString();
            Store.screen("screen " + n.substring(n.lastIndexOf('.') + 1));
        }
        boolean windows = e.getEventType() == AccessibilityEvent.TYPE_WINDOWS_CHANGED
                || e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
        CharSequence p = e.getPackageName();
        if (windows || !covers.isEmpty() || ours(p) || (holds && p != null && (Exits.settings(p.toString()) || Exits.launcher(p.toString()))))
            queue(Math.max(0, GAP - (SystemClock.uptimeMillis() - lastScan)));
    }
    private boolean ours(CharSequence p) {
        if (p == null) return false;
        String s = p.toString();
        return s.equals(CLAUDE) || (Store.testOpen && s.equals(getPackageName()));
    }
    private void queue(long d) { if (!queued) { queued = true; h.postDelayed(scan, d); } }

    private void safeScan() {
        lastScan = SystemClock.uptimeMillis();
        try { scanNow(); } catch (RuntimeException ignored) { /* the tree changed while we read it; the next pass repairs it */ }
        // While the browser panel is up, keep looking even if the app sends no events.
        if (!covers.isEmpty() || inBrowser || Store.testOpen) queue(POLL);
        else if (claudeUp) queue(900); // some screens change without telling anyone
    }

    private void scanNow() {
        List<Rect> take = new ArrayList<Rect>();
        List<AccessibilityNodeInfo> back = new ArrayList<AccessibilityNodeInfo>();
        boolean claude = false;
        List<AccessibilityWindowInfo> ws = getWindows();
        List<AccessibilityNodeInfo> roots = new ArrayList<AccessibilityNodeInfo>();
        for (AccessibilityWindowInfo w : ws) {
            if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo r = w.getRoot();
            if (r != null) roots.add(r);
        }
        if (roots.isEmpty()) { AccessibilityNodeInfo r = getRootInActiveWindow(); if (r != null) roots.add(r); }
        if (SystemClock.elapsedRealtime() < Store.diagUntil) {
            StringBuilder b = new StringBuilder();
            for (AccessibilityNodeInfo r : roots) if (r.getPackageName() != null && r.getPackageName().toString().contains("claude")) b.append(r.getPackageName()).append(' ');
            if (b.length() > 0) Store.windows = b.toString().trim();
        }
        for (AccessibilityNodeInfo r : roots) {
            if (r.getPackageName() == null) continue;
            if (!ours(r.getPackageName())) { if (holds) exits(r); continue; }
            boolean c = CLAUDE.contentEquals(r.getPackageName());
            claude |= c;
            seen = 0;
            walk(r, c, take, back);
            if (c && SystemClock.elapsedRealtime() < Store.diagUntil) {
                Rect b = new Rect(); r.getBoundsInScreen(b);
                int[] m = new int[3]; count(r, m);
                Store.screen("window " + b.width() + "x" + b.height() + " parts " + (m[0] / 10 * 10) + (m[0] < 10 ? "+" + m[0] : "") + " text " + (m[1] > 9 ? "many" : "" + m[1]) + " tap " + (m[2] > 9 ? "many" : "" + m[2]));
            }
            if (c) { Store.sawClaude = System.currentTimeMillis(); Store.nodes = seen; }
        }
        while (take.size() > 2) take.remove(take.size() - 1); // there is one such button; never cover a whole screen
        claudeUp = claude;
        inBrowser = claude && (!take.isEmpty() || !back.isEmpty());
        show(take, claude);
        if (!back.isEmpty()) giveBack(back.get(0)); else backTries = 0;
    }

    private void walk(AccessibilityNodeInfo n, boolean claude, List<Rect> take, List<AccessibilityNodeInfo> back) {
        if (n == null || ++seen > MAX_NODES) return;
        int k = Labels.kind(n.getText());
        if (k == Labels.NONE) k = Labels.kind(n.getContentDescription());
        if (claude && SystemClock.elapsedRealtime() < Store.diagUntil) { note(n, n.getText()); note(n, n.getContentDescription()); }
        if (k != Labels.NONE && n.isVisibleToUser()) {
            AccessibilityNodeInfo b = button(n);
            if (b != null) {
                Rect r = new Rect(); b.getBoundsInScreen(r);
                if (k == Labels.HAND_BACK) { if (claude) back.add(b); }
                else if (r.width() > 0 && r.height() > 0 && !covered(take, r)) take.add(r);
            } else if (k == Labels.TAKE && (Labels.exact(n.getText()) || Labels.exact(n.getContentDescription()))) {
                // The label is there but nothing around it is marked as tappable: cover the label with a finger's margin.
                Rect r = new Rect(); n.getBoundsInScreen(r);
                if (r.width() > 0 && r.height() > 0 && r.height() <= dp(76)) { r.inset(-dp(20), -dp(12)); if (!covered(take, r)) take.add(r); }
            }
        }
        for (int i = 0, c = n.getChildCount(); i < c; i++) walk(n.getChild(i), claude, take, back);
    }
    /** While locked, leaves any system screen that could switch the guard off or remove it. */
    private void exits(AccessibilityNodeInfo r) {
        String p = r.getPackageName().toString();
        if (!Exits.settings(p) && !Exits.launcher(p)) return;
        List<String> t = new ArrayList<String>();
        seen = 0; texts(r, t);
        if (!Exits.blocks(p, t, seen)) return;
        holds = Store.lock(this, 0).holds(); // the wait may have just ended
        long now = SystemClock.uptimeMillis();
        if (!holds || now - lastExit < 300) return;
        performGlobalAction(GLOBAL_ACTION_HOME);
        if (now - lastExit > 3000) android.widget.Toast.makeText(this, "השומר נעול. אפשר לבקש פתיחה באפליקציה.", android.widget.Toast.LENGTH_LONG).show();
        lastExit = now;
        queue(POLL);
    }
    private void texts(AccessibilityNodeInfo n, List<String> t) {
        if (n == null || ++seen > MAX_NODES) return;
        if (n.getText() != null) t.add(n.getText().toString());
        if (n.getContentDescription() != null) t.add(n.getContentDescription().toString());
        for (int i = 0, c = n.getChildCount(); i < c; i++) texts(n.getChild(i), t);
    }
    static volatile GuardService live;
    void look() { h.post(scan); }
    void relock() { h.post(new Runnable() { public void run() { holds = Store.lock(GuardService.this, 0).holds(); } }); }
    private void count(AccessibilityNodeInfo n, int[] m) {
        if (n == null || ++m[0] > 1500) return;
        if (n.getText() != null || n.getContentDescription() != null) m[1]++;
        if (n.isClickable()) m[2]++;
        for (int i = 0, c = n.getChildCount(); i < c; i++) count(n.getChild(i), m);
    }
    private void note(AccessibilityNodeInfo n, CharSequence t) {
        if (t == null) return;
        String s = t.toString().trim();
        if (Labels.related(s) && s.length() <= 40) {
            Rect r = new Rect(); n.getBoundsInScreen(r);
            Store.note(s + " [" + (n.isClickable() ? "c" : "-") + (button(n) != null ? "b" : "-") + (n.isVisibleToUser() ? "v" : "-") + " " + Math.round(r.height() / getResources().getDisplayMetrics().density) + "]");
        } else if (button(n) != null) Store.note(s);
    }
    private static boolean covered(List<Rect> l, Rect r) { for (Rect x : l) if (x.contains(r)) return true; return false; }

    /** The tappable element holding the label; null for ordinary text, such as a chat message that mentions it. */
    private AccessibilityNodeInfo button(AccessibilityNodeInfo n) {
        Rect r = new Rect();
        AccessibilityNodeInfo x = n;
        for (int i = 0; i < 4 && x != null; i++, x = x.getParent()) {
            x.getBoundsInScreen(r);
            if (r.height() > dp(76)) return null; // a card or a row, not a button
            if (x.isClickable()) return x;
        }
        return null;
    }

    /** Control was taken before the cover appeared: press "Hand back", then Back if that did not help. */
    private void giveBack(AccessibilityNodeInfo b) {
        long now = SystemClock.uptimeMillis();
        if (now - lastBack < 1200) return;
        lastBack = now;
        if (backTries == 0) Store.blocked(this);
        if (backTries++ < 3) b.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        else performGlobalAction(GLOBAL_ACTION_BACK);
    }

    private void show(List<Rect> rs, boolean claude) {
        boolean fresh = covers.isEmpty() && !rs.isEmpty();
        for (int i = 0; i < rs.size(); i++) {
            Rect r = new Rect(rs.get(i)); r.inset(-dp(4), -dp(4));
            if (i < covers.size()) place(covers.get(i), r); else add(r);
        }
        trim(rs.size());
        if (fresh && !covers.isEmpty()) { if (claude) Store.blocked(this); else Store.testCovered = true; }
    }
    private void trim(int n) {
        while (covers.size() > n) {
            Cover c = covers.remove(covers.size() - 1);
            try { wm.removeViewImmediate(c.v); } catch (RuntimeException ignored) {}
        }
    }
    private void add(Rect r) {
        final Cover c = new Cover();
        c.v = new TextView(this);
        c.v.setText("חסום"); c.v.setTextColor(Color.WHITE); c.v.setGravity(Gravity.CENTER);
        c.v.setTypeface(Typeface.DEFAULT_BOLD); c.v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        c.v.setIncludeFontPadding(false); c.v.setSingleLine(true);
        GradientDrawable bg = new GradientDrawable(); bg.setColor(0xFF1A73E8); bg.setCornerRadius(dp(14));
        c.v.setBackground(bg);
        c.v.setClickable(true); // swallows the tap
        c.lp = new WindowManager.LayoutParams(r.width(), r.height(), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
        c.lp.gravity = Gravity.TOP | Gravity.LEFT; c.lp.x = r.left; c.lp.y = r.top; c.want.set(r);
        if (Build.VERSION.SDK_INT >= 28) try {
            WindowManager.LayoutParams.class.getField("layoutInDisplayCutoutMode").setInt(c.lp, Build.VERSION.SDK_INT >= 30 ? 3 : 1);
        } catch (Exception ignored) {}
        c.v.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int a, int b, int d, int e, int f, int g, int i, int j) {
                h.post(new Runnable() { public void run() { correct(c); } });
            }
        });
        wm.addView(c.v, c.lp);
        covers.add(c);
    }
    private void place(Cover c, Rect r) {
        if (!r.equals(c.want)) {
            c.lp.x += r.left - c.want.left; c.lp.y += r.top - c.want.top;
            c.lp.width = r.width(); c.lp.height = r.height(); c.want.set(r);
            wm.updateViewLayout(c.v, c.lp);
        } else correct(c);
    }
    /** Status bar and camera cut-out can shift the window; move it by the measured difference. */
    private void correct(Cover c) {
        if (!covers.contains(c) || !c.v.isAttachedToWindow()) return;
        int[] at = new int[2]; c.v.getLocationOnScreen(at);
        int dx = c.want.left - at[0], dy = c.want.top - at[1];
        if ((dx != 0 || dy != 0) && Math.abs(dx) < dp(200) && Math.abs(dy) < dp(200)) {
            c.lp.x += dx; c.lp.y += dy;
            try { wm.updateViewLayout(c.v, c.lp); } catch (RuntimeException ignored) {}
        }
    }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
