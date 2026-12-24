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
    static final int CARD = 3, LIVE = 4;
    private static final String SITE = "(https?://)?([\\p{L}\\p{N}-]+\\.)+[\\p{L}]{2,}(/\\S*)?\u2026?";
    static boolean site(CharSequence t) { return t != null && t.length() < 90 && t.toString().trim().toLowerCase(Locale.ROOT).matches(SITE); }
    /** The browser card in the chat: "Cloud browser" when it is small, "Live" while it is in use. */
    static int card(CharSequence raw) {
        if (raw == null || raw.length() < 2 || raw.length() > 120) return NONE;
        String s = raw.toString().replaceAll("[\\u200e\\u200f\\u202a-\\u202e\\u2066-\\u2069]", "").replaceAll("[\\s\\u00a0]+", " ").trim().toLowerCase(Locale.ROOT);
        if (s.equals("live") || s.equals("בשידור חי")) return LIVE;
        // The state word next to the name changes: Open when idle, Live while in use.
        String sep = "[ ,.\u00b7\u2022|]+", state = "(open|live|view|resume|פתיחה|פתח|בשידור חי)";
        s = (" " + s + " ").replaceFirst("^" + sep + state + sep, " ").replaceFirst(sep + state + sep + "$", " ").trim();
        for (String w : new String[]{"cloud browser", "דפדפן ענן", "דפדפן בענן", "דפדפן הענן"}) {
            if (s.equals(w)) return CARD;
            if (s.endsWith(w) && site(s.substring(0, s.length() - w.length()).replaceAll(sep + "$", ""))) return CARD;
            if (s.startsWith(w) && site(s.substring(w.length()).replaceAll("^" + sep, ""))) return CARD;
        }
        if (raw.toString().trim().toLowerCase(Locale.ROOT).endsWith("live") && site(s)) return CARD;
        return NONE;
    }
    /** Looser than card(): any short label that could belong to the browser card. Only used to explain a protected screen that opens right after it. */
    static boolean hint(CharSequence raw) {
        if (raw == null || raw.length() < 2 || raw.length() > 120) return false;
        String s = raw.toString().replaceAll("[^\\p{L}\\p{N}]+", " ").trim().toLowerCase(Locale.ROOT);
        if (s.matches("(open|live|פתח|פתיחה|בשידור חי|שידור חי)( button| כפתור| לחצן)?")) return true;
        if (s.startsWith("used the browser")) return false;
        return s.contains("cloud browser") || s.length() <= 40 && s.matches("(.* )?(browser|remote browser|live view)( .*)?") || s.length() <= 40 && s.matches(".*דפדפן ?ב?ה?ענן.*");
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
