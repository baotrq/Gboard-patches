package dev.jason.gboardpatches.extension.wordsuggestions;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import dev.jason.gboardpatches.extension.R;
import dev.jason.gboardpatches.extension.settings.GboardPatchesFeatureAvailability;
import dev.jason.gboardpatches.extension.settings.GboardPatchesSettings;
import dev.jason.gboardpatches.extension.settings.GboardPatchesSettingsContract;
import dev.jason.gboardpatches.extension.settings.GboardSettingsText;

public final class GboardWordSuggestionsSettingsFeature
        implements GboardPatchesSettingsContract.Feature {
    private final Context context;

    public GboardWordSuggestionsSettingsFeature(Context context) {
        this.context = context;
    }

    @Override public String getEntryTitle() {
        return text(R.string.gboard_patches_word_suggestions_title);
    }

    @Override public String getEntrySummary() {
        return text(R.string.gboard_patches_word_suggestions_entry_summary);
    }

    @Override public boolean isAvailable(Context host) {
        return GboardPatchesFeatureAvailability.hasFeature(host,
                GboardPatchesFeatureAvailability.FEATURE_WORD_SUGGESTIONS_PER_LANGUAGE);
    }

    @Override public GboardPatchesSettingsContract.Screen buildScreen(
            GboardPatchesSettingsContract.FeatureHost host) {
        try {
            return buildSettingsScreen(host);
        } catch (Throwable failure) {
            try {
                Log.w("GboardPatches", "Failed to render Word suggestions settings", failure);
            } catch (Throwable ignored) {
                // The warning screen below is still returned.
            }
            return new GboardPatchesSettingsContract.Screen(
                    getEntryTitle(), text(R.string.gboard_patches_header_badge), getEntryTitle(),
                    text(R.string.gboard_patches_word_suggestions_summary),
                    List.of(new GboardPatchesSettingsContract.StatusBlock(
                            text(R.string.gboard_patches_flag_patch_error_title),
                            text(R.string.gboard_patches_flag_patch_error_summary),
                            GboardPatchesSettingsContract.StatusTone.WARNING)), List.of());
        }
    }

    private GboardPatchesSettingsContract.Screen buildSettingsScreen(
            GboardPatchesSettingsContract.FeatureHost host) {
        Context owner = host.getContext();
        SharedPreferences preferences = GboardPatchesSettings.preferencesOrNull(owner);
        boolean writable = preferences != null;
        var toggle = new GboardPatchesSettingsContract.ToggleRow(
                getEntryTitle(), "", writable,
                GboardWordSuggestionsSettings.enabled(preferences),
                value -> writeEnabled(preferences, value))
                .setMasterToggle(true);

        Set<String> hidden = GboardWordSuggestionsSettings.hiddenLanguages(preferences);
        Set<String> languages = new TreeSet<>(keyboardLanguages(owner));
        languages.addAll(hidden);
        List<GboardPatchesSettingsContract.Row> languageRows = new ArrayList<>();
        for (String language : languages) {
            languageRows.add(new GboardPatchesSettingsContract.ToggleRow(
                    displayName(language), language, writable, hidden.contains(language),
                    value -> writeLanguage(preferences, language, value)));
        }
        if (languageRows.isEmpty()) {
            languageRows.add(new GboardPatchesSettingsContract.InfoRow(
                    text(R.string.gboard_patches_word_suggestions_no_languages), "", true));
        }

        return new GboardPatchesSettingsContract.Screen(
                getEntryTitle(), text(R.string.gboard_patches_header_badge), getEntryTitle(),
                text(R.string.gboard_patches_word_suggestions_summary), List.of(),
                List.of(new GboardPatchesSettingsContract.Section(
                                text(R.string.gboard_patches_flag_patch_section_feature),
                                List.of(toggle)),
                        new GboardPatchesSettingsContract.Section(
                                text(R.string.gboard_patches_word_suggestions_languages_section),
                                languageRows)),
                GboardPatchesSettingsContract.RefreshPolicy.none(),
                GboardPatchesSettingsContract.PanelStyle.FLAT);
    }

    /** Primary language subtags of this keyboard's enabled subtypes, such as en and vi. */
    static Set<String> keyboardLanguages(Context owner) {
        Set<String> languages = new TreeSet<>();
        try {
            InputMethodManager manager = owner.getSystemService(InputMethodManager.class);
            if (manager == null) return languages;
            for (InputMethodInfo info : manager.getEnabledInputMethodList()) {
                if (!owner.getPackageName().equals(info.getPackageName())) continue;
                for (InputMethodSubtype subtype
                        : manager.getEnabledInputMethodSubtypeList(info, true)) {
                    String tag = subtype.getLanguageTag();
                    if (tag == null || tag.isEmpty()) tag = subtype.getLocale();
                    String language = GboardWordSuggestionsSettings.primaryLanguage(tag);
                    if (!language.isEmpty()) languages.add(language);
                }
            }
        } catch (RuntimeException unavailable) {
            // Rows for already-hidden languages are still shown.
        }
        return languages;
    }

    private static String displayName(String language) {
        Locale locale = Locale.forLanguageTag(language);
        String name = locale.getDisplayLanguage(locale);
        if (name == null || name.isEmpty() || name.equals(language)) return language;
        return name.substring(0, 1).toUpperCase(locale) + name.substring(1);
    }

    @SuppressLint("ApplySharedPref")
    private static void writeEnabled(SharedPreferences preferences, boolean value) {
        if (preferences == null || !preferences.edit()
                .putBoolean(GboardWordSuggestionsSettings.ENABLED, value).commit()) {
            throw new IllegalStateException("Unable to save Word suggestions per language");
        }
    }

    @SuppressLint("ApplySharedPref")
    private static void writeLanguage(SharedPreferences preferences, String language,
            boolean hide) {
        if (preferences == null) {
            throw new IllegalStateException("Unable to save Word suggestions per language");
        }
        Set<String> hidden = new TreeSet<>(
                GboardWordSuggestionsSettings.hiddenLanguages(preferences));
        if (hide) hidden.add(language); else hidden.remove(language);
        if (!preferences.edit().putString(GboardWordSuggestionsSettings.HIDDEN_LANGUAGES,
                GboardWordSuggestionsSettings.format(hidden)).commit()) {
            throw new IllegalStateException("Unable to save Word suggestions per language");
        }
    }

    private String text(int id) {
        return GboardSettingsText.get(context, id);
    }
}
