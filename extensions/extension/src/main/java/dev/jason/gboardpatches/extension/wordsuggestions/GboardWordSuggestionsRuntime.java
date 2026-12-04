package dev.jason.gboardpatches.extension.wordsuggestions;

import android.content.Context;
import android.os.SystemClock;
import java.util.Collections;
import java.util.Set;

import dev.jason.gboardpatches.extension.settings.GboardPatchesSettings;

/**
 * Called at the start of LatinIme's "show word suggestions?" check with the keyboard's language
 * (ImeDef.language, such as {@code vi}). Returning true makes the check answer no, so Gboard
 * keeps the suggestion strip and autocorrect but shows no word suggestions for that language.
 * Never throws: any failure leaves Gboard's own answer in place.
 */
public final class GboardWordSuggestionsRuntime {
    static final long REFRESH_MS = 2_000L;

    private static final Object LOCK = new Object();
    private static Snapshot snapshot;
    private static long readAtMs;

    private GboardWordSuggestionsRuntime() {}

    public static boolean hideWordSuggestions(Context context, String language) {
        try {
            if (context == null) return false;
            Snapshot current = current(context, SystemClock.elapsedRealtime());
            return GboardWordSuggestionsSettings.shouldHide(
                    current.enabled, current.languages, language);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Snapshot current(Context context, long nowMs) {
        synchronized (LOCK) {
            if (snapshot != null && nowMs - readAtMs < REFRESH_MS) return snapshot;
            Snapshot read = GboardPatchesSettings.readRuntimeSetting(context,
                    preferences -> new Snapshot(
                            GboardWordSuggestionsSettings.enabled(preferences),
                            GboardWordSuggestionsSettings.hiddenLanguages(preferences)),
                    Snapshot.OFF);
            snapshot = read;
            readAtMs = nowMs;
            return read;
        }
    }

    private static final class Snapshot {
        static final Snapshot OFF = new Snapshot(false, Collections.emptySet());

        final boolean enabled;
        final Set<String> languages;

        Snapshot(boolean enabled, Set<String> languages) {
            this.enabled = enabled;
            this.languages = languages;
        }
    }
}
