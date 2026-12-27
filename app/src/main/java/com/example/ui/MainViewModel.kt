package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackgroundImageStore
import kotlinx.coroutines.launch
import com.example.data.AppLanguage
import com.example.data.ChatMessage
import com.example.data.HapticStyle
import com.example.data.InputMode
import com.example.data.KeyFeedbackType
import com.example.data.KeySoundStyle
import com.example.data.KeyboardHeightPreset
import com.example.data.KeyboardPanel
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.engine.BengaliPhoneticEngine
import com.example.engine.KeyboardLayouts
import com.example.ime.KeyFeedbackController
import com.example.ime.OfflineModelStatus
import com.example.ime.SpeechTypingController
import com.example.ime.VoiceUiSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false
)

data class ChatKeyboardState(
    val committedText: String = "",
    val cursorIndex: Int = 0,
    val composingRaw: String = "",
    val mode: InputMode = InputMode.PHONETIC,
    val panel: KeyboardPanel = KeyboardPanel.LETTERS,
    val isShifted: Boolean = false,
    val emojiCategoryIndex: Int = 0,
    val isVoiceListening: Boolean = false,
    val voiceStatusText: String = "",
    val voiceLocale: String = SpeechTypingController.LOCALE_BANGLA,
    val voiceSnapshot: VoiceUiSnapshot = VoiceUiSnapshot()
) {
    val safeCursor: Int
        get() = cursorIndex.coerceIn(0, committedText.length)

    val textBeforeCursor: String
        get() = committedText.substring(0, safeCursor)

    val textAfterCursor: String
        get() = committedText.substring(safeCursor)

    fun liveComposingPreview(settings: KeyboardSettings): String {
        if (composingRaw.isEmpty()) return ""
        return if (settings.autoCommitPhonetic) {
            BengaliPhoneticEngine.getSuggestions(
                composingRaw,
                settings.customShortcuts,
                settings.learnedWordCounts
            ).firstOrNull() ?: BengaliPhoneticEngine.transliterate(composingRaw)
        } else {
            composingRaw
        }
    }

    fun displayedText(settings: KeyboardSettings): String =
        textBeforeCursor + liveComposingPreview(settings) + textAfterCursor
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = KeyboardPreferencesRepository.getInstance(application)
    private val feedbackController = KeyFeedbackController(application)
    val settings: StateFlow<KeyboardSettings> = repo.settings

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _chatState = MutableStateFlow(
        ChatKeyboardState(mode = repo.settings.value.defaultMode)
    )
    val chatState: StateFlow<ChatKeyboardState> = _chatState.asStateFlow()

    private val _messages = MutableStateFlow(initialWelcomeMessages())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private var nextMessageId = 100L
    private var lastSpaceTapMillis = 0L
    private var lastBanglaMode: InputMode =
        repo.settings.value.defaultMode.takeIf { it != InputMode.ENGLISH } ?: InputMode.PHONETIC

    private val speechController: SpeechTypingController = SpeechTypingController(
        context = application,
        onSnapshotChanged = { snap ->
            _chatState.update { state ->
                val isEn = settings.value.appLanguage == AppLanguage.EN
                state.copy(
                    voiceSnapshot = snap,
                    isVoiceListening = snap.isListening,
                    voiceStatusText = when {
                        snap.partialText.isNotBlank() -> snap.partialText
                        snap.isListening -> if (isEn) "Listening..." else "শুনছি..."
                        snap.statusMessage.isNotBlank() -> snap.statusMessage
                        else -> ""
                    }
                )
            }
        },
        onStateChanged = { listening, partial ->
            _chatState.update {
                it.copy(
                    isVoiceListening = listening,
                    voiceStatusText = when {
                        partial.isNotBlank() -> partial
                        listening -> if (settings.value.appLanguage == AppLanguage.EN) "Listening..." else "শুনছি..."
                        else -> it.voiceStatusText
                    }
                )
            }
        },
        onFinalResult = { spokenText ->
            val stillListening = speechController.isListening
            val isEn = settings.value.appLanguage == AppLanguage.EN
            _chatState.update { state ->
                val flushedBefore = state.textBeforeCursor + state.liveComposingPreview(settings.value)
                val sep = if (flushedBefore.isNotEmpty() && !flushedBefore.endsWith(" ")) " " else ""
                val insert = "$sep$spokenText "
                val nextText = flushedBefore + insert + state.textAfterCursor
                state.copy(
                    committedText = nextText,
                    cursorIndex = flushedBefore.length + insert.length,
                    composingRaw = "",
                    isVoiceListening = stillListening,
                    voiceStatusText = if (stillListening) {
                        if (isEn) "Listening... tap Stop when done" else "বলতে থাকুন... শেষ হলে ⏹ চাপুন"
                    } else ""
                )
            }
            repo.recordWordUsage(spokenText)
        },
        onErrorMessage = { msg ->
            _chatState.update { it.copy(isVoiceListening = false, voiceStatusText = msg) }
        }
    )

    init {
        refreshImeStatus()
        speechController.checkOfflineModelStatus(SpeechTypingController.LOCALE_BANGLA)
    }

    override fun onCleared() {
        speechController.release()
        super.onCleared()
    }

    fun hasAudioPermission(): Boolean = speechController.hasAudioPermission()

    fun toggleVoiceTyping() {
        playFeedback()
        val state = _chatState.value
        if (state.isVoiceListening) {
            speechController.stopListening()
            _chatState.update { it.copy(isVoiceListening = false, voiceStatusText = "") }
        } else {
            val targetLocale = state.voiceLocale
            _chatState.update { it.copy(panel = KeyboardPanel.VOICE) }
            speechController.checkOfflineModelStatus(targetLocale)
            speechController.startListening(
                languageTag = targetLocale,
                useEnglishMessages = settings.value.appLanguage == AppLanguage.EN,
                preferOnDevice = true
            )
        }
    }

    fun toggleVoiceLocale() {
        playFeedback()
        val current = _chatState.value
        val nextLocale = if (current.voiceLocale == SpeechTypingController.LOCALE_BANGLA) {
            SpeechTypingController.LOCALE_ENGLISH
        } else {
            SpeechTypingController.LOCALE_BANGLA
        }
        val wasListening = current.isVoiceListening
        if (wasListening) {
            speechController.stopListening()
        }
        _chatState.update { it.copy(voiceLocale = nextLocale, voiceStatusText = "") }
        speechController.checkOfflineModelStatus(nextLocale)
        if (wasListening) {
            speechController.startListening(
                languageTag = nextLocale,
                useEnglishMessages = settings.value.appLanguage == AppLanguage.EN,
                preferOnDevice = true
            )
        }
    }

    fun triggerOfflineModelDownload(): Boolean {
        playFeedback()
        val locale = _chatState.value.voiceLocale
        val started = speechController.triggerOfflineModelDownload(locale)
        if (!started && _chatState.value.voiceSnapshot.modelStatus == OfflineModelStatus.UNKNOWN) {
            _chatState.update {
                it.copy(
                    voiceStatusText = if (settings.value.appLanguage == AppLanguage.EN) {
                        "Offline pack download requires Android 13+"
                    } else {
                        "অফলাইন প্যাক ডাউনলোডের জন্য Android 13+ প্রয়োজন"
                    }
                )
            }
        }
        return started
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val pkgName = ctx.packageName
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == pkgName } == true
        val defaultIme = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val selected = defaultIme?.startsWith("$pkgName/") == true
        _imeStatus.value = ImeStatus(isEnabled = enabled, isSelected = selected)
    }

    fun syncSystemClipboard(force: Boolean = false) {
        if (!force && !settings.value.clipboardAutoSave) return
        try {
            val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = cm?.primaryClip ?: return
            if (clip.itemCount > 0) {
                val text = clip.getItemAt(0).coerceToText(getApplication())?.toString().orEmpty()
                if (text.isNotBlank()) repo.addClipboardEntry(text)
            }
        } catch (_: Exception) {
        }
    }

    fun copyMessageToClipboard(text: String) {
        try {
            val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Likhon", text))
        } catch (_: Exception) {
        }
        repo.addClipboardEntry(text)
        playFeedback()
    }

    fun getSuggestions(): List<String> {
        val state = _chatState.value
        val s = settings.value
        if (state.mode == InputMode.PHONETIC && state.composingRaw.isNotEmpty()) {
            return BengaliPhoneticEngine.getSuggestions(
                state.composingRaw,
                s.customShortcuts,
                s.learnedWordCounts
            )
        }
        return if (state.mode == InputMode.ENGLISH) {
            val topLearned = s.learnedWordCounts.entries
                .sortedByDescending { it.value }
                .map { it.key }
                .take(2)
            (topLearned + listOf("Hello", "Thanks", "Okay", "How are you?")).distinct().take(5)
        } else {
            BengaliPhoneticEngine.getNextWordSuggestions(state.textBeforeCursor, s.learnedWordCounts)
        }
    }

    fun onKeyPressed(output: String) {
        playFeedback(KeyFeedbackType.LETTER)
        val s = settings.value
        _chatState.update { state ->
            if (state.mode == InputMode.PHONETIC &&
                state.panel == KeyboardPanel.LETTERS &&
                output.length == 1 &&
                output[0].isLetter()
            ) {
                state.copy(
                    composingRaw = state.composingRaw + output,
                    isShifted = false,
                    voiceStatusText = ""
                )
            } else {
                val before = state.textBeforeCursor + state.liveComposingPreview(s)
                val nextText = before + output + state.textAfterCursor
                state.copy(
                    committedText = nextText,
                    cursorIndex = before.length + output.length,
                    composingRaw = "",
                    isShifted = if (state.mode == InputMode.ENGLISH) false else state.isShifted,
                    voiceStatusText = ""
                )
            }
        }
    }

    fun onSpacePressed() {
        playFeedback(KeyFeedbackType.SPACE)
        val s = settings.value
        val now = System.currentTimeMillis()
        var committedWordToLearn: String? = null

        _chatState.update { state ->
            if (state.composingRaw.isNotEmpty()) {
                val word = state.liveComposingPreview(s)
                committedWordToLearn = word
                val before = state.textBeforeCursor + word + " "
                lastSpaceTapMillis = now
                state.copy(
                    committedText = before + state.textAfterCursor,
                    cursorIndex = before.length,
                    composingRaw = "",
                    voiceStatusText = ""
                )
            } else if (s.doubleSpacePeriod &&
                now - lastSpaceTapMillis < 380L &&
                state.textBeforeCursor.endsWith(" ")
            ) {
                val mark = if (state.mode == InputMode.ENGLISH) ". " else "। "
                val before = state.textBeforeCursor.dropLast(1) + mark
                lastSpaceTapMillis = 0L
                state.copy(
                    committedText = before + state.textAfterCursor,
                    cursorIndex = before.length
                )
            } else {
                val before = state.textBeforeCursor + " "
                lastSpaceTapMillis = now
                state.copy(
                    committedText = before + state.textAfterCursor,
                    cursorIndex = before.length
                )
            }
        }
        committedWordToLearn?.let { repo.recordWordUsage(it) }
    }

    fun onMoveCursor(deltaChars: Int) {
        if (deltaChars == 0) return
        val s = settings.value
        _chatState.update { state ->
            val baseText = if (state.composingRaw.isNotEmpty()) {
                state.displayedText(s)
            } else {
                state.committedText
            }
            val startPos = if (state.composingRaw.isNotEmpty()) {
                state.safeCursor + state.liveComposingPreview(s).length
            } else {
                state.safeCursor
            }
            val target = (startPos + deltaChars).coerceIn(0, baseText.length)
            state.copy(
                committedText = baseText,
                cursorIndex = target,
                composingRaw = ""
            )
        }
    }

    fun onBackspacePressed() {
        playFeedback(KeyFeedbackType.DELETE)
        _chatState.update { state ->
            when {
                state.composingRaw.isNotEmpty() -> {
                    state.copy(composingRaw = state.composingRaw.dropLast(1))
                }
                state.safeCursor > 0 -> {
                    val before = state.textBeforeCursor
                    val cpLength = Character.charCount(before.codePointBefore(before.length))
                    val newBefore = before.dropLast(cpLength)
                    state.copy(
                        committedText = newBefore + state.textAfterCursor,
                        cursorIndex = newBefore.length
                    )
                }
                else -> state
            }
        }
    }

    fun onDeleteWholeWord() {
        playFeedback(KeyFeedbackType.DELETE)
        _chatState.update { state ->
            if (state.composingRaw.isNotEmpty()) {
                state.copy(composingRaw = "")
            } else if (state.safeCursor > 0) {
                val before = state.textBeforeCursor
                val startIdx = KeyboardLayouts.findPreviousWordStart(before, before.length)
                val newBefore = before.substring(0, startIdx)
                state.copy(
                    committedText = newBefore + state.textAfterCursor,
                    cursorIndex = newBefore.length
                )
            } else {
                state
            }
        }
    }

    fun onClearComposer() {
        _chatState.update { it.copy(committedText = "", cursorIndex = 0, composingRaw = "", voiceStatusText = "") }
    }

    fun onSuggestionSelected(word: String) {
        playFeedback()
        _chatState.update { state ->
            val before = state.textBeforeCursor + word + " "
            state.copy(
                committedText = before + state.textAfterCursor,
                cursorIndex = before.length,
                composingRaw = "",
                voiceStatusText = ""
            )
        }
        repo.recordWordUsage(word)
    }

    fun onInsertTextAtCursor(text: String, closePanel: Boolean = false) {
        playFeedback()
        val s = settings.value
        _chatState.update { state ->
            val flushedBefore = state.textBeforeCursor + state.liveComposingPreview(s)
            val before = flushedBefore + text
            state.copy(
                committedText = before + state.textAfterCursor,
                cursorIndex = before.length,
                composingRaw = "",
                panel = if (closePanel) KeyboardPanel.LETTERS else state.panel,
                voiceStatusText = ""
            )
        }
    }

    fun onEmojiSelected(emoji: String) = onInsertTextAtCursor(emoji, closePanel = false)

    fun onQuickPhraseSelected(phrase: String) {
        val state = _chatState.value
        val sep = if (state.textBeforeCursor.isNotEmpty() && !state.textBeforeCursor.endsWith(" ")) " " else ""
        onInsertTextAtCursor(sep + phrase, closePanel = true)
    }

    fun onClipboardPaste(text: String) {
        settings.value.clipboardHistory.firstOrNull { it.text == text }?.let {
            repo.markClipboardUsed(it.id)
        }
        onInsertTextAtCursor(text, closePanel = true)
    }

    fun onAddClipboardSnippet(
        text: String,
        isPinned: Boolean = true,
        label: String = "",
        isQuickReply: Boolean = false
    ) {
        repo.addClipboardEntry(text, isPinned = isPinned, label = label, isQuickReply = isQuickReply)
        playFeedback()
    }

    fun onSaveComposerToClipboard() {
        val draft = _chatState.value.displayedText(settings.value).trim()
        if (draft.isNotEmpty()) {
            repo.addClipboardEntry(draft, isPinned = true, isQuickReply = false)
            playFeedback()
        }
    }

    fun onUpdateClipboardEntry(id: String, newText: String, newLabel: String) =
        repo.updateClipboardEntry(id, newText, newLabel)

    fun onTogglePinClipboard(id: String) = repo.togglePinClipboard(id)
    fun onToggleClipboardQuickReply(id: String) = repo.toggleClipboardQuickReply(id)
    fun onTogglePinQuickPhrase(phrase: String) {
        repo.togglePinQuickPhrase(phrase)
        playFeedback()
    }
    fun onRemoveClipboardEntry(id: String) = repo.removeClipboardEntry(id)
    fun onClearUnpinnedClipboard() = repo.clearUnpinnedClipboard()
    fun updateClipboardAutoSave(enabled: Boolean) = repo.updateClipboardAutoSave(enabled)

    fun onToggleShift() {
        playFeedback()
        _chatState.update { it.copy(isShifted = !it.isShifted) }
    }

    fun onCycleMode() {
        playFeedback()
        val s = settings.value
        _chatState.update { state ->
            val flushedBefore = state.textBeforeCursor + state.liveComposingPreview(s)
            val nextMode = state.mode.next()
            if (nextMode != InputMode.ENGLISH) {
                lastBanglaMode = nextMode
            }
            state.copy(
                committedText = flushedBefore + state.textAfterCursor,
                cursorIndex = flushedBefore.length,
                composingRaw = "",
                mode = nextMode,
                panel = KeyboardPanel.LETTERS,
                isShifted = false
            )
        }
    }

    fun onToggleEnglishBangla() {
        playFeedback()
        val s = settings.value
        _chatState.update { state ->
            val flushedBefore = state.textBeforeCursor + state.liveComposingPreview(s)
            val nextMode = if (state.mode == InputMode.ENGLISH) {
                lastBanglaMode
            } else {
                lastBanglaMode = state.mode
                InputMode.ENGLISH
            }
            state.copy(
                committedText = flushedBefore + state.textAfterCursor,
                cursorIndex = flushedBefore.length,
                composingRaw = "",
                mode = nextMode,
                panel = if (state.panel == KeyboardPanel.NUMPAD) KeyboardPanel.NUMPAD else KeyboardPanel.LETTERS,
                isShifted = false
            )
        }
    }

    fun onTogglePanel(target: KeyboardPanel) {
        playFeedback()
        if (target == KeyboardPanel.CLIPBOARD) {
            syncSystemClipboard()
        }
        val state = _chatState.value
        val nextPanel = if (state.panel == target) KeyboardPanel.LETTERS else target
        if (state.isVoiceListening && nextPanel != KeyboardPanel.VOICE) {
            speechController.stopListening()
        }
        _chatState.update {
            it.copy(
                panel = nextPanel,
                isVoiceListening = if (nextPanel != KeyboardPanel.VOICE) false else it.isVoiceListening
            )
        }
    }

    fun onSelectEmojiCategory(index: Int) {
        playFeedback()
        _chatState.update { it.copy(emojiCategoryIndex = index) }
    }

    fun onSendMessage() {
        val state = _chatState.value
        val fullText = state.displayedText(settings.value).trim()
        if (fullText.isEmpty()) return

        playFeedback(KeyFeedbackType.ENTER)
        repo.recordWordUsage(fullText)
        val nowTime = formatTime()
        _messages.update { list ->
            list + ChatMessage(
                id = nextMessageId++,
                text = fullText,
                isFromMe = true,
                timestampLabel = nowTime
            )
        }
        _chatState.update { it.copy(committedText = "", cursorIndex = 0, composingRaw = "", voiceStatusText = "") }

        buildFriendlyReply(fullText)?.let { reply ->
            _messages.update { list ->
                list + ChatMessage(
                    id = nextMessageId++,
                    text = reply,
                    isFromMe = false,
                    timestampLabel = nowTime
                )
            }
        }
    }

    fun onClearChat() {
        _messages.value = initialWelcomeMessages()
    }

    // Settings mutations
    fun updateTheme(themeId: String) = repo.updateTheme(themeId)
    fun updateAppLanguage(language: AppLanguage) = repo.updateAppLanguage(language)
    fun toggleAppLanguage() = repo.updateAppLanguage(settings.value.appLanguage.toggle())
    fun updateDefaultMode(mode: InputMode) {
        repo.updateDefaultMode(mode)
        _chatState.update { it.copy(mode = mode, composingRaw = "", panel = KeyboardPanel.LETTERS) }
    }
    fun updateHeightPreset(preset: KeyboardHeightPreset) = repo.updateHeightPreset(preset)
    fun updateKeyCornerRadiusDp(radiusDp: Int) = repo.updateKeyCornerRadiusDp(radiusDp)
    fun updateCustomColors(
        enabled: Boolean,
        accentHex: Long? = null,
        boardHex: Long? = null,
        gradientEndHex: Long? = null,
        clearGradientEnd: Boolean = false
    ) = repo.updateCustomColors(enabled, accentHex, boardHex, gradientEndHex, clearGradientEnd)

    fun setCustomBackgroundPhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = BackgroundImageStore.savePickedPhoto(getApplication(), uri)
            if (savedPath != null) {
                repo.updateCustomBackgroundPath(savedPath)
            }
        }
    }

    fun clearCustomBackgroundPhoto() {
        BackgroundImageStore.deletePhoto(getApplication(), settings.value.customBackgroundPath)
        repo.updateCustomBackgroundPath(null)
    }

    fun updateCustomBackgroundDimPercent(dimPercent: Int) = repo.updateCustomBackgroundDimPercent(dimPercent)
    fun updateKeycapOpacityPercent(opacityPercent: Int) = repo.updateKeycapOpacityPercent(opacityPercent)
    fun updateShowKeyBorders(enabled: Boolean) = repo.updateShowKeyBorders(enabled)
    fun updateShowKeyPopup(enabled: Boolean) = repo.updateShowKeyPopup(enabled)
    fun updateShowNumberRow(enabled: Boolean) = repo.updateShowNumberRow(enabled)
    fun updateShowConjunctRow(enabled: Boolean) = repo.updateShowConjunctRow(enabled)
    fun updateShowSuggestionStrip(enabled: Boolean) = repo.updateShowSuggestionStrip(enabled)
    fun updateAutoCommitPhonetic(enabled: Boolean) = repo.updateAutoCommitPhonetic(enabled)
    fun updateUseBengaliDigits(enabled: Boolean) = repo.updateUseBengaliDigits(enabled)
    fun updateHapticEnabled(enabled: Boolean) = repo.updateHapticEnabled(enabled)
    fun updateHapticStyle(style: HapticStyle) {
        repo.updateHapticStyle(style)
        feedbackController.play(KeyFeedbackType.LETTER, settings.value)
    }
    fun updateHapticDurationMs(durationMs: Int) = repo.updateHapticDurationMs(durationMs)
    fun updateHapticAmplitude(amplitude: Int) = repo.updateHapticAmplitude(amplitude)
    fun updateSoundEnabled(enabled: Boolean) = repo.updateSoundEnabled(enabled)
    fun updateKeySoundStyle(style: KeySoundStyle) {
        repo.updateKeySoundStyle(style)
        feedbackController.play(KeyFeedbackType.LETTER, settings.value)
    }
    fun updateSoundVolumePercent(volumePercent: Int) = repo.updateSoundVolumePercent(volumePercent)
    fun updatePerKeySounds(enabled: Boolean) = repo.updatePerKeySounds(enabled)
    fun previewKeyFeedback(type: KeyFeedbackType) = feedbackController.play(type, settings.value)
    fun updateDoubleSpacePeriod(enabled: Boolean) = repo.updateDoubleSpacePeriod(enabled)
    fun addQuickPhrase(phrase: String) = repo.addQuickPhrase(phrase)
    fun removeQuickPhrase(phrase: String) = repo.removeQuickPhrase(phrase)
    fun resetQuickPhrases() = repo.resetQuickPhrases()
    fun addShortcut(trigger: String, expansion: String) = repo.addShortcut(trigger, expansion)
    fun removeShortcut(trigger: String) = repo.removeShortcut(trigger)
    fun resetShortcuts() = repo.resetShortcuts()
    fun clearLearnedWords() = repo.clearLearnedWords()

    private fun buildFriendlyReply(sent: String): String? = when {
        sent.contains("কেমন") -> "আমি খুব ভালো আছি! 😊 তোমার খবর কী?"
        sent.contains("সালাম") -> "ওয়ালাইকুম আসসালাম! কেমন আছো?"
        sent.contains("শুভ সকাল") -> "শুভ সকাল! দিনটি সুন্দর কাটুক ☀️"
        sent.contains("শুভ রাত্রি") -> "শুভ রাত্রি! ভালো থেকো 🌙"
        sent.contains("ধন্যবাদ") -> "স্বাগতম! বাংলায় চ্যাট করা এখন দারুণ সহজ।"
        sent.contains("ভালোবাসা") || sent.contains("ভালোবাসি") -> "অনেক ভালোবাসা রইল! ❤️"
        sent.contains("কোথায়") -> "বাসাতেই আছি, একটু আড্ডা দিচ্ছি ☕"
        else -> null
    }

    private fun formatTime(): String {
        val raw = SimpleDateFormat("hh:mm", Locale.US).format(Date())
        return if (settings.value.appLanguage == AppLanguage.EN) {
            raw
        } else {
            raw.map { ch ->
                if (ch in '0'..'9') ('০'.code + (ch - '0')).toChar() else ch
            }.joinToString("")
        }
    }

    private fun playFeedback(type: KeyFeedbackType = KeyFeedbackType.SPECIAL) {
        feedbackController.play(type, settings.value)
    }

    private fun initialWelcomeMessages(): List<ChatMessage> = listOf(
        ChatMessage(
            id = 1L,
            text = "হ্যালো! লিখন কিবোর্ডে স্বাগতম 😊\nস্পেসবারে স্লাইড করে কার্সর সরান, বা ব্যাকস্পেসে বামে সোয়াইপ করে পুরো শব্দ মুছুন!",
            isFromMe = false,
            timestampLabel = "০৯:১০"
        ),
        ChatMessage(
            id = 2L,
            text = "আমি বাংলায় সহজে চ্যাট করছি!",
            isFromMe = true,
            timestampLabel = "০৯:১১"
        )
    )
}
