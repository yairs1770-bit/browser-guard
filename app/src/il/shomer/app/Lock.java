package il.shomer.app;
/** The one-day lock. Counts only time the phone was on, so changing the clock does not shorten it. */
final class Lock {
    static final int NONE = 0, LOCKED = 1, WAITING = 2, OPEN = 3;
    static final long DAY = 24 * 3600000L, WINDOW = 3600000L, TRIAL = 600000L;
    int mode; long left, last;
    /** full = a day's wait. passed = the ten-minute trial was once locked, asked and opened. */
    boolean full, passed;
    /** The open hour starts only when the person sees that it is open, so it cannot pass unnoticed at night. */
    boolean seen;
    /** Which start of the phone the last count belongs to; -1 when not known. */
    int boot = -1;
    static Lock parse(String s) {
        Lock l = new Lock();
        try { String[] a = s.split(","); l.mode = Integer.parseInt(a[0]); l.left = Long.parseLong(a[1]); l.last = Long.parseLong(a[2]); l.full = a[3].equals("1"); l.passed = a[4].equals("1"); l.seen = a.length > 5 && a[5].equals("1"); l.boot = a.length > 6 ? Integer.parseInt(a[6]) : -1; l.sane(); }
        catch (RuntimeException e) { l.mode = NONE; l.left = 0; l.last = 0; l.full = l.passed = l.seen = false; l.boot = -1; }
        return l;
    }
    String text() { return mode + "," + left + "," + last + "," + (full ? 1 : 0) + "," + (passed ? 1 : 0) + "," + (seen ? 1 : 0) + "," + boot; }
    /** Whatever is written on the phone, nobody ever waits longer than the promised time. */
    private void sane() { if (mode < NONE || mode > OPEN || (mode == OPEN && !full)) mode = NONE; /* a trial that opened is simply not locked */ left = Math.min(left, mode == OPEN ? WINDOW : full ? DAY : TRIAL); }
    /** now = time since the phone started. A smaller value than before means it was restarted. */
    void tick(long now) { tick(now, boot); }
    void tick(long now, int start) {
        boolean same = start < 0 || boot < 0 || start == boot;
        long d = same && now >= last ? now - last : now;
        last = now; boot = start;
        if (mode == WAITING) { left -= d; if (left <= 0) { passed = true; seen = false; if (full) { left = WINDOW; mode = OPEN; } else { left = 0; mode = NONE; } } }
        else if (mode == OPEN && seen) { left -= d; if (left <= 0) end(); }
    }
    void see() { if (mode == OPEN && !seen) { seen = true; left = WINDOW; } }
    private void relock() { mode = LOCKED; left = 0; }
    /** When the open hour ends the day lock returns. */
    private void end() { relock(); }
    /** day: a day's wait, otherwise the ten-minute trial. A lock that is already on keeps its kind. */
    void lock(boolean day) { if (mode == NONE) full = day; relock(); }
    void ask() { if (mode == LOCKED) { mode = WAITING; left = full ? DAY : TRIAL; } }
    boolean holds() { return mode == LOCKED || mode == WAITING; }
}
