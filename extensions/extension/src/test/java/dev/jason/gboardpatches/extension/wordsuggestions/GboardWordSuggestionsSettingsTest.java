package dev.jason.gboardpatches.extension.wordsuggestions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Set;
import org.junit.Test;

public final class GboardWordSuggestionsSettingsTest {
    @Test
    public void primaryLanguageAcceptsGboardAndAndroidTags() {
        assertEquals("vi", GboardWordSuggestionsSettings.primaryLanguage("vi"));
        assertEquals("vi", GboardWordSuggestionsSettings.primaryLanguage("vi-VN"));
        assertEquals("vi", GboardWordSuggestionsSettings.primaryLanguage(" VI_vn "));
        assertEquals("", GboardWordSuggestionsSettings.primaryLanguage(null));
    }

    @Test
    public void parseAndFormatRoundTrip() {
        Set<String> parsed = GboardWordSuggestionsSettings.parse("vi-VN, ja,,vi");
        assertEquals(Set.of("ja", "vi"), parsed);
        assertEquals("ja,vi", GboardWordSuggestionsSettings.format(parsed));
    }

    @Test
    public void hidesOnlyListedLanguagesWhileEnabled() {
        Set<String> hidden = Set.of("vi");
        assertTrue(GboardWordSuggestionsSettings.shouldHide(true, hidden, "vi"));
        assertTrue(GboardWordSuggestionsSettings.shouldHide(true, hidden, "vi-VN"));
        assertFalse(GboardWordSuggestionsSettings.shouldHide(true, hidden, "en"));
        assertFalse(GboardWordSuggestionsSettings.shouldHide(true, hidden, null));
        assertFalse(GboardWordSuggestionsSettings.shouldHide(false, hidden, "vi"));
        assertFalse(GboardWordSuggestionsSettings.shouldHide(true, Set.of(), "vi"));
    }
}
