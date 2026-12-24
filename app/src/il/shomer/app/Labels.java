package il.shomer.app;
import java.util.Locale;
/** The label has to begin with the button name and be as short as a button. Plain Java, so it can be tested off the phone. */
final class Labels {
    static final int NONE = 0, TAKE = 1, HAND_BACK = 2;
    private static final int MAX = 32;
    private static final String[] TAKE_WORDS = {"take control", "קח שליטה", "קבל שליטה", "קבלת שליטה", "לקיחת שליטה"};
    private static final String[] BACK_WORDS = {"hand back", "hand back to claude", "החזר שליטה", "החזרת שליטה"};
    private Labels() {}
    static int kind(CharSequence raw) {
        if (raw == null || raw.length() == 0 || raw.length() > MAX * 2) return NONE;
        String s = raw.toString().replaceAll("[\\u200e\\u200f\\u202a-\\u202e\\u2066-\\u2069]", "")
                .replaceAll("[\\s\\u00a0]+", " ").trim().toLowerCase(Locale.ROOT);
        if (s.length() > MAX) return NONE;
        for (String w : TAKE_WORDS) if (starts(s, w)) return TAKE;
        for (String w : BACK_WORDS) if (starts(s, w)) return HAND_BACK;
        return NONE;
    }
    /** Nothing but the name itself. */
    static boolean exact(CharSequence raw) {
        String s = raw == null ? "" : raw.toString().replaceAll("[^\\p{L} ]", "").trim().toLowerCase(Locale.ROOT);
        for (String w : TAKE_WORDS) if (s.equals(w)) return true;
        return false;
    }
    /** For the report: only labels that have to do with control, so no chat names are copied. */
    static boolean related(String t) {
        String s = t.toLowerCase(Locale.ROOT);
        for (String w : new String[]{"control", "hand", "take", "browser", "שליט", "דפדפן", "החזר"}) if (s.contains(w)) return true;
        return false;
    }
    private static boolean starts(String s, String w) {
        return s.startsWith(w) && (s.length() == w.length() || !Character.isLetterOrDigit(s.charAt(w.length())));
    }
}
