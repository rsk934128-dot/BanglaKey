package com.example.ui.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CustomThemeSwatches
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePreset
import com.example.data.KeyboardThemes
import kotlin.math.roundToInt

/**
 * One-tap popup modal bottom sheet letting users switch between colorful solid/gradient
 * themes and pick a custom photo background right while typing in the chat tester.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
    settings: KeyboardSettings,
    onDismiss: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectGradient: (startHex: Long, endHex: Long) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onClearPhoto: () -> Unit,
    onChangeBackgroundDim: (Int) -> Unit,
    onChangeKeycapOpacity: (Int) -> Unit,
    onOpenFullThemes: () -> Unit
) {
    val lang = settings.appLanguage
    val isEn = lang == AppLanguage.EN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPhoto(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("theme_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isEn) "Quick Theme & Background" else "দ্রুত থিম ও ব্যাকগ্রাউন্ড",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenFullThemes()
                    },
                    modifier = Modifier.testTag("sheet_open_full_themes")
                ) {
                    Text(if (isEn) "More" else "আরও")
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

            // Horizontal carousel of colorful solid + gradient themes
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isEn) "Colorful Themes" else "রঙিন থিমসমূহ",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KeyboardThemes.All.forEach { preset ->
                        val selected = !settings.useCustomColors && !settings.hasCustomPhoto && preset.id == settings.activeThemeId
                        SheetThemeChip(
                            preset = preset,
                            lang = lang,
                            selected = selected,
                            onClick = {
                                if (settings.hasCustomPhoto) onClearPhoto()
                                onSelectTheme(preset.id)
                            }
                        )
                    }
                }
            }

            // Quick custom gradient swatches
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isEn) "Gradient Backgrounds" else "গ্রেডিয়েন্ট ব্যাকগ্রাউন্ড",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomThemeSwatches.gradientPairs.forEach { (startHex, endHex) ->
                        val selected = settings.useCustomColors &&
                            settings.customBoardColorHex == startHex &&
                            settings.customGradientEndHex == endHex &&
                            !settings.hasCustomPhoto
                        Box(
                            modifier = Modifier
                                .size(width = 64.dp, height = 40.dp)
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
                                    if (settings.hasCustomPhoto) onClearPhoto()
                                    onSelectGradient(startHex, endHex)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = if (isEn) "Selected gradient" else "নির্বাচিত",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Zero-permission Photo Picker background row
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
                        .testTag("sheet_pick_photo_bg")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (settings.hasCustomPhoto) {
                            if (isEn) "Change Photo" else "ছবি পরিবর্তন"
                        } else {
                            if (isEn) "Custom Photo" else "নিজের ছবি দিন"
                        }
                    )
                }
                if (settings.hasCustomPhoto) {
                    OutlinedButton(
                        onClick = onClearPhoto,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("sheet_clear_photo_bg")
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
                            text = if (isEn) "Background shade" else "ছবির ছায়া",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "${settings.customBackgroundDimPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.customBackgroundDimPercent.toFloat(),
                        onValueChange = { onChangeBackgroundDim(it.roundToInt()) },
                        valueRange = 0f..85f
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
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.keycapOpacityPercent.toFloat(),
                    onValueChange = { onChangeKeycapOpacity(it.roundToInt()) },
                    valueRange = 45f..100f
                )
            }
        }
    }
}

@Composable
private fun SheetThemeChip(
    preset: KeyboardThemePreset,
    lang: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgBrush = if (preset.boardGradientEnd != null) {
        Brush.linearGradient(listOf(Color(preset.boardBackground), Color(preset.boardGradientEnd)))
    } else {
        Brush.linearGradient(listOf(Color(preset.boardBackground), Color(preset.boardBackground)))
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .width(108.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color(preset.keyBorder),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("sheet_theme_${preset.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(preset.keyBackground))
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(preset.actionKeyBackground))
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Color(preset.previewBadgeColor),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = preset.nameFor(lang),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(preset.keyText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
