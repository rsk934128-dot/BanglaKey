package com.example.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodSubtype
import com.example.data.InputMode

/**
 * Classifies the active editor field so the InputMethodService can adapt
 * its default mode, digits, suggestion bar, and Enter/action key safely.
 */
data class ImeFieldConfig(
    val isPasswordOrSecret: Boolean = false,
    val forceEnglish: Boolean = false,
    val startInSymbols: Boolean = false,
    val forceAsciiDigits: Boolean = false,
    val hideSuggestions: Boolean = false,
    val actionId: Int = EditorInfo.IME_ACTION_NONE,
    val noEnterAction: Boolean = false,
    val actionGlyph: String = "↵"
)

object ImeFieldAnalyzer {

    fun analyze(info: EditorInfo?): ImeFieldConfig {
        if (info == null) return ImeFieldConfig()

        val inputType = info.inputType
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        val isPassword = inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            ) || (inputClass == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)

        val isEmailOrUri = inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI
            )

        val isNumeric = inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE ||
            inputClass == InputType.TYPE_CLASS_DATETIME

        val noEnterAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val actionId = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val actionGlyph = if (noEnterAction) {
            "↵"
        } else {
            when (actionId) {
                EditorInfo.IME_ACTION_SEND -> "➤"
                EditorInfo.IME_ACTION_SEARCH -> "⌕"
                EditorInfo.IME_ACTION_GO -> "→"
                EditorInfo.IME_ACTION_NEXT -> "⇥"
                EditorInfo.IME_ACTION_DONE -> "✓"
                else -> "↵"
            }
        }

        return ImeFieldConfig(
            isPasswordOrSecret = isPassword,
            forceEnglish = isPassword || isEmailOrUri,
            startInSymbols = isNumeric,
            forceAsciiDigits = isNumeric || isPassword || isEmailOrUri,
            hideSuggestions = isPassword || isEmailOrUri || isNumeric,
            actionId = actionId,
            noEnterAction = noEnterAction,
            actionGlyph = actionGlyph
        )
    }

    fun resolveSubtypeMode(subtype: InputMethodSubtype?): InputMode? {
        if (subtype == null) return null
        val modeExtra = subtype.getExtraValueOf("mode")
        if (!modeExtra.isNullOrBlank()) {
            return InputMode.fromId(modeExtra)
        }
        return when (subtype.locale.lowercase()) {
            "bn_bd", "bn-bd" -> InputMode.PHONETIC
            "bn_in", "bn-in" -> InputMode.PROBHAT
            "en_us", "en-us", "en" -> InputMode.ENGLISH
            else -> null
        }
    }
}
