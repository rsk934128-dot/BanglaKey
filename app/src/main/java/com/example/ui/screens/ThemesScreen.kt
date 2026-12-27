package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CustomThemeSwatches
import com.example.data.KeyboardHeightPreset
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePreset
import com.example.data.KeyboardThemes
import com.example.ui.components.MiniKeyboardPreview
import kotlin.math.roundToInt

@Composable
fun ThemesScreen(
    settings: KeyboardSettings,
    onSelectTheme: (String) -> Unit,
    onSelectHeight: (KeyboardHeightPreset) -> Unit,
    onChangeCornerRadius: (Int) -> Unit,
    onUpdateCustomColors: (
        enabled: Boolean,
        accentHex: Long?,
        boardHex: Long?,
        gradientEndHex: Long?,
        clearGradientEnd: Boolean
    ) -> Unit,
    onPickBackgroundPhoto: (Uri) -> Unit = {},
    onClearBackgroundPhoto: () -> Unit = {},
    onChangeBackgroundDim: (Int) -> Unit = {},
    onChangeKeycapOpacity: (Int) -> Unit = {},
    onToggleBorders: (Boolean) -> Unit,
    onTogglePopup: (Boolean) -> Unit,
    onToggleNumberRow: (Boolean) -> Unit,
    onToggleConjunctRow: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.appLanguage
    val isEn = lang == AppLanguage.EN

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickBackgroundPhoto(uri)
        }
    }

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
                        text = if (isEn) "Themes & Style" else "কিবোর্ড থিম ও স্টাইল",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (isEn) {
                            "Changes apply live to both the tester and Android system keyboard."
                        } else {
                            "যে থিম বাছবেন, তা সাথে সাথে ফোনের সিস্টেম কিবোর্ডেও যুক্ত হবে।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live interactive preview card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEn) {
                                    "Preview: ${settings.activeTheme.nameFor(lang)}"
                                } else {
                                    "লাইভ প্রিভিউ: ${settings.activeTheme.nameFor(lang)}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (settings.activeTheme.isDark) {
                                        if (isEn) "Dark" else "ডার্ক"
                                    } else {
                                        if (isEn) "Light" else "লাইট"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        MiniKeyboardPreview(
                            theme = settings.activeTheme,
                            showBorders = settings.showKeyBorders,
                            showNumberRow = settings.showNumberRow,
                            cornerRadiusDp = settings.keyCornerRadiusDp,
                            customBackgroundPath = settings.customBackgroundPath,
                            backgroundDimPercent = settings.customBackgroundDimPercent,
                            keycapOpacityPercent = settings.keycapOpacityPercent
                        )
                    }
                }
            }

            // Custom Photo Background Card (Zero-permission Android Photo Picker)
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
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isEn) "Custom Photo Background" else "নিজের ছবির ব্যাকগ্রাউন্ড",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isEn) {
                                    "Choose any gallery photo securely without storage permissions."
                                } else {
                                    "যেকোনো ছবি কিবোর্ডের পেছনে সেট করুন (কোনো স্টোরেজ পারমিশন লাগে না)।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_photo_background_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (settings.hasCustomPhoto) {
                                        if (isEn) "Change Photo" else "ছবি বদলান"
                                    } else {
                                        if (isEn) "Pick Photo" else "গ্যালারি থেকে ছবি"
                                    }
                                )
                            }

                            if (settings.hasCustomPhoto) {
                                OutlinedButton(
                                    onClick = onClearBackgroundPhoto,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("clear_photo_background_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = if (isEn) "Remove photo" else "ছবি মুছুন",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (settings.hasCustomPhoto) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isEn) "Photo dim overlay" else "ছবির অন্ধকার ছায়া",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "${settings.customBackgroundDimPercent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = settings.customBackgroundDimPercent.toFloat(),
                                    onValueChange = { onChangeBackgroundDim(it.roundToInt()) },
                                    valueRange = 0f..85f,
                                    modifier = Modifier.testTag("slider_bg_dim")
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isEn) "Keycap opacity" else "বাটনের স্বচ্ছতা",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "${settings.keycapOpacityPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.keycapOpacityPercent.toFloat(),
                                onValueChange = { onChangeKeycapOpacity(it.roundToInt()) },
                                valueRange = 45f..100f,
                                modifier = Modifier.testTag("slider_keycap_opacity")
                            )
                        }
                    }
                }
            }

            // Custom Color & Gradient Builder Card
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
                        PreferenceSwitchRow(
                            title = if (isEn) "Custom Color & Gradient" else "নিজের পছন্দের রঙ ও গ্রেডিয়েন্ট",
                            subtitle = if (isEn) "Build your own accent, solid or gradient theme" else "পছন্দমতো অ্যাকসেন্ট, সলিড বা গ্রেডিয়েন্ট ব্যাকগ্রাউন্ড",
                            checked = settings.useCustomColors,
                            testTag = "switch_custom_colors",
                            onCheckedChange = { enabled ->
                                onUpdateCustomColors(
                                    enabled,
                                    settings.customAccentColorHex,
                                    settings.customBoardColorHex,
                                    settings.customGradientEndHex,
                                    false
                                )
                            }
                        )

                        if (settings.useCustomColors) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isEn) "Accent color" else "অ্যাকসেন্ট রঙ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ColorSwatchRow(
                                    colors = CustomThemeSwatches.accentColors,
                                    selectedColor = settings.customAccentColorHex,
                                    onSelect = { color -> onUpdateCustomColors(true, color, null, null, false) }
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isEn) "Solid background" else "এক রঙের ব্যাকগ্রাউন্ড",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ColorSwatchRow(
                                    colors = CustomThemeSwatches.boardColors,
                                    selectedColor = settings.customBoardColorHex,
                                    onSelect = { color -> onUpdateCustomColors(true, null, color, null, true) }
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isEn) "Gradient background" else "গ্রেডিয়েন্ট ব্যাকগ্রাউন্ড",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CustomThemeSwatches.gradientPairs.forEach { (startHex, endHex) ->
                                        val selected = settings.customBoardColorHex == startHex &&
                                            settings.customGradientEndHex == endHex
                                        Box(
                                            modifier = Modifier
                                                .size(width = 62.dp, height = 38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.linearGradient(listOf(Color(startHex), Color(endHex)))
                                                )
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    onUpdateCustomColors(true, null, startHex, endHex, false)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Curated Themes Grid
            item {
                Text(
                    text = if (isEn) "Curated Themes" else "পছন্দের থিম বেছে নিন",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            items(KeyboardThemes.All.chunked(2).size) { rowIdx ->
                val pair = KeyboardThemes.All.chunked(2)[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { preset ->
                        ThemePresetCard(
                            preset = preset,
                            lang = lang,
                            selected = !settings.useCustomColors && !settings.hasCustomPhoto && preset.id == settings.activeThemeId,
                            onClick = {
                                if (settings.hasCustomPhoto) onClearBackgroundPhoto()
                                onSelectTheme(preset.id)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Appearance & Shape Controls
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
                            text = if (isEn) "Shape & Layout" else "আকার ও সাজসজ্জা",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isEn) "Keyboard height" else "কিবোর্ডের উচ্চতা",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KeyboardHeightPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = settings.heightPreset == preset,
                                        onClick = { onSelectHeight(preset) },
                                        label = { Text(preset.labelFor(lang)) },
                                        modifier = Modifier.testTag("height_chip_${preset.id}")
                                    )
                                }
                            }
                        }

                        // Corner roundness slider
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isEn) "Key corner roundness" else "কী-এর কোণার গোলাকার ভাব",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${settings.keyCornerRadiusDp} dp",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.keyCornerRadiusDp.toFloat(),
                                onValueChange = { onChangeCornerRadius(it.roundToInt()) },
                                valueRange = 2f..16f,
                                steps = 13,
                                modifier = Modifier.testTag("slider_corner_radius")
                            )
                        }

                        PreferenceSwitchRow(
                            title = if (isEn) "Show key borders" else "কী বর্ডার দেখান",
                            subtitle = if (isEn) "Subtle outline around each keycap" else "প্রতিটি অক্ষরের চারপাশে হালকা সীমানা",
                            checked = settings.showKeyBorders,
                            testTag = "switch_key_borders",
                            onCheckedChange = onToggleBorders
                        )
                        PreferenceSwitchRow(
                            title = if (isEn) "Key popup preview" else "কী পপ-আপ প্রিভিউ",
                            subtitle = if (isEn) "Show enlarged letter above pressed key" else "টাইপ করার সময় বড় অক্ষর দেখান",
                            checked = settings.showKeyPopup,
                            testTag = "switch_key_popup",
                            onCheckedChange = onTogglePopup
                        )
                        PreferenceSwitchRow(
                            title = if (isEn) "Dedicated number row" else "সংখ্যা সারি (১–০)",
                            subtitle = if (isEn) "Keep digits visible above letters" else "কিবোর্ডের একদম উপরে সংখ্যা সারি রাখুন",
                            checked = settings.showNumberRow,
                            testTag = "switch_number_row",
                            onCheckedChange = onToggleNumberRow
                        )
                        PreferenceSwitchRow(
                            title = if (isEn) "Bengali conjunct helper row" else "যুক্তাক্ষর সহায়ক সারি",
                            subtitle = if (isEn) "One-tap ক্ষ, জ্ঞ, ্র, ্য in Probhat & Jatiya" else "প্রভাত ও জাতীয় মোডে এক ট্যাপে যুক্তাক্ষর",
                            checked = settings.showConjunctRow,
                            testTag = "switch_conjunct_row",
                            onCheckedChange = onToggleConjunctRow
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    colors: List<Long>,
    selectedColor: Long,
    onSelect: (Long) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        colors.forEach { hex ->
            val selected = hex == selectedColor
            val isDark = KeyboardThemes.isDarkColor(hex)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (isDark) Color.White else Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePresetCard(
    preset: KeyboardThemePreset,
    lang: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (preset.boardGradientEnd != null) {
        Brush.linearGradient(listOf(Color(preset.boardBackground), Color(preset.boardGradientEnd)))
    } else {
        Brush.linearGradient(listOf(Color(preset.boardBackground), Color(preset.boardBackground)))
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color(preset.keyBorder),
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("theme_card_${preset.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(preset.keyBackground))
                            .border(0.8.dp, Color(preset.keyBorder), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(preset.actionKeyBackground))
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "নির্বাচিত",
                        tint = Color(preset.previewBadgeColor),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = preset.nameFor(lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(preset.keyText)
                )
                Text(
                    text = preset.subtitleFor(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(preset.keyHintText)
                )
            }
        }
    }
}

@Composable
fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
