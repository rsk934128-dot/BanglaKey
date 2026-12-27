package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.ClipboardEntry
import com.example.data.ClipboardHelper
import com.example.data.ClipboardTab
import com.example.data.KeyboardThemePreset
import com.example.ui.theme.NotoSansBengaliFamily
import kotlinx.coroutines.delay

@Composable
fun ClipboardManagerPanel(
    entries: List<ClipboardEntry>,
    quickPhrases: List<String>,
    composerText: String,
    autoSaveEnabled: Boolean,
    isEn: Boolean,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    onPaste: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearUnpinned: () -> Unit,
    onAddSnippet: (text: String, isPinned: Boolean, label: String, isQuickReply: Boolean) -> Unit,
    onSaveDraft: () -> Unit,
    onTogglePinQuickPhrase: (String) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit
) {
    val lang = if (isEn) AppLanguage.EN else AppLanguage.BN
    var selectedTab by remember { mutableStateOf(ClipboardTab.ALL) }
    var showAddForm by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    val pinnedEntries = remember(entries) { entries.filter { it.isPinned } }
    val unpinnedEntries = remember(entries) { entries.filterNot { it.isPinned } }
    val replyItems = remember(entries, quickPhrases) {
        val fromClipboard = entries.filter { it.isQuickReply }
        val existingTexts = fromClipboard.map { it.text }.toSet()
        val extraPhrases = quickPhrases
            .map { it.trim() }
            .filter { it.isNotEmpty() && it !in existingTexts }
            .mapIndexed { idx, phrase ->
                val saved = entries.firstOrNull { it.text == phrase }
                ClipboardEntry(
                    id = saved?.id ?: "qp_${idx}_${phrase.hashCode()}",
                    text = phrase,
                    isPinned = saved?.isPinned == true,
                    timestampMillis = saved?.timestampMillis ?: 0L,
                    label = saved?.label ?: "",
                    isQuickReply = true
                )
            }
        (fromClipboard + extraPhrases).sortedByDescending { it.isPinned }
    }

    LaunchedEffect(confirmClear) {
        if (confirmClear) {
            delay(3000L)
            confirmClear = false
        }
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    fun matchesQuery(entry: ClipboardEntry): Boolean {
        if (normalizedQuery.isEmpty()) return true
        return entry.text.lowercase().contains(normalizedQuery) ||
            entry.label.lowercase().contains(normalizedQuery)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(238.dp)
            .testTag("kb_clipboard_manager")
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentPaste,
                contentDescription = null,
                tint = Color(theme.actionKeyBackground),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isEn) "Clipboard" else "ক্লিপবোর্ড",
                color = Color(theme.keyText),
                fontFamily = NotoSansBengaliFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            // Pinned count pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(theme.suggestionChipBg))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${pinnedEntries.size}/${entries.size}",
                    color = Color(theme.actionKeyBackground),
                    fontFamily = NotoSansBengaliFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            if (composerText.isNotBlank()) {
                Surface(
                    onClick = { onSaveDraft() },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(theme.actionKeyBackground),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("kb_clip_save_draft")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = if (isEn) "Pin draft" else "ড্রাফট পিন",
                            tint = Color(theme.actionKeyContent),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isEn) "Pin Draft" else "পিন",
                            color = Color(theme.actionKeyContent),
                            fontFamily = NotoSansBengaliFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    showSearch = !showSearch
                    if (!showSearch) searchQuery = ""
                },
                modifier = Modifier.testTag("kb_clip_search_toggle")
            ) {
                Icon(
                    imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (isEn) "Search clips" else "খুঁজুন",
                    tint = Color(if (showSearch) theme.actionKeyBackground else theme.keyHintText),
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = {
                    showAddForm = !showAddForm
                    if (showAddForm) showSearch = false
                },
                modifier = Modifier.testTag("kb_clip_add_toggle")
            ) {
                Icon(
                    imageVector = if (showAddForm) Icons.Rounded.Close else Icons.Rounded.Add,
                    contentDescription = if (isEn) "Add snippet" else "নতুন স্নিপেট",
                    tint = Color(if (showAddForm) theme.actionKeyBackground else theme.keyText),
                    modifier = Modifier.size(19.dp)
                )
            }

            if (unpinnedEntries.isNotEmpty()) {
                Surface(
                    onClick = {
                        if (confirmClear) {
                            onClearUnpinned()
                            confirmClear = false
                        } else {
                            confirmClear = true
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (confirmClear) {
                        Color(theme.actionKeyBackground)
                    } else {
                        Color.Transparent
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("kb_clip_clear_unpinned")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = if (isEn) "Clear unpinned" else "আনপিন মুছুন",
                            tint = Color(if (confirmClear) theme.actionKeyContent else theme.actionKeyBackground),
                            modifier = Modifier.size(16.dp)
                        )
                        if (confirmClear) {
                            Text(
                                text = if (isEn) "Confirm" else "নিশ্চিত?",
                                color = Color(theme.actionKeyContent),
                                fontFamily = NotoSansBengaliFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        // Inline search bar
        AnimatedVisibility(
            visible = showSearch,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(Color(theme.keyBackground))
                    .then(
                        if (showBorders) {
                            Modifier.border(0.8.dp, Color(theme.actionKeyBackground), RoundedCornerShape(cornerRadius))
                        } else Modifier
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color(theme.keyHintText),
                    modifier = Modifier.size(15.dp)
                )
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    cursorBrush = SolidColor(Color(theme.actionKeyBackground)),
                    textStyle = TextStyle(
                        color = Color(theme.keyText),
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 12.5.sp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kb_clip_search_input"),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (isEn) "Filter clips & replies..." else "ক্লিপ বা রিপ্লাই খুঁজুন...",
                                color = Color(theme.keyHintText),
                                fontFamily = NotoSansBengaliFamily,
                                fontSize = 12.sp
                            )
                        }
                        inner()
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isEn) "Clear search" else "মুছুন",
                        tint = Color(theme.keyHintText),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }
        }

        // Inline add snippet form
        AnimatedVisibility(
            visible = showAddForm,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            InlineAddSnippetRow(
                isEn = isEn,
                theme = theme,
                showBorders = showBorders,
                cornerRadius = cornerRadius,
                initialText = composerText.trim(),
                onSave = { text, label, asReply ->
                    onAddSnippet(text, true, label, asReply)
                    showAddForm = false
                }
            )
        }

        // Filter tabs row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClipboardTab.entries.forEach { tab ->
                val count = when (tab) {
                    ClipboardTab.ALL -> entries.size
                    ClipboardTab.PINNED -> pinnedEntries.size
                    ClipboardTab.RECENT -> unpinnedEntries.size
                    ClipboardTab.QUICK_REPLIES -> replyItems.size
                }
                val isSelected = selectedTab == tab
                Surface(
                    onClick = { selectedTab = tab },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(if (isSelected) theme.actionKeyBackground else theme.suggestionChipBg),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("kb_clip_tab_${tab.id}")
                ) {
                    Text(
                        text = "${tab.labelFor(lang)} ($count)",
                        color = Color(if (isSelected) theme.actionKeyContent else theme.keyText),
                        fontFamily = NotoSansBengaliFamily,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                onClick = { onToggleAutoSave(!autoSaveEnabled) },
                shape = RoundedCornerShape(12.dp),
                color = Color(if (autoSaveEnabled) theme.specialKeyBackground else theme.keyBackground),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("kb_clip_autosave_toggle")
            ) {
                Text(
                    text = if (isEn) {
                        if (autoSaveEnabled) "Auto: ON" else "Auto: OFF"
                    } else {
                        if (autoSaveEnabled) "অটো: চালু" else "অটো: বন্ধ"
                    },
                    color = Color(if (autoSaveEnabled) theme.actionKeyBackground else theme.keyHintText),
                    fontFamily = NotoSansBengaliFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }

        // Main list content
        when (selectedTab) {
            ClipboardTab.ALL -> {
                val filteredPinned = pinnedEntries.filter(::matchesQuery)
                val filteredUnpinned = unpinnedEntries.filter(::matchesQuery)
                if (filteredPinned.isEmpty() && filteredUnpinned.isEmpty()) {
                    ClipboardEmptyState(
                        icon = Icons.Rounded.ContentPaste,
                        message = if (normalizedQuery.isNotEmpty()) {
                            if (isEn) "No matching clips found." else "মিলে যাওয়া কোনো ক্লিপ নেই।"
                        } else {
                            if (isEn) "Copy text or tap + to pin quick snippets." else "কোনো লেখা কপি করুন অথবা + চেপে স্নিপেট পিন করুন।"
                        },
                        actionLabel = if (isEn) "Browse Replies" else "কুইক রিপ্লাই দেখুন",
                        theme = theme,
                        onAction = { selectedTab = ClipboardTab.QUICK_REPLIES }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        if (filteredPinned.isNotEmpty()) {
                            item(key = "header_pinned") {
                                ClipboardSectionHeader(
                                    label = if (isEn) "Pinned" else "পিন করা",
                                    isPinned = true,
                                    theme = theme
                                )
                            }
                            items(filteredPinned, key = { "p_${it.id}" }) { entry ->
                                ClipboardSnippetCard(
                                    entry = entry,
                                    isEn = isEn,
                                    theme = theme,
                                    showBorders = showBorders,
                                    cornerRadius = cornerRadius,
                                    showDelete = true,
                                    onPaste = { onPaste(entry.text) },
                                    onTogglePin = { onTogglePin(entry.id) },
                                    onRemove = { onRemove(entry.id) }
                                )
                            }
                        }
                        if (filteredUnpinned.isNotEmpty()) {
                            item(key = "header_recent") {
                                ClipboardSectionHeader(
                                    label = if (isEn) "Recent" else "সাম্প্রতিক",
                                    isPinned = false,
                                    theme = theme
                                )
                            }
                            items(filteredUnpinned, key = { "r_${it.id}" }) { entry ->
                                ClipboardSnippetCard(
                                    entry = entry,
                                    isEn = isEn,
                                    theme = theme,
                                    showBorders = showBorders,
                                    cornerRadius = cornerRadius,
                                    showDelete = true,
                                    onPaste = { onPaste(entry.text) },
                                    onTogglePin = { onTogglePin(entry.id) },
                                    onRemove = { onRemove(entry.id) }
                                )
                            }
                        }
                    }
                }
            }

            ClipboardTab.PINNED -> {
                val filtered = pinnedEntries.filter(::matchesQuery)
                if (filtered.isEmpty()) {
                    ClipboardEmptyState(
                        icon = Icons.Rounded.PushPin,
                        message = if (isEn) "No pinned snippets yet. Tap the pin icon on any clip or reply." else "এখনো কোনো পিন করা লেখা নেই। যেকোনো ক্লিপে পিন চাপুন।",
                        actionLabel = if (isEn) "Add Snippet" else "নতুন স্নিপেট",
                        theme = theme,
                        onAction = { showAddForm = true }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        items(filtered, key = { it.id }) { entry ->
                            ClipboardSnippetCard(
                                entry = entry,
                                isEn = isEn,
                                theme = theme,
                                showBorders = showBorders,
                                cornerRadius = cornerRadius,
                                showDelete = true,
                                onPaste = { onPaste(entry.text) },
                                onTogglePin = { onTogglePin(entry.id) },
                                onRemove = { onRemove(entry.id) }
                            )
                        }
                    }
                }
            }

            ClipboardTab.RECENT -> {
                val filtered = unpinnedEntries.filter(::matchesQuery)
                if (filtered.isEmpty()) {
                    ClipboardEmptyState(
                        icon = Icons.Rounded.History,
                        message = if (isEn) "Copied text appears here automatically." else "কপি করা লেখাগুলো স্বয়ংক্রিয়ভাবে এখানে থাকবে।",
                        actionLabel = if (isEn) "View Pinned" else "পিন করা দেখুন",
                        theme = theme,
                        onAction = { selectedTab = ClipboardTab.PINNED }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        items(filtered, key = { it.id }) { entry ->
                            ClipboardSnippetCard(
                                entry = entry,
                                isEn = isEn,
                                theme = theme,
                                showBorders = showBorders,
                                cornerRadius = cornerRadius,
                                showDelete = true,
                                onPaste = { onPaste(entry.text) },
                                onTogglePin = { onTogglePin(entry.id) },
                                onRemove = { onRemove(entry.id) }
                            )
                        }
                    }
                }
            }

            ClipboardTab.QUICK_REPLIES -> {
                val filtered = replyItems.filter(::matchesQuery)
                if (filtered.isEmpty()) {
                    ClipboardEmptyState(
                        icon = Icons.Rounded.Forum,
                        message = if (isEn) "Save your favorite quick replies for one-tap chat." else "পছন্দের কুইক রিপ্লাই সেভ করে এক ট্যাপেই ব্যবহার করুন।",
                        actionLabel = if (isEn) "Add Reply" else "রিপ্লাই যোগ করুন",
                        theme = theme,
                        onAction = { showAddForm = true }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        items(filtered, key = { it.id }) { entry ->
                            val isSavedInClipboard = entries.any { it.id == entry.id }
                            ClipboardSnippetCard(
                                entry = entry,
                                isEn = isEn,
                                theme = theme,
                                showBorders = showBorders,
                                cornerRadius = cornerRadius,
                                showDelete = isSavedInClipboard,
                                onPaste = { onPaste(entry.text) },
                                onTogglePin = {
                                    if (isSavedInClipboard) onTogglePin(entry.id)
                                    else onTogglePinQuickPhrase(entry.text)
                                },
                                onRemove = { onRemove(entry.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineAddSnippetRow(
    isEn: Boolean,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    initialText: String,
    onSave: (text: String, label: String, asReply: Boolean) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var label by remember { mutableStateOf("") }
    var asQuickReply by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(theme.stripBackground))
            .then(
                if (showBorders) {
                    Modifier.border(0.8.dp, Color(theme.actionKeyBackground), RoundedCornerShape(cornerRadius))
                } else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            maxLines = 2,
            cursorBrush = SolidColor(Color(theme.actionKeyBackground)),
            textStyle = TextStyle(
                color = Color(theme.keyText),
                fontFamily = NotoSansBengaliFamily,
                fontSize = 12.5.sp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(theme.keyBackground))
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("kb_clip_new_text"),
            decorationBox = { inner ->
                if (text.isEmpty()) {
                    Text(
                        text = if (isEn) "Write a snippet or reply to pin..." else "পিন করার মতো লেখা বা উত্তর লিখুন...",
                        color = Color(theme.keyHintText),
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 12.sp
                    )
                }
                inner()
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BasicTextField(
                value = label,
                onValueChange = { label = it.take(20) },
                singleLine = true,
                cursorBrush = SolidColor(Color(theme.actionKeyBackground)),
                textStyle = TextStyle(
                    color = Color(theme.keyText),
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 11.5.sp
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(theme.keyBackground))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("kb_clip_new_label"),
                decorationBox = { inner ->
                    if (label.isEmpty()) {
                        Text(
                            text = if (isEn) "Label (optional)" else "ট্যাগ (ঐচ্ছিক)",
                            color = Color(theme.keyHintText),
                            fontFamily = NotoSansBengaliFamily,
                            fontSize = 11.sp
                        )
                    }
                    inner()
                }
            )
            Surface(
                onClick = { asQuickReply = !asQuickReply },
                shape = RoundedCornerShape(10.dp),
                color = Color(if (asQuickReply) theme.suggestionChipBg else theme.keyBackground),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = if (isEn) "Reply" else "রিপ্লাই",
                    color = Color(if (asQuickReply) theme.actionKeyBackground else theme.keyHintText),
                    fontFamily = NotoSansBengaliFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Surface(
                onClick = {
                    if (text.isNotBlank()) onSave(text, label, asQuickReply)
                },
                shape = RoundedCornerShape(10.dp),
                color = Color(if (text.isNotBlank()) theme.actionKeyBackground else theme.specialKeyBackground),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("kb_clip_save_new")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = if (isEn) "Save" else "সংরক্ষণ",
                        tint = Color(if (text.isNotBlank()) theme.actionKeyContent else theme.keyHintText),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isEn) "Pin" else "পিন",
                        color = Color(if (text.isNotBlank()) theme.actionKeyContent else theme.keyHintText),
                        fontFamily = NotoSansBengaliFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ClipboardSectionHeader(
    label: String,
    isPinned: Boolean,
    theme: KeyboardThemePreset
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Rounded.History,
            contentDescription = null,
            tint = Color(if (isPinned) theme.actionKeyBackground else theme.keyHintText),
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = label,
            color = Color(if (isPinned) theme.actionKeyBackground else theme.keyHintText),
            fontFamily = NotoSansBengaliFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp
        )
    }
}

@Composable
private fun ClipboardSnippetCard(
    entry: ClipboardEntry,
    isEn: Boolean,
    theme: KeyboardThemePreset,
    showBorders: Boolean,
    cornerRadius: Dp,
    showDelete: Boolean,
    onPaste: () -> Unit,
    onTogglePin: () -> Unit,
    onRemove: () -> Unit
) {
    val timeText = if (entry.timestampMillis > 0L) {
        ClipboardHelper.formatRelativeTime(entry.timestampMillis, isEn = isEn)
    } else ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(theme.keyBackground))
            .then(
                if (entry.isPinned) {
                    Modifier.border(1.2.dp, Color(theme.actionKeyBackground), RoundedCornerShape(cornerRadius))
                } else if (showBorders) {
                    Modifier.border(0.8.dp, Color(theme.keyBorder), RoundedCornerShape(cornerRadius))
                } else Modifier
            )
            .clickable { onPaste() }
            .padding(start = 10.dp, end = 0.dp, top = 4.dp, bottom = 4.dp)
            .testTag("kb_clip_item_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (entry.label.isNotBlank() || timeText.isNotBlank() || entry.isQuickReply) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (entry.label.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(theme.suggestionChipBg))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = entry.label,
                                color = Color(theme.actionKeyBackground),
                                fontFamily = NotoSansBengaliFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                maxLines = 1
                            )
                        }
                    } else if (entry.isQuickReply) {
                        Text(
                            text = if (isEn) "Reply" else "রিপ্লাই",
                            color = Color(theme.actionKeyBackground),
                            fontFamily = NotoSansBengaliFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.5.sp
                        )
                    }
                    if (timeText.isNotBlank()) {
                        Text(
                            text = timeText,
                            color = Color(theme.keyHintText),
                            fontFamily = NotoSansBengaliFamily,
                            fontSize = 9.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = entry.text,
                color = Color(theme.keyText),
                fontFamily = NotoSansBengaliFamily,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onTogglePin) {
            Icon(
                imageVector = if (entry.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (isEn) {
                    if (entry.isPinned) "Unpin clip" else "Pin clip"
                } else {
                    if (entry.isPinned) "আনপিন করুন" else "পিন করুন"
                },
                tint = Color(if (entry.isPinned) theme.actionKeyBackground else theme.keyHintText),
                modifier = Modifier.size(18.dp)
            )
        }
        if (showDelete) {
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = if (isEn) "Delete clip" else "মুছে ফেলুন",
                    tint = Color(theme.keyHintText),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ClipboardEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
    actionLabel: String,
    theme: KeyboardThemePreset,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(theme.suggestionChipBg)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(theme.actionKeyBackground),
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = message,
            color = Color(theme.keyHintText),
            fontFamily = NotoSansBengaliFamily,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        Surface(
            onClick = onAction,
            shape = RoundedCornerShape(12.dp),
            color = Color(theme.actionKeyBackground),
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Text(
                text = actionLabel,
                color = Color(theme.actionKeyContent),
                fontFamily = NotoSansBengaliFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}
