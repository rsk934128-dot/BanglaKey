package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.ChatMessage
import com.example.data.InputMode
import com.example.data.KeyboardPanel
import com.example.data.KeyboardSettings
import com.example.ui.ChatKeyboardState
import com.example.ui.components.ComposeKeyboard
import com.example.ui.components.ThemePickerSheet

@Composable
fun ChatTestScreen(
    messages: List<ChatMessage>,
    chatState: ChatKeyboardState,
    settings: KeyboardSettings,
    suggestions: List<String>,
    hasAudioPermission: () -> Boolean,
    onKeyPressed: (String) -> Unit,
    onSpacePressed: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onBackspacePressed: () -> Unit,
    onDeleteWholeWord: () -> Unit,
    onEnterPressed: () -> Unit,
    onClearComposer: () -> Unit,
    onClearChat: () -> Unit,
    onCopyMessage: (String) -> Unit,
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
    onSelectTheme: (String) -> Unit = {},
    onSelectGradient: (Long, Long) -> Unit = { _, _ -> },
    onPickBackgroundPhoto: (Uri) -> Unit = {},
    onClearBackgroundPhoto: () -> Unit = {},
    onChangeBackgroundDim: (Int) -> Unit = {},
    onChangeKeycapOpacity: (Int) -> Unit = {},
    onOpenFullThemes: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isEn = settings.appLanguage == AppLanguage.EN
    val listState = rememberLazyListState()
    var showThemeSheet by remember { mutableStateOf(false) }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleVoiceTyping()
        }
    }

    val handleVoiceClick = {
        if (hasAudioPermission() || chatState.isVoiceListening) {
            onToggleVoiceTyping()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val composingPreview = chatState.liveComposingPreview(settings)
    val fullDisplayed = chatState.displayedText(settings)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Chat top bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEn) "Bangla Chat Tester" else "বাংলা চ্যাট টেস্ট",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when (chatState.mode) {
                            InputMode.PHONETIC -> if (isEn) "Phonetic • Type 'ami' for 'আমি'" else "ফোনেটিক • 'ami' লিখলে 'আমি' হবে"
                            InputMode.PROBHAT -> if (isEn) "Probhat layout + conjunct row" else "প্রভাত লেআউট + যুক্তাক্ষর সারি"
                            InputMode.JATIYA -> if (isEn) "Jatiya layout + conjunct row" else "জাতীয় লেআউট + যুক্তাক্ষর সারি"
                            InputMode.ENGLISH -> if (isEn) "English QWERTY active" else "English মোড চালু"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showThemeSheet = true },
                    modifier = Modifier.testTag("chat_theme_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = if (isEn) "Themes & backgrounds" else "থিম ও ব্যাকগ্রাউন্ড",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("chat_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.cd_clear_chat),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Message list with quick Copy-to-Clipboard action
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    isEn = isEn,
                    onCopy = { onCopyMessage(msg.text) }
                )
            }
        }

        // Live composing preview bar
        if (chatState.composingRaw.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = chatState.composingRaw,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "→",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = composingPreview,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Composer input bar showing visible cursor caret
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_composer_box")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (fullDisplayed.isEmpty()) {
                                Text(
                                    text = if (isEn) "Type in Bengali or speak..." else "এখানে বাংলায় লিখুন বা বলুন...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val primaryColor = MaterialTheme.colorScheme.primary
                                val textColor = MaterialTheme.colorScheme.onSurface
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = textColor)) {
                                            append(chatState.textBeforeCursor)
                                        }
                                        if (composingPreview.isNotEmpty()) {
                                            withStyle(
                                                SpanStyle(
                                                    color = primaryColor,
                                                    fontWeight = FontWeight.Medium,
                                                    textDecoration = TextDecoration.Underline
                                                )
                                            ) {
                                                append(composingPreview)
                                            }
                                        }
                                        withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Bold)) {
                                            append("│")
                                        }
                                        withStyle(SpanStyle(color = textColor)) {
                                            append(chatState.textAfterCursor)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                        if (fullDisplayed.isNotEmpty()) {
                            IconButton(
                                onClick = onClearComposer,
                                modifier = Modifier.testTag("chat_composer_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (isEn) "Clear input" else "লেখা মুছুন",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onEnterPressed,
                    shape = CircleShape,
                    color = if (fullDisplayed.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (fullDisplayed.isNotBlank()) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Embedded interactive keyboard
        ComposeKeyboard(
            state = chatState,
            settings = settings,
            suggestions = suggestions,
            onKeyPressed = onKeyPressed,
            onSpacePressed = onSpacePressed,
            onMoveCursor = onMoveCursor,
            onBackspacePressed = onBackspacePressed,
            onDeleteWholeWord = onDeleteWholeWord,
            onEnterPressed = onEnterPressed,
            onSuggestionSelected = onSuggestionSelected,
            onEmojiSelected = onEmojiSelected,
            onQuickPhraseSelected = onQuickPhraseSelected,
            onClipboardPaste = onClipboardPaste,
            onTogglePinClipboard = onTogglePinClipboard,
            onRemoveClipboardEntry = onRemoveClipboardEntry,
            onClearUnpinnedClipboard = onClearUnpinnedClipboard,
            onAddClipboardSnippet = onAddClipboardSnippet,
            onSaveComposerToClipboard = onSaveComposerToClipboard,
            onTogglePinQuickPhrase = onTogglePinQuickPhrase,
            onToggleClipboardAutoSave = onToggleClipboardAutoSave,
            onToggleVoiceTyping = handleVoiceClick,
            onToggleVoiceLocale = onToggleVoiceLocale,
            onDownloadOfflineModel = onDownloadOfflineModel,
            onToggleShift = onToggleShift,
            onCycleMode = onCycleMode,
            onToggleEnglishBangla = onToggleEnglishBangla,
            onToggleBengaliDigits = onToggleBengaliDigits,
            onTogglePanel = onTogglePanel,
            onSelectEmojiCategory = onSelectEmojiCategory
        )
    }

    if (showThemeSheet) {
        ThemePickerSheet(
            settings = settings,
            onDismiss = { showThemeSheet = false },
            onSelectTheme = onSelectTheme,
            onSelectGradient = onSelectGradient,
            onPickPhoto = onPickBackgroundPhoto,
            onClearPhoto = onClearBackgroundPhoto,
            onChangeBackgroundDim = onChangeBackgroundDim,
            onChangeKeycapOpacity = onChangeKeycapOpacity,
            onOpenFullThemes = onOpenFullThemes
        )
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isEn: Boolean,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isFromMe) 18.dp else 4.dp,
                bottomEnd = if (message.isFromMe) 4.dp else 18.dp
            ),
            color = if (message.isFromMe) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (message.isFromMe) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = if (isEn) "Copy to clipboard" else "ক্লিপবোর্ডে কপি করুন",
                        tint = if (message.isFromMe) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(14.dp)
                            .clickable { onCopy() }
                    )
                    Text(
                        text = message.timestampLabel,
                        fontSize = 10.sp,
                        color = if (message.isFromMe) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}
