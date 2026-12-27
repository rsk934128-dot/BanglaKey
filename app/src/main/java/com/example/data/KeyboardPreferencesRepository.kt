package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared preferences repository synced live between the companion Compose app
 * and the system InputMethodService (LikhonInputMethodService).
 */
class KeyboardPreferencesRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    private val changeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = readSettings()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(changeListener)
    }

    private fun readSettings(): KeyboardSettings {
        val phrasesRaw = prefs.getString(KEY_QUICK_PHRASES, null)
        val phrases = if (phrasesRaw.isNullOrBlank()) {
            DefaultQuickPhrases
        } else {
            phrasesRaw.split(ITEM_DELIMITER).map { it.trim() }.filter { it.isNotEmpty() }
                .ifEmpty { DefaultQuickPhrases }
        }

        val shortcuts = decodeShortcuts(prefs.getString(KEY_SHORTCUTS, null))
        val learned = decodeLearnedWords(prefs.getString(KEY_LEARNED_WORDS, null))
        val clips = decodeClipboard(prefs.getString(KEY_CLIPBOARD, null))

        return KeyboardSettings(
            activeThemeId = prefs.getString(KEY_THEME_ID, "ivory_emerald") ?: "ivory_emerald",
            appLanguage = AppLanguage.fromId(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.BN.id)),
            defaultMode = InputMode.fromId(prefs.getString(KEY_DEFAULT_MODE, InputMode.PHONETIC.id)),
            heightPreset = KeyboardHeightPreset.fromId(
                prefs.getString(KEY_HEIGHT_PRESET, KeyboardHeightPreset.MEDIUM.id)
            ),
            keyCornerRadiusDp = prefs.getInt(KEY_CORNER_RADIUS_DP, 8).coerceIn(2, 18),
            useCustomColors = prefs.getBoolean(KEY_USE_CUSTOM_COLORS, false),
            customAccentColorHex = prefs.getLong(KEY_CUSTOM_ACCENT_COLOR, 0xFF006B5EL),
            customBoardColorHex = prefs.getLong(KEY_CUSTOM_BOARD_COLOR, 0xFFEDEAE3L),
            customGradientEndHex = if (prefs.contains(KEY_CUSTOM_GRADIENT_END)) {
                prefs.getLong(KEY_CUSTOM_GRADIENT_END, 0xFFEDEAE3L)
            } else null,
            customBackgroundPath = prefs.getString(KEY_CUSTOM_BG_PATH, null)?.takeIf { it.isNotBlank() },
            customBackgroundDimPercent = prefs.getInt(KEY_CUSTOM_BG_DIM, 45).coerceIn(0, 85),
            keycapOpacityPercent = prefs.getInt(KEY_KEYCAP_OPACITY, 88).coerceIn(45, 100),
            showKeyBorders = prefs.getBoolean(KEY_SHOW_BORDERS, true),
            showKeyPopup = prefs.getBoolean(KEY_SHOW_POPUP, true),
            showNumberRow = prefs.getBoolean(KEY_SHOW_NUMBER_ROW, true),
            showConjunctRow = prefs.getBoolean(KEY_SHOW_CONJUNCT_ROW, true),
            showSuggestionStrip = prefs.getBoolean(KEY_SHOW_SUGGESTIONS, true),
            autoCommitPhonetic = prefs.getBoolean(KEY_AUTO_COMMIT, true),
            useBengaliDigits = prefs.getBoolean(KEY_BENGALI_DIGITS, true),
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC, true),
            hapticStyle = HapticStyle.fromId(prefs.getString(KEY_HAPTIC_STYLE, HapticStyle.CRISP.id)),
            hapticDurationMs = prefs.getInt(KEY_HAPTIC_DURATION_MS, 18).coerceIn(5, 60),
            hapticAmplitude = prefs.getInt(KEY_HAPTIC_AMPLITUDE, 140).coerceIn(40, 255),
            soundEnabled = prefs.getBoolean(KEY_SOUND, false),
            keySoundStyle = KeySoundStyle.fromId(prefs.getString(KEY_SOUND_STYLE, KeySoundStyle.CLASSIC.id)),
            soundVolumePercent = prefs.getInt(KEY_SOUND_VOLUME, 65).coerceIn(10, 100),
            perKeySounds = prefs.getBoolean(KEY_PER_KEY_SOUNDS, true),
            doubleSpacePeriod = prefs.getBoolean(KEY_DOUBLE_SPACE, true),
            quickPhrases = phrases,
            customShortcuts = shortcuts,
            learnedWordCounts = learned,
            clipboardHistory = clips,
            clipboardAutoSave = prefs.getBoolean(KEY_CLIPBOARD_AUTO_SAVE, true)
        )
    }

    fun updateTheme(themeId: String) {
        prefs.edit()
            .putString(KEY_THEME_ID, themeId)
            .putBoolean(KEY_USE_CUSTOM_COLORS, false)
            .apply()
        _settings.value = readSettings()
    }

    fun updateAppLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_APP_LANGUAGE, language.id).apply()
        _settings.value = readSettings()
    }

    fun updateDefaultMode(mode: InputMode) {
        prefs.edit().putString(KEY_DEFAULT_MODE, mode.id).apply()
        _settings.value = readSettings()
    }

    fun updateHeightPreset(preset: KeyboardHeightPreset) {
        prefs.edit().putString(KEY_HEIGHT_PRESET, preset.id).apply()
        _settings.value = readSettings()
    }

    fun updateKeyCornerRadiusDp(radiusDp: Int) {
        prefs.edit().putInt(KEY_CORNER_RADIUS_DP, radiusDp.coerceIn(2, 18)).apply()
        _settings.value = readSettings()
    }

    fun updateCustomColors(
        enabled: Boolean,
        accentHex: Long? = null,
        boardHex: Long? = null,
        gradientEndHex: Long? = null,
        clearGradientEnd: Boolean = false
    ) {
        val editor = prefs.edit().putBoolean(KEY_USE_CUSTOM_COLORS, enabled)
        accentHex?.let { editor.putLong(KEY_CUSTOM_ACCENT_COLOR, it) }
        boardHex?.let { editor.putLong(KEY_CUSTOM_BOARD_COLOR, it) }
        if (clearGradientEnd) {
            editor.remove(KEY_CUSTOM_GRADIENT_END)
        } else if (gradientEndHex != null) {
            editor.putLong(KEY_CUSTOM_GRADIENT_END, gradientEndHex)
        }
        editor.apply()
        _settings.value = readSettings()
    }

    fun updateCustomBackgroundPath(path: String?) {
        val editor = prefs.edit()
        if (path.isNullOrBlank()) {
            editor.remove(KEY_CUSTOM_BG_PATH)
        } else {
            editor.putString(KEY_CUSTOM_BG_PATH, path)
        }
        editor.apply()
        _settings.value = readSettings()
    }

    fun updateCustomBackgroundDimPercent(dimPercent: Int) {
        prefs.edit().putInt(KEY_CUSTOM_BG_DIM, dimPercent.coerceIn(0, 85)).apply()
        _settings.value = readSettings()
    }

    fun updateKeycapOpacityPercent(opacityPercent: Int) {
        prefs.edit().putInt(KEY_KEYCAP_OPACITY, opacityPercent.coerceIn(45, 100)).apply()
        _settings.value = readSettings()
    }

    fun updateShowKeyBorders(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_BORDERS, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateShowKeyPopup(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_POPUP, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateShowNumberRow(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_NUMBER_ROW, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateShowConjunctRow(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_CONJUNCT_ROW, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateShowSuggestionStrip(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_SUGGESTIONS, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateAutoCommitPhonetic(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_COMMIT, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateUseBengaliDigits(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BENGALI_DIGITS, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateHapticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateHapticStyle(style: HapticStyle) {
        prefs.edit().putString(KEY_HAPTIC_STYLE, style.id).apply()
        _settings.value = readSettings()
    }

    fun updateHapticDurationMs(durationMs: Int) {
        prefs.edit().putInt(KEY_HAPTIC_DURATION_MS, durationMs.coerceIn(5, 60)).apply()
        _settings.value = readSettings()
    }

    fun updateHapticAmplitude(amplitude: Int) {
        prefs.edit().putInt(KEY_HAPTIC_AMPLITUDE, amplitude.coerceIn(40, 255)).apply()
        _settings.value = readSettings()
    }

    fun updateSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateKeySoundStyle(style: KeySoundStyle) {
        prefs.edit().putString(KEY_SOUND_STYLE, style.id).apply()
        _settings.value = readSettings()
    }

    fun updateSoundVolumePercent(volumePercent: Int) {
        prefs.edit().putInt(KEY_SOUND_VOLUME, volumePercent.coerceIn(10, 100)).apply()
        _settings.value = readSettings()
    }

    fun updatePerKeySounds(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PER_KEY_SOUNDS, enabled).apply()
        _settings.value = readSettings()
    }

    fun updateDoubleSpacePeriod(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DOUBLE_SPACE, enabled).apply()
        _settings.value = readSettings()
    }

    fun addQuickPhrase(phrase: String) {
        val cleaned = phrase.trim()
        if (cleaned.isEmpty()) return
        val current = _settings.value.quickPhrases.toMutableList()
        if (current.contains(cleaned)) return
        current.add(0, cleaned)
        savePhrases(current)
    }

    fun removeQuickPhrase(phrase: String) {
        val current = _settings.value.quickPhrases.toMutableList()
        current.remove(phrase)
        savePhrases(current)
    }

    fun resetQuickPhrases() {
        savePhrases(DefaultQuickPhrases)
    }

    fun addShortcut(trigger: String, expansion: String) {
        val key = trigger.trim().lowercase().replace(" ", "")
        val value = expansion.trim()
        if (key.isEmpty() || value.isEmpty()) return
        val map = _settings.value.customShortcuts.toMutableMap()
        map[key] = value
        saveShortcuts(map)
    }

    fun removeShortcut(trigger: String) {
        val map = _settings.value.customShortcuts.toMutableMap()
        map.remove(trigger)
        saveShortcuts(map)
    }

    fun resetShortcuts() {
        saveShortcuts(DefaultShortcuts)
    }

    fun recordWordUsage(rawText: String) {
        val tokens = rawText
            .split(Regex("\\s+"))
            .map { it.trim(' ', '।', '.', ',', '!', '?', ':', ';', '"', '\'') }
            .filter { it.length >= 2 }
        if (tokens.isEmpty()) return

        val map = _settings.value.learnedWordCounts.toMutableMap()
        tokens.forEach { word ->
            map[word] = (map[word] ?: 0) + 1
        }
        // Keep top 120 most frequent words so preferences stay light and fast
        val pruned = map.entries
            .sortedByDescending { it.value }
            .take(120)
            .associate { it.key to it.value }
        val encoded = pruned.entries.joinToString(ITEM_DELIMITER) { "${it.key}$FIELD_DELIMITER${it.value}" }
        prefs.edit().putString(KEY_LEARNED_WORDS, encoded).apply()
        _settings.value = readSettings()
    }

    fun clearLearnedWords() {
        prefs.edit().remove(KEY_LEARNED_WORDS).apply()
        _settings.value = readSettings()
    }

    fun updateClipboardAutoSave(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLIPBOARD_AUTO_SAVE, enabled).apply()
        _settings.value = readSettings()
    }

    fun addClipboardEntry(
        text: String,
        isPinned: Boolean = false,
        label: String = "",
        isQuickReply: Boolean = false
    ): ClipboardEntry? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return null
        val cleanedLabel = label.trim().take(24)
        val now = System.currentTimeMillis()
        val current = _settings.value.clipboardHistory.toMutableList()
        val existingIdx = current.indexOfFirst { it.text == cleaned }
        val result: ClipboardEntry
        if (existingIdx >= 0) {
            val existing = current.removeAt(existingIdx)
            result = existing.copy(
                isPinned = existing.isPinned || isPinned,
                label = cleanedLabel.ifEmpty { existing.label },
                isQuickReply = existing.isQuickReply || isQuickReply,
                timestampMillis = now
            )
            current.add(0, result)
        } else {
            result = ClipboardEntry(
                id = "clip_${now}_${cleaned.hashCode()}",
                text = cleaned,
                isPinned = isPinned,
                timestampMillis = now,
                label = cleanedLabel,
                isQuickReply = isQuickReply
            )
            current.add(0, result)
        }
        val pinned = current.filter { it.isPinned }.sortedByDescending { it.timestampMillis }
        val unpinned = current.filterNot { it.isPinned }.sortedByDescending { it.timestampMillis }.take(MAX_UNPINNED_CLIPS)
        saveClipboard(pinned + unpinned)
        return result
    }

    fun updateClipboardEntry(id: String, newText: String, newLabel: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty()) return
        val cleanedLabel = newLabel.trim().take(24)
        val updated = _settings.value.clipboardHistory.map { entry ->
            if (entry.id == id) {
                entry.copy(text = cleaned, label = cleanedLabel)
            } else {
                entry
            }
        }
        saveClipboard(updated)
    }

    fun togglePinClipboard(id: String) {
        val updated = _settings.value.clipboardHistory.map { entry ->
            if (entry.id == id) entry.copy(isPinned = !entry.isPinned) else entry
        }.sortedWith(compareByDescending<ClipboardEntry> { it.isPinned }.thenByDescending { it.timestampMillis })
        saveClipboard(updated)
    }

    fun toggleClipboardQuickReply(id: String) {
        val updated = _settings.value.clipboardHistory.map { entry ->
            if (entry.id == id) entry.copy(isQuickReply = !entry.isQuickReply) else entry
        }
        saveClipboard(updated)
    }

    fun togglePinQuickPhrase(phrase: String) {
        val cleaned = phrase.trim()
        if (cleaned.isEmpty()) return
        val existing = _settings.value.clipboardHistory.firstOrNull { it.text == cleaned }
        if (existing != null && existing.isPinned) {
            togglePinClipboard(existing.id)
        } else {
            addClipboardEntry(
                text = cleaned,
                isPinned = true,
                isQuickReply = true
            )
        }
    }

    fun markClipboardUsed(id: String) {
        val now = System.currentTimeMillis()
        val updated = _settings.value.clipboardHistory.map { entry ->
            if (entry.id == id && !entry.isPinned) entry.copy(timestampMillis = now) else entry
        }.sortedWith(compareByDescending<ClipboardEntry> { it.isPinned }.thenByDescending { it.timestampMillis })
        saveClipboard(updated)
    }

    fun removeClipboardEntry(id: String) {
        val updated = _settings.value.clipboardHistory.filterNot { it.id == id }
        saveClipboard(updated)
    }

    fun clearUnpinnedClipboard() {
        val updated = _settings.value.clipboardHistory.filter { it.isPinned }
        saveClipboard(updated)
    }

    private fun savePhrases(list: List<String>) {
        prefs.edit().putString(KEY_QUICK_PHRASES, list.joinToString(ITEM_DELIMITER)).apply()
        _settings.value = readSettings()
    }

    private fun saveShortcuts(map: Map<String, String>) {
        val encoded = map.entries.joinToString(ITEM_DELIMITER) { "${it.key}$FIELD_DELIMITER${it.value}" }
        prefs.edit().putString(KEY_SHORTCUTS, encoded).apply()
        _settings.value = readSettings()
    }

    private fun saveClipboard(list: List<ClipboardEntry>) {
        val sorted = list.sortedWith(
            compareByDescending<ClipboardEntry> { it.isPinned }.thenByDescending { it.timestampMillis }
        )
        val encoded = sorted.joinToString(ITEM_DELIMITER) { entry ->
            "$CLIP_V2_PREFIX${entry.id}$FIELD_DELIMITER${if (entry.isPinned) "1" else "0"}$FIELD_DELIMITER${entry.timestampMillis}$FIELD_DELIMITER${if (entry.isQuickReply) "1" else "0"}$FIELD_DELIMITER${entry.label}$FIELD_DELIMITER${entry.text}"
        }
        prefs.edit().putString(KEY_CLIPBOARD, encoded).apply()
        _settings.value = readSettings()
    }

    private fun decodeShortcuts(raw: String?): Map<String, String> {
        if (raw == null) return DefaultShortcuts
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        raw.split(ITEM_DELIMITER).forEach { pair ->
            val parts = pair.split(FIELD_DELIMITER, limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                result[parts[0]] = parts[1]
            }
        }
        return result
    }

    private fun decodeLearnedWords(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, Int>()
        raw.split(ITEM_DELIMITER).forEach { pair ->
            val parts = pair.split(FIELD_DELIMITER, limit = 2)
            val count = parts.getOrNull(1)?.toIntOrNull()
            if (parts.size == 2 && parts[0].isNotBlank() && count != null && count > 0) {
                result[parts[0]] = count
            }
        }
        return result
    }

    private fun decodeClipboard(raw: String?): List<ClipboardEntry> {
        if (raw == null) return DefaultClipboardSamples
        if (raw.isBlank()) return emptyList()
        return raw.split(ITEM_DELIMITER).mapNotNull { item ->
            if (item.startsWith(CLIP_V2_PREFIX)) {
                val payload = item.removePrefix(CLIP_V2_PREFIX)
                val parts = payload.split(FIELD_DELIMITER, limit = 6)
                if (parts.size == 6 && parts[5].isNotBlank()) {
                    ClipboardEntry(
                        id = parts[0],
                        isPinned = parts[1] == "1",
                        timestampMillis = parts[2].toLongOrNull() ?: 0L,
                        isQuickReply = parts[3] == "1",
                        label = parts[4],
                        text = parts[5]
                    )
                } else {
                    null
                }
            } else {
                val parts = item.split(FIELD_DELIMITER, limit = 4)
                if (parts.size == 4 && parts[3].isNotBlank()) {
                    ClipboardEntry(
                        id = parts[0],
                        isPinned = parts[1] == "1",
                        timestampMillis = parts[2].toLongOrNull() ?: 0L,
                        text = parts[3]
                    )
                } else {
                    null
                }
            }
        }.sortedWith(compareByDescending<ClipboardEntry> { it.isPinned }.thenByDescending { it.timestampMillis })
    }

    companion object {
        private const val PREFS_NAME = "likhon_keyboard_prefs"
        private const val ITEM_DELIMITER = "\u001F"
        private const val FIELD_DELIMITER = "\u001E"

        private const val KEY_THEME_ID = "theme_id"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_DEFAULT_MODE = "default_mode"
        private const val KEY_HEIGHT_PRESET = "height_preset"
        private const val KEY_CORNER_RADIUS_DP = "corner_radius_dp"
        private const val KEY_USE_CUSTOM_COLORS = "use_custom_colors"
        private const val KEY_CUSTOM_ACCENT_COLOR = "custom_accent_color"
        private const val KEY_CUSTOM_BOARD_COLOR = "custom_board_color"
        private const val KEY_CUSTOM_GRADIENT_END = "custom_gradient_end"
        private const val KEY_CUSTOM_BG_PATH = "custom_bg_path"
        private const val KEY_CUSTOM_BG_DIM = "custom_bg_dim"
        private const val KEY_KEYCAP_OPACITY = "keycap_opacity"
        private const val KEY_SHOW_BORDERS = "show_borders"
        private const val KEY_SHOW_POPUP = "show_popup"
        private const val KEY_SHOW_NUMBER_ROW = "show_number_row"
        private const val KEY_SHOW_CONJUNCT_ROW = "show_conjunct_row"
        private const val KEY_SHOW_SUGGESTIONS = "show_suggestions"
        private const val KEY_AUTO_COMMIT = "auto_commit"
        private const val KEY_BENGALI_DIGITS = "bengali_digits"
        private const val KEY_HAPTIC = "haptic"
        private const val KEY_HAPTIC_STYLE = "haptic_style"
        private const val KEY_HAPTIC_DURATION_MS = "haptic_duration_ms"
        private const val KEY_HAPTIC_AMPLITUDE = "haptic_amplitude"
        private const val KEY_SOUND = "sound"
        private const val KEY_SOUND_STYLE = "key_sound_style"
        private const val KEY_SOUND_VOLUME = "sound_volume_percent"
        private const val KEY_PER_KEY_SOUNDS = "per_key_sounds"
        private const val KEY_DOUBLE_SPACE = "double_space"
        private const val KEY_QUICK_PHRASES = "quick_phrases"
        private const val KEY_SHORTCUTS = "custom_shortcuts"
        private const val KEY_LEARNED_WORDS = "learned_words"
        private const val KEY_CLIPBOARD = "clipboard_history"
        private const val KEY_CLIPBOARD_AUTO_SAVE = "clipboard_auto_save"
        private const val CLIP_V2_PREFIX = "V2:"
        private const val MAX_UNPINNED_CLIPS = 30

        @Volatile
        private var instance: KeyboardPreferencesRepository? = null

        fun getInstance(context: Context): KeyboardPreferencesRepository {
            return instance ?: synchronized(this) {
                instance ?: KeyboardPreferencesRepository(context).also { instance = it }
            }
        }
    }
}
