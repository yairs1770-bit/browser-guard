package il.shomer.app;
import java.util.List;
import java.util.Locale;
/** Recognises the phone screens from which the guard could be switched off or removed. */
final class Exits {
    static final String NAME = "שומר הדפדפן", MARK = "סוגר את הדפדפן של claude";
    private static final String[] DANGER = {"הסר", "הסרת", "הסרה", "להסיר", "מחק", "מחיקת", "עצירה", "עצור", "הפסק", "להפסיק", "כבה", "לכבות", "השבת", "נקה", "ניקוי",
        "uninstall", "force stop", "stop", "turn off", "disable", "clear data", "clear cache", "clear storage"};
    private Exits() {}
    static boolean settings(String p) {
        return p.equals("com.android.settings") || p.equals("com.samsung.accessibility") || p.contains("packageinstaller")
            || p.contains("permissioncontroller") || p.equals("com.android.vending");
    }
    /** Installing over it is held back too: a version built without the lock would otherwise be a way round the wait. */
    static boolean installer(String pkg) { return pkg.contains("packageinstaller"); }
    static boolean launcher(String p) { return p.endsWith(".launcher") || p.contains("launcher3") || p.contains("nexuslauncher"); }
    /** A tapped item that opens a page about this app, or that starts a removal. */
    static boolean leads(List<CharSequence> texts, CharSequence label) {
        StringBuilder b = new StringBuilder();
        if (label != null) b.append(label).append(' ');
        for (CharSequence t : texts) if (t != null) b.append(t).append(' ');
        String s = b.toString().toLowerCase(Locale.ROOT);
        if (s.contains(NAME)) return true;
        for (String d : new String[]{"הסר", "הסרה", "הסרת", "להסיר", "uninstall", "remove"}) if (word(s, d)) return true;
        return false;
    }
    static boolean blocks(String pkg, List<String> texts, int nodes) {
        boolean set = settings(pkg);
        if (!set && !launcher(pkg)) return false;
        if (!set && nodes > 40) return false; // the home screen itself, not a small dialog
        boolean name = false, danger = false;
        for (String t : texts) {
            String s = t.toLowerCase(Locale.ROOT);
            if (s.contains(MARK)) return true;
            if (s.contains(NAME)) { if (installer(pkg)) return true; name = true; }
            if (s.length() < 160) for (String d : DANGER) if (word(s, d)) { danger = true; break; }
        }
        return name && danger;
    }
    private static boolean word(String s, String w) {
        for (int i = s.indexOf(w); i >= 0; i = s.indexOf(w, i + 1)) {
            int e = i + w.length();
            if ((i == 0 || !Character.isLetter(s.charAt(i - 1))) && (e == s.length() || !Character.isLetter(s.charAt(e)))) return true;
        }
        return false;
    }
}
