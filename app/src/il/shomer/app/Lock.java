package il.shomer.app;
/** The one-day lock. Counts only time the phone was on, so changing the clock does not shorten it. */
final class Lock {
    static final int NONE = 0, LOCKED = 1, WAITING = 2, OPEN = 3;
    static final long DAY = 24 * 3600000L, WINDOW = 3600000L, TRIAL = 600000L;
    int mode; long left, last;
    /** full = a day's wait. passed = the ten-minute trial was once locked, asked and opened. */
    boolean full, passed;
    static Lock parse(String s) {
        Lock l = new Lock();
        try { String[] a = s.split(","); l.mode = Integer.parseInt(a[0]); l.left = Long.parseLong(a[1]); l.last = Long.parseLong(a[2]); l.full = a[3].equals("1"); l.passed = a[4].equals("1"); }
        catch (RuntimeException e) { l.mode = NONE; l.left = 0; l.last = 0; l.full = l.passed = false; }
        return l;
    }
    String text() { return mode + "," + left + "," + last + "," + (full ? 1 : 0) + "," + (passed ? 1 : 0); }
    /** now = time since the phone started. A smaller value than before means it was restarted. */
    void tick(long now) {
        long d = now >= last ? now - last : now;
        last = now;
        if (mode == WAITING) { left -= d; if (left <= 0) { left += WINDOW; mode = OPEN; passed = true; if (left <= 0) end(); } }
        else if (mode == OPEN) { left -= d; if (left <= 0) end(); }
    }
    private void relock() { mode = LOCKED; left = 0; }
    /** When the open hour ends a day lock returns; a trial simply stops. */
    private void end() { if (full) relock(); else { mode = NONE; left = 0; } }
    void lock() { if (mode == NONE || mode == OPEN) full = passed; relock(); }
    void ask() { if (mode == LOCKED) { mode = WAITING; left = full ? DAY : TRIAL; } }
    boolean holds() { return mode == LOCKED || mode == WAITING; }
}
