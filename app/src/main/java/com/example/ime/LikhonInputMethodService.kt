package com.example.ime

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.R
import com.example.data.BackgroundImageStore
import com.example.data.ClipboardEntry
import com.example.data.ClipboardHelper
import com.example.data.ClipboardTab
import com.example.data.InputMode
import com.example.data.KeyFeedbackType
import com.example.data.KeyboardPanel
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePreset
import com.example.engine.BengaliPhoneticEngine
import com.example.engine.KeySpec
import com.example.engine.KeyboardLayouts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Core Android InputMethodService for Likhon Bengali Keyboard.
 * Supports Phonetic, Probhat, Jatiya, and English layouts, dedicated conjunct row,
 * voice typing, clipboard history with pinned clips, spacebar cursor slide,
 * swipe-left whole-word delete, personal shortcuts, frequent word learning,
 * and custom theme colors / corner roundness.
 */
class LikhonInputMethodService : InputMethodService() {

    private lateinit var prefsRepo: KeyboardPreferencesRepository
    private lateinit var feedbackController: KeyFeedbackController
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var clipboardManager: ClipboardManager? = null
    private val clipChangedListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureLatestClipboard()
    }

    private var speechController: SpeechTypingController? = null
    private var voiceSnapshot: VoiceUiSnapshot = VoiceUiSnapshot()
    private var voiceLocale: String = SpeechTypingController.LOCALE_BANGLA
    private var isVoiceListening = false
    private var voiceStatusText: String = ""
    private var voiceWaveBars: List<View> = emptyList()
    private var voiceLiveTextView: TextView? = null
    private var voiceStatusView: TextView? = null
    private var voiceMicBtnView: TextView? = null

    private var bengaliTypeface: Typeface? = null
    private var imeFrameContainer: FrameLayout? = null
    private var bgImageView: ImageView? = null
    private var bgScrimView: View? = null
    private var cachedBgPath: String? = null
    private var cachedBgBitmap: Bitmap? = null
    private var rootContainer: LinearLayout? = null
    private var stripContainer: LinearLayout? = null
    private var bodyContainer: LinearLayout? = null
    private var keyPopupWindow: PopupWindow? = null
    private var keyPopupLabel: TextView? = null

    private var currentMode: InputMode = InputMode.PHONETIC
    private var lastBanglaMode: InputMode = InputMode.PHONETIC
    private var currentPanel: KeyboardPanel = KeyboardPanel.LETTERS
    private var fieldConfig: ImeFieldConfig = ImeFieldConfig()
    private var isShifted: Boolean = false
    private var emojiCategoryIndex: Int = 0
    private var clipboardTab: ClipboardTab = ClipboardTab.ALL
    private var confirmClearClipboard: Boolean = false
    private val composingBuffer: StringBuilder = StringBuilder()
    private var lastSpaceTapMillis: Long = 0L

    private var isDeletingRepeatedly = false
    private val repeatDeleteRunnable = object : Runnable {
        override fun run() {
            if (!isDeletingRepeatedly) return
            playFeedback(KeyFeedbackType.DELETE)
            handleBackspace()
            mainHandler.postDelayed(this, REPEAT_DELETE_INTERVAL_MS)
        }
    }

    private val settings: KeyboardSettings
        get() = prefsRepo.settings.value

    private val theme: KeyboardThemePreset
        get() {
            val base = settings.activeTheme
            if (!settings.hasCustomPhoto && base.boardGradientEnd == null) return base
            val pct = settings.keycapOpacityPercent.coerceIn(45, 100)
            return base.copy(
                keyBackground = withAlphaPercent(base.keyBackground, pct),
                specialKeyBackground = withAlphaPercent(base.specialKeyBackground, (pct - 4).coerceAtLeast(35)),
                stripBackground = withAlphaPercent(base.stripBackground, (pct - 8).coerceAtLeast(30)),
                suggestionChipBg = withAlphaPercent(base.suggestionChipBg, (pct - 2).coerceAtLeast(40))
            )
        }

    override fun onCreate() {
        super.onCreate()
        prefsRepo = KeyboardPreferencesRepository.getInstance(this)
        feedbackController = KeyFeedbackController(this)
        currentMode = settings.defaultMode
        if (currentMode != InputMode.ENGLISH) {
            lastBanglaMode = currentMode
        }
        bengaliTypeface = ResourcesCompat.getFont(this, R.font.noto_sans_bengali)

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipChangedListener)

        speechController = SpeechTypingController(
            context = this,
            onSnapshotChanged = { snap ->
                mainHandler.post {
                    voiceSnapshot = snap
                    isVoiceListening = snap.isListening
                    voiceStatusText = when {
                        snap.partialText.isNotBlank() -> snap.partialText
                        snap.statusMessage.isNotBlank() -> snap.statusMessage
                        else -> ""
                    }
                    updateVoicePanelViews()
                    stripContainer?.let { renderStrip(it) }
                }
            },
            onStateChanged = { listening, partial ->
                mainHandler.post {
                    isVoiceListening = listening
                    if (listening && partial.isNotBlank() && !fieldConfig.isPasswordOrSecret) {
                        currentInputConnection?.setComposingText(partial, 1)
                    }
                }
            },
            onFinalResult = { text ->
                mainHandler.post {
                    isVoiceListening = speechController?.isListening == true
                    voiceStatusText = if (isVoiceListening) {
                        if (settings.appLanguage == com.example.data.AppLanguage.EN) {
                            "Listening... tap Stop when done"
                        } else {
                            "বলতে থাকুন... শেষ হলে ⏹ চাপুন"
                        }
                    } else ""
                    commitCurrentComposing()
                    currentInputConnection?.let { ic ->
                        ic.commitText("$text ", 1)
                        ic.finishComposingText()
                    }
                    if (!fieldConfig.isPasswordOrSecret) {
                        prefsRepo.recordWordUsage(text)
                    }
                    updateVoicePanelViews()
                    stripContainer?.let { renderStrip(it) }
                }
            },
            onErrorMessage = { msg ->
                mainHandler.post {
                    isVoiceListening = false
                    voiceStatusText = msg
                    currentInputConnection?.finishComposingText()
                    updateVoicePanelViews()
                    stripContainer?.let { renderStrip(it) }
                    mainHandler.postDelayed({
                        if (!isVoiceListening && voiceStatusText == msg) {
                            voiceStatusText = ""
                            stripContainer?.let { renderStrip(it) }
                        }
                    }, 3200L)
                }
            }
        )
        speechController?.checkOfflineModelStatus(voiceLocale)

        serviceScope.launch {
            prefsRepo.settings.drop(1).collect {
                if (rootContainer != null) {
                    rebuildKeyboard()
                }
            }
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        val frame = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val imageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            visibility = View.GONE
        }

        val scrim = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            visibility = View.GONE
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(dp(4), dp(4), dp(4), dp(8))
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.setPadding(dp(4), dp(4), dp(4), dp(8) + navBars.bottom)
            insets
        }

        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(42)
            )
            setPadding(dp(4), dp(2), dp(4), dp(2))
        }

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        root.addView(strip)
        root.addView(body)

        frame.addView(imageView)
        frame.addView(scrim)
        frame.addView(root)

        imeFrameContainer = frame
        bgImageView = imageView
        bgScrimView = scrim
        rootContainer = root
        stripContainer = strip
        bodyContainer = body

        rebuildKeyboard()
        return frame
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        if (!restarting) {
            composingBuffer.clear()
        }
        fieldConfig = ImeFieldAnalyzer.analyze(attribute)
        val subtypeMode = resolveCurrentSubtypeMode()
        currentMode = when {
            fieldConfig.forceEnglish -> InputMode.ENGLISH
            subtypeMode != null -> subtypeMode
            else -> settings.defaultMode
        }
        if (currentMode != InputMode.ENGLISH) {
            lastBanglaMode = currentMode
        }
        currentPanel = if (fieldConfig.startInSymbols) KeyboardPanel.NUMPAD else KeyboardPanel.LETTERS
        isShifted = false
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        fieldConfig = ImeFieldAnalyzer.analyze(info)
        if (!restarting) {
            composingBuffer.clear()
            currentPanel = if (fieldConfig.startInSymbols) KeyboardPanel.NUMPAD else KeyboardPanel.LETTERS
            if (fieldConfig.forceEnglish) {
                currentMode = InputMode.ENGLISH
            }
        }
        captureLatestClipboard()
        rebuildKeyboard()
    }

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        if (fieldConfig.forceEnglish) return
        val resolved = ImeFieldAnalyzer.resolveSubtypeMode(newSubtype) ?: return
        if (resolved != currentMode) {
            commitCurrentComposing()
            currentMode = resolved
            currentPanel = KeyboardPanel.LETTERS
            isShifted = false
            rebuildKeyboard()
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (composingBuffer.isNotEmpty() &&
            (candidatesStart == -1 || candidatesEnd == -1 ||
                newSelStart < candidatesStart || newSelEnd > candidatesEnd)
        ) {
            composingBuffer.clear()
            stripContainer?.let { renderStrip(it) }
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopRepeatDelete()
        dismissKeyPopup()
        speechController?.stopListening()
        isVoiceListening = false
    }

    override fun onFinishInput() {
        super.onFinishInput()
        stopRepeatDelete()
        dismissKeyPopup()
        speechController?.stopListening()
        isVoiceListening = false
        composingBuffer.clear()
    }

    override fun onDestroy() {
        stopRepeatDelete()
        dismissKeyPopup()
        cachedBgBitmap?.recycle()
        cachedBgBitmap = null
        cachedBgPath = null
        speechController?.release()
        clipboardManager?.removePrimaryClipChangedListener(clipChangedListener)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun captureLatestClipboard(force: Boolean = false) {
        if (fieldConfig.isPasswordOrSecret) return
        if (!force && !settings.clipboardAutoSave) return
        try {
            val clip = clipboardManager?.primaryClip ?: return
            if (clip.itemCount > 0) {
                val text = clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
                if (text.isNotBlank()) {
                    prefsRepo.addClipboardEntry(text)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun resolveCurrentSubtypeMode(): InputMode? {
        return try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ImeFieldAnalyzer.resolveSubtypeMode(imm?.currentInputMethodSubtype)
        } catch (_: Exception) {
            null
        }
    }

    private fun rebuildKeyboard() {
        val root = rootContainer ?: return
        val strip = stripContainer ?: return
        val body = bodyContainer ?: return
        val rawTheme = settings.activeTheme
        val t = theme

        val photoPath = settings.customBackgroundPath
        if (!photoPath.isNullOrBlank()) {
            if (cachedBgPath != photoPath) {
                cachedBgBitmap?.recycle()
                cachedBgBitmap = BackgroundImageStore.decodeScaledForIme(photoPath)
                cachedBgPath = photoPath
            }
            val bmp = cachedBgBitmap
            if (bmp != null) {
                bgImageView?.setImageBitmap(bmp)
                bgImageView?.visibility = View.VISIBLE
                val dimAlpha = (255 * settings.customBackgroundDimPercent.coerceIn(0, 85) / 100)
                bgScrimView?.setBackgroundColor(Color.argb(dimAlpha, 0, 0, 0))
                bgScrimView?.visibility = View.VISIBLE
                root.setBackgroundColor(Color.TRANSPARENT)
            } else {
                bgImageView?.visibility = View.GONE
                bgScrimView?.visibility = View.GONE
                applyThemeBoardBackground(root, rawTheme)
            }
        } else {
            bgImageView?.visibility = View.GONE
            bgScrimView?.visibility = View.GONE
            applyThemeBoardBackground(root, rawTheme)
        }

        strip.setBackgroundColor(t.stripBackground.toInt())

        val showStrip = (settings.showSuggestionStrip && !fieldConfig.hideSuggestions) ||
            currentPanel != KeyboardPanel.LETTERS
        strip.visibility = if (showStrip) View.VISIBLE else View.GONE

        if (showStrip) {
            renderStrip(strip)
        }
        body.removeAllViews()

        when (currentPanel) {
            KeyboardPanel.LETTERS -> renderLetterKeyboard(body)
            KeyboardPanel.NUMPAD -> renderNumpadPanel(body)
            KeyboardPanel.SYMBOLS -> renderSymbolKeyboard(body, pageTwo = false)
            KeyboardPanel.SYMBOLS_MORE -> renderSymbolKeyboard(body, pageTwo = true)
            KeyboardPanel.EMOJI -> renderEmojiPanel(body)
            KeyboardPanel.QUICK_CHAT -> renderQuickChatPanel(body)
            KeyboardPanel.CLIPBOARD -> renderClipboardPanel(body)
            KeyboardPanel.VOICE -> renderVoicePanel(body)
        }
    }

    private fun renderStrip(strip: LinearLayout) {
        strip.removeAllViews()
        val t = theme
        val radius = dp(settings.keyCornerRadiusDp).toFloat()

        // Layout mode switcher pill (ফোনেটিক / প্রভাত / জাতীয় / EN)
        val modeBtn = TextView(this).apply {
            text = currentMode.shortLabelFor(settings.appLanguage)
            typeface = bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setTextColor(t.actionKeyContent.toInt())
            background = roundedDrawable(t.actionKeyBackground.toInt(), (radius + dp(4)), null)
            gravity = Gravity.CENTER
            contentDescription = getString(R.string.cd_switch_language)
            setPadding(dp(9), dp(4), dp(9), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(30)
            ).apply { marginEnd = dp(5) }
            setOnClickListener {
                playFeedback()
                commitCurrentComposing()
                val nextMode = currentMode.next()
                if (nextMode != InputMode.ENGLISH) {
                    lastBanglaMode = nextMode
                }
                currentMode = nextMode
                currentPanel = KeyboardPanel.LETTERS
                isShifted = false
                rebuildKeyboard()
            }
        }
        strip.addView(modeBtn)

        // Prominent big-digit numpad toggle button in toolbar strip
        val numpadBtn = TextView(this).apply {
            text = if (currentMode == InputMode.ENGLISH || fieldConfig.forceAsciiDigits) "123" else "১২৩"
            typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            val active = currentPanel == KeyboardPanel.NUMPAD
            setTextColor(if (active) t.actionKeyContent.toInt() else t.actionKeyBackground.toInt())
            background = roundedDrawable(
                if (active) t.actionKeyBackground.toInt() else t.suggestionChipBg.toInt(),
                radius + dp(2),
                null
            )
            gravity = Gravity.CENTER
            contentDescription = getString(R.string.cd_numpad)
            setPadding(dp(9), dp(4), dp(9), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(30)
            ).apply { marginEnd = dp(5) }
            setOnClickListener {
                playFeedback()
                commitCurrentComposing()
                currentPanel = if (currentPanel == KeyboardPanel.NUMPAD) {
                    KeyboardPanel.LETTERS
                } else {
                    KeyboardPanel.NUMPAD
                }
                rebuildKeyboard()
            }
        }
        strip.addView(numpadBtn)

        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        }
        val chipsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        if (voiceStatusText.isNotBlank()) {
            val status = TextView(this).apply {
                text = if (isVoiceListening) "🎙 $voiceStatusText" else voiceStatusText
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(t.actionKeyBackground.toInt())
                setPadding(dp(6), dp(4), dp(6), dp(4))
            }
            chipsRow.addView(status)
        } else if (!fieldConfig.hideSuggestions) {
            val suggestions = getActiveSuggestions()
            suggestions.forEachIndexed { idx, word ->
                val isTop = idx == 0 && composingBuffer.isNotEmpty()
                val chip = TextView(this).apply {
                    text = word
                    typeface = bengaliTypeface
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                    setTextColor(if (isTop) t.actionKeyBackground.toInt() else t.keyText.toInt())
                    background = roundedDrawable(
                        if (isTop) t.suggestionChipBg.toInt() else Color.TRANSPARENT,
                        dp(8).toFloat(),
                        null
                    )
                    setPadding(dp(9), dp(4), dp(9), dp(4))
                    gravity = Gravity.CENTER
                    setOnClickListener {
                        playFeedback()
                        applySuggestion(word)
                    }
                }
                chipsRow.addView(chip)
            }
        }
        scroll.addView(chipsRow)
        strip.addView(scroll)

        if (!fieldConfig.isPasswordOrSecret) {
            // Clipboard toggle button
            val clipBtn = createToolbarIconButton(
                label = "📋",
                selected = currentPanel == KeyboardPanel.CLIPBOARD,
                description = getString(R.string.cd_clipboard)
            ) {
                captureLatestClipboard()
                currentPanel = if (currentPanel == KeyboardPanel.CLIPBOARD) {
                    KeyboardPanel.LETTERS
                } else {
                    KeyboardPanel.CLIPBOARD
                }
                rebuildKeyboard()
            }
            strip.addView(clipBtn)

            // Quick chat toggle button
            val chatBtn = createToolbarIconButton(
                label = if (currentPanel == KeyboardPanel.QUICK_CHAT) "⌨" else "💬",
                selected = currentPanel == KeyboardPanel.QUICK_CHAT,
                description = "Quick Chat"
            ) {
                currentPanel = if (currentPanel == KeyboardPanel.QUICK_CHAT) {
                    KeyboardPanel.LETTERS
                } else {
                    KeyboardPanel.QUICK_CHAT
                }
                rebuildKeyboard()
            }
            strip.addView(chatBtn)

            // Voice typing microphone button opens dedicated offline-capable voice panel
            val micBtn = createToolbarIconButton(
                label = if (isVoiceListening) "⏹" else "🎙",
                selected = isVoiceListening || currentPanel == KeyboardPanel.VOICE,
                description = getString(R.string.cd_voice)
            ) {
                if (currentPanel == KeyboardPanel.VOICE) {
                    speechController?.stopListening()
                    currentPanel = KeyboardPanel.LETTERS
                    rebuildKeyboard()
                } else {
                    commitCurrentComposing()
                    voiceLocale = if (currentMode == InputMode.ENGLISH) {
                        SpeechTypingController.LOCALE_ENGLISH
                    } else {
                        SpeechTypingController.LOCALE_BANGLA
                    }
                    speechController?.checkOfflineModelStatus(voiceLocale)
                    currentPanel = KeyboardPanel.VOICE
                    rebuildKeyboard()
                    if (speechController?.hasAudioPermission() == true) {
                        speechController?.startListening(
                            languageTag = voiceLocale,
                            useEnglishMessages = settings.appLanguage == com.example.data.AppLanguage.EN,
                            preferOnDevice = true
                        )
                    }
                }
            }
            strip.addView(micBtn)
        }
    }

    private fun renderVoicePanel(container: LinearLayout) {
        val t = theme
        val isEnUi = settings.appLanguage == com.example.data.AppLanguage.EN
        val hasPerm = speechController?.hasAudioPermission() == true
        val radius = dp(settings.keyCornerRadiusDp).toFloat()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = roundedDrawable(
                t.stripBackground.toInt(),
                dp(14).toFloat(),
                if (settings.showKeyBorders) t.keyBorder.toInt() else null
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(202)
            ).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }

        // Top row: locale toggle + offline readiness badge
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val effectiveTag = speechController?.resolveEffectiveLocale(voiceLocale) ?: voiceLocale
        val localePill = TextView(this).apply {
            text = if (SpeechTypingController.isBanglaLocale(voiceLocale)) {
                "বাংলা ($effectiveTag)"
            } else {
                "English (en-US)"
            }
            typeface = bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(t.actionKeyContent.toInt())
            background = roundedDrawable(t.actionKeyBackground.toInt(), radius + dp(4), null)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                playFeedback()
                speechController?.stopListening()
                voiceLocale = if (SpeechTypingController.isBanglaLocale(voiceLocale)) {
                    SpeechTypingController.LOCALE_ENGLISH
                } else {
                    SpeechTypingController.LOCALE_BANGLA
                }
                speechController?.checkOfflineModelStatus(voiceLocale)
                rebuildKeyboard()
            }
        }
        topRow.addView(localePill)

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        topRow.addView(spacer)

        val badgeText = when (voiceSnapshot.modelStatus) {
            OfflineModelStatus.AVAILABLE_OFFLINE -> if (isEnUi) "Offline Ready ✓" else "অফলাইন প্রস্তুত ✓"
            OfflineModelStatus.DOWNLOADING -> if (isEnUi) "Downloading ${voiceSnapshot.downloadProgress}%" else "ডাউনলোড ${voiceSnapshot.downloadProgress}%"
            OfflineModelStatus.DOWNLOADABLE -> if (isEnUi) "Offline Pack Available" else "অফলাইন প্যাক পাওয়া গেছে"
            OfflineModelStatus.ONLINE_ONLY -> if (isEnUi) "Hybrid / Online" else "হাইব্রিড মোড"
            OfflineModelStatus.UNAVAILABLE -> if (isEnUi) "Unavailable" else "উপলব্ধ নয়"
            OfflineModelStatus.UNKNOWN -> if (isEnUi) "Checking..." else "যাচাই হচ্ছে..."
        }
        val badgeView = TextView(this).apply {
            text = badgeText
            typeface = bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(t.keyText.toInt())
            background = roundedDrawable(t.suggestionChipBg.toInt(), dp(12).toFloat(), null)
            setPadding(dp(9), dp(4), dp(9), dp(4))
        }
        voiceStatusView = badgeView
        topRow.addView(badgeView)
        card.addView(topRow)

        if (!hasPerm) {
            val promptTv = TextView(this).apply {
                text = if (isEnUi) {
                    "Allow microphone permission to type Bengali by voice."
                } else {
                    "ভয়েস দিয়ে বাংলা লিখতে মাইক্রোফোনের অনুমতি দিন।"
                }
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(t.keyText.toInt())
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(22), dp(8), dp(14))
            }
            card.addView(promptTv)

            val grantBtn = TextView(this).apply {
                text = if (isEnUi) "Grant Mic Permission" else "মাইক্রোফোন অনুমতি দিন"
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(t.actionKeyContent.toInt())
                background = roundedDrawable(t.actionKeyBackground.toInt(), dp(18).toFloat(), null)
                setPadding(dp(18), dp(10), dp(18), dp(10))
                setOnClickListener {
                    playFeedback()
                    openAppForAudioPermission()
                }
            }
            card.addView(grantBtn)
        } else {
            // Animated sound wave bars driven by live RMS amplitude
            val waveRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(30)
                ).apply { topMargin = dp(10) }
            }
            val bars = List(5) {
                View(this).apply {
                    background = roundedDrawable(t.actionKeyBackground.toInt(), dp(4).toFloat(), null)
                    layoutParams = LinearLayout.LayoutParams(dp(6), dp(8)).apply {
                        setMargins(dp(4), 0, dp(4), 0)
                    }
                }.also { waveRow.addView(it) }
            }
            voiceWaveBars = bars
            card.addView(waveRow)

            // Live partial transcript / guidance line
            val liveTv = TextView(this).apply {
                text = when {
                    voiceSnapshot.partialText.isNotBlank() -> voiceSnapshot.partialText
                    voiceSnapshot.statusMessage.isNotBlank() -> voiceSnapshot.statusMessage
                    else -> if (isEnUi) "Tap mic & speak in Bengali" else "মাইক চেপে বাংলায় কথা বলুন"
                }
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(t.keyText.toInt())
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(38)
                ).apply { topMargin = dp(4) }
            }
            voiceLiveTextView = liveTv
            card.addView(liveTv)

            // Action row: Mic button + optional Download Offline Pack button
            val actionRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(6) }
            }

            val micCircle = TextView(this).apply {
                text = if (isVoiceListening) "⏹" else "🎙"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                setTextColor(t.actionKeyContent.toInt())
                background = roundedDrawable(t.actionKeyBackground.toInt(), dp(28).toFloat(), null)
                gravity = Gravity.CENTER
                contentDescription = getString(R.string.cd_voice)
                layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
                setOnClickListener {
                    playFeedback()
                    if (isVoiceListening) {
                        speechController?.stopListening()
                        isVoiceListening = false
                        updateVoicePanelViews()
                    } else {
                        speechController?.startListening(
                            languageTag = voiceLocale,
                            useEnglishMessages = isEnUi,
                            preferOnDevice = true
                        )
                    }
                }
            }
            voiceMicBtnView = micCircle
            actionRow.addView(micCircle)

            if (voiceSnapshot.modelStatus == OfflineModelStatus.DOWNLOADABLE ||
                voiceSnapshot.modelStatus == OfflineModelStatus.ONLINE_ONLY
            ) {
                val dlBtn = TextView(this).apply {
                    text = if (voiceSnapshot.modelStatus == OfflineModelStatus.DOWNLOADABLE) {
                        if (isEnUi) "⬇ Offline Pack" else "⬇ অফলাইন প্যাক"
                    } else {
                        if (isEnUi) "⚙ Voice Language" else "⚙ ভয়েস ভাষা"
                    }
                    typeface = bengaliTypeface
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    setTextColor(t.keyText.toInt())
                    background = roundedDrawable(
                        t.keyBackground.toInt(),
                        dp(16).toFloat(),
                        t.actionKeyBackground.toInt()
                    )
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(8), dp(12), dp(8))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginStart = dp(12) }
                    setOnClickListener {
                        playFeedback()
                        if (voiceSnapshot.modelStatus == OfflineModelStatus.DOWNLOADABLE) {
                            val dispatched = speechController?.triggerOfflineModelDownload(voiceLocale) == true
                            if (!dispatched) {
                                openVoiceInputSettings()
                            }
                        } else {
                            openVoiceInputSettings()
                        }
                    }
                }
                actionRow.addView(dlBtn)
            }
            card.addView(actionRow)
        }

        container.addView(card)

        // Compact bottom row inside Voice panel (Keyboard return, Backspace, Send)
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(44)
            ).apply { topMargin = dp(4) }
        }
        bottomRow.addView(createSpecialKey(if (isEnUi) "⌨ Keys" else "⌨ কীবোর্ড", 1.8f, "কীবোর্ড") {
            speechController?.stopListening()
            currentPanel = KeyboardPanel.LETTERS
            rebuildKeyboard()
        })
        bottomRow.addView(createSpaceKey(if (isEnUi) "Space" else "স্পেস", 2.2f))
        bottomRow.addView(createBackspaceKey(1.3f))
        bottomRow.addView(createActionKey(fieldConfig.actionGlyph, 1.4f))
        container.addView(bottomRow)
    }

    private fun updateVoicePanelViews() {
        val isEnUi = settings.appLanguage == com.example.data.AppLanguage.EN
        voiceLiveTextView?.text = when {
            voiceSnapshot.partialText.isNotBlank() -> voiceSnapshot.partialText
            voiceSnapshot.statusMessage.isNotBlank() -> voiceSnapshot.statusMessage
            else -> if (isEnUi) "Tap mic & speak in Bengali" else "মাইক চেপে বাংলায় কথা বলুন"
        }
        voiceStatusView?.text = when (voiceSnapshot.modelStatus) {
            OfflineModelStatus.AVAILABLE_OFFLINE -> if (isEnUi) "Offline Ready ✓" else "অফলাইন প্রস্তুত ✓"
            OfflineModelStatus.DOWNLOADING -> if (isEnUi) "Downloading ${voiceSnapshot.downloadProgress}%" else "ডাউনলোড ${voiceSnapshot.downloadProgress}%"
            OfflineModelStatus.DOWNLOADABLE -> if (isEnUi) "Offline Pack Available" else "অফলাইন প্যাক পাওয়া গেছে"
            OfflineModelStatus.ONLINE_ONLY -> if (isEnUi) "Hybrid / Online" else "হাইব্রিড মোড"
            OfflineModelStatus.UNAVAILABLE -> if (isEnUi) "Unavailable" else "উপলব্ধ নয়"
            OfflineModelStatus.UNKNOWN -> if (isEnUi) "Checking..." else "যাচাই হচ্ছে..."
        }
        voiceMicBtnView?.text = if (isVoiceListening) "⏹" else "🎙"
        val weights = listOf(0.55f, 0.85f, 1.0f, 0.8f, 0.5f)
        voiceWaveBars.forEachIndexed { idx, bar ->
            val lp = bar.layoutParams
            val targetDp = if (isVoiceListening) {
                (8f + voiceSnapshot.rmsLevel * 20f * weights.getOrElse(idx) { 0.7f }).toInt()
            } else {
                8
            }
            lp.height = dp(targetDp)
            bar.layoutParams = lp
        }
    }

    private fun openAppForAudioPermission() {
        try {
            val intent = android.content.Intent(this, com.example.MainActivity::class.java).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(SpeechTypingController.EXTRA_REQUEST_AUDIO_PERMISSION, true)
            }
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun openVoiceInputSettings() {
        try {
            val intent = android.content.Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun createToolbarIconButton(
        label: String,
        selected: Boolean,
        description: String,
        onClick: () -> Unit
    ): TextView {
        val t = theme
        return TextView(this).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(if (selected) t.actionKeyContent.toInt() else t.keyText.toInt())
            background = roundedDrawable(
                if (selected) t.actionKeyBackground.toInt() else t.specialKeyBackground.toInt(),
                dp(10).toFloat(),
                null
            )
            gravity = Gravity.CENTER
            contentDescription = description
            layoutParams = LinearLayout.LayoutParams(dp(32), dp(30)).apply {
                marginStart = dp(4)
            }
            setOnClickListener {
                playFeedback()
                onClick()
            }
        }
    }

    private fun getActiveSuggestions(): List<String> {
        if (currentMode == InputMode.PHONETIC && composingBuffer.isNotEmpty()) {
            return BengaliPhoneticEngine.getSuggestions(
                composingBuffer.toString(),
                settings.customShortcuts,
                settings.learnedWordCounts
            )
        }
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        return if (currentMode == InputMode.ENGLISH) {
            val topLearned = settings.learnedWordCounts.entries
                .sortedByDescending { it.value }
                .map { it.key }
                .take(2)
            (topLearned + listOf("Hello", "Thanks", "Okay", "How are you?")).distinct().take(5)
        } else {
            BengaliPhoneticEngine.getNextWordSuggestions(before, settings.learnedWordCounts)
        }
    }

    private fun renderLetterKeyboard(container: LinearLayout) {
        val keyHeightDp = settings.heightPreset.keyHeightDp
        if (settings.showNumberRow) {
            val useBnDigits = settings.useBengaliDigits &&
                currentMode != InputMode.ENGLISH &&
                !fieldConfig.forceAsciiDigits
            val digits = if (useBnDigits) {
                KeyboardLayouts.numberRowBengali
            } else {
                KeyboardLayouts.numberRowEnglish
            }
            container.addView(
                createKeyRow(
                    specs = digits.map { KeySpec(it) },
                    heightPx = dp(42),
                    fontSizeSp = 19f,
                    bold = true
                )
            )
        }

        // Dedicated conjunct helper row for Probhat and Jatiya Bengali layouts
        if (settings.showConjunctRow && currentMode.isDirectBangla) {
            container.addView(createConjunctHelperStrip())
        }

        val rows = when (currentMode) {
            InputMode.PHONETIC -> KeyboardLayouts.phoneticRows(isShifted)
            InputMode.PROBHAT -> KeyboardLayouts.probhatRows(isShifted)
            InputMode.JATIYA -> KeyboardLayouts.jatiyaRows(isShifted)
            InputMode.ENGLISH -> KeyboardLayouts.englishRows(isShifted)
        }

        container.addView(createKeyRow(rows[0], dp(keyHeightDp)))
        container.addView(createKeyRow(rows[1], dp(keyHeightDp), horizontalInsetDp = 10))

        val row3 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(keyHeightDp)
            ).apply { topMargin = dp(5) }
        }
        val shiftLabel = when {
            currentMode.isDirectBangla && isShifted -> "কখ"
            currentMode.isDirectBangla -> "অআ"
            isShifted -> "⬆"
            else -> "⇧"
        }
        row3.addView(createSpecialKey(shiftLabel, 1.4f, getString(R.string.cd_shift)) {
            isShifted = !isShifted
            rebuildKeyboard()
        })
        rows[2].forEach { spec ->
            row3.addView(createCharacterKey(spec))
        }
        row3.addView(createBackspaceKey(1.4f))
        container.addView(row3)
        container.addView(createBottomRow(dp(keyHeightDp)))
    }

    private fun createConjunctHelperStrip(): View {
        val t = theme
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(34)
            ).apply { topMargin = dp(4) }
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        KeyboardLayouts.conjunctHelperRow.forEach { spec ->
            val chip = TextView(this).apply {
                text = spec.label
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(t.actionKeyBackground.toInt())
                background = roundedDrawable(
                    t.suggestionChipBg.toInt(),
                    dp(settings.keyCornerRadiusDp.coerceAtMost(12)).toFloat(),
                    if (settings.showKeyBorders) t.keyBorder.toInt() else null
                )
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(4), dp(10), dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(30)
                ).apply { setMargins(dp(2), 0, dp(2), 0) }
                setOnClickListener {
                    playFeedback()
                    handleCharacterPress(spec.output)
                }
            }
            row.addView(chip)
        }
        scroll.addView(row)
        return scroll
    }

    private fun renderNumpadPanel(container: LinearLayout) {
        val t = theme
        val useBnDigits = settings.useBengaliDigits &&
            currentMode != InputMode.ENGLISH &&
            !fieldConfig.forceAsciiDigits
        val rows = KeyboardLayouts.numpadDigitRows(useBnDigits)

        // Header toggle row: BN/EN digits, Symbols, Letters
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(38)
            ).apply { topMargin = dp(4) }
        }
        val digitToggle = createSpecialKey(
            label = if (useBnDigits) "১-৯ বাংলা" else "1-9 EN",
            weight = 1.3f,
            description = getString(R.string.cd_numpad),
            highlighted = useBnDigits
        ) {
            prefsRepo.updateUseBengaliDigits(!settings.useBengaliDigits)
            rebuildKeyboard()
        }
        header.addView(digitToggle)
        header.addView(createSpecialKey("?#@", 1f, "সংখ্যা ও চিহ্ন") {
            currentPanel = KeyboardPanel.SYMBOLS
            rebuildKeyboard()
        })
        header.addView(
            createSpecialKey(
                if (currentMode == InputMode.ENGLISH || fieldConfig.forceAsciiDigits) "ABC" else "কখগ",
                1f,
                "অক্ষরে ফিরুন"
            ) {
                currentPanel = KeyboardPanel.LETTERS
                rebuildKeyboard()
            }
        )
        container.addView(header)

        // 4 rows of tall, large-font bold digits + backspace & operators
        val sideOps = listOf("+", "-", ",")
        rows.forEachIndexed { rowIdx, rowSpecs ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(54)
                ).apply { topMargin = dp(6) }
            }
            rowSpecs.forEach { spec ->
                row.addView(
                    createCharacterKey(
                        spec = spec,
                        fontSizeSp = 27f,
                        bold = true
                    )
                )
            }
            if (rowIdx == 0) {
                row.addView(createBackspaceKey(1f))
            } else {
                row.addView(
                    createCharacterKey(
                        spec = KeySpec(sideOps[rowIdx - 1]),
                        fontSizeSp = 24f,
                        bold = true
                    )
                )
            }
            container.addView(row)
        }

        container.addView(createBottomRow(dp(44)))
    }

    private fun renderSymbolKeyboard(container: LinearLayout, pageTwo: Boolean) {
        val keyHeightDp = settings.heightPreset.keyHeightDp
        val useBnDigits = settings.useBengaliDigits &&
            currentMode != InputMode.ENGLISH &&
            !fieldConfig.forceAsciiDigits
        val rows = KeyboardLayouts.symbolRows(useBnDigits, pageTwo)
        container.addView(createKeyRow(rows[0], dp(keyHeightDp)))
        container.addView(createKeyRow(rows[1], dp(keyHeightDp)))

        val row3 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(keyHeightDp)
            ).apply { topMargin = dp(5) }
        }
        row3.addView(createSpecialKey(if (pageTwo) "১২৩" else "=<\\", 1.4f, "আরো চিহ্ন") {
            currentPanel = if (pageTwo) KeyboardPanel.SYMBOLS else KeyboardPanel.SYMBOLS_MORE
            rebuildKeyboard()
        })
        rows[2].forEach { spec ->
            row3.addView(createCharacterKey(spec))
        }
        row3.addView(createBackspaceKey(1.4f))
        container.addView(row3)
        container.addView(createBottomRow(dp(keyHeightDp)))
    }

    private fun renderEmojiPanel(container: LinearLayout) {
        val t = theme
        val catRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36)
            )
            gravity = Gravity.CENTER_VERTICAL
        }
        KeyboardLayouts.emojiCategories.forEachIndexed { idx, cat ->
            val selected = idx == emojiCategoryIndex
            val btn = TextView(this).apply {
                text = "${cat.icon} ${cat.label}"
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(if (selected) t.actionKeyContent.toInt() else t.keyText.toInt())
                background = roundedDrawable(
                    if (selected) t.actionKeyBackground.toInt() else t.specialKeyBackground.toInt(),
                    dp(10).toFloat(),
                    null
                )
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(30), 1f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                setOnClickListener {
                    playFeedback()
                    emojiCategoryIndex = idx
                    rebuildKeyboard()
                }
            }
            catRow.addView(btn)
        }
        container.addView(catRow)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(168)
            )
        }
        val grid = GridLayout(this).apply {
            columnCount = 8
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        KeyboardLayouts.emojiCategories[emojiCategoryIndex].emojis.forEach { emoji ->
            val tv = TextView(this).apply {
                text = emoji
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                setOnClickListener {
                    playFeedback()
                    commitCurrentComposing()
                    currentInputConnection?.commitText(emoji, 1)
                }
            }
            grid.addView(tv)
        }
        scroll.addView(grid)
        container.addView(scroll)
        container.addView(createBottomRow(dp(44)))
    }

    private fun renderQuickChatPanel(container: LinearLayout) {
        val t = theme
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(196)
            )
        }
        val grid = GridLayout(this).apply {
            columnCount = 2
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(dp(2), dp(4), dp(2), dp(4))
        }
        val pinnedTexts = settings.clipboardHistory.filter { it.isPinned }.map { it.text }.toSet()
        settings.quickPhrases.forEach { phrase ->
            val isPinned = phrase in pinnedTexts
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundedDrawable(
                    t.keyBackground.toInt(),
                    dp(settings.keyCornerRadiusDp).toFloat(),
                    if (isPinned) t.actionKeyBackground.toInt() else if (settings.showKeyBorders) t.keyBorder.toInt() else null
                )
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                }
                setPadding(dp(8), dp(6), dp(2), dp(6))
            }
            val label = TextView(this).apply {
                text = phrase
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(t.keyText.toInt())
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(dp(2), dp(4), dp(2), dp(4))
                setOnClickListener {
                    playFeedback(KeyFeedbackType.LETTER)
                    commitCurrentComposing()
                    currentInputConnection?.commitText(phrase, 1)
                    currentPanel = KeyboardPanel.LETTERS
                    rebuildKeyboard()
                }
            }
            val pinBtn = TextView(this).apply {
                text = if (isPinned) "📌" else "📍"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                alpha = if (isPinned) 1f else 0.55f
                contentDescription = if (isPinned) "আনপিন করুন" else "পিন করুন"
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(40))
                setOnClickListener {
                    playFeedback()
                    prefsRepo.togglePinQuickPhrase(phrase)
                    rebuildKeyboard()
                }
            }
            card.addView(label)
            card.addView(pinBtn)
            grid.addView(card)
        }
        scroll.addView(grid)
        container.addView(scroll)
        container.addView(createBottomRow(dp(44)))
    }

    private fun renderClipboardPanel(container: LinearLayout) {
        val t = theme
        val allClips = settings.clipboardHistory
        val pinnedClips = allClips.filter { it.isPinned }
        val recentClips = allClips.filterNot { it.isPinned }
        val quickReplyEntries = run {
            val fromClipboard = allClips.filter { it.isQuickReply }
            val existingTexts = fromClipboard.map { it.text }.toSet()
            val extra = settings.quickPhrases
                .map { it.trim() }
                .filter { it.isNotEmpty() && it !in existingTexts }
                .mapIndexed { idx, phrase ->
                    val saved = allClips.firstOrNull { it.text == phrase }
                    ClipboardEntry(
                        id = saved?.id ?: "qp_${idx}_${phrase.hashCode()}",
                        text = phrase,
                        isPinned = saved?.isPinned == true,
                        timestampMillis = saved?.timestampMillis ?: 0L,
                        label = saved?.label ?: "",
                        isQuickReply = true
                    )
                }
            (fromClipboard + extra).sortedByDescending { it.isPinned }
        }

        // Header row
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36)
            )
            setPadding(dp(6), 0, dp(4), 0)
        }
        header.addView(TextView(this).apply {
            text = "ক্লিপবোর্ড"
            typeface = bengaliTypeface
            setTypeface(typeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(t.keyText.toInt())
        })
        header.addView(TextView(this).apply {
            text = "${pinnedClips.size}/${allClips.size}"
            typeface = bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            setTextColor(t.actionKeyBackground.toInt())
            background = roundedDrawable(t.suggestionChipBg.toInt(), dp(8).toFloat(), null)
            setPadding(dp(6), dp(2), dp(6), dp(2))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dp(6) }
        })
        header.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })
        // Auto-save toggle chip
        header.addView(TextView(this).apply {
            text = if (settings.clipboardAutoSave) "অটো: চালু" else "অটো: বন্ধ"
            typeface = bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            setTextColor(if (settings.clipboardAutoSave) t.actionKeyBackground.toInt() else t.keyHintText.toInt())
            background = roundedDrawable(t.suggestionChipBg.toInt(), dp(8).toFloat(), null)
            setPadding(dp(7), dp(4), dp(7), dp(4))
            setOnClickListener {
                playFeedback()
                prefsRepo.updateClipboardAutoSave(!settings.clipboardAutoSave)
                rebuildKeyboard()
            }
        })
        if (recentClips.isNotEmpty()) {
            header.addView(TextView(this).apply {
                text = if (confirmClearClipboard) "নিশ্চিত?" else "আনপিন মুছুন"
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextColor(if (confirmClearClipboard) t.actionKeyContent.toInt() else t.actionKeyBackground.toInt())
                background = if (confirmClearClipboard) {
                    roundedDrawable(t.actionKeyBackground.toInt(), dp(8).toFloat(), null)
                } else null
                setPadding(dp(7), dp(4), dp(7), dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { leftMargin = dp(4) }
                setOnClickListener {
                    playFeedback()
                    if (confirmClearClipboard) {
                        prefsRepo.clearUnpinnedClipboard()
                        confirmClearClipboard = false
                    } else {
                        confirmClearClipboard = true
                        mainHandler.postDelayed({
                            if (confirmClearClipboard) {
                                confirmClearClipboard = false
                                if (currentPanel == KeyboardPanel.CLIPBOARD) rebuildKeyboard()
                            }
                        }, 3000L)
                    }
                    rebuildKeyboard()
                }
            })
        }
        container.addView(header)

        // 4 Filter tabs strip
        val tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(34)
            )
        }
        val tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(2))
        }
        ClipboardTab.entries.forEach { tab ->
            val count = when (tab) {
                ClipboardTab.ALL -> allClips.size
                ClipboardTab.PINNED -> pinnedClips.size
                ClipboardTab.RECENT -> recentClips.size
                ClipboardTab.QUICK_REPLIES -> quickReplyEntries.size
            }
            val selected = clipboardTab == tab
            tabRow.addView(TextView(this).apply {
                text = "${tab.labelBn} ($count)"
                typeface = bengaliTypeface
                if (selected) setTypeface(typeface, Typeface.BOLD)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setTextColor(if (selected) t.actionKeyContent.toInt() else t.keyText.toInt())
                background = roundedDrawable(
                    if (selected) t.actionKeyBackground.toInt() else t.suggestionChipBg.toInt(),
                    dp(12).toFloat(),
                    null
                )
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(4), dp(10), dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(28)
                ).apply { rightMargin = dp(5) }
                setOnClickListener {
                    playFeedback()
                    clipboardTab = tab
                    confirmClearClipboard = false
                    rebuildKeyboard()
                }
            })
        }
        tabScroll.addView(tabRow)
        container.addView(tabScroll)

        // List body
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(150)
            )
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }

        fun addSectionHeader(label: String, isPinnedSection: Boolean) {
            list.addView(TextView(this).apply {
                text = label
                typeface = bengaliTypeface
                setTypeface(typeface, Typeface.BOLD)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                setTextColor(if (isPinnedSection) t.actionKeyBackground.toInt() else t.keyHintText.toInt())
                setPadding(dp(8), dp(4), dp(8), dp(2))
            })
        }

        fun addEmptyMessage(msg: String) {
            list.addView(TextView(this).apply {
                text = msg
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setTextColor(t.keyHintText.toInt())
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(28), dp(14), dp(28))
            })
        }

        fun addClipRow(entry: ClipboardEntry, isSavedInClipboard: Boolean) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundedDrawable(
                    t.keyBackground.toInt(),
                    dp(settings.keyCornerRadiusDp).toFloat(),
                    if (entry.isPinned) t.actionKeyBackground.toInt() else if (settings.showKeyBorders) t.keyBorder.toInt() else null
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) }
                setPadding(dp(10), dp(6), dp(2), dp(6))
            }

            val contentCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    playFeedback(KeyFeedbackType.LETTER)
                    if (isSavedInClipboard) prefsRepo.markClipboardUsed(entry.id)
                    commitCurrentComposing()
                    currentInputConnection?.commitText(entry.text, 1)
                    currentPanel = KeyboardPanel.LETTERS
                    rebuildKeyboard()
                }
            }

            val timeLabel = if (entry.timestampMillis > 0L) {
                ClipboardHelper.formatRelativeTime(entry.timestampMillis, isEn = false)
            } else ""
            if (entry.label.isNotBlank() || timeLabel.isNotBlank() || entry.isQuickReply) {
                val metaRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                if (entry.label.isNotBlank()) {
                    metaRow.addView(TextView(this).apply {
                        text = entry.label
                        typeface = bengaliTypeface
                        setTypeface(typeface, Typeface.BOLD)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                        setTextColor(t.actionKeyBackground.toInt())
                        background = roundedDrawable(t.suggestionChipBg.toInt(), dp(5).toFloat(), null)
                        setPadding(dp(5), dp(1), dp(5), dp(1))
                    })
                } else if (entry.isQuickReply) {
                    metaRow.addView(TextView(this).apply {
                        text = "রিপ্লাই"
                        typeface = bengaliTypeface
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                        setTextColor(t.actionKeyBackground.toInt())
                    })
                }
                if (timeLabel.isNotBlank()) {
                    metaRow.addView(TextView(this).apply {
                        text = timeLabel
                        typeface = bengaliTypeface
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                        setTextColor(t.keyHintText.toInt())
                        setPadding(dp(6), 0, 0, 0)
                    })
                }
                contentCol.addView(metaRow)
            }

            contentCol.addView(TextView(this).apply {
                text = entry.text
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTextColor(t.keyText.toInt())
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(2), dp(4), dp(2))
            })

            val pinView = TextView(this).apply {
                text = if (entry.isPinned) "📌" else "📍"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                alpha = if (entry.isPinned) 1f else 0.55f
                contentDescription = if (entry.isPinned) "আনপিন করুন" else "পিন করুন"
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(44))
                setOnClickListener {
                    playFeedback()
                    if (isSavedInClipboard) prefsRepo.togglePinClipboard(entry.id)
                    else prefsRepo.togglePinQuickPhrase(entry.text)
                    rebuildKeyboard()
                }
            }
            row.addView(contentCol)
            row.addView(pinView)
            if (isSavedInClipboard) {
                val delView = TextView(this).apply {
                    text = "✕"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                    setTextColor(t.keyHintText.toInt())
                    gravity = Gravity.CENTER
                    contentDescription = "মুছে ফেলুন"
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(44))
                    setOnClickListener {
                        playFeedback()
                        prefsRepo.removeClipboardEntry(entry.id)
                        rebuildKeyboard()
                    }
                }
                row.addView(delView)
            }
            list.addView(row)
        }

        when (clipboardTab) {
            ClipboardTab.ALL -> {
                if (allClips.isEmpty()) {
                    addEmptyMessage("কপি করা কোনো লেখা নেই")
                } else {
                    if (pinnedClips.isNotEmpty()) {
                        addSectionHeader("📌 পিন করা", true)
                        pinnedClips.forEach { addClipRow(it, true) }
                    }
                    if (recentClips.isNotEmpty()) {
                        addSectionHeader("🕒 সাম্প্রতিক", false)
                        recentClips.forEach { addClipRow(it, true) }
                    }
                }
            }
            ClipboardTab.PINNED -> {
                if (pinnedClips.isEmpty()) {
                    addEmptyMessage("কোনো পিন করা স্নিপেট নেই। রিপ্লাই ট্যাব থেকে পিন করুন।")
                } else {
                    pinnedClips.forEach { addClipRow(it, true) }
                }
            }
            ClipboardTab.RECENT -> {
                if (recentClips.isEmpty()) {
                    addEmptyMessage("সাম্প্রতিক কোনো কপি করা লেখা নেই")
                } else {
                    recentClips.forEach { addClipRow(it, true) }
                }
            }
            ClipboardTab.QUICK_REPLIES -> {
                if (quickReplyEntries.isEmpty()) {
                    addEmptyMessage("কোনো কুইক রিপ্লাই নেই")
                } else {
                    quickReplyEntries.forEach { entry ->
                        addClipRow(entry, allClips.any { it.id == entry.id })
                    }
                }
            }
        }

        scroll.addView(list)
        container.addView(scroll)
        container.addView(createBottomRow(dp(44)))
    }

    private fun createBottomRow(heightPx: Int): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx
            ).apply { topMargin = dp(5) }
        }
        val symLabel = if (currentPanel == KeyboardPanel.LETTERS) {
            if (currentMode == InputMode.ENGLISH || fieldConfig.forceAsciiDigits) "?123" else "?১২৩"
        } else {
            if (currentMode == InputMode.ENGLISH || fieldConfig.forceAsciiDigits) "ABC" else "কখগ"
        }
        row.addView(createSpecialKey(symLabel, 1.2f, "সংখ্যা ও চিহ্ন") {
            currentPanel = if (currentPanel == KeyboardPanel.LETTERS) {
                KeyboardPanel.SYMBOLS
            } else {
                KeyboardPanel.LETTERS
            }
            rebuildKeyboard()
        })

        // One-tap English / Bangla toggle button
        val isEnglishNow = currentMode == InputMode.ENGLISH
        val enToggleView = createSpecialKey(
            label = if (isEnglishNow) "বাং" else "EN",
            weight = 0.95f,
            description = getString(R.string.cd_toggle_english),
            highlighted = isEnglishNow
        ) {
            if (!fieldConfig.forceEnglish) {
                commitCurrentComposing()
                currentMode = if (currentMode == InputMode.ENGLISH) {
                    lastBanglaMode
                } else {
                    lastBanglaMode = currentMode
                    InputMode.ENGLISH
                }
                isShifted = false
                if (currentPanel != KeyboardPanel.NUMPAD) {
                    currentPanel = KeyboardPanel.LETTERS
                }
                rebuildKeyboard()
            }
        }
        row.addView(enToggleView)

        val globeView = createSpecialKey("🌐", 0.8f, getString(R.string.cd_next_ime)) {
            switchImeOrShowPicker()
        }.apply {
            setOnLongClickListener {
                showSystemImePicker()
                true
            }
        }
        row.addView(globeView)

        row.addView(createSpecialKey("😊", 0.85f, getString(R.string.cd_emoji)) {
            currentPanel = if (currentPanel == KeyboardPanel.EMOJI) {
                KeyboardPanel.LETTERS
            } else {
                KeyboardPanel.EMOJI
            }
            rebuildKeyboard()
        })

        val spaceLabel = when (currentMode) {
            InputMode.PHONETIC -> "বাংলা • ফোনেটিক"
            InputMode.PROBHAT -> "বাংলা • প্রভাত"
            InputMode.JATIYA -> "বাংলা • জাতীয়"
            InputMode.ENGLISH -> "English"
        }
        row.addView(createSpaceKey(spaceLabel, 2.75f))

        val punct = if (currentMode == InputMode.ENGLISH || fieldConfig.forceAsciiDigits) "." else "।"
        row.addView(createCharacterKey(KeySpec(punct, punct, weight = 0.75f)))
        row.addView(createActionKey(fieldConfig.actionGlyph, 1.35f))
        return row
    }

    private fun createKeyRow(
        specs: List<KeySpec>,
        heightPx: Int,
        horizontalInsetDp: Int = 0,
        fontSizeSp: Float? = null,
        bold: Boolean = false
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx
            ).apply { topMargin = dp(5) }
            setPadding(dp(horizontalInsetDp), 0, dp(horizontalInsetDp), 0)
        }
        specs.forEach { spec ->
            row.addView(createCharacterKey(spec, fontSizeSp = fontSizeSp, bold = bold))
        }
        return row
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createCharacterKey(
        spec: KeySpec,
        fontSizeSp: Float? = null,
        bold: Boolean = false
    ): View {
        val t = theme
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = keyStateDrawable(
                t.keyBackground.toInt(),
                t.keyPressed.toInt(),
                if (settings.showKeyBorders) t.keyBorder.toInt() else null
            )
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, spec.weight).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            isClickable = true
            isFocusable = true
            contentDescription = spec.hint?.let { "${spec.label} $it" } ?: spec.label
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        showKeyPopup(v, spec.hint ?: spec.label)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        v.isPressed = false
                        dismissKeyPopup()
                        playFeedback(KeyFeedbackType.LETTER)
                        handleCharacterPress(spec.output)
                        true
                    }
                    MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_OUTSIDE -> {
                        v.isPressed = false
                        dismissKeyPopup()
                        true
                    }
                    else -> false
                }
            }
        }

        val mainText = TextView(this).apply {
            text = spec.label
            typeface = if (bold) Typeface.create(bengaliTypeface, Typeface.BOLD) else bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp ?: if (spec.label.length > 1) 14f else 18f)
            setTextColor(t.keyText.toInt())
            gravity = Gravity.CENTER
        }
        container.addView(mainText)

        if (!spec.hint.isNullOrEmpty()) {
            val hintText = TextView(this).apply {
                text = spec.hint
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
                setTextColor(t.keyHintText.toInt())
                gravity = Gravity.CENTER
                includeFontPadding = false
            }
            container.addView(hintText)
        }
        return container
    }

    /**
     * Backspace key supporting tap delete, hold-to-repeat delete,
     * and swipe-left gesture to delete an entire word at once.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun createBackspaceKey(weight: Float): View {
        val t = theme
        var downX = 0f
        var swipedWord = false
        val swipeThresholdPx = dp(36).toFloat()

        return TextView(this).apply {
            text = "⌫"
            typeface = bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(t.keyText.toInt())
            gravity = Gravity.CENTER
            contentDescription = getString(R.string.cd_backspace)
            background = keyStateDrawable(
                t.specialKeyBackground.toInt(),
                t.keyPressed.toInt(),
                if (settings.showKeyBorders) t.keyBorder.toInt() else null
            )
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            isClickable = true
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        downX = event.rawX
                        swipedWord = false
                        isDeletingRepeatedly = true
                        mainHandler.removeCallbacks(repeatDeleteRunnable)
                        mainHandler.postDelayed(repeatDeleteRunnable, REPEAT_DELETE_INITIAL_DELAY_MS)
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (!swipedWord && (downX - event.rawX) > swipeThresholdPx) {
                            swipedWord = true
                            stopRepeatDelete()
                            playFeedback(KeyFeedbackType.DELETE)
                            handleDeleteWholeWord()
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        v.isPressed = false
                        val wasDeleting = isDeletingRepeatedly
                        stopRepeatDelete()
                        if (!swipedWord && wasDeleting) {
                            playFeedback(KeyFeedbackType.DELETE)
                            handleBackspace()
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        stopRepeatDelete()
                        true
                    }
                    else -> false
                }
            }
        }
    }

    /**
     * Spacebar supporting horizontal slide gesture to move the text cursor left/right.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun createSpaceKey(label: String, weight: Float): View {
        val t = theme
        var lastCursorX = 0f
        var cursorDragged = false
        val stepPx = dp(18).toFloat()

        return TextView(this).apply {
            text = label
            typeface = bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(t.keyHintText.toInt())
            gravity = Gravity.CENTER
            background = keyStateDrawable(
                t.keyBackground.toInt(),
                t.keyPressed.toInt(),
                if (settings.showKeyBorders) t.keyBorder.toInt() else null
            )
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            isClickable = true
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        lastCursorX = event.rawX
                        cursorDragged = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - lastCursorX
                        if (abs(dx) >= stepPx) {
                            cursorDragged = true
                            val steps = (dx / stepPx).toInt()
                            moveCursor(steps)
                            lastCursorX += steps * stepPx
                            playFeedback(KeyFeedbackType.SPECIAL)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        v.isPressed = false
                        if (!cursorDragged) {
                            playFeedback(KeyFeedbackType.SPACE)
                            handleSpace()
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun moveCursor(steps: Int) {
        val ic = currentInputConnection ?: return
        val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(abs(steps)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    private fun createSpecialKey(
        label: String,
        weight: Float,
        description: String,
        highlighted: Boolean = false,
        onClick: () -> Unit
    ): View {
        val t = theme
        val normalBg = if (highlighted) t.actionKeyBackground.toInt() else t.specialKeyBackground.toInt()
        val fgColor = if (highlighted) t.actionKeyContent.toInt() else t.keyText.toInt()
        return TextView(this).apply {
            text = label
            typeface = if (highlighted) Typeface.create(bengaliTypeface, Typeface.BOLD) else bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(fgColor)
            gravity = Gravity.CENTER
            contentDescription = description
            background = keyStateDrawable(
                normalBg,
                t.keyPressed.toInt(),
                if (settings.showKeyBorders && !highlighted) t.keyBorder.toInt() else null
            )
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            isClickable = true
            setOnClickListener {
                playFeedback()
                onClick()
            }
        }
    }

    private fun createActionKey(label: String, weight: Float): View {
        val t = theme
        return TextView(this).apply {
            text = label
            typeface = bengaliTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(t.actionKeyContent.toInt())
            gravity = Gravity.CENTER
            contentDescription = getString(R.string.cd_enter)
            background = keyStateDrawable(t.actionKeyBackground.toInt(), t.keyPressed.toInt(), null)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            isClickable = true
            setOnClickListener {
                playFeedback(KeyFeedbackType.ENTER)
                handleEnter()
            }
        }
    }

    private fun showKeyPopup(anchor: View, label: String) {
        if (!settings.showKeyPopup || label.isBlank()) return
        val t = theme
        try {
            val tv = keyPopupLabel ?: TextView(this).apply {
                typeface = bengaliTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(8), dp(14), dp(8))
            }.also { keyPopupLabel = it }

            tv.text = label
            tv.setTextColor(t.keyText.toInt())
            tv.background = roundedDrawable(
                t.keyBackground.toInt(),
                dp(settings.keyCornerRadiusDp).toFloat(),
                t.actionKeyBackground.toInt()
            )

            val popup = keyPopupWindow ?: PopupWindow(
                tv,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                false
            ).apply {
                isTouchable = false
                isClippingEnabled = false
                elevation = dp(6).toFloat()
            }.also { keyPopupWindow = it }

            tv.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            val xOff = (anchor.width - tv.measuredWidth) / 2
            val yOff = -(anchor.height + tv.measuredHeight + dp(4))
            if (popup.isShowing) {
                popup.update(anchor, xOff, yOff, tv.measuredWidth, tv.measuredHeight)
            } else {
                popup.showAsDropDown(anchor, xOff, yOff)
            }
        } catch (_: Exception) {
            dismissKeyPopup()
        }
    }

    private fun dismissKeyPopup() {
        try {
            keyPopupWindow?.takeIf { it.isShowing }?.dismiss()
        } catch (_: Exception) {
        }
    }

    private fun stopRepeatDelete() {
        isDeletingRepeatedly = false
        mainHandler.removeCallbacks(repeatDeleteRunnable)
    }

    private fun switchImeOrShowPicker() {
        val switched = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            switchToNextInputMethod(false)
        } else {
            false
        }
        if (!switched) {
            showSystemImePicker()
        }
    }

    private fun showSystemImePicker() {
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        } catch (_: Exception) {
        }
    }

    private fun handleCharacterPress(text: String) {
        val ic = currentInputConnection ?: return
        val usePhonetic = currentMode == InputMode.PHONETIC &&
            currentPanel == KeyboardPanel.LETTERS &&
            !fieldConfig.forceEnglish &&
            text.length == 1 && text[0].isLetter()

        if (usePhonetic) {
            composingBuffer.append(text)
            val preview = if (settings.autoCommitPhonetic) {
                BengaliPhoneticEngine.getSuggestions(
                    composingBuffer.toString(),
                    settings.customShortcuts,
                    settings.learnedWordCounts
                ).firstOrNull() ?: BengaliPhoneticEngine.transliterate(composingBuffer.toString())
            } else {
                composingBuffer.toString()
            }
            ic.setComposingText(preview, 1)
            if (isShifted) {
                isShifted = false
                rebuildKeyboard()
            } else {
                stripContainer?.let { renderStrip(it) }
            }
        } else {
            commitCurrentComposing()
            ic.commitText(text, 1)
            if (isShifted && currentMode == InputMode.ENGLISH) {
                isShifted = false
                rebuildKeyboard()
            } else {
                stripContainer?.let { renderStrip(it) }
            }
        }
    }

    private fun handleSpace() {
        val ic = currentInputConnection ?: return
        val now = System.currentTimeMillis()
        if (composingBuffer.isNotEmpty()) {
            commitCurrentComposing()
            ic.commitText(" ", 1)
            lastSpaceTapMillis = now
            stripContainer?.let { renderStrip(it) }
            return
        }

        if (settings.doubleSpacePeriod && !fieldConfig.isPasswordOrSecret && now - lastSpaceTapMillis < 380L) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            if (before.endsWith(" ")) {
                ic.deleteSurroundingText(1, 0)
                val endMark = if (currentMode == InputMode.ENGLISH || fieldConfig.forceAsciiDigits) ". " else "। "
                ic.commitText(endMark, 1)
                lastSpaceTapMillis = 0L
                return
            }
        }
        ic.commitText(" ", 1)
        lastSpaceTapMillis = now
        stripContainer?.let { renderStrip(it) }
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        if (composingBuffer.isNotEmpty()) {
            composingBuffer.deleteCharAt(composingBuffer.length - 1)
            if (composingBuffer.isEmpty()) {
                ic.setComposingText("", 1)
                ic.finishComposingText()
            } else {
                val preview = if (settings.autoCommitPhonetic) {
                    BengaliPhoneticEngine.getSuggestions(
                        composingBuffer.toString(),
                        settings.customShortcuts,
                        settings.learnedWordCounts
                    ).firstOrNull() ?: BengaliPhoneticEngine.transliterate(composingBuffer.toString())
                } else {
                    composingBuffer.toString()
                }
                ic.setComposingText(preview, 1)
            }
            stripContainer?.let { renderStrip(it) }
            return
        }
        val selected = ic.getSelectedText(0)
        if (!TextUtils.isEmpty(selected)) {
            ic.commitText("", 1)
        } else {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            val deleteCount = if (before.isNotEmpty()) {
                Character.charCount(before.codePointBefore(before.length))
            } else {
                1
            }
            ic.deleteSurroundingText(deleteCount, 0)
        }
        stripContainer?.let { renderStrip(it) }
    }

    private fun handleDeleteWholeWord() {
        val ic = currentInputConnection ?: return
        if (composingBuffer.isNotEmpty()) {
            composingBuffer.clear()
            ic.setComposingText("", 1)
            ic.finishComposingText()
            stripContainer?.let { renderStrip(it) }
            return
        }
        val before = ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        if (before.isNotEmpty()) {
            val startIdx = KeyboardLayouts.findPreviousWordStart(before, before.length)
            val count = (before.length - startIdx).coerceAtLeast(1)
            ic.deleteSurroundingText(count, 0)
        }
        stripContainer?.let { renderStrip(it) }
    }

    private fun handleEnter() {
        val ic = currentInputConnection ?: return
        commitCurrentComposing()
        if (!fieldConfig.noEnterAction && (
                fieldConfig.actionId == EditorInfo.IME_ACTION_SEND ||
                    fieldConfig.actionId == EditorInfo.IME_ACTION_SEARCH ||
                    fieldConfig.actionId == EditorInfo.IME_ACTION_GO ||
                    fieldConfig.actionId == EditorInfo.IME_ACTION_NEXT ||
                    fieldConfig.actionId == EditorInfo.IME_ACTION_DONE
                )
        ) {
            ic.performEditorAction(fieldConfig.actionId)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        stripContainer?.let { renderStrip(it) }
    }

    private fun applySuggestion(word: String) {
        val ic = currentInputConnection ?: return
        composingBuffer.clear()
        ic.commitText("$word ", 1)
        ic.finishComposingText()
        if (!fieldConfig.isPasswordOrSecret) {
            prefsRepo.recordWordUsage(word)
        }
        stripContainer?.let { renderStrip(it) }
    }

    private fun commitCurrentComposing() {
        val ic = currentInputConnection ?: return
        if (composingBuffer.isNotEmpty()) {
            val finalWord = if (settings.autoCommitPhonetic) {
                BengaliPhoneticEngine.getSuggestions(
                    composingBuffer.toString(),
                    settings.customShortcuts,
                    settings.learnedWordCounts
                ).firstOrNull() ?: BengaliPhoneticEngine.transliterate(composingBuffer.toString())
            } else {
                composingBuffer.toString()
            }
            ic.commitText(finalWord, 1)
            if (!fieldConfig.isPasswordOrSecret) {
                prefsRepo.recordWordUsage(finalWord)
            }
            composingBuffer.clear()
        }
    }

    private fun playFeedback(type: KeyFeedbackType = KeyFeedbackType.SPECIAL) {
        if (::feedbackController.isInitialized) {
            feedbackController.play(type, settings)
        }
    }

    private fun roundedDrawable(fillColor: Int, radiusPx: Float, strokeColor: Int?): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
            if (strokeColor != null) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun keyStateDrawable(normalColor: Int, pressedColor: Int, strokeColor: Int?): StateListDrawable {
        val radiusPx = dp(settings.keyCornerRadiusDp).toFloat()
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), roundedDrawable(pressedColor, radiusPx, strokeColor))
            addState(intArrayOf(), roundedDrawable(normalColor, radiusPx, strokeColor))
        }
    }

    private fun applyThemeBoardBackground(root: View, preset: KeyboardThemePreset) {
        val gradEnd = preset.boardGradientEnd
        if (gradEnd != null) {
            root.background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(preset.boardBackground.toInt(), gradEnd.toInt())
            )
        } else {
            root.setBackgroundColor(preset.boardBackground.toInt())
        }
    }

    private fun withAlphaPercent(argb: Long, percent: Int): Long {
        val alpha = (255 * percent.coerceIn(0, 100) / 100).toLong()
        return (argb and 0x00FFFFFFL) or (alpha shl 24)
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private companion object {
        const val REPEAT_DELETE_INITIAL_DELAY_MS = 380L
        const val REPEAT_DELETE_INTERVAL_MS = 55L
    }
}
