package com.krishimitra.common;

import java.util.ArrayList;
import java.util.List;

public final class LanguageUtil {
    private LanguageUtil() {}

    /** Reduce any tag (te, te-IN, Telugu) to one of: te, hi, en. */
    public static String normalize(String l) {
        if (l == null) return "en";
        String s = l.trim().toLowerCase();
        if (s.startsWith("te")) return "te";
        if (s.startsWith("hi")) return "hi";
        return "en";
    }
    public static String sarvamCode(String l) {
        return switch (normalize(l)) { case "te" -> "te-IN"; case "hi" -> "hi-IN"; default -> "en-IN"; };
    }
    public static String displayName(String l) {
        return switch (normalize(l)) { case "te" -> "Telugu"; case "hi" -> "Hindi"; default -> "English"; };
    }

    /** Split text on sentence boundaries into pieces of at most {@code max} characters. */
    public static List<String> chunk(String text, int max) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isBlank()) return out;
        StringBuilder cur = new StringBuilder();
        for (String s : text.split("(?<=[.!?।])\\s+|\\n+")) {
            if (s.isBlank()) continue;
            while (s.length() > max) {
                if (cur.length() > 0) { out.add(cur.toString().trim()); cur.setLength(0); }
                out.add(s.substring(0, max));
                s = s.substring(max);
            }
            if (cur.length() + s.length() + 1 > max && cur.length() > 0) {
                out.add(cur.toString().trim());
                cur.setLength(0);
            }
            cur.append(s).append(' ');
        }
        if (!cur.toString().isBlank()) out.add(cur.toString().trim());
        return out;
    }
}
