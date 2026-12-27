package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.HapticStyle
import com.example.data.InputMode
import com.example.data.KeyFeedbackType
import com.example.data.KeySoundStyle
import com.example.data.KeyboardSettings
import com.example.ui.components.ClipboardSettingsCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: KeyboardSettings,
    onUpdateAppLanguage: (AppLanguage) -> Unit,
    onUpdateDefaultMode: (InputMode) -> Unit,
    onToggleSuggestions: (Boolean) -> Unit,
    onToggleAutoCommit: (Boolean) -> Unit,
    onToggleBengaliDigits: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onUpdateHapticStyle: (HapticStyle) -> Unit = {},
    onUpdateHapticDurationMs: (Int) -> Unit = {},
    onUpdateHapticAmplitude: (Int) -> Unit = {},
    onToggleSound: (Boolean) -> Unit,
    onUpdateKeySoundStyle: (KeySoundStyle) -> Unit = {},
    onUpdateSoundVolumePercent: (Int) -> Unit = {},
    onTogglePerKeySounds: (Boolean) -> Unit = {},
    onPreviewFeedback: (KeyFeedbackType) -> Unit = {},
    onToggleDoubleSpace: (Boolean) -> Unit,
    onAddQuickPhrase: (String) -> Unit,
    onRemoveQuickPhrase: (String) -> Unit,
    onResetQuickPhrases: () -> Unit,
    onAddShortcut: (String, String) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onResetShortcuts: () -> Unit,
    onClearLearnedWords: () -> Unit,
    onToggleClipboardAutoSave: (Boolean) -> Unit = {},
    onAddClipboardSnippet: (text: String, isPinned: Boolean, label: String, isQuickReply: Boolean) -> Unit = { _, _, _, _ -> },
    onUpdateClipboardEntry: (id: String, newText: String, newLabel: String) -> Unit = { _, _, _ -> },
    onTogglePinClipboard: (String) -> Unit = {},
    onRemoveClipboardEntry: (String) -> Unit = {},
    onClearUnpinnedClipboard: () -> Unit = {},
    onCopySnippet: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lang = settings.appLanguage
    val isEn = lang == AppLanguage.EN

    var showAddPhraseDialog by remember { mutableStateOf(false) }
    var showAddShortcutDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isEn) "Keyboard Settings" else "কিবোর্ড সেটিংস",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (isEn) {
                            "Customize language, layouts, shortcuts, and typing feel"
                        } else {
                            "আপনার চ্যাট করার পছন্দমতো টাইপিং অভিজ্ঞতা সাজান"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // App Interface Language Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isEn) "App Language" else "অ্যাপের ভাষা",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { appLang ->
                                FilterChip(
                                    selected = settings.appLanguage == appLang,
                                    onClick = { onUpdateAppLanguage(appLang) },
                                    label = { Text(appLang.label) },
                                    modifier = Modifier.testTag("app_lang_chip_${appLang.id}")
                                )
                            }
                        }
                    }
                }
            }

            // Typing Preferences
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (isEn) "Typing Preferences" else "টাইপিং পছন্দ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isEn) "Default keyboard layout" else "ডিফল্ট লেখার লেআউট",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                InputMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.defaultMode == mode,
                                        onClick = { onUpdateDefaultMode(mode) },
                                        label = { Text(mode.shortLabelFor(lang)) },
                                        modifier = Modifier.testTag("mode_chip_${mode.id}")
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        PreferenceSwitchRow(
                            title = if (isEn) "Suggestion strip" else "শব্দ সাজেশন বার",
                            subtitle = if (isEn) "Show phonetic & next-word predictions" else "উপরে ফোনেটিক ও পরের শব্দের সাজেশন দেখান",
                            checked = settings.showSuggestionStrip,
                            testTag = "switch_suggestions",
                            onCheckedChange = onToggleSuggestions
                        )
                        PreferenceSwitchRow(
                            title = if (isEn) "Auto-convert phonetic" else "স্বয়ংক্রিয় বাংলা রূপান্তর",
                            subtitle = if (isEn) "Convert phonetic word on space" else "স্পেস চাপলে ফোনেটিক শব্দ বাংলায় বদলে যাবে",
                            checked = settings.autoCommitPhonetic,
                            testTag = "switch_auto_commit",
                            onCheckedChange = onToggleAutoCommit
                        )
                        PreferenceSwitchRow(
                            title = if (isEn) "Use Bengali digits (১, ২, ৩)" else "বাংলা সংখ্যা (১, ২, ৩)",
                            subtitle = if (isEn) "Show Bengali numerals in Bengali modes" else "বাংলা মোডে সংখ্যা সারিতে বাংলা অঙ্ক ব্যবহার",
                            checked = settings.useBengaliDigits,
                            testTag = "switch_bengali_digits",
                            onCheckedChange = onToggleBengaliDigits
                        )
                        PreferenceSwitchRow(
                            title = if (isEn) "Double-space period (।)" else "দ্রুত দাঁড়ি (।)",
                            subtitle = if (isEn) "Tap space twice for । or ." else "দুবার স্পেস চাপলে স্বয়ংক্রিয় দাঁড়ি বা ফুলস্টপ",
                            checked = settings.doubleSpacePeriod,
                            testTag = "switch_double_space",
                            onCheckedChange = onToggleDoubleSpace
                        )
                    }
                }
            }

            // Personal Shortcuts Manager
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEn) "Custom Shortcuts" else "পার্সোনাল শর্টকাট",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isEn) "Type 'brb' in phonetic mode to expand" else "ফোনেটিকে 'brb' লিখলে পুরো বাক্য আসবে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onResetShortcuts) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = if (isEn) "Reset shortcuts" else "রিসেট করুন"
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            settings.customShortcuts.forEach { (trigger, expansion) ->
                                InputChip(
                                    selected = false,
                                    onClick = { onRemoveShortcut(trigger) },
                                    label = { Text("$trigger → $expansion") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = if (isEn) "Remove" else "বাদ দিন",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showAddShortcutDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("add_shortcut_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isEn) "Add shortcut" else "নতুন শর্টকাট যোগ করুন")
                        }
                    }
                }
            }

            // Learned Frequent Words Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEn) "Learned Words" else "শেখা শব্দসমূহ",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isEn) {
                                        "Frequently typed words are ranked higher offline."
                                    } else {
                                        "বেশি ব্যবহৃত শব্দগুলো সাজেশনে আগে দেখাবে।"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (settings.learnedWordCounts.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearLearnedWords,
                                    modifier = Modifier.testTag("clear_learned_words_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = if (isEn) "Clear learned words" else "মুছে ফেলুন"
                                    )
                                }
                            }
                        }

                        if (settings.learnedWordCounts.isEmpty()) {
                            Text(
                                text = if (isEn) {
                                    "Start chatting to let Likhon learn your favorite words."
                                } else {
                                    "চ্যাট শুরু করলেই লিখন আপনার পছন্দের শব্দগুলো শিখে নেবে।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                settings.learnedWordCounts.entries
                                    .sortedByDescending { it.value }
                                    .take(12)
                                    .forEach { (word, count) ->
                                        AssistChip(
                                            onClick = {},
                                            label = { Text("$word ($count)") }
                                        )
                                    }
                            }
                        }
                    }
                }
            }

            // Feedback Preferences
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (isEn) "Touch & Sound" else "স্পর্শ ও শব্দ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        PreferenceSwitchRow(
                            title = if (isEn) "Haptic vibration" else "ভাইব্রেশন (হ্যাপটিক)",
                            subtitle = if (isEn) "Customizable tactile feel on key press" else "কী চাপে পছন্দের মাত্রায় কম্পন",
                            checked = settings.hapticEnabled,
                            testTag = "switch_haptic",
                            onCheckedChange = onToggleHaptic
                        )
                        if (settings.hapticEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isEn) "Vibration style" else "ভাইব্রেশন ধরন",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    HapticStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = settings.hapticStyle == style,
                                            onClick = { onUpdateHapticStyle(style) },
                                            label = { Text(style.labelFor(lang)) },
                                            modifier = Modifier.testTag("haptic_style_${style.id}")
                                        )
                                    }
                                }

                                if (settings.hapticStyle != HapticStyle.SYSTEM) {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isEn) "Duration" else "কম্পনের স্থায়িত্ব",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = "${settings.hapticDurationMs} ms",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Slider(
                                            value = settings.hapticDurationMs.toFloat(),
                                            onValueChange = { onUpdateHapticDurationMs(it.toInt()) },
                                            valueRange = 5f..60f,
                                            modifier = Modifier.testTag("slider_haptic_duration")
                                        )
                                    }
                                    Column {
                                        val strengthPct = ((settings.hapticAmplitude / 255f) * 100f).toInt()
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isEn) "Strength" else "কম্পনের তীব্রতা",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = "$strengthPct%",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Slider(
                                            value = settings.hapticAmplitude.toFloat(),
                                            onValueChange = { onUpdateHapticAmplitude(it.toInt()) },
                                            valueRange = 40f..255f,
                                            modifier = Modifier.testTag("slider_haptic_amplitude")
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        PreferenceSwitchRow(
                            title = if (isEn) "Key press sound" else "কী সাউন্ড",
                            subtitle = if (isEn) "Click sound effects while typing" else "টাইপ করার সময় পছন্দের ক্লিক শব্দ",
                            checked = settings.soundEnabled,
                            testTag = "switch_sound",
                            onCheckedChange = onToggleSound
                        )
                        if (settings.soundEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isEn) "Sound effect profile" else "সাউন্ডের ধরন",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    KeySoundStyle.entries.forEach { soundStyle ->
                                        FilterChip(
                                            selected = settings.keySoundStyle == soundStyle,
                                            onClick = { onUpdateKeySoundStyle(soundStyle) },
                                            label = { Text(soundStyle.labelFor(lang)) },
                                            modifier = Modifier.testTag("sound_style_${soundStyle.id}")
                                        )
                                    }
                                }

                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isEn) "Sound volume" else "সাউন্ড ভলিউম",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "${settings.soundVolumePercent}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = settings.soundVolumePercent.toFloat(),
                                        onValueChange = { onUpdateSoundVolumePercent(it.toInt()) },
                                        valueRange = 10f..100f,
                                        modifier = Modifier.testTag("slider_sound_volume")
                                    )
                                }

                                PreferenceSwitchRow(
                                    title = if (isEn) "Distinct special key sounds" else "আলাদা স্পেশাল কী সাউন্ড",
                                    subtitle = if (isEn) "Unique sound for Space, Backspace & Enter" else "স্পেস, ব্যাকস্পেস ও এন্টারে আলাদা শব্দ",
                                    checked = settings.perKeySounds,
                                    testTag = "switch_per_key_sounds",
                                    onCheckedChange = onTogglePerKeySounds
                                )
                            }
                        }

                        if (settings.hapticEnabled || settings.soundEnabled) {
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isEn) "Test key feel & sound" else "কম্পন ও শব্দ পরীক্ষা করুন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AssistChip(
                                        onClick = { onPreviewFeedback(KeyFeedbackType.LETTER) },
                                        label = { Text(if (isEn) "Letter" else "অক্ষর") },
                                        modifier = Modifier.testTag("preview_feedback_letter")
                                    )
                                    AssistChip(
                                        onClick = { onPreviewFeedback(KeyFeedbackType.SPACE) },
                                        label = { Text(if (isEn) "Space" else "স্পেস") },
                                        modifier = Modifier.testTag("preview_feedback_space")
                                    )
                                    AssistChip(
                                        onClick = { onPreviewFeedback(KeyFeedbackType.DELETE) },
                                        label = { Text(if (isEn) "Delete" else "ডিলিট") },
                                        modifier = Modifier.testTag("preview_feedback_delete")
                                    )
                                    AssistChip(
                                        onClick = { onPreviewFeedback(KeyFeedbackType.ENTER) },
                                        label = { Text(if (isEn) "Enter" else "এন্টার") },
                                        modifier = Modifier.testTag("preview_feedback_enter")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Clipboard & Pinned Snippets Manager
            item {
                ClipboardSettingsCard(
                    entries = settings.clipboardHistory,
                    autoSaveEnabled = settings.clipboardAutoSave,
                    isEn = isEn,
                    onToggleAutoSave = onToggleClipboardAutoSave,
                    onAddSnippet = onAddClipboardSnippet,
                    onUpdateEntry = onUpdateClipboardEntry,
                    onTogglePin = onTogglePinClipboard,
                    onRemove = onRemoveClipboardEntry,
                    onClearUnpinned = onClearUnpinnedClipboard,
                    onCopySnippet = onCopySnippet
                )
            }

            // Quick Chat Phrases
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEn) "Quick Chat Phrases" else "কুইক চ্যাট বাক্য",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isEn) "Send in one tap from the chat toolbar" else "কিবোর্ডের চ্যাট প্যানেলে এক ট্যাপেই পাঠান",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onResetQuickPhrases,
                                modifier = Modifier.testTag("reset_phrases_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = if (isEn) "Reset" else "রিসেট করুন"
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            settings.quickPhrases.forEach { phrase ->
                                InputChip(
                                    selected = false,
                                    onClick = { onRemoveQuickPhrase(phrase) },
                                    label = { Text(phrase) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = if (isEn) "Remove" else "বাদ দিন",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showAddPhraseDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("add_phrase_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isEn) "Add phrase" else "নতুন বাক্য যোগ করুন")
                        }
                    }
                }
            }

            // Typing & Gesture Guide
            item {
                Surface(
                    onClick = { showGuideDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_phonetic_guide_button")
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Typing & Gesture Guide" else "ফোনেটিক ও জেসচার গাইড",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = if (isEn) {
                                    "See phonetic examples, cursor slide & word delete"
                                } else {
                                    "যুক্তাক্ষর, কার্সর স্লাইড ও দ্রুত মোছার নিয়ম দেখুন"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Privacy Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = if (isEn) "100% On-Device & Private" else "১০০% অফলাইন ও গোপনীয়",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (isEn) {
                                    "Your learned words, shortcuts, and clipboard stay strictly on your phone."
                                } else {
                                    "আপনার শেখা শব্দ, শর্টকাট ও ক্লিপবোর্ড কেবল আপনার ফোনেই নিরাপদে থাকে।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }
    }

    if (showAddPhraseDialog) {
        var newPhrase by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPhraseDialog = false },
            title = { Text(if (isEn) "Add Quick Phrase" else "নতুন কুইক চ্যাট বাক্য") },
            text = {
                OutlinedTextField(
                    value = newPhrase,
                    onValueChange = { newPhrase = it },
                    placeholder = { Text(if (isEn) "e.g. On my way" else "যেমন: আমি পথে আছি") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_phrase_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddQuickPhrase(newPhrase)
                        showAddPhraseDialog = false
                    },
                    enabled = newPhrase.isNotBlank(),
                    modifier = Modifier.testTag("confirm_add_phrase_button")
                ) {
                    Text(if (isEn) "Add" else "যোগ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPhraseDialog = false }) {
                    Text(if (isEn) "Cancel" else "বাতিল")
                }
            }
        )
    }

    if (showAddShortcutDialog) {
        var trigger by remember { mutableStateOf("") }
        var expansion by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddShortcutDialog = false },
            title = { Text(if (isEn) "Add Custom Shortcut" else "নতুন শর্টকাট") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = trigger,
                        onValueChange = { trigger = it },
                        label = { Text(if (isEn) "Trigger (e.g. addr)" else "শর্ট কোড (যেমন: addr)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("shortcut_trigger_input")
                    )
                    OutlinedTextField(
                        value = expansion,
                        onValueChange = { expansion = it },
                        label = { Text(if (isEn) "Full text" else "সম্পূর্ণ লেখা") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth().testTag("shortcut_expansion_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddShortcut(trigger, expansion)
                        showAddShortcutDialog = false
                    },
                    enabled = trigger.isNotBlank() && expansion.isNotBlank(),
                    modifier = Modifier.testTag("confirm_add_shortcut_button")
                ) {
                    Text(if (isEn) "Save" else "সংরক্ষণ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddShortcutDialog = false }) {
                    Text(if (isEn) "Cancel" else "বাতিল")
                }
            }
        )
    }

    if (showGuideDialog) {
        val examples = listOf(
            "ami valo achi" to "আমি ভালো আছি",
            "bristi / bondhu" to "বৃষ্টি / বন্ধু",
            "kkh / ng / ^" to "ক্ষ / ং / ঁ",
            "brb (shortcut)" to "একটু পরে আসছি",
            (if (isEn) "Slide Spacebar" else "স্পেসবার স্লাইড") to (if (isEn) "Move cursor" else "কার্সর সরান"),
            (if (isEn) "Swipe ⌫ left" else "⌫ বামে সোয়াইপ") to (if (isEn) "Delete word" else "পুরো শব্দ মুছুন"),
            (if (isEn) "Tap Mic 🎙" else "মাইক চাপুন 🎙") to (if (isEn) "Voice typing" else "ভয়েস টাইপিং")
        )
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text(if (isEn) "Typing & Gesture Guide" else "ফোনেটিক ও জেসচার গাইড") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    examples.forEach { (left, right) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = left,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = right,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showGuideDialog = false }) {
                    Text(if (isEn) "Got it" else "বুঝেছি")
                }
            }
        )
    }
}
