package dev.jason.gboardpatches.patches.gboard.features.wordsuggestions

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import dev.jason.gboardpatches.patches.gboard.shared.findMutableMethodOrThrow
import dev.jason.gboardpatches.patches.gboard.shared.gboardPatchesExtensionCarrierPatch
import dev.jason.gboardpatches.patches.gboard.shared.isMethodReference
import dev.jason.gboardpatches.patches.gboard.shared.runtimeabi.RuntimeAbiCatalog
import dev.jason.gboardpatches.patches.gboard.shared.runtimeabi.RuntimeCallEmitter
import dev.jason.gboardpatches.patches.gboard.shared.runtimeabi.RuntimeCallId
import dev.jason.gboardpatches.patches.shared.Constants.COMPATIBILITY_GBOARD

internal val gboardWordSuggestionsBytecodePatch = bytecodePatch(
    description = "在 LatinIme 判斷是否顯示字詞建議的入口，依目前語言回傳 false，保留自動校正與建議列。",
) {
    compatibleWith(COMPATIBILITY_GBOARD)
    dependsOn(gboardPatchesExtensionCarrierPatch)

    execute {
        findMutableMethodOrThrow(
            classType = LATIN_IME_CLASS,
            name = SHOW_SUGGESTIONS_NAME,
            returnType = "Z",
            parameterTypes = listOf(EDITOR_INFO_TYPE),
        ).applyWordSuggestionsLanguageGate()
    }
}

/**
 * LatinIme.o(EditorInfo) answers "show word suggestions for this field?" from Gboard's own
 * Word suggestions switch. The gate runs first and answers false for a hidden language, so
 * Gboard's own flow decides everything else exactly as it would with the switch off.
 */
internal fun MutableMethod.applyWordSuggestionsLanguageGate() {
    val abi = RuntimeAbiCatalog.abi(RuntimeCallId.WORD_SUGGESTIONS_RUNTIME_HIDE_WORD_SUGGESTIONS)
    val instructions = implementation?.instructions
        ?: error("No instructions in $definingClass->$name")
    val existing = instructions.count { it.isMethodReference(abi.reference) }
    if (existing > 0) {
        check(existing == 1) { "Malformed word suggestions gate in $definingClass->$name" }
        return
    }
    check((implementation?.registerCount ?: 0) - 2 >= 2) {
        "Not enough local registers in $definingClass->$name"
    }
    val original = instructions.first()
    addInstructionsWithLabels(
        0,
        """
            iget-object v0, p0, $ABSTRACT_IME_CLASS->C:Landroid/content/Context;
            iget-object v1, p0, $ABSTRACT_IME_CLASS->F:$IME_DEF_CLASS
            if-eqz v1, :gbp_word_suggestions_continue
            iget-object v1, v1, $IME_DEF_CLASS->e:Ljava/lang/String;
            ${RuntimeCallEmitter.invoke(RuntimeCallId.WORD_SUGGESTIONS_RUNTIME_HIDE_WORD_SUGGESTIONS, "v0, v1")}
            move-result v0
            if-eqz v0, :gbp_word_suggestions_continue
            const/4 v0, 0x0
            return v0
        """.trimIndent(),
        ExternalLabel("gbp_word_suggestions_continue", original),
    )
}

private const val LATIN_IME_CLASS = "Lcom/google/android/apps/inputmethod/libs/latin5/LatinIme;"
private const val ABSTRACT_IME_CLASS = "Lcom/google/android/libraries/inputmethod/ime/AbstractIme;"
private const val IME_DEF_CLASS = "Lcom/google/android/libraries/inputmethod/metadata/ImeDef;"
private const val SHOW_SUGGESTIONS_NAME = "o"
private const val EDITOR_INFO_TYPE = "Landroid/view/inputmethod/EditorInfo;"
