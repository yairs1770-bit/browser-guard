package il.shomer.app;
import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Locale;
/** Counters on the phone, plus the state shared by the screen and the service. */
final class Store {
    static volatile boolean serviceOn, testOpen, testCovered;
    static volatile long diagUntil, sawClaude;
    static volatile int nodes, looks, sealed, sealedBrowser;
    static volatile String windows = "", shot = "-";
    static final LinkedHashSet<String> diag = new LinkedHashSet<String>();
    static final LinkedHashSet<String> screens = new LinkedHashSet<String>();
    /** Which kinds of screens Claude opened and how much of each one can be read. Holds no text from them. */
    static void screen(String s) { synchronized (diag) { if (screens.size() < 40) screens.add(s); } }
    /** What led to the last protected screen that was not recognised as the browser. */
    static volatile String why = "";
    private Store() {}
    private static SharedPreferences p(Context c) { return c.getSharedPreferences("guard", Context.MODE_PRIVATE); }
    private static String day() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
    static void blocked(Context c) {
        SharedPreferences s = p(c);
        int today = day().equals(s.getString("day", "")) ? s.getInt("today", 0) : 0;
        s.edit().putString("day", day()).putInt("today", today + 1).putInt("total", s.getInt("total", 0) + 1)
            .putString("last", new SimpleDateFormat("d.M, HH:mm", Locale.US).format(new Date())).apply();
    }
    static int today(Context c) { return day().equals(p(c).getString("day", "")) ? p(c).getInt("today", 0) : 0; }
    static int total(Context c) { return p(c).getInt("total", 0); }
    static String last(Context c) { return p(c).getString("last", ""); }
    static final int LOCK = 1, ASK = 2, SEE = 3;
    /** Reads the lock, moves its clock forward and, if asked, changes it. */
    static synchronized Lock lock(Context c, int act) {
        Lock l = Lock.parse(p(c).getString("lock", ""));
        l.tick(android.os.SystemClock.elapsedRealtime(), android.provider.Settings.Global.getInt(c.getContentResolver(), "boot_count", -1));
        if (act == LOCK && total(c) > 0) l.lock();
        if (act == ASK) l.ask();
        if (act == SEE) l.see();
        SharedPreferences.Editor e = p(c).edit().putString("lock", l.text());
        if (act == LOCK || act == ASK) e.commit(); else e.apply(); // a request is on the disk before the screen confirms it
        return l;
    }
    static void note(CharSequence t) {
        if (t == null) return;
        String s = t.toString().trim();
        if (s.length() == 0 || s.length() > 60) return;
        synchronized (diag) { if (diag.size() < 150) diag.add(s); }
    }
}
