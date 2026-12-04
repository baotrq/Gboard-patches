package dev.jason.gboardpatches.extension.wordsuggestions;

import android.content.SharedPreferences;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Per-language Word suggestions: languages listed here get no word suggestions in the
 * suggestion strip, whatever Gboard's own "Word suggestions" switch says. Autocorrect and the
 * strip itself are left alone.
 */
public final class GboardWordSuggestionsSettings {
    public static final String ENABLED = "pref_word_suggestions_language_filter_enabled";
    public static final String HIDDEN_LANGUAGES = "pref_word_suggestions_hidden_languages";

    private GboardWordSuggestionsSettings() {}

    public static boolean enabled(SharedPreferences preferences) {
        if (preferences == null) return false;
        Object value = preferences.getAll().get(ENABLED);
        return Boolean.TRUE.equals(value) || "true".equals(value);
    }

    /** The primary language subtags whose word suggestions are hidden, e.g. {@code vi}. */
    public static Set<String> hiddenLanguages(SharedPreferences preferences) {
        if (preferences == null) return Collections.emptySet();
        Object value = preferences.getAll().get(HIDDEN_LANGUAGES);
        return value instanceof String text ? parse(text) : Collections.emptySet();
    }

    public static Set<String> parse(String text) {
        Set<String> languages = new TreeSet<>();
        if (text == null) return languages;
        for (String part : text.split(",")) {
            String language = primaryLanguage(part);
            if (!language.isEmpty()) languages.add(language);
        }
        return languages;
    }

    public static String format(Set<String> languages) {
        return String.join(",", new TreeSet<>(languages));
    }

    /** {@code vi}, {@code vi-VN} and {@code vi_VN} all become {@code vi}. */
    public static String primaryLanguage(String tag) {
        if (tag == null) return "";
        String trimmed = tag.trim().replace('_', '-');
        int dash = trimmed.indexOf('-');
        String primary = dash >= 0 ? trimmed.substring(0, dash) : trimmed;
        return primary.toLowerCase(Locale.ROOT);
    }

    public static boolean shouldHide(boolean enabled, Set<String> hidden, String imeLanguage) {
        if (!enabled || hidden == null || hidden.isEmpty()) return false;
        String language = primaryLanguage(imeLanguage);
        return !language.isEmpty() && hidden.contains(language);
    }
}
