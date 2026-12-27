package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClipboardEntry
import com.example.data.ClipboardHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClipboardSettingsCard(
    entries: List<ClipboardEntry>,
    autoSaveEnabled: Boolean,
    isEn: Boolean,
    onToggleAutoSave: (Boolean) -> Unit,
    onAddSnippet: (text: String, isPinned: Boolean, label: String, isQuickReply: Boolean) -> Unit,
    onUpdateEntry: (id: String, newText: String, newLabel: String) -> Unit,
    onTogglePin: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearUnpinned: () -> Unit,
    onCopySnippet: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPinnedOnly by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<ClipboardEntry?>(null) }

    val pinnedCount = remember(entries) { entries.count { it.isPinned } }
    val unpinnedCount = entries.size - pinnedCount
    val visibleEntries = remember(entries, showPinnedOnly) {
        if (showPinnedOnly) entries.filter { it.isPinned } else entries
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_clipboard_card")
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
                        text = if (isEn) "Clipboard & Pinned Snippets" else "ক্লিপবোর্ড ও পিন করা স্নিপেট",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isEn) {
                            "$pinnedCount pinned • ${entries.size} saved on device"
                        } else {
                            "$pinnedCount টি পিন • মোট ${entries.size} টি সংরক্ষিত"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (unpinnedCount > 0) {
                    IconButton(
                        onClick = onClearUnpinned,
                        modifier = Modifier.testTag("settings_clear_unpinned_clips")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = if (isEn) "Clear unpinned clips" else "আনপিন ক্লিপ মুছুন"
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = if (isEn) "Auto-save copied text" else "কপি করা লেখা অটো-সেভ",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (isEn) "Keep recent clips ready in the keyboard" else "কিবোর্ডে সাম্প্রতিক কপি করা লেখা জমা রাখুন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoSaveEnabled,
                    onCheckedChange = onToggleAutoSave,
                    modifier = Modifier.testTag("switch_clipboard_autosave")
                )
            }

            HorizontalDivider()

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = !showPinnedOnly,
                    onClick = { showPinnedOnly = false },
                    label = { Text(if (isEn) "All (${entries.size})" else "সব (${entries.size})") }
                )
                FilterChip(
                    selected = showPinnedOnly,
                    onClick = { showPinnedOnly = true },
                    label = { Text(if (isEn) "Pinned ($pinnedCount)" else "পিন করা ($pinnedCount)") }
                )
            }

            if (visibleEntries.isEmpty()) {
                Text(
                    text = if (showPinnedOnly) {
                        if (isEn) "No pinned snippets yet." else "এখনো কোনো পিন করা স্নিপেট নেই।"
                    } else {
                        if (isEn) "No clipboard entries yet. Add a snippet or copy text." else "কোনো ক্লিপবোর্ড লেখা নেই। নতুন স্নিপেট যোগ করুন বা কিছু কপি করুন।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleEntries.take(8).forEach { entry ->
                        val timeText = ClipboardHelper.formatRelativeTime(entry.timestampMillis, isEn = isEn)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = if (entry.isPinned) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCopySnippet(entry.text) }
                                    .padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (entry.label.isNotBlank()) {
                                            Text(
                                                text = entry.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (entry.isQuickReply) {
                                            Text(
                                                text = if (isEn) "Quick Reply" else "কুইক রিপ্লাই",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Text(
                                            text = timeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = entry.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onCopySnippet(entry.text) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = if (isEn) "Copy" else "কপি করুন",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { editingEntry = entry }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = if (isEn) "Edit snippet" else "সম্পাদনা",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onTogglePin(entry.id) }) {
                                    Icon(
                                        imageVector = if (entry.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = if (isEn) {
                                            if (entry.isPinned) "Unpin" else "Pin"
                                        } else {
                                            if (entry.isPinned) "আনপিন" else "পিন"
                                        },
                                        tint = if (entry.isPinned) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onRemove(entry.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = if (isEn) "Delete" else "মুছুন",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (visibleEntries.size > 8) {
                        Text(
                            text = if (isEn) {
                                "+ ${visibleEntries.size - 8} more available in the keyboard clipboard panel"
                            } else {
                                "আরও ${visibleEntries.size - 8} টি কিবোর্ডের ক্লিপবোর্ড প্যানেলে দেখুন"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_clipboard_snippet_button")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isEn) "Add pinned snippet" else "নতুন স্নিপেট যোগ করুন")
            }
        }
    }

    if (showAddDialog) {
        SnippetEditorDialog(
            title = if (isEn) "Add Pinned Snippet" else "নতুন স্নিপেট যোগ করুন",
            initialText = "",
            initialLabel = "",
            showOptions = true,
            isEn = isEn,
            onDismiss = { showAddDialog = false },
            onSave = { text, label, pinned, quickReply ->
                onAddSnippet(text, pinned, label, quickReply)
                showAddDialog = false
            }
        )
    }

    editingEntry?.let { entry ->
        SnippetEditorDialog(
            title = if (isEn) "Edit Snippet" else "স্নিপেট সম্পাদনা",
            initialText = entry.text,
            initialLabel = entry.label,
            showOptions = false,
            isEn = isEn,
            onDismiss = { editingEntry = null },
            onSave = { text, label, _, _ ->
                onUpdateEntry(entry.id, text, label)
                editingEntry = null
            }
        )
    }
}

@Composable
private fun SnippetEditorDialog(
    title: String,
    initialText: String,
    initialLabel: String,
    showOptions: Boolean,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (text: String, label: String, pinned: Boolean, quickReply: Boolean) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var label by remember { mutableStateOf(initialLabel) }
    var isPinned by remember { mutableStateOf(true) }
    var isQuickReply by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(24) },
                    label = { Text(if (isEn) "Short label (optional)" else "ছোট ট্যাগ (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("snippet_label_input")
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(if (isEn) "Text snippet or quick reply" else "স্নিপেট বা কুইক রিপ্লাই") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("snippet_text_input")
                )
                if (showOptions) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.clickable { isPinned = !isPinned }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = isPinned, onCheckedChange = { isPinned = it })
                                Text(if (isEn) "Pin to top" else "উপরে পিন করুন")
                            }
                        }
                        Box(
                            modifier = Modifier.clickable { isQuickReply = !isQuickReply }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = isQuickReply, onCheckedChange = { isQuickReply = it })
                                Text(if (isEn) "Quick reply" else "কুইক রিপ্লাই")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text, label, isPinned, isQuickReply) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("confirm_save_snippet_button")
            ) {
                Text(if (isEn) "Save" else "সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "বাতিল")
            }
        }
    )
}
