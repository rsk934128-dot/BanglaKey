package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.speech.RecognizerIntent
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodSubtype
import androidx.test.core.app.ApplicationProvider
import com.example.data.ClipboardHelper
import com.example.data.ClipboardTab
import com.example.data.CustomThemeSwatches
import com.example.data.HapticStyle
import com.example.data.InputMode
import com.example.data.KeyFeedbackType
import com.example.data.KeySoundStyle
import com.example.data.KeyboardPanel
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemes
import com.example.engine.BengaliPhoneticEngine
import com.example.engine.KeyboardLayouts
import com.example.ime.ImeFieldAnalyzer
import com.example.ime.KeyFeedbackController
import com.example.ime.LikhonInputMethodService
import com.example.ime.OfflineModelStatus
import com.example.ime.SpeechTypingController
import com.example.ime.VoiceUiSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LikhonImeServiceTest {

    @Test
    fun `manifest declares selectable InputMethodService with BIND_INPUT_METHOD`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val imeIntent = Intent("android.view.InputMethod").setPackage(context.packageName)
        val services = pm.queryIntentServices(imeIntent, PackageManager.GET_META_DATA)

        assertTrue("Expected IME service for android.view.InputMethod", services.isNotEmpty())
        val serviceInfo = services.first().serviceInfo
        assertEquals(LikhonInputMethodService::class.java.name, serviceInfo.name)
        assertTrue("IME service must be exported", serviceInfo.exported)
        assertEquals("android.permission.BIND_INPUT_METHOD", serviceInfo.permission)
        assertNotNull("Expected android.view.im metadata", serviceInfo.metaData?.getString("android.view.im") ?: serviceInfo.metaData?.getInt("android.view.im"))
    }

    @Test
    fun `service instantiates and creates input view cleanly`() {
        val controller = Robolectric.buildService(LikhonInputMethodService::class.java).create()
        val service = controller.get()
        assertFalse("Fullscreen extract mode should be disabled", service.onEvaluateFullscreenMode())
        val inputView = service.onCreateInputView()
        assertNotNull("Input view should be created", inputView)
        controller.destroy()
    }

    @Test
    fun `field analyzer handles password, email, numeric, and action flags`() {
        val passwordInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_ACTION_DONE
        }
        val pwConfig = ImeFieldAnalyzer.analyze(passwordInfo)
        assertTrue(pwConfig.isPasswordOrSecret)
        assertTrue(pwConfig.forceEnglish)
        assertTrue(pwConfig.hideSuggestions)
        assertTrue(pwConfig.forceAsciiDigits)
        assertEquals("✓", pwConfig.actionGlyph)

        val phoneInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_PHONE
            imeOptions = EditorInfo.IME_ACTION_SEND
        }
        val phoneConfig = ImeFieldAnalyzer.analyze(phoneInfo)
        assertTrue(phoneConfig.startInSymbols)
        assertTrue(phoneConfig.forceAsciiDigits)
        assertFalse(phoneConfig.isPasswordOrSecret)
        assertEquals("➤", phoneConfig.actionGlyph)

        val multilineInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            imeOptions = EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_ENTER_ACTION
        }
        val multiConfig = ImeFieldAnalyzer.analyze(multilineInfo)
        assertTrue(multiConfig.noEnterAction)
        assertEquals("↵", multiConfig.actionGlyph)
    }

    @Test
    fun `subtype resolver maps phonetic, probhat, jatiya, and english subtypes`() {
        val phonetic = InputMethodSubtype.InputMethodSubtypeBuilder()
            .setSubtypeLocale("bn_BD").setSubtypeMode("keyboard").setSubtypeExtraValue("mode=phonetic").build()
        val probhat = InputMethodSubtype.InputMethodSubtypeBuilder()
            .setSubtypeLocale("bn_IN").setSubtypeMode("keyboard").setSubtypeExtraValue("mode=probhat").build()
        val jatiya = InputMethodSubtype.InputMethodSubtypeBuilder()
            .setSubtypeLocale("bn_BD").setSubtypeMode("keyboard").setSubtypeExtraValue("mode=jatiya").build()
        val english = InputMethodSubtype.InputMethodSubtypeBuilder()
            .setSubtypeLocale("en_US").setSubtypeMode("keyboard").setSubtypeExtraValue("mode=english").build()

        assertEquals(InputMode.PHONETIC, ImeFieldAnalyzer.resolveSubtypeMode(phonetic))
        assertEquals(InputMode.PROBHAT, ImeFieldAnalyzer.resolveSubtypeMode(probhat))
        assertEquals(InputMode.JATIYA, ImeFieldAnalyzer.resolveSubtypeMode(jatiya))
        assertEquals(InputMode.ENGLISH, ImeFieldAnalyzer.resolveSubtypeMode(english))
    }

    @Test
    fun `phonetic engine handles transliteration, shortcuts, and learned words`() {
        assertEquals("আমি", BengaliPhoneticEngine.transliterate("ami"))
        assertEquals("ভালো", BengaliPhoneticEngine.transliterate("valo"))
        assertEquals("বাংলা", BengaliPhoneticEngine.transliterate("bangla"))
        assertEquals("ধন্যবাদ", BengaliPhoneticEngine.transliterate("dhonnobad"))
        assertEquals("বৃষ্টি", BengaliPhoneticEngine.transliterate("bristi"))

        val shortcutResult = BengaliPhoneticEngine.getSuggestions(
            rawWord = "brb",
            customShortcuts = mapOf("brb" to "একটু পরে আসছি")
        )
        assertEquals("একটু পরে আসছি", shortcutResult.first())

        val learnedResult = BengaliPhoneticEngine.getNextWordSuggestions(
            previousText = "",
            learnedWordCounts = mapOf("আসসালামু" to 9, "ভাইয়া" to 5)
        )
        assertEquals("আসসালামু", learnedResult.first())
    }

    @Test
    fun `jatiya layout, conjunct row, and word boundary deletion work properly`() {
        assertEquals(3, KeyboardLayouts.jatiyaRows(isShifted = false).size)
        assertEquals(3, KeyboardLayouts.jatiyaRows(isShifted = true).size)
        assertTrue(KeyboardLayouts.conjunctHelperRow.any { it.output == "ক্ষ" })

        val sample = "আমি ভালো আছি "
        val start = KeyboardLayouts.findPreviousWordStart(sample, sample.length)
        assertEquals("আমি ভালো ", sample.substring(0, start))
    }

    @Test
    fun `custom theme colors resolve readable dark and light contrast`() {
        val darkCustom = KeyboardSettings(
            useCustomColors = true,
            customAccentColorHex = 0xFF3FD0B6,
            customBoardColorHex = 0xFF0A0A0D
        ).activeTheme
        assertTrue(darkCustom.isDark)
        assertEquals(0xFF0A0A0D, darkCustom.boardBackground)
        assertEquals(0xFF3FD0B6, darkCustom.actionKeyBackground)

        val lightCustom = KeyboardSettings(
            useCustomColors = true,
            customAccentColorHex = 0xFFC84B31,
            customBoardColorHex = 0xFFEDEAE3
        ).activeTheme
        assertFalse(lightCustom.isDark)
        assertEquals(0xFFFFFFFF, lightCustom.keyBackground)
    }

    @Test
    fun `offline voice typing models, constants, and controller behave safely`() {
        assertTrue(KeyboardPanel.entries.contains(KeyboardPanel.VOICE))
        assertEquals("bn-BD", SpeechTypingController.LOCALE_BANGLA)
        assertEquals("en-US", SpeechTypingController.LOCALE_ENGLISH)
        assertEquals("com.example.extra.REQUEST_AUDIO_PERMISSION", SpeechTypingController.EXTRA_REQUEST_AUDIO_PERMISSION)

        val defaultSnap = VoiceUiSnapshot()
        assertFalse(defaultSnap.isListening)
        assertFalse(defaultSnap.isOfflineSession)
        assertEquals(OfflineModelStatus.UNKNOWN, defaultSnap.modelStatus)
        assertEquals(0f, defaultSnap.rmsLevel, 0.001f)
        assertEquals(0, defaultSnap.downloadProgress)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = SpeechTypingController(
            context = context,
            onFinalResult = {},
            onErrorMessage = {}
        )
        assertFalse("Mic permission should not be granted by default in Robolectric", controller.hasAudioPermission())
        controller.checkOfflineModelStatus(SpeechTypingController.LOCALE_BANGLA)
        controller.release()
    }

    @Test
    fun `big numpad panel provides Bengali and English digit rows`() {
        assertTrue(KeyboardPanel.entries.contains(KeyboardPanel.NUMPAD))
        val bnRows = KeyboardLayouts.numpadDigitRows(useBengaliDigits = true)
        assertEquals(4, bnRows.size)
        assertEquals("১", bnRows[0][0].output)
        assertEquals("৯", bnRows[2][2].output)
        assertEquals("৳", bnRows[3][0].output)
        assertEquals("০", bnRows[3][1].output)

        val enRows = KeyboardLayouts.numpadDigitRows(useBengaliDigits = false)
        assertEquals(4, enRows.size)
        assertEquals("1", enRows[0][0].output)
        assertEquals("9", enRows[2][2].output)
        assertEquals("$", enRows[3][0].output)
        assertEquals("0", enRows[3][1].output)
    }

    @Test
    fun `customizable haptic and sound feedback resolves per key and persists`() {
        val custom = KeyboardSettings(
            hapticEnabled = true,
            hapticStyle = HapticStyle.STRONG,
            hapticDurationMs = 20,
            hapticAmplitude = 180,
            soundEnabled = true,
            keySoundStyle = KeySoundStyle.CLASSIC,
            soundVolumePercent = 80,
            perKeySounds = true
        )
        assertTrue(
            KeyFeedbackController.resolveVibrationDurationMs(KeyFeedbackType.ENTER, custom) >
                KeyFeedbackController.resolveVibrationDurationMs(KeyFeedbackType.LETTER, custom)
        )
        assertTrue(
            KeyFeedbackController.resolveVibrationAmplitude(KeyFeedbackType.DELETE, custom) >
                KeyFeedbackController.resolveVibrationAmplitude(KeyFeedbackType.SPECIAL, custom)
        )
        assertEquals(
            AudioManager.FX_KEYPRESS_SPACEBAR,
            KeyFeedbackController.resolveSoundEffect(KeyFeedbackType.SPACE, custom)
        )
        assertEquals(
            AudioManager.FX_KEYPRESS_DELETE,
            KeyFeedbackController.resolveSoundEffect(KeyFeedbackType.DELETE, custom)
        )
        assertEquals(
            AudioManager.FX_KEYPRESS_RETURN,
            KeyFeedbackController.resolveSoundEffect(KeyFeedbackType.ENTER, custom)
        )
        assertEquals(
            AudioManager.FX_KEYPRESS_STANDARD,
            KeyFeedbackController.resolveSoundEffect(KeyFeedbackType.LETTER, custom)
        )

        val uniformSoft = custom.copy(keySoundStyle = KeySoundStyle.SOFT, perKeySounds = false)
        assertEquals(
            AudioManager.FX_KEY_CLICK,
            KeyFeedbackController.resolveSoundEffect(KeyFeedbackType.SPACE, uniformSoft)
        )
        assertTrue(
            KeyFeedbackController.resolveSoundVolume(KeyFeedbackType.LETTER, uniformSoft) <
                KeyFeedbackController.resolveSoundVolume(KeyFeedbackType.LETTER, custom)
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = KeyboardPreferencesRepository.getInstance(context)
        repo.updateHapticStyle(HapticStyle.LIGHT)
        repo.updateHapticDurationMs(32)
        repo.updateHapticAmplitude(210)
        repo.updateKeySoundStyle(KeySoundStyle.MECHANICAL)
        repo.updateSoundVolumePercent(90)
        repo.updatePerKeySounds(false)

        val saved = repo.settings.value
        assertEquals(HapticStyle.LIGHT, saved.hapticStyle)
        assertEquals(32, saved.hapticDurationMs)
        assertEquals(210, saved.hapticAmplitude)
        assertEquals(KeySoundStyle.MECHANICAL, saved.keySoundStyle)
        assertEquals(90, saved.soundVolumePercent)
        assertFalse(saved.perKeySounds)
    }

    @Test
    fun `gradient themes, swatches, and custom background preferences persist`() {
        assertEquals(10, KeyboardThemes.All.size)
        val gradientIds = listOf("sunset_padma", "ocean_wave", "sakura_blossom", "neon_synth")
        gradientIds.forEach { id ->
            val preset = KeyboardThemes.All.find { it.id == id }
            assertNotNull("Expected gradient theme $id", preset)
            assertNotNull("Expected non-null boardGradientEnd for $id", preset?.boardGradientEnd)
        }
        assertTrue(CustomThemeSwatches.gradientPairs.isNotEmpty())

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = KeyboardPreferencesRepository.getInstance(context)
        repo.updateCustomColors(
            enabled = true,
            accentHex = 0xFFFF6B6B,
            boardHex = 0xFF1A1423,
            gradientEndHex = 0xFF3E2457
        )
        repo.updateCustomBackgroundPath("/tmp/test_bg.jpg")
        repo.updateCustomBackgroundDimPercent(60)
        repo.updateKeycapOpacityPercent(78)

        val saved = repo.settings.value
        assertTrue(saved.useCustomColors)
        assertEquals(0xFF3E2457, saved.customGradientEndHex)
        assertEquals(0xFF3E2457, saved.activeTheme.boardGradientEnd)
        assertEquals("/tmp/test_bg.jpg", saved.customBackgroundPath)
        assertTrue(saved.hasCustomPhoto)
        assertEquals(60, saved.customBackgroundDimPercent)
        assertEquals(78, saved.keycapOpacityPercent)

        repo.updateCustomBackgroundPath(null)
        repo.updateCustomColors(enabled = false, clearGradientEnd = true)
        val cleared = repo.settings.value
        assertFalse(cleared.hasCustomPhoto)
        assertEquals(null, cleared.customGradientEndHex)
    }

    @Test
    fun `clipboard history manager supports pinning, labels, quick replies, editing, and auto-save`() {
        assertEquals(4, ClipboardTab.entries.size)
        val now = 1_000_000_000L
        assertEquals("Now", ClipboardHelper.formatRelativeTime(now - 10_000L, now, isEn = true))
        assertEquals("এইমাত্র", ClipboardHelper.formatRelativeTime(now - 10_000L, now, isEn = false))
        assertEquals("5m", ClipboardHelper.formatRelativeTime(now - 300_000L, now, isEn = true))
        assertEquals("৫মি আগে", ClipboardHelper.formatRelativeTime(now - 300_000L, now, isEn = false))
        assertEquals("2h", ClipboardHelper.formatRelativeTime(now - 7_200_000L, now, isEn = true))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = KeyboardPreferencesRepository.getInstance(context)

        // Start clean
        repo.clearUnpinnedClipboard()
        repo.settings.value.clipboardHistory.forEach { repo.removeClipboardEntry(it.id) }
        assertTrue(repo.settings.value.clipboardHistory.isEmpty())

        // Add pinned snippet with label & quick reply flag
        val added = repo.addClipboardEntry(
            text = "বাড়ি নং ১২, রোড ৪, ধানমন্ডি",
            isPinned = true,
            label = "ঠিকানা",
            isQuickReply = true
        )
        assertNotNull(added)
        assertTrue(added!!.isPinned)
        assertEquals("ঠিকানা", added.label)
        assertTrue(added.isQuickReply)

        // Adding duplicate text preserves pinned status & label
        repo.addClipboardEntry(text = "বাড়ি নং ১২, রোড ৪, ধানমন্ডি", isPinned = false)
        val afterDup = repo.settings.value.clipboardHistory.single { it.text.contains("ধানমন্ডি") }
        assertTrue(afterDup.isPinned)
        assertEquals("ঠিকানা", afterDup.label)

        // Add unpinned recent clip and verify pinned stays on top
        val recent = repo.addClipboardEntry(text = "অফিস থেকে বের হচ্ছি")
        assertNotNull(recent)
        assertEquals(afterDup.id, repo.settings.value.clipboardHistory.first().id)

        // Edit snippet text & label
        repo.updateClipboardEntry(afterDup.id, "নতুন ঠিকানা: বনানী ১১", "অফিস")
        val edited = repo.settings.value.clipboardHistory.first { it.id == afterDup.id }
        assertEquals("নতুন ঠিকানা: বনানী ১১", edited.text)
        assertEquals("অফিস", edited.label)

        // Toggle quick phrase pinning
        repo.togglePinQuickPhrase("পরে কথা হবে")
        assertTrue(repo.settings.value.clipboardHistory.any { it.text == "পরে কথা হবে" && it.isPinned && it.isQuickReply })

        // Clear unpinned preserves pinned
        repo.clearUnpinnedClipboard()
        assertTrue(repo.settings.value.clipboardHistory.all { it.isPinned })
        assertFalse(repo.settings.value.clipboardHistory.any { it.text == "অফিস থেকে বের হচ্ছি" })

        // Auto-save preference persists
        repo.updateClipboardAutoSave(false)
        assertFalse(repo.settings.value.clipboardAutoSave)
        repo.updateClipboardAutoSave(true)
        assertTrue(repo.settings.value.clipboardAutoSave)

        // Clean up test entries
        repo.settings.value.clipboardHistory.forEach { repo.removeClipboardEntry(it.id) }
    }

    @Test
    fun `bengali voice typing enforces bn-BD locale and guards against English fallback`() {
        val onlineIntent = SpeechTypingController.createRecognizerIntent(
            languageTag = SpeechTypingController.LOCALE_BANGLA,
            preferOffline = false,
            callingPackage = "com.aistudio.likhonkbd.bnkqrt"
        )
        assertEquals("bn-BD", onlineIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
        assertEquals("bn-BD", onlineIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE))
        assertTrue(onlineIntent.getBooleanExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false))
        assertEquals("com.aistudio.likhonkbd.bnkqrt", onlineIntent.getStringExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE))
        assertFalse(onlineIntent.getBooleanExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true))

        val offlineIntent = SpeechTypingController.createRecognizerIntent(
            languageTag = SpeechTypingController.LOCALE_BANGLA,
            preferOffline = true,
            callingPackage = "com.aistudio.likhonkbd.bnkqrt"
        )
        assertTrue(offlineIntent.getBooleanExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false))

        assertFalse(
            SpeechTypingController.shouldUseOnDeviceEngine(
                onDeviceSupported = true,
                preferOnDevice = true,
                hasConfirmedOfflinePack = false,
                modelStatus = OfflineModelStatus.DOWNLOADABLE
            )
        )
        assertFalse(
            SpeechTypingController.shouldUseOnDeviceEngine(
                onDeviceSupported = true,
                preferOnDevice = true,
                hasConfirmedOfflinePack = false,
                modelStatus = OfflineModelStatus.UNKNOWN
            )
        )
        assertTrue(
            SpeechTypingController.shouldUseOnDeviceEngine(
                onDeviceSupported = true,
                preferOnDevice = true,
                hasConfirmedOfflinePack = true,
                modelStatus = OfflineModelStatus.AVAILABLE_OFFLINE
            )
        )

        assertTrue(SpeechTypingController.isLikelyEnglishFallbackForBangla("bn-BD", "Banglad Bole English"))
        assertFalse(SpeechTypingController.isLikelyEnglishFallbackForBangla("bn-BD", "আমি বাংলায় বলছি"))
        assertFalse(SpeechTypingController.isLikelyEnglishFallbackForBangla("en-US", "Hello world"))
        assertTrue(SpeechTypingController.isBanglaLocale("bn_IN"))

        assertEquals(
            SpeechTypingController.MIN_SPEECH_LENGTH_MS,
            onlineIntent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 0L)
        )
        assertEquals(
            SpeechTypingController.COMPLETE_SILENCE_MS,
            onlineIntent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 0L)
        )
        assertEquals(
            SpeechTypingController.POSSIBLY_COMPLETE_SILENCE_MS,
            onlineIntent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 0L)
        )
        assertTrue(SpeechTypingController.COMPLETE_SILENCE_MS >= 4_000L)
        assertTrue(SpeechTypingController.MAX_SILENT_RETRIES >= 2)
    }
}
