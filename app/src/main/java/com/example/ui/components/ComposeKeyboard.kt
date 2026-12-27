package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.ClipboardEntry
import com.example.data.InputMode
import com.example.data.KeyboardPanel
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePreset
import com.example.engine.KeySpec
import com.example.engine.KeyboardLayouts
import com.example.ime.OfflineModelStatus
import com.example.ime.SpeechTypingController
import com.example.ime.VoiceUiSnapshot
import com.example.ui.ChatKeyboardState
import com.example.ui.theme.NotoSansBengaliFamily
import java.io.File

@Composable
fun ComposeKeyboard(
    state: ChatKeyboardState,
    settings: KeyboardSettings,
    suggestions: List<String>,
    onKeyPressed: (String) -> Unit,
    onSpacePressed: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onBackspacePressed: () -> Unit,
    onDeleteWholeWord: () -> Unit,
    onEnterPressed: () -> Unit,
    onSuggestionSelected: (String) -> Unit,
    onEmojiSelected: (String) -> Unit,
    onQuickPhraseSelected: (String) -> Unit,
    onClipboardPaste: (String) -> Unit,
    onTogglePinClipboard: (String) -> Unit,
    onRemoveClipboardEntry: (String) -> Unit,
    onClearUnpinnedClipboard: () -> Unit,
    onAddClipboardSnippet: (text: String, isPinned: Boolean, label: String, isQuickReply: Boolean) -> Unit = { _, _, _, _ -> },
    onSaveComposerToClipboard: () -> Unit = {},
    onTogglePinQuickPhrase: (String) -> Unit = {},
    onToggleClipboardAutoSave: (Boolean) -> Unit = {},
    onToggleVoiceTyping: () -> Unit,
    onToggleVoiceLocale: () -> Unit = {},
    onDownloadOfflineModel: () -> Unit = {},
    onToggleShift: () -> Unit,
    onCycleMode: () -> Unit,
    onToggleEnglishBangla: () -> Unit = {},
    onToggleBengaliDigits: (Boolean) -> Unit = {},
    onTogglePanel: (KeyboardPanel) -> Unit,
    onSelectEmojiCategory: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val rawTheme = settings.activeTheme
    val hasPhoto = settings.hasCustomPhoto
    val hasGradient = rawTheme.boardGradientEnd != null
    val theme = if (hasPhoto || hasGradient) {
        val alphaPct = settings.keycapOpacityPercent.coerceIn(45, 100)
        rawTheme.copy(
            keyBackground = withAlphaPercent(rawTheme.keyBackground, alphaPct),
            specialKeyBackground = withAlphaPercent(rawTheme.specialKeyBackground, (alphaPct - 4).coerceAtLeast(35)),
            stripBackground = withAlphaPercent(rawTheme.stripBackground, (alphaPct - 8).coerceAtLeast(30)),
            suggestionChipBg = withAlphaPercent(rawTheme.suggestionChipBg, (alphaPct - 2).coerceAtLeast(40))
        )
    } else {
        rawTheme
    }
    val stripBg = Color(theme.stripBackground)
    val keyHeight = settings.heightPreset.keyHeightDp.dp
    val cornerRadius = settings.keyCornerRadiusDp.dp
    val isEn = settings.appLanguage == AppLanguage.EN

    var popupText by remember { mutableStateOf<String?>(null) }

    val bgModifier = when {
        hasPhoto -> Modifier.background(Color(rawTheme.boardBackground))
        hasGradient -> Modifier.background(
            Brush.linearGradient(listOf(Color(rawTheme.boardBackground), Color(rawTheme.boardGradientEnd!!)))
        )
        else -> Modifier.background(Color(rawTheme.boardBackground))
    }

    Box(modifier = modifier.fillMaxWidth().then(bgModifier)) {
        if (hasPhoto && !settings.customBackgroundPath.isNullOrBlank()) {
            AsyncImage(
                model = File(settings.customBackgroundPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = settings.customBackgroundDimPercent.coerceIn(0, 85) / 100f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        ) {
        AnimatedVisibility(
            visible = settings.showKeyPopup && popupText != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(stripBg)
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = popupText.orEmpty(),
                    color = Color(theme.actionKeyBackground),
                    fontFamily = NotoSansBengaliFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }

        if (settings.showSuggestionStrip || state.panel != KeyboardPanel.LETTERS || state.voiceStatusText.isNotBlank()) {
            KeyboardToolbarStrip(
                mode = state.mode,
                panel = state.panel,
                isEn = isEn,
                isComposing = state.composingRaw.isNotEmpty(),
                isVoiceListening = state.isVoiceListening,
                voiceStatusText = state.voiceStatusText,
                suggestions = suggestions,
                theme = theme,
                stripBg = stripBg,
                onCycleMode = onCycleMode,
                onToggleNumpad = { onTogglePanel(KeyboardPanel.NUMPAD) },
                onSuggestionSelected = onSuggestionSelected,
                onToggleClipboard = { onTogglePanel(KeyboardPanel.CLIPBOARD) },
                onToggleQuickChat = { onTogglePanel(KeyboardPanel.QUICK_CHAT) },
                onToggleVoice = onToggleVoiceTyping
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (state.panel) {
                KeyboardPanel.LETTERS -> {
                    if (settings.showNumberRow) {
                        val digits = if (settings.useBengaliDigits && state.mode != InputMode.ENGLISH) {
                            KeyboardLayouts.numberRowBengali
                        } else {
                            KeyboardLayouts.numberRowEnglish
                        }
                        KeyRow(
                            specs = digits.map { KeySpec(it) },
                            theme = theme,
                            showBorders = settings.showKeyBorders,
                            cornerRadius = cornerRadius,
                            height = 42.dp,
                            fontSizeSp = 19f,
                            bold = true,
                            onKeyPressed = onKeyPressed,
                            onPopupChange = { popupText = it }
                        )
                    }

                    // Dedicated conjunct helper strip for Probhat and Jatiya Bengali layouts
                    if (settings.showConjunctRow && state.mode.isDirectBangla) {
                        ConjunctHelperRow(
                            theme = theme,
                            showBorders = settings.showKeyBorders,
                            cornerRadius = cornerRadius.coerceAtMost(12.dp),
                            onInsert = onKeyPressed
                        )
                    }

                    val rows = when (state.mode) {
                        InputMode.PHONETIC -> KeyboardLayouts.phoneticRows(state.isShifted)
                        InputMode.PROBHAT -> KeyboardLayouts.probhatRows(state.isShifted)
                        InputMode.JATIYA -> KeyboardLayouts.jatiyaRows(state.isShifted)
                        InputMode.ENGLISH -> KeyboardLayouts.englishRows(state.isShifted)
                    }

                    KeyRow(
                        specs = rows[0],
                        theme = theme,
                        showBorders = settings.showKeyBorders,
                        cornerRadius = cornerRadius,
                        height = keyHeight,
                        onKeyPressed = onKeyPressed,
                        onPopupChange = { popupText = it }
                    )
                    KeyRow(
                        specs = rows[1],
                        theme = theme,
                        showBorders = settings.showKeyBorders,
                        cornerRadius = cornerRadius,
                        height = keyHeight,
                        horizontalInset = 12.dp,
                        onKeyPressed = onKeyPressed,
                        onPopupChange = { popupText = it }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val shiftText = when {
                            state.mode.isDirectBangla && state.isShifted -> "কখ"
                            state.mode.isDirectBangla -> "অআ"
                            else -> null
                        }
                        SpecialKey(
                            modifier = Modifier
                                .weight(1.4f)
                                .height(keyHeight)
                                .testTag("kb_shift_key"),
                            label = shiftText,
                            icon = if (shiftText == null) Icons.Rounded.KeyboardArrowUp else null,
                            contentDescription = "শিফট",
                            theme = theme,
                            showBorders = settings.showKeyBorders,
                            cornerRadius = cornerRadius,
                            highlighted = state.isShifted,
                            onClick = onToggleShift
                        )
                        rows[2].forEach { spec ->
                            CharacterKey(
                                spec = spec,
                                theme = theme,
                                showBorders = settings.showKeyBorders,
                                cornerRadius = cornerRadius,
                                modifier = Modifier
                                    .weight(spec.weight)
                                    .height(keyHeight),
                                onClick = {
                                    onKeyPressed(spec.output)
                                    popupText = null
                                },
                                onPressedChange = { pressed ->
                                    if (pressed) popupText = spec.hint ?: spec.label
                                    else if (popupText == (spec.hint ?: spec.label)) popupText = null
                                }
                            )
                        }
                        SwipeBackspaceKey(
                            modifier = Modifier
                                .weight(1.4f)
                                .height(keyHeight)
                                .testTag("kb_backspace_key"),
                            theme = theme,
                            showBorders = settings.showKeyBorders,
                            cornerRadius = cornerRadius,
                            onTapDelete = onBackspacePressed,
                            onSwipeDeleteWord = onDeleteWholeWord
                        )
                    }
                }

                KeyboardPanel.SYMBOLS, KeyboardPanel.SYMBOLS_MORE -> {
                    val pageTwo = state.panel == KeyboardPanel.SYMBOLS_MORE
                    val rows = KeyboardLayouts.symbolRows(
                        useBengaliDigits = settings.useBengaliDigits && state.mode != InputMode.ENGLISH,
                        pageTwo = pageTwo
                    )
                    KeyRow(
                        specs = rows[0],
                        theme = theme,
                        showBorders = settings.showKeyBorders,
                        cornerRadius = cornerRadius,
                        height = keyHeight,
                        onKeyPressed = onKeyPressed,
                        onPopupChange = { popupText = it }
                    )
                    KeyRow(
                        specs = rows[1],
                        theme = theme,
                        showBorders = settings.showKeyBorders,
                        cornerRadius = cornerRadius,
                        height = keyHeight,
                        onKeyPressed = onKeyPressed,
                        onPopupChange = { popupText = it }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SpecialKey(
                            modifier = Modifier
                                .weight(1.4f)
                                .height(keyHeight),
                            label = if (pageTwo) "১২৩" else "=<\\",
                            icon = null,
                            contentDescription = "আরো চিহ্ন",
                            theme = theme,
                            showBorders = settings.showKeyBorders,
                            cornerRadius = cornerRadius,
                            onClick = {
                                onTogglePanel(if (pageTwo) KeyboardPanel.SYMBOLS else KeyboardPanel.SYMBOLS_MORE)
                            }
                        )
                        rows[2].forEach { spec ->
                            CharacterKey(
                                spec = spec,
                                theme = theme,
                                showBorders = settings.showKeyBorders,
                                cornerRadius = cornerRadius,
                                modifier = Modifier
                                    .weight(spec.weight)
                                    .height(keyHeight),
                                onClick = { onKeyPressed(spec.output) },
                                onPressedChange = {}
                            )
                        }
                        SwipeBackspaceKey(
                            modifier = Modifier
                                .weight(1.4f)
                                .height(keyHeight),
                            theme = theme,
                            showBorders = settings.showKeyBorders,
                            cornerRadius = cornerRadius,
                            onTapDelete = onBackspacePressed,
                            onSwipeDeleteWord = onDeleteWholeWord
                        )
                    }
                }

                KeyboardPanel.EMOJI -> {
                    EmojiPanelContent(
                        selectedCategoryIndex = state.emojiCategoryIndex,
                        theme = theme,
                        cornerRadius = cornerRadius,
                        onSelectCategory = onSelectEmojiCategory,
                        onEmojiSelected = onEmojiSelected
                    )
                }

                KeyboardPanel.QUICK_CHAT -> {
                    QuickChatPanelContent(
                        phrases = settings.quickPhrases,
                        pinnedTexts = settings.clipboardHistory.filter { it.isPinned }.map { it.text }.toSet(),
                        isEn = isEn,
                        theme = theme,
                        showBorders = settings.showKeyBorders,
                        cornerRadius = cornerRadius,
                        onPhraseSelected = onQuickPhraseSelected,
                        onTogglePinPhrase = onTogglePinQuickPhrase
                    )
                }

                KeyboardPanel.CLIPBOARD -> {
                    ClipboardManagerPanel(
                        entries = settings.clipboardHistory,
                        quickPhrases = settings.quickPhrases,
                        composerText = state.displayedText(settings),
                        autoSaveEnabled = settings.clipboardAutoSave,
                        isEn = isEn,
                        theme = theme,
                        showBorders = settings.showKeyBorders,
                        cornerRadius = cornerRadius,
                        onPaste = onClipboardPaste,
                        onTogglePin = onTogglePinClipboard,
                        onRemove = onRemoveClipboardEntry,
                        onClearUnpinned = onClearUnpinnedClipboard,
                        onAddSnippet = onAddClipboardSnippet,
                        onSaveDraft = onSaveComposerToClipboard,
                        onTogglePinQuickPhrase = onTogglePinQuickPhrase,
                        onToggleAutoSave = onToggleClipboardAutoSave
                    )
                }

                KeyboardPanel.VOICE -> {
                    VoicePanelContent(
                        snapshot = state.voiceSnapshot,
                        voiceLocale = state.voiceLocale,
                        isEn = isEn,
                        theme = theme,
                        showBorders = settings.showKeyBorders,
                        cornerRadius = cornerRadius,
                        onToggleVoiceTyping = onToggleVoiceTyping,
                        onToggleLocale = onToggleVoiceLocale,
                        onDownloadOfflineModel = onDownloadOfflineModel,
                        onReturnToKeys = { onTogglePanel(KeyboardPanel.LETTERS) }
                    )
                }

                KeyboardPanel.NUMPAD -> {
                    val useBnDigits = settings.useBengaliDigits && state.mode != InputMode.ENGLISH
                    NumpadPanelContent(
                        useBengaliDigits = useBnDigits,
                        isEnglishMode = state.mode == InputMode.ENGLISH,
                        isEnUi = isEn,
                        theme = theme,
                        showBorders = settings.showKeyBorders,
                        cornerRadius = cornerRadius,
                        onKeyPressed = onKeyPressed,
                        onBackspacePressed = onBackspacePressed,
                        onDeleteWholeWord = onDeleteWholeWord,
                        onToggleBengaliDigits = { nextBn -> onToggleBengaliDigits(nextBn) },
                        onOpenSymbols = { onTogglePanel(KeyboardPanel.SYMBOLS) },
                        onReturnToLetters = { onTogglePanel(KeyboardPanel.LETTERS) }
                    )
                }
            }

            // Bottom action row with slide-to-move-cursor spacebar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val symLabel = if (state.panel == KeyboardPanel.SYMBOLS || state.panel == KeyboardPanel.SYMBOLS_MORE) {
                    if (state.mode == InputMode.ENGLISH) "ABC" else "কখগ"
                } else {
                    if (state.mode == InputMode.ENGLISH) "?123" else "?১২৩"
                }
                SpecialKey(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(keyHeight)
                        .testTag("kb_symbols_key"),
                    label = symLabel,
                    icon = null,
                    contentDescription = "সংখ্যা ও চিহ্ন",
                    theme = theme,
                    showBorders = settings.showKeyBorders,
                    cornerRadius = cornerRadius,
                    onClick = { onTogglePanel(KeyboardPanel.SYMBOLS) }
                )
                SpecialKey(
                    modifier = Modifier
                        .weight(0.95f)
                        .height(keyHeight)
                        .testTag("kb_en_toggle_button"),
                    label = if (state.mode == InputMode.ENGLISH) "বাং" else "EN",
                    icon = null,
                    contentDescription = if (isEn) "Switch English or Bengali" else "ইংলিশ বা বাংলায় পরিবর্তন করুন",
                    theme = theme,
                    showBorders = settings.showKeyBorders,
                    cornerRadius = cornerRadius,
                    highlighted = state.mode == InputMode.ENGLISH,
                    onClick = onToggleEnglishBangla
                )
                SpecialKey(
                    modifier = Modifier
                        .weight(0.85f)
                        .height(keyHeight)
                        .testTag("kb_emoji_key"),
                    label = null,
                    icon = if (state.panel == KeyboardPanel.EMOJI) Icons.Rounded.Keyboard else Icons.Rounded.SentimentSatisfiedAlt,
                    contentDescription = "ইমোজি",
                    theme = theme,
                    showBorders = settings.showKeyBorders,
                    cornerRadius = cornerRadius,
                    highlighted = state.panel == KeyboardPanel.EMOJI,
                    onClick = { onTogglePanel(KeyboardPanel.EMOJI) }
                )
                val leftPunct = if (state.mode == InputMode.ENGLISH) "," else "।"
                CharacterKey(
                    spec = KeySpec(leftPunct, leftPunct),
                    theme = theme,
                    showBorders = settings.showKeyBorders,
                    cornerRadius = cornerRadius,
                    modifier = Modifier
                        .weight(0.75f)
                        .height(keyHeight),
                    onClick = { onKeyPressed(leftPunct) },
                    onPressedChange = {}
                )

                val spaceLabel = when (state.mode) {
                    InputMode.PHONETIC -> if (isEn) "Bangla • Phonetic" else "বাংলা • ফোনেটিক"
                    InputMode.PROBHAT -> if (isEn) "Bangla • Probhat" else "বাংলা • প্রভাত"
                    InputMode.JATIYA -> if (isEn) "Bangla • Jatiya" else "বাংলা • জাতীয়"
                    InputMode.ENGLISH -> "English"
                }
                CursorSlideSpacebar(
                    label = spaceLabel,
                    theme = theme,
                    showBorders = settings.showKeyBorders,
                    cornerRadius = cornerRadius,
                    modifier = Modifier
                        .weight(2.9f)
                        .height(keyHeight)
                        .testTag("kb_space_key"),
                    onTapSpace = onSpacePressed,
                    onMoveCursor = onMoveCursor
                )

                CharacterKey(
                    spec = KeySpec(".", "."),
                    theme = theme,
                    showBorders = settings.showKeyBorders,
                    cornerRadius = cornerRadius,
                    modifier = Modifier
                        .weight(0.85f)
                        .height(keyHeight),
                    onClick = { onKeyPressed(".") },
                    onPressedChange = {}
                )

                val actionInteraction = remember { MutableInteractionSource() }
                val actionPressed by actionInteraction.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .weight(1.45f)
                        .height(keyHeight)
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(
                            Color(theme.actionKeyBackground).copy(alpha = if (actionPressed) 0.82f else 1f)
                        )
                        .clickable(
                            interactionSource = actionInteraction,
                            indication = null,
                            onClick = onEnterPressed
                        )
                        .testTag("kb_send_key"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "পাঠান",
                        tint = Color(theme.actionKeyContent),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun ConjunctHelperRow(
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    onInsert: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("kb_conjunct_row"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KeyboardLayouts.conjunctHelperRow.forEach { spec ->
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(32.dp)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(Color(theme.suggestionChipBg))
                    .then(
                        if (showBorders) {
                            Modifier.border(0.8.dp, Color(theme.keyBorder), RoundedCornerShape(cornerRadius))
                        } else Modifier
                    )
                    .clickable { onInsert(spec.output) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = spec.label,
                    color = Color(theme.actionKeyBackground),
                    fontFamily = NotoSansBengaliFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun KeyboardToolbarStrip(
    mode: InputMode,
    panel: KeyboardPanel,
    isEn: Boolean,
    isComposing: Boolean,
    isVoiceListening: Boolean,
    voiceStatusText: String,
    suggestions: List<String>,
    theme: KeyboardThemePreset,
    stripBg: Color,
    onCycleMode: () -> Unit,
    onToggleNumpad: () -> Unit,
    onSuggestionSelected: (String) -> Unit,
    onToggleClipboard: () -> Unit,
    onToggleQuickChat: () -> Unit,
    onToggleVoice: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(stripBg)
            .padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onCycleMode,
            shape = RoundedCornerShape(14.dp),
            color = Color(theme.actionKeyBackground),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("kb_mode_switch_chip")
        ) {
            Text(
                text = mode.shortLabelFor(if (isEn) AppLanguage.EN else AppLanguage.BN),
                color = Color(theme.actionKeyContent),
                fontFamily = NotoSansBengaliFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Prominent big-digit numpad toggle button
        Surface(
            onClick = onToggleNumpad,
            shape = RoundedCornerShape(12.dp),
            color = Color(if (panel == KeyboardPanel.NUMPAD) theme.actionKeyBackground else theme.suggestionChipBg),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("kb_numpad_toggle")
        ) {
            Text(
                text = if (mode == InputMode.ENGLISH) "123" else "১২৩",
                color = Color(if (panel == KeyboardPanel.NUMPAD) theme.actionKeyContent else theme.actionKeyBackground),
                fontFamily = NotoSansBengaliFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (voiceStatusText.isNotBlank()) {
                Text(
                    text = if (isVoiceListening) "🎙 $voiceStatusText" else voiceStatusText,
                    color = Color(theme.actionKeyBackground),
                    fontFamily = NotoSansBengaliFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            } else {
                suggestions.forEachIndexed { idx, word ->
                    val isTop = idx == 0 && isComposing
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isTop) Color(theme.suggestionChipBg) else Color.Transparent)
                            .clickable { onSuggestionSelected(word) }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = word,
                            color = Color(if (isTop) theme.actionKeyBackground else theme.keyText),
                            fontFamily = NotoSansBengaliFamily,
                            fontWeight = if (isTop) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(2.dp))

        ToolbarIconChip(
            icon = Icons.Rounded.ContentPaste,
            selected = panel == KeyboardPanel.CLIPBOARD,
            contentDescription = if (isEn) "Clipboard" else "ক্লিপবোর্ড",
            theme = theme,
            onClick = onToggleClipboard,
            testTag = "kb_clipboard_toggle"
        )
        ToolbarIconChip(
            icon = if (panel == KeyboardPanel.QUICK_CHAT) Icons.Rounded.Keyboard else Icons.Rounded.ChatBubbleOutline,
            selected = panel == KeyboardPanel.QUICK_CHAT,
            contentDescription = if (isEn) "Quick chat" else "কুইক চ্যাট",
            theme = theme,
            onClick = onToggleQuickChat,
            testTag = "kb_quick_chat_toggle"
        )
        ToolbarIconChip(
            icon = if (isVoiceListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
            selected = isVoiceListening || panel == KeyboardPanel.VOICE,
            contentDescription = if (isEn) "Voice typing" else "ভয়েস টাইপিং",
            theme = theme,
            onClick = onToggleVoice,
            testTag = "kb_voice_toggle"
        )
    }
}

@Composable
private fun ToolbarIconChip(
    icon: ImageVector,
    selected: Boolean,
    contentDescription: String,
    theme: KeyboardThemePreset,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Color(if (selected) theme.actionKeyBackground else theme.specialKeyBackground)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color(if (selected) theme.actionKeyContent else theme.keyText),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CursorSlideSpacebar(
    label: String,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    onTapSpace: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val stepPx = with(density) { 18.dp.toPx() }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(if (pressed || isDragging) theme.keyPressed else theme.keyBackground))
            .then(
                if (showBorders) {
                    Modifier.border(0.8.dp, Color(theme.keyBorder), RoundedCornerShape(cornerRadius))
                } else Modifier
            )
            .pointerInput(stepPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragAccum = 0f
                        isDragging = true
                    },
                    onDragEnd = {
                        dragAccum = 0f
                        isDragging = false
                    },
                    onDragCancel = {
                        dragAccum = 0f
                        isDragging = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                        val steps = (dragAccum / stepPx).toInt()
                        if (steps != 0) {
                            onMoveCursor(steps)
                            dragAccum -= steps * stepPx
                        }
                    }
                )
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onTapSpace
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isDragging) "◂  ▸" else label,
            color = Color(if (isDragging) theme.actionKeyBackground else theme.keyHintText),
            fontFamily = NotoSansBengaliFamily,
            fontSize = if (isDragging) 14.sp else 12.sp,
            fontWeight = if (isDragging) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SwipeBackspaceKey(
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    onTapDelete: () -> Unit,
    onSwipeDeleteWord: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 32.dp.toPx() }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var deletedWord by remember { mutableStateOf(false) }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(if (pressed || deletedWord) theme.keyPressed else theme.specialKeyBackground))
            .then(
                if (showBorders) {
                    Modifier.border(0.8.dp, Color(theme.keyBorder), RoundedCornerShape(cornerRadius))
                } else Modifier
            )
            .pointerInput(swipeThresholdPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        totalDrag = 0f
                        deletedWord = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        totalDrag += dragAmount
                        if (!deletedWord && totalDrag <= -swipeThresholdPx) {
                            deletedWord = true
                            onSwipeDeleteWord()
                        }
                    },
                    onDragEnd = {
                        deletedWord = false
                        totalDrag = 0f
                    },
                    onDragCancel = {
                        deletedWord = false
                        totalDrag = 0f
                    }
                )
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onTapDelete
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "মুছে ফেলুন",
            tint = Color(theme.keyText),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun KeyRow(
    specs: List<KeySpec>,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    height: Dp,
    horizontalInset: Dp = 0.dp,
    fontSizeSp: Float? = null,
    bold: Boolean = false,
    onKeyPressed: (String) -> Unit,
    onPopupChange: (String?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalInset),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        specs.forEach { spec ->
            CharacterKey(
                spec = spec,
                theme = theme,
                showBorders = showBorders,
                cornerRadius = cornerRadius,
                fontSizeSp = fontSizeSp,
                bold = bold,
                modifier = Modifier
                    .weight(spec.weight)
                    .height(height),
                onClick = {
                    onKeyPressed(spec.output)
                    onPopupChange(null)
                },
                onPressedChange = { pressed ->
                    onPopupChange(if (pressed) (spec.hint ?: spec.label) else null)
                }
            )
        }
    }
}

@Composable
private fun CharacterKey(
    spec: KeySpec,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    fontSizeSp: Float? = null,
    bold: Boolean = false,
    onClick: () -> Unit,
    onPressedChange: (Boolean) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(pressed) {
        onPressedChange(pressed)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(if (pressed) theme.keyPressed else theme.keyBackground))
            .then(
                if (showBorders) {
                    Modifier.border(0.8.dp, Color(theme.keyBorder), RoundedCornerShape(cornerRadius))
                } else Modifier
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    onClick()
                    onPressedChange(false)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = spec.label,
                color = Color(theme.keyText),
                fontFamily = NotoSansBengaliFamily,
                fontSize = (fontSizeSp ?: if (spec.label.length > 1) 14f else 17f).sp,
                lineHeight = ((fontSizeSp ?: 17f) + 2f).sp,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            )
            if (!spec.hint.isNullOrEmpty()) {
                Text(
                    text = spec.hint,
                    color = Color(theme.keyHintText),
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 9.sp,
                    lineHeight = 10.sp
                )
            }
        }
    }
}

@Composable
private fun SpecialKey(
    label: String?,
    icon: ImageVector?,
    contentDescription: String,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bgColor = when {
        highlighted -> Color(theme.actionKeyBackground)
        pressed -> Color(theme.keyPressed)
        else -> Color(theme.specialKeyBackground)
    }
    val fgColor = Color(if (highlighted) theme.actionKeyContent else theme.keyText)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .then(
                if (showBorders && !highlighted) {
                    Modifier.border(0.8.dp, Color(theme.keyBorder), RoundedCornerShape(cornerRadius))
                } else Modifier
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fgColor,
                modifier = Modifier.size(20.dp)
            )
        } else if (!label.isNullOrEmpty()) {
            Text(
                text = label,
                color = fgColor,
                fontFamily = NotoSansBengaliFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmojiPanelContent(
    selectedCategoryIndex: Int,
    theme: KeyboardThemePreset,
    cornerRadius: Dp,
    onSelectCategory: (Int) -> Unit,
    onEmojiSelected: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeyboardLayouts.emojiCategories.forEachIndexed { idx, cat ->
                val selected = idx == selectedCategoryIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(
                            Color(if (selected) theme.actionKeyBackground else theme.specialKeyBackground)
                        )
                        .clickable { onSelectCategory(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${cat.icon} ${cat.label}",
                        color = Color(if (selected) theme.actionKeyContent else theme.keyText),
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(KeyboardLayouts.emojiCategories[selectedCategoryIndex].emojis) { emoji ->
                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onEmojiSelected(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 23.sp)
                }
            }
        }
    }
}

@Composable
private fun QuickChatPanelContent(
    phrases: List<String>,
    pinnedTexts: Set<String>,
    isEn: Boolean,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    onPhraseSelected: (String) -> Unit,
    onTogglePinPhrase: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxWidth()
            .height(212.dp),
        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(phrases) { phrase ->
            val isPinned = phrase in pinnedTexts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(Color(theme.keyBackground))
                    .then(
                        if (isPinned) {
                            Modifier.border(1.2.dp, Color(theme.actionKeyBackground), RoundedCornerShape(cornerRadius))
                        } else if (showBorders) {
                            Modifier.border(0.8.dp, Color(theme.keyBorder), RoundedCornerShape(cornerRadius))
                        } else Modifier
                    )
                    .clickable { onPhraseSelected(phrase) }
                    .padding(start = 10.dp, end = 0.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = phrase,
                    color = Color(theme.keyText),
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onTogglePinPhrase(phrase) }) {
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isEn) {
                            if (isPinned) "Unpin reply" else "Pin reply"
                        } else {
                            if (isPinned) "আনপিন করুন" else "পিন করুন"
                        },
                        tint = Color(if (isPinned) theme.actionKeyBackground else theme.keyHintText),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VoicePanelContent(
    snapshot: VoiceUiSnapshot,
    voiceLocale: String,
    isEn: Boolean,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    onToggleVoiceTyping: () -> Unit,
    onToggleLocale: () -> Unit,
    onDownloadOfflineModel: () -> Unit,
    onReturnToKeys: () -> Unit
) {
    val isBangla = voiceLocale == SpeechTypingController.LOCALE_BANGLA
    val badgeText = when (snapshot.modelStatus) {
        OfflineModelStatus.AVAILABLE_OFFLINE -> if (isEn) "Offline Ready" else "অফলাইন প্রস্তুত"
        OfflineModelStatus.DOWNLOADABLE -> if (isEn) "Offline Pack Available" else "অফলাইন প্যাক পাওয়া যাচ্ছে"
        OfflineModelStatus.DOWNLOADING -> if (isEn) {
            "Downloading ${snapshot.downloadProgress}%"
        } else {
            "ডাউনলোড ${snapshot.downloadProgress}%"
        }
        OfflineModelStatus.ONLINE_ONLY -> if (isEn) "Online Fallback" else "অনলাইন মোড"
        OfflineModelStatus.UNAVAILABLE -> if (isEn) "Unavailable" else "পাওয়া যায়নি"
        OfflineModelStatus.UNKNOWN -> if (snapshot.isOfflineSession) {
            if (isEn) "On-device" else "অফলাইন"
        } else {
            if (isEn) "Hybrid Voice" else "ভয়েস টাইপিং"
        }
    }

    val liveText = when {
        snapshot.partialText.isNotBlank() -> snapshot.partialText
        snapshot.isListening -> if (isBangla) {
            if (isEn) "Speak in Bengali now..." else "বাংলায় বলুন, আমি শুনছি..."
        } else {
            if (isEn) "Speak in English now..." else "ইংরেজিতে বলুন, আমি শুনছি..."
        }
        snapshot.statusMessage.isNotBlank() -> snapshot.statusMessage
        else -> if (isEn) "Tap mic to speak offline or online" else "অফলাইন বা অনলাইনে বলতে মাইকে ট্যাপ করুন"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(212.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Locale toggle & offline readiness header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(Color(theme.specialKeyBackground))
                    .then(
                        if (showBorders) {
                            Modifier.border(0.8.dp, Color(theme.keyBorder), RoundedCornerShape(cornerRadius))
                        } else Modifier
                    )
                    .clickable(onClick = onToggleLocale)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("kb_voice_locale_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isBangla) "বাংলা (bn-BD)" else "English (en-US)",
                    color = Color(theme.keyText),
                    fontFamily = NotoSansBengaliFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Color(
                            if (snapshot.modelStatus == OfflineModelStatus.AVAILABLE_OFFLINE || snapshot.isOfflineSession) {
                                theme.suggestionChipBg
                            } else {
                                theme.specialKeyBackground
                            }
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("kb_voice_offline_badge")
            ) {
                Text(
                    text = badgeText,
                    color = Color(
                        if (snapshot.modelStatus == OfflineModelStatus.AVAILABLE_OFFLINE || snapshot.isOfflineSession) {
                            theme.actionKeyBackground
                        } else {
                            theme.keyHintText
                        }
                    ),
                    fontFamily = NotoSansBengaliFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }

        // 5-bar RMS meter + live transcript preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(28.dp)
            ) {
                val weights = listOf(0.55f, 0.85f, 1.0f, 0.85f, 0.55f)
                weights.forEach { weight ->
                    val barHeight = if (snapshot.isListening) {
                        (6f + snapshot.rmsLevel.coerceIn(0f, 1f) * 20f * weight).dp
                    } else {
                        6.dp
                    }
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Color(
                                    if (snapshot.isListening) theme.actionKeyBackground else theme.keyHintText
                                ).copy(alpha = if (snapshot.isListening) 0.95f else 0.45f)
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = liveText,
                color = Color(if (snapshot.partialText.isNotBlank()) theme.keyText else theme.keyHintText),
                fontFamily = NotoSansBengaliFamily,
                fontWeight = if (snapshot.partialText.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Bottom controls: Return to keys, Mic/Stop, optional Download Offline Pack
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(Color(theme.specialKeyBackground))
                    .clickable(onClick = onReturnToKeys)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("kb_voice_back_keys"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = if (isEn) "Back to keyboard" else "কিবোর্ডে ফিরুন",
                        tint = Color(theme.keyText),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isEn) "Keys" else "কিবোর্ড",
                        color = Color(theme.keyText),
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Surface(
                onClick = onToggleVoiceTyping,
                shape = CircleShape,
                color = Color(if (snapshot.isListening) theme.keyPressed else theme.actionKeyBackground),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("kb_voice_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (snapshot.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (snapshot.isListening) {
                            if (isEn) "Stop listening" else "থামান"
                        } else {
                            if (isEn) "Start voice typing" else "ভয়েস শুরু করুন"
                        },
                        tint = Color(if (snapshot.isListening) theme.actionKeyBackground else theme.actionKeyContent),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            if (snapshot.modelStatus == OfflineModelStatus.DOWNLOADABLE) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(Color(theme.suggestionChipBg))
                        .clickable(onClick = onDownloadOfflineModel)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("kb_voice_download_offline"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = if (isEn) "Download offline pack" else "অফলাইন প্যাক ডাউনলোড",
                            tint = Color(theme.actionKeyBackground),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isEn) "Offline" else "অফলাইন",
                            color = Color(theme.actionKeyBackground),
                            fontFamily = NotoSansBengaliFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(84.dp))
            }
        }
    }
}

@Composable
private fun NumpadPanelContent(
    useBengaliDigits: Boolean,
    isEnglishMode: Boolean,
    isEnUi: Boolean,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    onKeyPressed: (String) -> Unit,
    onBackspacePressed: () -> Unit,
    onDeleteWholeWord: () -> Unit,
    onToggleBengaliDigits: (Boolean) -> Unit,
    onOpenSymbols: () -> Unit,
    onReturnToLetters: () -> Unit
) {
    val rows = KeyboardLayouts.numpadDigitRows(useBengaliDigits)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kb_numpad_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Header toggles: BN/EN digits, Symbols, Back to Letters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpecialKey(
                modifier = Modifier
                    .weight(1.3f)
                    .height(38.dp)
                    .testTag("kb_numpad_digit_toggle"),
                label = if (useBengaliDigits) "১-৯ বাংলা" else "1-9 EN",
                icon = null,
                contentDescription = if (isEnUi) "Switch Bengali or English digits" else "বাংলা বা ইংরেজি সংখ্যা",
                theme = theme,
                showBorders = showBorders,
                cornerRadius = cornerRadius,
                highlighted = useBengaliDigits,
                onClick = { onToggleBengaliDigits(!useBengaliDigits) }
            )
            SpecialKey(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("kb_numpad_symbols"),
                label = "?#@",
                icon = null,
                contentDescription = if (isEnUi) "More symbols" else "আরো চিহ্ন",
                theme = theme,
                showBorders = showBorders,
                cornerRadius = cornerRadius,
                onClick = onOpenSymbols
            )
            SpecialKey(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("kb_numpad_letters"),
                label = if (isEnglishMode) "ABC" else "কখগ",
                icon = null,
                contentDescription = if (isEnUi) "Back to letters" else "অক্ষরে ফিরুন",
                theme = theme,
                showBorders = showBorders,
                cornerRadius = cornerRadius,
                onClick = onReturnToLetters
            )
        }

        // 4 rows of large, bold, easy-to-tap digit keys + operators/backspace
        val sideOps = listOf("+", "-", ",")
        rows.forEachIndexed { rowIndex, rowSpecs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowSpecs.forEach { spec ->
                    CharacterKey(
                        spec = spec,
                        theme = theme,
                        showBorders = showBorders,
                        cornerRadius = cornerRadius,
                        fontSizeSp = 27f,
                        bold = true,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("kb_numpad_key_${spec.output}"),
                        onClick = { onKeyPressed(spec.output) },
                        onPressedChange = {}
                    )
                }
                if (rowIndex == 0) {
                    SwipeBackspaceKey(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("kb_numpad_backspace"),
                        theme = theme,
                        showBorders = showBorders,
                        cornerRadius = cornerRadius,
                        onTapDelete = onBackspacePressed,
                        onSwipeDeleteWord = onDeleteWholeWord
                    )
                } else {
                    val op = sideOps[rowIndex - 1]
                    CharacterKey(
                        spec = KeySpec(op),
                        theme = theme,
                        showBorders = showBorders,
                        cornerRadius = cornerRadius,
                        fontSizeSp = 24f,
                        bold = true,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        onClick = { onKeyPressed(op) },
                        onPressedChange = {}
                    )
                }
            }
        }
    }
}

@Composable
fun MiniKeyboardPreview(
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    showNumberRow: Boolean,
    cornerRadiusDp: Int = 6,
    customBackgroundPath: String? = null,
    backgroundDimPercent: Int = 45,
    keycapOpacityPercent: Int = 88,
    modifier: Modifier = Modifier
) {
    val radius = cornerRadiusDp.coerceIn(2, 14).dp
    val hasPhoto = !customBackgroundPath.isNullOrBlank()
    val hasGradient = theme.boardGradientEnd != null
    val effectiveTheme = if (hasPhoto || hasGradient) {
        val pct = keycapOpacityPercent.coerceIn(45, 100)
        theme.copy(
            keyBackground = withAlphaPercent(theme.keyBackground, pct),
            specialKeyBackground = withAlphaPercent(theme.specialKeyBackground, (pct - 4).coerceAtLeast(35)),
            stripBackground = withAlphaPercent(theme.stripBackground, (pct - 8).coerceAtLeast(30))
        )
    } else theme

    val bgModifier = when {
        hasPhoto -> Modifier.background(Color(theme.boardBackground))
        hasGradient -> Modifier.background(
            Brush.linearGradient(listOf(Color(theme.boardBackground), Color(theme.boardGradientEnd!!)))
        )
        else -> Modifier.background(Color(theme.boardBackground))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(bgModifier)
    ) {
        if (hasPhoto && customBackgroundPath != null) {
            AsyncImage(
                model = File(customBackgroundPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = backgroundDimPercent.coerceIn(0, 85) / 100f))
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(effectiveTheme.stripBackground))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(effectiveTheme.actionKeyBackground))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "ফোনেটিক",
                        color = Color(effectiveTheme.actionKeyContent),
                        fontSize = 9.sp,
                        fontFamily = NotoSansBengaliFamily
                    )
                }
                listOf("আমি", "বাংলা", "ভালো").forEach { w ->
                    Text(
                        text = w,
                        color = Color(effectiveTheme.keyText),
                        fontSize = 10.sp,
                        fontFamily = NotoSansBengaliFamily
                    )
                }
            }

        if (showNumberRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                KeyboardLayouts.numberRowBengali.forEach { d ->
                    MiniKeyCap(d, effectiveTheme, showBorders, radius, Modifier.weight(1f).height(20.dp))
                }
            }
        }

        listOf(
            listOf("ক", "খ", "গ", "ঘ", "চ", "জ", "ত", "দ"),
            listOf("ন", "প", "ব", "ম", "র", "ল", "স", "হ")
        ).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                row.forEach { ch ->
                    MiniKeyCap(ch, effectiveTheme, showBorders, radius, Modifier.weight(1f).height(26.dp))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .height(26.dp)
                    .clip(RoundedCornerShape(radius))
                    .background(Color(effectiveTheme.specialKeyBackground)),
                contentAlignment = Alignment.Center
            ) {
                Text("?১২৩", color = Color(effectiveTheme.keyText), fontSize = 9.sp, fontFamily = NotoSansBengaliFamily)
            }
            Box(
                modifier = Modifier
                    .weight(3.8f)
                    .height(26.dp)
                    .clip(RoundedCornerShape(radius))
                    .background(Color(effectiveTheme.keyBackground))
                    .then(
                        if (showBorders) Modifier.border(0.6.dp, Color(effectiveTheme.keyBorder), RoundedCornerShape(radius)) else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("বাংলা • লিখন", color = Color(effectiveTheme.keyHintText), fontSize = 9.sp, fontFamily = NotoSansBengaliFamily)
            }
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .height(26.dp)
                    .clip(RoundedCornerShape(radius))
                    .background(Color(effectiveTheme.actionKeyBackground)),
                contentAlignment = Alignment.Center
            ) {
                Text("↵", color = Color(effectiveTheme.actionKeyContent), fontSize = 11.sp)
            }
        }
        }
    }
}

@Composable
private fun MiniKeyCap(
    label: String,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(theme.keyBackground))
            .then(
                if (showBorders) Modifier.border(0.6.dp, Color(theme.keyBorder), RoundedCornerShape(cornerRadius)) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color(theme.keyText),
            fontSize = 10.sp,
            fontFamily = NotoSansBengaliFamily
        )
    }
}

private fun withAlphaPercent(argb: Long, percent: Int): Long {
    val alpha = (255 * percent.coerceIn(0, 100) / 100).toLong()
    return (argb and 0x00FFFFFFL) or (alpha shl 24)
}
