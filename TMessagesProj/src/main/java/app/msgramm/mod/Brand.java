package app.msgramm.mod;

/** Replaces the word "Telegram" in interface texts with the msvgram name (links are left alone). */
public class Brand {

    public static final String NAME = "msvgram";

    public static String fix(String s) {
        if (s == null || s.indexOf("Telegram") < 0) {
            return s;
        }
        if (s.contains("://") || s.contains("t.me") || s.contains("telegram.org")) {
            return s;
        }
        return s.replace("Telegram", NAME);
    }
}
