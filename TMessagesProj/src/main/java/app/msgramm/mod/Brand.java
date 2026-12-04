package app.msgramm.mod;

import java.util.regex.Pattern;

/** Replaces the word "Telegram" in interface texts with the msvgram name (links and @handles are left alone). */
public class Brand {

    public static final String NAME = "msvgram";
    private static final Pattern WORD = Pattern.compile("(?<![/@.\\w-])Telegram(?![\\w]*[./@])");

    public static String fix(String s) {
        if (s == null || s.indexOf("Telegram") < 0) {
            return s;
        }
        try {
            return WORD.matcher(s).replaceAll(NAME);
        } catch (Throwable t) {
            return s;
        }
    }
}
