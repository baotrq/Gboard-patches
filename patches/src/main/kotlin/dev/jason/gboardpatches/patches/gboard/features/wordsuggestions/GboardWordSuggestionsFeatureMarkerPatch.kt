package dev.jason.gboardpatches.patches.gboard.features.wordsuggestions

import app.morphe.patcher.patch.resourcePatch
import dev.jason.gboardpatches.patches.gboard.features.featureflags.applyFeatureMarker
import dev.jason.gboardpatches.patches.shared.Constants.COMPATIBILITY_GBOARD

internal val gboardWordSuggestionsFeatureMarkerPatch = resourcePatch(
    description = "標記依語言關閉字詞建議 feature 已被打入 target APK，共用 settings UI 過濾。",
) {
    compatibleWith(COMPATIBILITY_GBOARD)

    finalize {
        applyFeatureMarker(WORD_SUGGESTIONS_FEATURE_MARKER_NAME)
    }
}

private const val WORD_SUGGESTIONS_FEATURE_MARKER_NAME =
    "dev.jason.gboardpatches.feature.word_suggestions_per_language"
