package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.ui.ImeStatus

@Composable
fun HomeScreen(
    appLanguage: AppLanguage,
    imeStatus: ImeStatus,
    activeThemeName: String,
    onToggleLanguage: () -> Unit,
    onOpenImeSettings: () -> Unit,
    onPickInputMethod: () -> Unit,
    onOpenChatTest: () -> Unit,
    onOpenThemes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = appLanguage == AppLanguage.EN
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner_1798391411794)
    } else {
        null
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner Card with quick BN/EN UI toggle chip
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_hero_banner_1798391411794,
                            contentDescription = stringResource(R.string.cd_hero_banner),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0f to Color(0xF5FAF7F2),
                                        0.62f to Color(0xDCFAF7F2),
                                        1f to Color(0x20FAF7F2)
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color(0xFF006B5E).copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = if (isEn) "Smart Bengali Typing" else "সহজ ও সুন্দর বাংলা টাইপিং",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF00574C),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    onClick = onToggleLanguage,
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color(0xFFFFFFFF).copy(alpha = 0.92f),
                                    modifier = Modifier.testTag("home_lang_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Language,
                                            contentDescription = null,
                                            tint = Color(0xFF006B5E),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isEn) "বাংলা" else "EN",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFF14211E)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(0.76f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isEn) "Likhon Keyboard" else "লিখন কিবোর্ড",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color(0xFF14211E)
                                )
                                Text(
                                    text = if (isEn) {
                                        "Phonetic, Probhat, Jatiya, voice typing & clipboard in one keyboard"
                                    } else {
                                        "ফোনেটিক, প্রভাত, জাতীয়, ভয়েস টাইপিং ও ক্লিপবোর্ড — সব একসাথে"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF334742)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenChatTest,
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(vertical = 15.dp, horizontal = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_try_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isEn) "Try Live Bengali Chat" else "এখনই বাংলায় চ্যাট করে দেখুন",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 2-Step Activation Card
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Keyboard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isEn) "Activate System Keyboard" else "ফোনে কিবোর্ড চালু করুন",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (isEn) "2 quick steps to use in WhatsApp & any app" else "মাত্র ২ ধাপে WhatsApp ও সব অ্যাপে ব্যবহার করুন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        SetupStepRow(
                            stepNumber = if (isEn) "1" else "১",
                            title = if (isEn) "Enable Likhon in Settings" else "সেটিংস থেকে লিখন চালু করুন",
                            subtitle = if (imeStatus.isEnabled) {
                                if (isEn) "Enabled ✓" else "চালু আছে ✓"
                            } else {
                                if (isEn) "Turn on in keyboard list" else "কিবোর্ড তালিকায় সক্রিয় করুন"
                            },
                            done = imeStatus.isEnabled,
                            actionLabel = if (imeStatus.isEnabled) {
                                if (isEn) "Done" else "সম্পন্ন"
                            } else {
                                if (isEn) "Enable" else "চালু করুন"
                            },
                            icon = Icons.Rounded.Settings,
                            testTag = "setup_enable_ime_button",
                            onClick = onOpenImeSettings
                        )

                        SetupStepRow(
                            stepNumber = if (isEn) "2" else "২",
                            title = if (isEn) "Select Likhon Keyboard" else "লিখন কিবোর্ড নির্বাচন করুন",
                            subtitle = if (imeStatus.isSelected) {
                                if (isEn) "Active default keyboard ✓" else "ডিফল্ট কিবোর্ড হিসেবে সক্রিয় ✓"
                            } else {
                                if (isEn) "Choose as your active IME" else "টাইপিংয়ের জন্য বেছে নিন"
                            },
                            done = imeStatus.isSelected,
                            actionLabel = if (imeStatus.isSelected) {
                                if (isEn) "Active" else "নির্বাচিত"
                            } else {
                                if (isEn) "Select" else "বাছুন"
                            },
                            icon = Icons.Rounded.Keyboard,
                            testTag = "setup_select_ime_button",
                            onClick = onPickInputMethod
                        )
                    }
                }
            }

            item {
                Text(
                    text = if (isEn) "What's inside" else "কী কী থাকছে",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureTile(
                        icon = Icons.Rounded.Translate,
                        title = if (isEn) "3 Bengali Layouts" else "৩টি বাংলা লেআউট",
                        subtitle = if (isEn) "Phonetic, Probhat & Jatiya" else "ফোনেটিক, প্রভাত ও জাতীয়",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenChatTest
                    )
                    FeatureTile(
                        icon = Icons.Rounded.Mic,
                        title = if (isEn) "Voice Typing" else "ভয়েস টাইপিং",
                        subtitle = if (isEn) "Speak Bengali or English" else "কথা বললেই বাংলা লেখা",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenChatTest
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureTile(
                        icon = Icons.Rounded.ContentPaste,
                        title = if (isEn) "Pinned Clipboard" else "ক্লিপবোর্ড ও পিন",
                        subtitle = if (isEn) "Keep frequent texts handy" else "প্রয়োজনীয় লেখা পিন করে রাখুন",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenChatTest
                    )
                    FeatureTile(
                        icon = Icons.Rounded.Palette,
                        title = if (isEn) "Custom Themes" else "কাস্টম থিম",
                        subtitle = activeThemeName,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenThemes
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }
    }
}

@Composable
private fun SetupStepRow(
    stepNumber: String,
    title: String,
    subtitle: String,
    done: Boolean,
    actionLabel: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (done) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (done) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onClick,
                colors = if (done) {
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    ButtonDefaults.filledTonalButtonColors()
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag(testTag)
            ) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun FeatureTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}
