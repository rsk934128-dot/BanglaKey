package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppLanguage
import com.example.ime.SpeechTypingController
import com.example.ui.MainViewModel
import com.example.ui.screens.ChatTestScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.theme.LikhonKeyboardTheme

private enum class AppTab(
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("হোম", "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TEST("চ্যাট টেস্ট", "Tester", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_test"),
    THEMES("থিম", "Themes", Icons.Rounded.Palette, Icons.Outlined.Palette, "nav_themes"),
    SETTINGS("সেটিংস", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings");

    fun labelFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn
}

class MainActivity : ComponentActivity() {
    private val audioPermissionRequestSeq = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleAudioPermissionExtra(intent)
        setContent {
            LikhonKeyboardTheme {
                LikhonKeyboardApp(
                    audioPermissionRequestSeq = audioPermissionRequestSeq.intValue
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAudioPermissionExtra(intent)
    }

    private fun handleAudioPermissionExtra(intent: Intent?) {
        if (intent?.getBooleanExtra(SpeechTypingController.EXTRA_REQUEST_AUDIO_PERMISSION, false) == true) {
            intent.removeExtra(SpeechTypingController.EXTRA_REQUEST_AUDIO_PERMISSION)
            audioPermissionRequestSeq.intValue += 1
        }
    }
}

@Composable
private fun LikhonKeyboardApp(
    audioPermissionRequestSeq: Int,
    vm: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by vm.settings.collectAsStateWithLifecycle()
    val imeStatus by vm.imeStatus.collectAsStateWithLifecycle()
    val chatState by vm.chatState.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()

    val appLang = settings.appLanguage
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var lastHandledPermissionSeq by rememberSaveable { mutableIntStateOf(0) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            currentTab = AppTab.TEST
        }
    }

    LaunchedEffect(audioPermissionRequestSeq) {
        if (audioPermissionRequestSeq > lastHandledPermissionSeq) {
            lastHandledPermissionSeq = audioPermissionRequestSeq
            currentTab = AppTab.TEST
            if (!vm.hasAudioPermission()) {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshImeStatus()
                vm.syncSystemClipboard()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = currentTab != AppTab.HOME) {
        currentTab = AppTab.HOME
    }

    val openImeSettings = {
        runCatching {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
        Unit
    }

    val pickInputMethod = {
        runCatching {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }
        Unit
    }

    val suggestions = vm.getSuggestions()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tab.labelFor(appLang)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tab.labelFor(appLang)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        AppTab.HOME -> HomeScreen(
                            appLanguage = appLang,
                            imeStatus = imeStatus,
                            activeThemeName = settings.activeTheme.nameFor(appLang),
                            onToggleLanguage = vm::toggleAppLanguage,
                            onOpenImeSettings = openImeSettings,
                            onPickInputMethod = pickInputMethod,
                            onOpenChatTest = { currentTab = AppTab.TEST },
                            onOpenThemes = { currentTab = AppTab.THEMES }
                        )

                        AppTab.TEST -> ChatTestScreen(
                            messages = messages,
                            chatState = chatState,
                            settings = settings,
                            suggestions = suggestions,
                            hasAudioPermission = vm::hasAudioPermission,
                            onKeyPressed = vm::onKeyPressed,
                            onSpacePressed = vm::onSpacePressed,
                            onMoveCursor = vm::onMoveCursor,
                            onBackspacePressed = vm::onBackspacePressed,
                            onDeleteWholeWord = vm::onDeleteWholeWord,
                            onEnterPressed = vm::onSendMessage,
                            onClearComposer = vm::onClearComposer,
                            onClearChat = vm::onClearChat,
                            onCopyMessage = vm::copyMessageToClipboard,
                            onSuggestionSelected = vm::onSuggestionSelected,
                            onEmojiSelected = vm::onEmojiSelected,
                            onQuickPhraseSelected = vm::onQuickPhraseSelected,
                            onClipboardPaste = vm::onClipboardPaste,
                            onTogglePinClipboard = vm::onTogglePinClipboard,
                            onRemoveClipboardEntry = vm::onRemoveClipboardEntry,
                            onClearUnpinnedClipboard = vm::onClearUnpinnedClipboard,
                            onAddClipboardSnippet = vm::onAddClipboardSnippet,
                            onSaveComposerToClipboard = vm::onSaveComposerToClipboard,
                            onTogglePinQuickPhrase = vm::onTogglePinQuickPhrase,
                            onToggleClipboardAutoSave = vm::updateClipboardAutoSave,
                            onToggleVoiceTyping = vm::toggleVoiceTyping,
                            onToggleVoiceLocale = vm::toggleVoiceLocale,
                            onDownloadOfflineModel = { vm.triggerOfflineModelDownload() },
                            onToggleShift = vm::onToggleShift,
                            onCycleMode = vm::onCycleMode,
                            onToggleEnglishBangla = vm::onToggleEnglishBangla,
                            onToggleBengaliDigits = vm::updateUseBengaliDigits,
                            onTogglePanel = vm::onTogglePanel,
                            onSelectEmojiCategory = vm::onSelectEmojiCategory,
                            onSelectTheme = vm::updateTheme,
                            onSelectGradient = { startHex, endHex ->
                                vm.updateCustomColors(true, null, startHex, endHex, false)
                            },
                            onPickBackgroundPhoto = vm::setCustomBackgroundPhoto,
                            onClearBackgroundPhoto = vm::clearCustomBackgroundPhoto,
                            onChangeBackgroundDim = vm::updateCustomBackgroundDimPercent,
                            onChangeKeycapOpacity = vm::updateKeycapOpacityPercent,
                            onOpenFullThemes = { currentTab = AppTab.THEMES }
                        )

                        AppTab.THEMES -> ThemesScreen(
                            settings = settings,
                            onSelectTheme = vm::updateTheme,
                            onSelectHeight = vm::updateHeightPreset,
                            onChangeCornerRadius = vm::updateKeyCornerRadiusDp,
                            onUpdateCustomColors = vm::updateCustomColors,
                            onPickBackgroundPhoto = vm::setCustomBackgroundPhoto,
                            onClearBackgroundPhoto = vm::clearCustomBackgroundPhoto,
                            onChangeBackgroundDim = vm::updateCustomBackgroundDimPercent,
                            onChangeKeycapOpacity = vm::updateKeycapOpacityPercent,
                            onToggleBorders = vm::updateShowKeyBorders,
                            onTogglePopup = vm::updateShowKeyPopup,
                            onToggleNumberRow = vm::updateShowNumberRow,
                            onToggleConjunctRow = vm::updateShowConjunctRow
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onUpdateAppLanguage = vm::updateAppLanguage,
                            onUpdateDefaultMode = vm::updateDefaultMode,
                            onToggleSuggestions = vm::updateShowSuggestionStrip,
                            onToggleAutoCommit = vm::updateAutoCommitPhonetic,
                            onToggleBengaliDigits = vm::updateUseBengaliDigits,
                            onToggleHaptic = vm::updateHapticEnabled,
                            onUpdateHapticStyle = vm::updateHapticStyle,
                            onUpdateHapticDurationMs = vm::updateHapticDurationMs,
                            onUpdateHapticAmplitude = vm::updateHapticAmplitude,
                            onToggleSound = vm::updateSoundEnabled,
                            onUpdateKeySoundStyle = vm::updateKeySoundStyle,
                            onUpdateSoundVolumePercent = vm::updateSoundVolumePercent,
                            onTogglePerKeySounds = vm::updatePerKeySounds,
                            onPreviewFeedback = vm::previewKeyFeedback,
                            onToggleDoubleSpace = vm::updateDoubleSpacePeriod,
                            onAddQuickPhrase = vm::addQuickPhrase,
                            onRemoveQuickPhrase = vm::removeQuickPhrase,
                            onResetQuickPhrases = vm::resetQuickPhrases,
                            onAddShortcut = vm::addShortcut,
                            onRemoveShortcut = vm::removeShortcut,
                            onResetShortcuts = vm::resetShortcuts,
                            onClearLearnedWords = vm::clearLearnedWords,
                            onToggleClipboardAutoSave = vm::updateClipboardAutoSave,
                            onAddClipboardSnippet = vm::onAddClipboardSnippet,
                            onUpdateClipboardEntry = vm::onUpdateClipboardEntry,
                            onTogglePinClipboard = vm::onTogglePinClipboard,
                            onRemoveClipboardEntry = vm::onRemoveClipboardEntry,
                            onClearUnpinnedClipboard = vm::onClearUnpinnedClipboard,
                            onCopySnippet = vm::copyMessageToClipboard
                        )
                    }
                }
            }
        }
    }
}
