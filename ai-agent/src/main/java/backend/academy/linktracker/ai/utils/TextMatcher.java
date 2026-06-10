package backend.academy.linktracker.ai.utils;

import java.util.Locale;

public final class TextMatcher {

    private TextMatcher() {}

    public static boolean containsWholeTerm(String text, String term) {
        int fromIndex = 0;
        int matchIndex;
        while ((matchIndex = text.indexOf(term, fromIndex)) >= 0) {
            int matchEnd = matchIndex + term.length();
            boolean startsAtBoundary = matchIndex == 0 || !Character.isLetterOrDigit(text.charAt(matchIndex - 1));
            boolean endsAtBoundary = matchEnd == text.length() || !Character.isLetterOrDigit(text.charAt(matchEnd));
            if (startsAtBoundary && endsAtBoundary) {
                return true;
            }
            fromIndex = matchIndex + 1;
        }
        return false;
    }

    public static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }
}
