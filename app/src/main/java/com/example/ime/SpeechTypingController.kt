package com.example.ime

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

/**
 * Describes on-device offline speech pack readiness for a given locale (e.g. bn-BD).
 */
enum class OfflineModelStatus {
    UNKNOWN,
    AVAILABLE_OFFLINE,
    DOWNLOADABLE,
    DOWNLOADING,
    ONLINE_ONLY,
    UNAVAILABLE
}

data class VoiceUiSnapshot(
    val isListening: Boolean = false,
    val isOfflineSession: Boolean = false,
    val partialText: String = "",
    val rmsLevel: Float = 0f,
    val statusMessage: String = "",
    val modelStatus: OfflineModelStatus = OfflineModelStatus.UNKNOWN,
    val downloadProgress: Int = 0
)

/**
 * Offline-first wrapper around Android SpeechRecognizer.
 * Prefers true on-device recognition (API 31+ createOnDeviceSpeechRecognizer)
 * and EXTRA_PREFER_OFFLINE so Bengali speech can be typed directly even without internet.
 * Also supports checking and downloading offline bn-BD language packs (API 33+).
 */
class SpeechTypingController(
    private val context: Context,
    private val onSnapshotChanged: (VoiceUiSnapshot) -> Unit = {},
    private val onStateChanged: (isListening: Boolean, partialText: String) -> Unit = { _, _ -> },
    private val onFinalResult: (String) -> Unit,
    private val onErrorMessage: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val supportExecutor = Executors.newSingleThreadExecutor()

    private var recognizer: SpeechRecognizer? = null
    private var supportChecker: SpeechRecognizer? = null
    private var snapshot = VoiceUiSnapshot()

    val isListening: Boolean get() = snapshot.isListening
    val currentSnapshot: VoiceUiSnapshot get() = snapshot

    fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isOnDeviceAvailable(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
    }

    fun isAnyRecognitionAvailable(): Boolean {
        return isOnDeviceAvailable() || SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    /**
     * Checks whether the offline speech pack for [languageTag] (e.g. "bn-BD") is installed
     * or can be downloaded on-device (Android 13+ / API 33+).
     */
    fun checkOfflineModelStatus(languageTag: String = "bn-BD") {
        if (!isAnyRecognitionAvailable()) {
            updateSnapshot { it.copy(modelStatus = OfflineModelStatus.UNAVAILABLE) }
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && isOnDeviceAvailable()) {
            try {
                val checker = supportChecker ?: SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
                    .also { supportChecker = it }
                val intent = buildRecognizerIntent(languageTag, preferOffline = true)
                checker.checkRecognitionSupport(
                    intent,
                    supportExecutor,
                    object : RecognitionSupportCallback {
                        override fun onSupportResult(support: RecognitionSupport) {
                            val normalizedTarget = languageTag.lowercase().replace('_', '-')
                            val shortTarget = normalizedTarget.substringBefore('-')
                            val installed = support.installedOnDeviceLanguages.any { lang ->
                                matchesLocale(lang, normalizedTarget, shortTarget)
                            }
                            val supported = support.supportedOnDeviceLanguages.any { lang ->
                                matchesLocale(lang, normalizedTarget, shortTarget)
                            }
                            val pending = support.pendingOnDeviceLanguages.any { lang ->
                                matchesLocale(lang, normalizedTarget, shortTarget)
                            }
                            val status = when {
                                installed -> OfflineModelStatus.AVAILABLE_OFFLINE
                                pending -> OfflineModelStatus.DOWNLOADING
                                supported -> OfflineModelStatus.DOWNLOADABLE
                                support.onlineLanguages.any { matchesLocale(it, normalizedTarget, shortTarget) } ->
                                    OfflineModelStatus.ONLINE_ONLY
                                else -> OfflineModelStatus.UNAVAILABLE
                            }
                            updateSnapshot { it.copy(modelStatus = status) }
                        }

                        override fun onError(error: Int) {
                            updateSnapshot { it.copy(modelStatus = OfflineModelStatus.ONLINE_ONLY) }
                        }
                    }
                )
            } catch (_: Exception) {
                updateSnapshot { it.copy(modelStatus = OfflineModelStatus.UNKNOWN) }
            }
        } else if (isOnDeviceAvailable()) {
            updateSnapshot { it.copy(modelStatus = OfflineModelStatus.AVAILABLE_OFFLINE) }
        } else {
            updateSnapshot { it.copy(modelStatus = OfflineModelStatus.ONLINE_ONLY) }
        }
    }

    /**
     * Requests Android to download the on-device offline speech pack for [languageTag]
     * on API 33+ devices. Returns true if the download request was dispatched.
     */
    fun triggerOfflineModelDownload(languageTag: String = "bn-BD"): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !isOnDeviceAvailable()) {
            return false
        }
        return try {
            val checker = supportChecker ?: SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
                .also { supportChecker = it }
            val intent = buildRecognizerIntent(languageTag, preferOffline = true)
            updateSnapshot { it.copy(modelStatus = OfflineModelStatus.DOWNLOADING, downloadProgress = 0) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                checker.triggerModelDownload(
                    intent,
                    supportExecutor,
                    object : ModelDownloadListener {
                        override fun onProgress(completedPercent: Int) {
                            updateSnapshot {
                                it.copy(
                                    modelStatus = OfflineModelStatus.DOWNLOADING,
                                    downloadProgress = completedPercent.coerceIn(0, 100)
                                )
                            }
                        }

                        override fun onSuccess() {
                            updateSnapshot {
                                it.copy(
                                    modelStatus = OfflineModelStatus.AVAILABLE_OFFLINE,
                                    downloadProgress = 100,
                                    statusMessage = "অফলাইন প্যাক প্রস্তুত ✓"
                                )
                            }
                        }

                        override fun onScheduled() {
                            updateSnapshot {
                                it.copy(
                                    modelStatus = OfflineModelStatus.DOWNLOADING,
                                    statusMessage = "ডাউনলোড শুরু হচ্ছে..."
                                )
                            }
                        }

                        override fun onError(error: Int) {
                            updateSnapshot {
                                it.copy(
                                    modelStatus = OfflineModelStatus.DOWNLOADABLE,
                                    statusMessage = "ডাউনলোড ব্যর্থ, আবার চেষ্টা করুন"
                                )
                            }
                        }
                    }
                )
            } else {
                checker.triggerModelDownload(intent)
            }
            true
        } catch (_: Exception) {
            updateSnapshot { it.copy(modelStatus = OfflineModelStatus.DOWNLOADABLE) }
            false
        }
    }

    /**
     * Starts speech recognition, preferring offline on-device recognition first and
     * gracefully falling back to system hybrid recognition if needed.
     */
    fun startListening(
        languageTag: String = "bn-BD",
        useEnglishMessages: Boolean = false,
        preferOnDevice: Boolean = true
    ) {
        if (!hasAudioPermission()) {
            val msg = if (useEnglishMessages) {
                "Microphone permission is required for voice typing."
            } else {
                "ভয়েস টাইপিংয়ের জন্য মাইক্রোফোন অনুমতি দিন।"
            }
            updateSnapshot { it.copy(isListening = false, statusMessage = msg) }
            onErrorMessage(msg)
            return
        }
        if (!isAnyRecognitionAvailable()) {
            val msg = if (useEnglishMessages) {
                "Speech recognition is not available on this device."
            } else {
                "এই ডিভাইসে ভয়েস রিকগনিশন পাওয়া যায়নি।"
            }
            updateSnapshot { it.copy(isListening = false, statusMessage = msg) }
            onErrorMessage(msg)
            return
        }

        stopListening()
        val useOnDevice = preferOnDevice && isOnDeviceAvailable()
        val sr = try {
            if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
        } catch (_: Exception) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(appContext) }.getOrNull()
        }

        if (sr == null) {
            val msg = if (useEnglishMessages) "Could not start voice typing." else "ভয়েস টাইপিং চালু করা যায়নি।"
            onErrorMessage(msg)
            return
        }

        val usedOfflineEngine = useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        sr.setRecognitionListener(
            buildListener(
                languageTag = languageTag,
                useEnglishMessages = useEnglishMessages,
                usedOfflineEngine = usedOfflineEngine
            )
        )

        try {
            val intent = buildRecognizerIntent(languageTag, preferOffline = true)
            recognizer = sr
            updateSnapshot {
                it.copy(
                    isListening = true,
                    isOfflineSession = usedOfflineEngine,
                    partialText = "",
                    rmsLevel = 0f,
                    statusMessage = if (useEnglishMessages) {
                        if (usedOfflineEngine) "Listening offline..." else "Listening..."
                    } else {
                        if (usedOfflineEngine) "অফলাইনে শুনছি..." else "শুনছি..."
                    }
                )
            }
            onStateChanged(true, "")
            sr.startListening(intent)
        } catch (_: Exception) {
            stopListening()
            val msg = if (useEnglishMessages) "Could not start voice typing." else "ভয়েস টাইপিং চালু করা যায়নি।"
            onErrorMessage(msg)
        }
    }

    private fun buildListener(
        languageTag: String,
        useEnglishMessages: Boolean,
        usedOfflineEngine: Boolean
    ): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            updateSnapshot {
                it.copy(
                    isListening = true,
                    isOfflineSession = usedOfflineEngine,
                    statusMessage = if (useEnglishMessages) {
                        if (usedOfflineEngine) "Speak now (Offline)" else "Speak now"
                    } else {
                        if (usedOfflineEngine) "বলুন (অফলাইন)" else "এখন বলুন..."
                    }
                )
            }
            onStateChanged(true, "")
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            // Normalize typical [-2..10] dB RMS range into [0..1] for smooth meter bars
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            if (snapshot.isListening) {
                updateSnapshot { it.copy(rmsLevel = normalized) }
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            updateSnapshot {
                it.copy(
                    rmsLevel = 0f,
                    statusMessage = if (useEnglishMessages) "Processing..." else "রূপান্তর হচ্ছে..."
                )
            }
        }

        override fun onError(error: Int) {
            // On Android 12+, if on-device model is missing (ERROR_LANGUAGE_UNAVAILABLE / ERROR_CLIENT),
            // gracefully fall back once to standard SpeechRecognizer with EXTRA_PREFER_OFFLINE.
            if (usedOfflineEngine && shouldFallbackToStandard(error)) {
                stopListening()
                updateSnapshot { it.copy(modelStatus = OfflineModelStatus.DOWNLOADABLE) }
                startListening(
                    languageTag = languageTag,
                    useEnglishMessages = useEnglishMessages,
                    preferOnDevice = false
                )
                return
            }

            updateSnapshot {
                it.copy(
                    isListening = false,
                    partialText = "",
                    rmsLevel = 0f
                )
            }
            onStateChanged(false, "")
            val msg = mapErrorMessage(error, useEnglishMessages)
            updateSnapshot { it.copy(statusMessage = msg) }
            onErrorMessage(msg)
        }

        override fun onResults(results: Bundle?) {
            val best = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
            updateSnapshot {
                it.copy(
                    isListening = false,
                    partialText = "",
                    rmsLevel = 0f,
                    statusMessage = ""
                )
            }
            onStateChanged(false, "")
            if (!best.isNullOrEmpty()) {
                onFinalResult(best)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (snapshot.isListening && partial.isNotEmpty()) {
                updateSnapshot { it.copy(partialText = partial) }
                onStateChanged(true, partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun buildRecognizerIntent(languageTag: String, preferOffline: Boolean): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
        }
    }

    private fun shouldFallbackToStandard(error: Int): Boolean {
        return error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
            error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
            error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED
    }

    private fun mapErrorMessage(error: Int, useEnglishMessages: Boolean): String = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH,
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            if (useEnglishMessages) "No speech detected. Tap mic to retry."
            else "কোনো কথা শোনা যায়নি, আবার মাইক চাপুন।"
        SpeechRecognizer.ERROR_AUDIO ->
            if (useEnglishMessages) "Microphone audio error."
            else "মাইক্রোফোনে সমস্যা হয়েছে।"
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            if (useEnglishMessages) "No internet. Download offline Bengali pack."
            else "ইন্টারনেট নেই। অফলাইন বাংলা প্যাক ডাউনলোড করুন।"
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ->
            if (useEnglishMessages) "Offline Bengali pack not installed yet."
            else "অফলাইন বাংলা ভয়েস প্যাক ইনস্টল করা নেই।"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            if (useEnglishMessages) "Grant microphone permission first."
            else "প্রথমে মাইক্রোফোন অনুমতি দিন।"
        else ->
            if (useEnglishMessages) "Voice typing stopped. Tap mic to retry."
            else "ভয়েস টাইপিং বন্ধ হয়েছে, আবার চেষ্টা করুন।"
    }

    private fun matchesLocale(candidate: String, fullTarget: String, shortTarget: String): Boolean {
        val norm = candidate.lowercase().replace('_', '-')
        return norm == fullTarget || norm.startsWith("$shortTarget-") || norm == shortTarget
    }

    private fun updateSnapshot(transform: (VoiceUiSnapshot) -> VoiceUiSnapshot) {
        snapshot = transform(snapshot)
        onSnapshotChanged(snapshot)
    }

    fun stopListening() {
        val wasListening = snapshot.isListening
        if (wasListening) {
            updateSnapshot { it.copy(isListening = false, rmsLevel = 0f, partialText = "") }
        }
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            recognizer = null
        }
    }

    fun release() {
        stopListening()
        try {
            supportChecker?.destroy()
        } catch (_: Exception) {
        } finally {
            supportChecker = null
        }
        supportExecutor.shutdownNow()
    }

    companion object {
        const val LOCALE_BANGLA = "bn-BD"
        const val LOCALE_ENGLISH = "en-US"
        const val EXTRA_REQUEST_AUDIO_PERMISSION = "com.example.extra.REQUEST_AUDIO_PERMISSION"
    }
}
