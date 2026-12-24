package il.shomer.app;
import java.util.Locale;
/** Only the exact button name counts, never a longer text that contains it. Plain Java, so it can be tested off the phone. */
final class Labels {
    static final int NONE = 0, TAKE = 1, HAND_BACK = 2;
    private static final int MAX = 40;
    private static final String[] TAKE_WORDS = {"take control", "קח שליטה", "קבל שליטה", "קבלת שליטה", "לקיחת שליטה"};
    private static final String[] BACK_WORDS = {"hand back", "hand back to claude", "החזר שליטה", "החזרת שליטה"};
    private Labels() {}
    static int kind(CharSequence raw) {
        if (raw == null || raw.length() == 0 || raw.length() > MAX * 2) return NONE;
        String s = raw.toString().replaceAll("[\\u200e\\u200f\\u202a-\\u202e\\u2066-\\u2069]", "")
                .replaceAll("[\\s\\u00a0]+", " ").trim().toLowerCase(Locale.ROOT);
        if (s.length() > MAX) return NONE;
        for (String w : TAKE_WORDS) if (s.equals(w)) return TAKE;
        for (String w : BACK_WORDS) if (s.equals(w)) return HAND_BACK;
        return NONE;
    }
}
