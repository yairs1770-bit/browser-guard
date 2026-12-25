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

/** Closes Claude's browser window as soon as it opens, and while locked closes the screens that could remove the guard. */
public class GuardService extends AccessibilityService {
    private static final String CLAUDE = "com.anthropic.claude";
    private static final int MAX_NODES = 4000;
    private static final long GAP = 60, POLL = 250;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final List<Cover> covers = new ArrayList<Cover>();
    private WindowManager wm;
    private boolean queued, inBrowser, claudeUp;
    private long lastScan, lastBack;
    private int backTries, seen;
    private boolean holds;
    private long lastExit;
    private final Runnable minute = new Runnable() { public void run() {
        Lock l = Store.lock(GuardService.this, 0);
        if (holds && !l.holds()) android.widget.Toast.makeText(GuardService.this, "שומר הדפדפן לא נעול עכשיו. אפשר לכבות, להסיר או לעדכן אותו.", android.widget.Toast.LENGTH_LONG).show();
        holds = l.holds();
        h.postDelayed(this, l.mode == Lock.WAITING ? Math.max(1000, Math.min(60000, l.left + 200)) : 60000);
    } };

    // The browser window is the one Claude marks as not to be captured. Android says so when asked for a picture of it.
    private static final int SECURE = 6;
    private final List<Integer> claudeWindows = new ArrayList<Integer>();
    private boolean asking, looping;
    private long nextAsk, lastClose, cardAt, tapAt;
    private boolean hinted;
    private String screen = "", chatScreen = "", tapped = "", words = "", viewer = "", maybe = "";
    private int sure;
    private boolean cardSeen, cardNow, sealed, isBrowser, viewerWords;
    private int closeTries;
    private final Runnable watch = new Runnable() { public void run() { watch(); } };

    private static final class Cover { TextView v; WindowManager.LayoutParams lp; Rect want = new Rect(); long last; }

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
    private void stop() { Store.serviceOn = false; live = null; h.removeCallbacksAndMessages(null); ungate(); trim(0); }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null) return;
        if (e.getPackageName() != null && CLAUDE.contentEquals(e.getPackageName())) {
            if (e.getEventType() == AccessibilityEvent.TYPE_VIEW_CLICKED) {
                StringBuilder b = new StringBuilder();
                if (e.getContentDescription() != null) b.append(e.getContentDescription());
                for (CharSequence t : e.getText()) if (t != null) b.append(b.length() > 0 ? " " : "").append(t);
                tapped = b.length() > 40 ? "" : b.toString();
                if (Labels.hint(b)) tapAt = SystemClock.uptimeMillis();
            }
            if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && e.getClassName() != null && e.getClassName().toString().startsWith(CLAUDE)) screen = e.getClassName().toString();
        }
        if (e.getPackageName() != null && CLAUDE.contentEquals(e.getPackageName())) hurry(e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ? 0 : 150);
        boolean windows = e.getEventType() == AccessibilityEvent.TYPE_WINDOWS_CHANGED
                || e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
        CharSequence p = e.getPackageName();
        if (holds && p != null && Exits.installer(p.toString()) && (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || e.getWindowId() != cleared)) gate();
        // The tap that leads to such a window is seen before the window itself exists.
        if (holds && p != null && e.getEventType() == AccessibilityEvent.TYPE_VIEW_CLICKED && (Exits.settings(p.toString()) || Exits.launcher(p.toString())) && Exits.leads(e.getText(), e.getContentDescription())) gate();
        if (windows || !covers.isEmpty() || ours(p) || (holds && p != null && (Exits.settings(p.toString()) || Exits.launcher(p.toString()))))
            queue(Math.max(0, GAP - (SystemClock.uptimeMillis() - lastScan)));
    }
    private static boolean ours(CharSequence p) { return p != null && CLAUDE.contentEquals(p); }
    private void queue(long d) { if (!queued) { queued = true; h.postDelayed(scan, d); } }

    private void safeScan() {
        lastScan = SystemClock.uptimeMillis();
        try { scanNow(); } catch (RuntimeException ignored) { /* the tree changed while we read it; the next pass repairs it */ }
        // While the browser panel is up, keep looking even if the app sends no events.
        if (!covers.isEmpty() || inBrowser) queue(POLL);
        else if (claudeUp) queue(900); // some screens change without telling anyone
    }

    private void scanNow() {
        List<Rect> take = new ArrayList<Rect>();
        List<AccessibilityNodeInfo> back = new ArrayList<AccessibilityNodeInfo>();
        boolean claude = false;
        cardSeen = false;
        List<AccessibilityWindowInfo> ws = getWindows();
        List<AccessibilityNodeInfo> roots = new ArrayList<AccessibilityNodeInfo>();
        claudeWindows.clear();
        for (AccessibilityWindowInfo w : ws) {
            if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo r = w.getRoot();
            if (r != null) roots.add(r);
            if (r == null ? claudeUp && w.isActive() : r.getPackageName() != null && CLAUDE.contentEquals(r.getPackageName())) claudeWindows.add(w.getId());
        }
        if (roots.isEmpty()) { AccessibilityNodeInfo r = getRootInActiveWindow(); if (r != null) roots.add(r); }
        for (AccessibilityNodeInfo r : roots) {
            if (r.getPackageName() == null) continue;
            if (!ours(r.getPackageName())) { if (holds) exits(r); continue; }
            claude = true;
            seen = 0; walk(r, take, back);
            if (!sealed) { hinted = false; words = ""; }
            seen = 0; look(r);
            Store.sawClaude = System.currentTimeMillis(); Store.nodes = seen;
        }
        while (take.size() > 2) take.remove(take.size() - 1); // there is one such button; never cover a whole screen
        claudeUp = claude;
        inBrowser = claude && (!take.isEmpty() || !back.isEmpty());
        show(take);
        viewerWords = !take.isEmpty() || !back.isEmpty() || (sealed && cardSeen);
        cardNow = cardSeen || (hinted && !sealed);
        if (cardNow) cardAt = SystemClock.uptimeMillis();
        if (!claudeWindows.isEmpty()) hurry(windowsNew() ? 0 : 1500);
        if (!back.isEmpty()) giveBack(back.get(0)); else backTries = 0;
    }

    private void walk(AccessibilityNodeInfo n, List<Rect> take, List<AccessibilityNodeInfo> back) {
        if (n == null || ++seen > MAX_NODES) return;
        int k = Labels.kind(n.getText());
        if (k == Labels.NONE) k = Labels.kind(n.getContentDescription());
        if (k != Labels.NONE && n.isVisibleToUser()) {
            AccessibilityNodeInfo b = button(n);
            if (b != null) {
                Rect r = new Rect(); b.getBoundsInScreen(r);
                if (k == Labels.HAND_BACK) back.add(b);
                else if (r.width() > 0 && r.height() > 0 && !covered(take, r)) take.add(r);
            } else if (k == Labels.TAKE && (Labels.exact(n.getText()) || Labels.exact(n.getContentDescription()))) {
                // The label is there but nothing around it is marked as tappable: cover the label with a finger's margin.
                Rect r = new Rect(); n.getBoundsInScreen(r);
                if (r.width() > 0 && r.height() > 0 && r.height() <= dp(76)) { r.inset(-dp(20), -dp(12)); if (!covered(take, r)) take.add(r); }
            }
        }
        for (int i = 0, c = n.getChildCount(); i < c; i++) walk(n.getChild(i), take, back);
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
        if (!holds) { ungate(); return; }
        if (now - lastExit < 300) return;
        // Back really closes the page. Going home would leave it waiting inside Settings or a file manager, which would then be thrown out each time it is opened.
        exitTries = now - lastExit > 1500 ? 1 : exitTries + 1;
        performGlobalAction(exitTries <= 3 ? GLOBAL_ACTION_BACK : GLOBAL_ACTION_HOME);
        if (now - lastExit > 3000) android.widget.Toast.makeText(this, "השומר נעול. כדי לכבות, להסיר או לעדכן אותו, בקש פתיחה באפליקציה.", android.widget.Toast.LENGTH_LONG).show();
        lastExit = now;
        gate();
        queue(POLL);
    }
    private View gate;
    private long gateAt, gateUntil, rest;
    private int exitTries;
    private int cleared = -1, buttons;
    private final Runnable judge = new Runnable() { public void run() { judge(); } };
    /** While locked, a window that could remove the guard takes no taps until it is known which app it is about, and none at all if it is about this one. */
    private void gate() {
        long now = SystemClock.uptimeMillis();
        if (gate == null) {
            if (now < rest) return;
            View v = new View(this);
            v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            v.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View x, android.view.MotionEvent e) { return true; } });
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
            try { wm.addView(v, lp); gate = v; gateAt = now; } catch (RuntimeException ignored) { return; }
        }
        gateUntil = now + 1500;
        h.removeCallbacks(judge); h.postDelayed(judge, 20);
    }
    private void ungate() {
        h.removeCallbacks(judge);
        if (gate != null) try { wm.removeViewImmediate(gate); } catch (RuntimeException ignored) {}
        gate = null;
    }
    private void judge() {
        if (gate == null) return;
        long now = SystemClock.uptimeMillis();
        // Whatever happens, the screen is never held for longer than this.
        if (!holds || now - gateAt > 6000) { rest = now + 500; ungate(); return; }
        try {
            boolean asks = false;
            for (AccessibilityWindowInfo w : getWindows()) {
                AccessibilityNodeInfo r = w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION ? w.getRoot() : null;
                if (r == null || r.getPackageName() == null) continue;
                String p = r.getPackageName().toString();
                if (!Exits.settings(p) && !Exits.launcher(p)) continue;
                List<String> t = new ArrayList<String>();
                seen = buttons = 0; texts(r, t);
                if (Exits.blocks(p, t, seen)) { exits(r); if (gate != null) { gateUntil = now + 450; h.postDelayed(judge, 60); } return; }
                // A question with its two buttons, about another app: not ours to touch.
                if (Exits.installer(p) && buttons >= 2) { cleared = w.getId(); asks = true; }
            }
            if (asks) { ungate(); return; }
        } catch (RuntimeException ignored) { /* the window changed while it was read */ }
        if (now > gateUntil) ungate(); else h.postDelayed(judge, 40);
    }
    private void texts(AccessibilityNodeInfo n, List<String> t) {
        if (n == null || ++seen > MAX_NODES) return;
        if (n.isClickable()) buttons++;
        if (n.getText() != null) t.add(n.getText().toString());
        if (n.getContentDescription() != null) t.add(n.getContentDescription().toString());
        for (int i = 0, c = n.getChildCount(); i < c; i++) texts(n.getChild(i), t);
    }
    static volatile GuardService live;
    void relock() { h.post(new Runnable() { public void run() { h.removeCallbacks(minute); minute.run(); } }); }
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

    private final List<Integer> known = new ArrayList<Integer>();
    private boolean windowsNew() { boolean n = !known.containsAll(claudeWindows); known.clear(); known.addAll(claudeWindows); return n; }
    /** Makes sure the next look at the window happens no later than this many milliseconds from now. */
    private void hurry(long in) {
        if (Build.VERSION.SDK_INT < 34) return;
        long at = SystemClock.uptimeMillis() + in;
        if (looping && nextAsk <= at) return;
        looping = true; nextAsk = at; h.removeCallbacks(watch); h.postDelayed(watch, in);
    }
    private void watch() {
        looping = false;
        if (asking) return;
        int id = front();
        if (id >= 0) ask(id);
    }
    /** The Claude window the person is looking at right now, or -1. A window that is on its way out does not count. */
    private int front() {
        try {
            for (AccessibilityWindowInfo w : getWindows()) {
                if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION || !w.isActive()) continue;
                AccessibilityNodeInfo r = w.getRoot();
                if (r == null ? claudeUp : r.getPackageName() != null && CLAUDE.contentEquals(r.getPackageName())) return w.getId();
            }
        } catch (RuntimeException ignored) {}
        return -1;
    }
    /** Asks Android for a picture of the window only to learn whether it allows one. The picture itself is dropped unread. */
    private void ask(final int id) {
        try {
            Class<?> cb = Class.forName("android.accessibilityservice.AccessibilityService$TakeScreenshotCallback");
            Object back = java.lang.reflect.Proxy.newProxyInstance(cb.getClassLoader(), new Class<?>[]{cb}, new java.lang.reflect.InvocationHandler() {
                public Object invoke(Object p, java.lang.reflect.Method m, Object[] a) {
                    String n = m.getName();
                    if (n.equals("onSuccess")) { drop(a[0]); answer(id, 0); return null; }
                    if (n.equals("onFailure")) { answer(id, (Integer) a[0]); return null; }
                    if (n.equals("hashCode")) return System.identityHashCode(p);
                    if (n.equals("equals")) return p == a[0];
                    return n.equals("toString") ? "answer" : null;
                }
            });
            java.util.concurrent.Executor ex = new java.util.concurrent.Executor() { public void execute(Runnable r) { h.post(r); } };
            asking = true;
            h.removeCallbacks(unstick); h.postDelayed(unstick, 2500);
            AccessibilityService.class.getMethod("takeScreenshotOfWindow", int.class, java.util.concurrent.Executor.class, cb).invoke(this, id, ex, back);
        } catch (Exception e) { asking = false; Store.shot = "none"; }
    }
    private boolean password(int id) {
        try {
            for (AccessibilityWindowInfo w : getWindows()) if (w.getId() == id) { AccessibilityNodeInfo r = w.getRoot(); return r != null && password(r, new int[1]); }
        } catch (RuntimeException ignored) {}
        return false;
    }
    private static boolean password(AccessibilityNodeInfo n, int[] m) {
        if (n == null || ++m[0] > 800) return false;
        if (n.isPassword()) return true;
        for (int i = 0, c = n.getChildCount(); i < c; i++) if (password(n.getChild(i), m)) return true;
        return false;
    }
    private final Runnable unstick = new Runnable() { public void run() { asking = false; if (!claudeWindows.isEmpty()) hurry(500); } };
    private static void drop(Object result) {
        try { Object b = result.getClass().getMethod("getHardwareBuffer").invoke(result); b.getClass().getMethod("close").invoke(b); } catch (Exception ignored) {}
    }
    private void answer(int id, int code) {
        asking = false; h.removeCallbacks(unstick);
        if (code == 3) { hurry(340); return; } // asked too soon
        Store.shot = "" + code;
        if (code != 0 && code != SECURE) { hurry(1500); return; }
        if (code == 0) {
            closeTries = 0;
            // Back in the chat: remember the card at once, in case it is pressed again before the next look.
            if (cardNow) cardAt = SystemClock.uptimeMillis();
            if (sealed) queue(0);
            sealed = isBrowser = false; chatScreen = screen; return;
        }
        long now = SystemClock.uptimeMillis();
        // Not every protected screen is the browser. It is, if the browser card was on screen just before,
        // or if the window itself shows the browser's own buttons. A form with a password box never is.
        if (!sealed) {
            sealed = true; isBrowser = now - cardAt < 4000 || now - tapAt < 15000;
            Store.sealed++; if (isBrowser) Store.sealedBrowser++;
            if (!isBrowser) Store.why = "לחיצה [" + tapped + "] מילים [" + words + "] מסך [" + screen.substring(screen.lastIndexOf('.') + 1) + "] פריטים " + Store.nodes + " כרטיס לפני " + (cardAt == 0 ? "-" : (now - cardAt) / 100 / 10f);
            if (isBrowser && !screen.equals(chatScreen) && !password(id)) {
                sure = screen.equals(maybe) ? sure + 1 : 1; maybe = screen;
                if (sure >= 2) viewer = screen;
            }
        }
        // A separate screen that was twice opened from the card is the browser, wherever it is opened from later.
        if (!isBrowser && viewer.length() > 0 && viewer.equals(screen) && !screen.equals(chatScreen)) isBrowser = true;
        if (!(isBrowser || viewerWords) || password(id)) { hurry(700); return; }
        // One press at a time: only on the window that was asked about, and only after the last press had time to work.
        if (front() != id) { hurry(200); return; }
        if (now - lastClose < 900) { hurry(900 - (now - lastClose)); return; }
        if (now - lastClose > 4000) {
            closeTries = 0; Store.blocked(this);
            android.widget.Toast.makeText(this, "הדפדפן של Claude חסום", android.widget.Toast.LENGTH_SHORT).show();
        }
        lastClose = now;
        // Back closes the browser and returns to the chat. If it is still there after four, go to the home screen.
        performGlobalAction(++closeTries <= 4 ? GLOBAL_ACTION_BACK : GLOBAL_ACTION_HOME);
        hurry(420);
    }
    /** Notes whether the browser card, or anything that could belong to it, is on the screen now. */
    private void look(AccessibilityNodeInfo n) {
        if (n == null || ++seen > MAX_NODES) return;
        if (Labels.card(n.getText()) != Labels.NONE || Labels.card(n.getContentDescription()) != Labels.NONE) {
            Rect r = new Rect(); n.getBoundsInScreen(r);
            if (!r.isEmpty()) cardSeen = true;
        }
        if (n.isVisibleToUser() && !n.isEditable()) for (CharSequence t : new CharSequence[]{n.getText(), n.getContentDescription()}) if (Labels.hint(t)) {
            hinted = true;
            if (words.length() < 160 && t.length() <= 40 && !words.contains(t)) words += (words.length() > 0 ? " / " : "") + t;
        }
        for (int i = 0, m = n.getChildCount(); i < m; i++) look(n.getChild(i));
    }
    /** A spare measure: if the browser window can be read, its Take control button is covered until the window closes. */
    private void show(List<Rect> rs) {
        for (int i = 0; i < rs.size(); i++) {
            Rect r = new Rect(rs.get(i)); r.inset(-dp(4), -dp(4));
            if (i < covers.size()) place(covers.get(i), r); else add(r);
        }
        trim(rs.size());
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
        c.v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        // Swallows the tap. Each one stopped in Claude is counted.
        c.v.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View v, android.view.MotionEvent e) {
            if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && claudeUp) Store.blocked(GuardService.this);
            return true;
        } });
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
            c.lp.width = r.width(); c.lp.height = r.height(); c.want.set(r); c.last = SystemClock.uptimeMillis();
            wm.updateViewLayout(c.v, c.lp);
        } else correct(c);
    }
    /** Status bar and camera cut-out can shift the window; move it by the measured difference. */
    private void correct(Cover c) {
        if (!c.v.isAttachedToWindow() || SystemClock.uptimeMillis() - c.last < 250) return;
        int[] at = new int[2]; c.v.getLocationOnScreen(at);
        int dx = c.want.left - at[0], dy = c.want.top - at[1];
        if ((dx != 0 || dy != 0) && Math.abs(dx) < dp(200) && Math.abs(dy) < dp(200)) {
            c.lp.x += dx; c.lp.y += dy;
            try { wm.updateViewLayout(c.v, c.lp); } catch (RuntimeException ignored) {}
        }
    }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
