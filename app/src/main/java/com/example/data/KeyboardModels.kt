package com.example.data

enum class AppLanguage(val id: String, val label: String) {
    BN("bn", "বাংলা"),
    EN("en", "English");

    fun toggle(): AppLanguage = if (this == BN) EN else BN

    companion object {
        fun fromId(id: String?): AppLanguage = entries.firstOrNull { it.id == id } ?: BN
    }
}

enum class InputMode(
    val id: String,
    val shortLabelBn: String,
    val shortLabelEn: String,
    val fullLabelBn: String,
    val fullLabelEn: String
) {
    PHONETIC("phonetic", "ফোনেটিক", "Phonetic", "বাংলা (ফোনেটিক)", "Bangla (Phonetic)"),
    PROBHAT("probhat", "প্রভাত", "Probhat", "বাংলা (প্রভাত)", "Bangla (Probhat)"),
    JATIYA("jatiya", "জাতীয়", "Jatiya", "বাংলা (জাতীয়)", "Bangla (Jatiya)"),
    ENGLISH("english", "EN", "EN", "English (US)", "English (US)");

    val shortLabel: String get() = shortLabelBn
    val isDirectBangla: Boolean get() = this == PROBHAT || this == JATIYA

    fun shortLabelFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) shortLabelEn else shortLabelBn
    fun fullLabelFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) fullLabelEn else fullLabelBn

    fun next(): InputMode = when (this) {
        PHONETIC -> PROBHAT
        PROBHAT -> JATIYA
        JATIYA -> ENGLISH
        ENGLISH -> PHONETIC
    }

    companion object {
        fun fromId(id: String?): InputMode = when (id?.lowercase()) {
            "probhat", "bangla", "direct" -> PROBHAT
            "jatiya", "national" -> JATIYA
            "english", "en" -> ENGLISH
            else -> PHONETIC
        }
    }
}

enum class KeyboardPanel {
    LETTERS,
    NUMPAD,
    SYMBOLS,
    SYMBOLS_MORE,
    EMOJI,
    QUICK_CHAT,
    CLIPBOARD,
    VOICE
}

enum class KeyFeedbackType {
    LETTER,
    SPACE,
    DELETE,
    ENTER,
    SPECIAL
}

enum class HapticStyle(
    val id: String,
    val labelBn: String,
    val labelEn: String
) {
    SYSTEM("system", "সিস্টেম", "System"),
    LIGHT("light", "হালকা", "Light"),
    CRISP("crisp", "তীক্ষ্ণ", "Crisp"),
    STRONG("strong", "শক্ত", "Strong");

    fun labelFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn

    companion object {
        fun fromId(id: String?): HapticStyle = entries.firstOrNull { it.id == id } ?: CRISP
    }
}

enum class KeySoundStyle(
    val id: String,
    val labelBn: String,
    val labelEn: String
) {
    CLASSIC("classic", "ক্লাসিক", "Classic"),
    SOFT("soft", "কোমল", "Soft"),
    MECHANICAL("mechanical", "মেকানিক্যাল", "Mechanical"),
    LIGHT_TAP("tap", "হালকা ট্যাপ", "Light Tap");

    fun labelFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn

    companion object {
        fun fromId(id: String?): KeySoundStyle = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class KeyboardHeightPreset(
    val id: String,
    val labelBn: String,
    val labelEn: String,
    val keyHeightDp: Int
) {
    COMPACT("compact", "ছোট", "Compact", 42),
    MEDIUM("medium", "মাঝারি", "Medium", 48),
    TALL("tall", "বড়", "Tall", 54);

    val label: String get() = labelBn
    fun labelFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn

    companion object {
        fun fromId(id: String?): KeyboardHeightPreset = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class ClipboardTab(
    val id: String,
    val labelBn: String,
    val labelEn: String
) {
    ALL("all", "সব", "All"),
    PINNED("pinned", "পিন", "Pinned"),
    RECENT("recent", "সাম্প্রতিক", "Recent"),
    QUICK_REPLIES("replies", "রিপ্লাই", "Replies");

    fun labelFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelBn
}

data class ClipboardEntry(
    val id: String,
    val text: String,
    val isPinned: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
    val label: String = "",
    val isQuickReply: Boolean = false
)

object ClipboardHelper {
    fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis(), isEn: Boolean): String {
        val diffSec = ((nowMillis - timestampMillis).coerceAtLeast(0L)) / 1000L
        val raw = when {
            diffSec < 60L -> return if (isEn) "Now" else "এইমাত্র"
            diffSec < 3600L -> {
                val mins = diffSec / 60L
                if (isEn) "${mins}m" else "${mins}মি আগে"
            }
            diffSec < 86400L -> {
                val hrs = diffSec / 3600L
                if (isEn) "${hrs}h" else "${hrs}ঘ আগে"
            }
            else -> {
                val days = diffSec / 86400L
                if (isEn) "${days}d" else "${days}দিন আগে"
            }
        }
        return if (isEn) raw else toBengaliDigits(raw)
    }

    private fun toBengaliDigits(input: String): String =
        input.map { ch -> if (ch in '0'..'9') ('০'.code + (ch - '0')).toChar() else ch }.joinToString("")
}

data class KeyboardThemePreset(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val subtitleBn: String,
    val subtitleEn: String,
    val isDark: Boolean,
    val boardBackground: Long,
    val stripBackground: Long,
    val keyBackground: Long,
    val keyPressed: Long,
    val specialKeyBackground: Long,
    val actionKeyBackground: Long,
    val actionKeyContent: Long,
    val keyText: Long,
    val keyHintText: Long,
    val keyBorder: Long,
    val suggestionChipBg: Long,
    val previewBadgeColor: Long,
    val boardGradientEnd: Long? = null
) {
    fun nameFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) nameEn else nameBn
    fun subtitleFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) subtitleEn else subtitleBn
}

object CustomThemeSwatches {
    val accentColors: List<Long> = listOf(
        0xFF006B5E, // Bengal Emerald
        0xFFC84B31, // Polash Terracotta
        0xFF2563EB, // River Blue
        0xFF7C3AED, // Jamdani Violet
        0xFFD97706, // Marigold Amber
        0xFFDB2777, // Lotus Rose
        0xFF0F766E, // Deep Teal
        0xFF1E293B  // Ink Slate
    )

    val boardColors: List<Long> = listOf(
        0xFFEDEAE3, // Warm Ivory
        0xFFE4ECF2, // Mist Blue
        0xFFF5E6E1, // Soft Clay
        0xFFEAE8F1, // Kodom Mist
        0xFF101917, // Midnight Jade
        0xFF131B29, // Monsoon Dark
        0xFF1F1616, // Warm Espresso
        0xFF0A0A0D  // OLED Black
    )

    val gradientPairs: List<Pair<Long, Long>> = listOf(
        0xFFFF7E5F to 0xFFFEB47B, // Sunset
        0xFF0B4F6C to 0xFF01BAEF, // Ocean
        0xFF0F2027 to 0xFF2C5364, // Deep Aurora
        0xFF6A11CB to 0xFF2575FC, // Royal Pulse
        0xFFDA22FF to 0xFF9733EE, // Berry Neon
        0xFF134E5E to 0xFF71B280  // Bengal Emerald
    )
}

object KeyboardThemes {
    val All: List<KeyboardThemePreset> = listOf(
        KeyboardThemePreset(
            id = "ivory_emerald",
            nameBn = "নবীন সাদা",
            nameEn = "Fresh Ivory",
            subtitleBn = "পরিচ্ছন্ন কাগজ ও পান্না",
            subtitleEn = "Warm paper & emerald",
            isDark = false,
            boardBackground = 0xFFEDEAE3,
            stripBackground = 0xFFF7F4EE,
            keyBackground = 0xFFFFFFFF,
            keyPressed = 0xFFD9EAE4,
            specialKeyBackground = 0xFFDDE3DF,
            actionKeyBackground = 0xFF006B5E,
            actionKeyContent = 0xFFFFFFFF,
            keyText = 0xFF162420,
            keyHintText = 0xFF5D706A,
            keyBorder = 0xFFD2CEC5,
            suggestionChipBg = 0xFFE3EFEA,
            previewBadgeColor = 0xFF006B5E
        ),
        KeyboardThemePreset(
            id = "midnight_jade",
            nameBn = "রাত্রি কালো",
            nameEn = "Midnight Jade",
            subtitleBn = "ডার্ক মোড ও উজ্জ্বল জেড",
            subtitleEn = "OLED dark & luminous jade",
            isDark = true,
            boardBackground = 0xFF101917,
            stripBackground = 0xFF162320,
            keyBackground = 0xFF21312D,
            keyPressed = 0xFF2E4942,
            specialKeyBackground = 0xFF182522,
            actionKeyBackground = 0xFF3FD0B6,
            actionKeyContent = 0xFF08241F,
            keyText = 0xFFF1F7F5,
            keyHintText = 0xFF91AEA7,
            keyBorder = 0xFF2E423D,
            suggestionChipBg = 0xFF1D3530,
            previewBadgeColor = 0xFF3FD0B6
        ),
        KeyboardThemePreset(
            id = "polash_coral",
            nameBn = "পলাশ লাল",
            nameEn = "Polash Coral",
            subtitleBn = "উষ্ণ পলাশ ও টেরাকোটা",
            subtitleEn = "Soft clay & terracotta",
            isDark = false,
            boardBackground = 0xFFF5E6E1,
            stripBackground = 0xFFFDF3F0,
            keyBackground = 0xFFFFFCFA,
            keyPressed = 0xFFF6D2C7,
            specialKeyBackground = 0xFFEBD0C7,
            actionKeyBackground = 0xFFC84B31,
            actionKeyContent = 0xFFFFFFFF,
            keyText = 0xFF311B16,
            keyHintText = 0xFF8C5B50,
            keyBorder = 0xFFE2C6BC,
            suggestionChipBg = 0xFFF8DFD7,
            previewBadgeColor = 0xFFC84B31
        ),
        KeyboardThemePreset(
            id = "monsoon_indigo",
            nameBn = "মেঘলা নীল",
            nameEn = "Monsoon Indigo",
            subtitleBn = "বর্ষার নীল ও শান্ত স্লেট",
            subtitleEn = "Deep slate & rain sky",
            isDark = true,
            boardBackground = 0xFF131B29,
            stripBackground = 0xFF1A2538,
            keyBackground = 0xFF24334C,
            keyPressed = 0xFF34496B,
            specialKeyBackground = 0xFF1B273A,
            actionKeyBackground = 0xFF5FA8FF,
            actionKeyContent = 0xFF091B34,
            keyText = 0xFFF0F5FF,
            keyHintText = 0xFF94A8C7,
            keyBorder = 0xFF334766,
            suggestionChipBg = 0xFF223654,
            previewBadgeColor = 0xFF5FA8FF
        ),
        KeyboardThemePreset(
            id = "bengal_forest",
            nameBn = "সবুজ বাংলা",
            nameEn = "Bengal Forest",
            subtitleBn = "গাঢ় অরণ্য ও সোনালি আভা",
            subtitleEn = "Forest green & warm gold",
            isDark = true,
            boardBackground = 0xFF0E2119,
            stripBackground = 0xFF132C21,
            keyBackground = 0xFF1B3C2E,
            keyPressed = 0xFF295642,
            specialKeyBackground = 0xFF142E23,
            actionKeyBackground = 0xFFE8B44A,
            actionKeyContent = 0xFF241900,
            keyText = 0xFFF4F8F2,
            keyHintText = 0xFFA2BBA9,
            keyBorder = 0xFF29503E,
            suggestionChipBg = 0xFF234736,
            previewBadgeColor = 0xFFE8B44A
        ),
        KeyboardThemePreset(
            id = "kodom_mist",
            nameBn = "কদম ধূসর",
            nameEn = "Kodom Mist",
            subtitleBn = "কোমল ল্যাভেন্ডার ও প্লাম",
            subtitleEn = "Lavender mist & plum",
            isDark = false,
            boardBackground = 0xFFEAE8F1,
            stripBackground = 0xFFF5F4FA,
            keyBackground = 0xFFFFFFFF,
            keyPressed = 0xFFDFD8F0,
            specialKeyBackground = 0xFFD9D4E6,
            actionKeyBackground = 0xFF5C4B99,
            actionKeyContent = 0xFFFFFFFF,
            keyText = 0xFF211C33,
            keyHintText = 0xFF6B6385,
            keyBorder = 0xFFD0CADC,
            suggestionChipBg = 0xFFE3DDF2,
            previewBadgeColor = 0xFF5C4B99
        ),
        KeyboardThemePreset(
            id = "sunset_padma",
            nameBn = "সূর্যাস্ত পদ্মা",
            nameEn = "Sunset Padma",
            subtitleBn = "রঙিন গোধূলি গ্রেডিয়েন্ট",
            subtitleEn = "Coral to saffron gradient",
            isDark = false,
            boardBackground = 0xFFFF8F6B,
            boardGradientEnd = 0xFFFFC978,
            stripBackground = 0xFFFFEFE6,
            keyBackground = 0xFFFFFBF8,
            keyPressed = 0xFFFFD8C4,
            specialKeyBackground = 0xFFFAD8C4,
            actionKeyBackground = 0xFFC23B22,
            actionKeyContent = 0xFFFFFFFF,
            keyText = 0xFF2E140E,
            keyHintText = 0xFF7D4334,
            keyBorder = 0xFFF0C2A8,
            suggestionChipBg = 0xFFFFE1D1,
            previewBadgeColor = 0xFFC23B22
        ),
        KeyboardThemePreset(
            id = "ocean_wave",
            nameBn = "সাগর ঢেউ",
            nameEn = "Ocean Wave",
            subtitleBn = "নীল-সবুজ ঢেউ গ্রেডিয়েন্ট",
            subtitleEn = "Deep sea to bright teal",
            isDark = true,
            boardBackground = 0xFF0A3D62,
            boardGradientEnd = 0xFF0C8599,
            stripBackground = 0xFF0C4A6E,
            keyBackground = 0xFF155E75,
            keyPressed = 0xFF0E7490,
            specialKeyBackground = 0xFF0D4D66,
            actionKeyBackground = 0xFF38BDF8,
            actionKeyContent = 0xFF042636,
            keyText = 0xFFF0FAFF,
            keyHintText = 0xFF9DDDF2,
            keyBorder = 0xFF1E7B94,
            suggestionChipBg = 0xFF125A75,
            previewBadgeColor = 0xFF38BDF8
        ),
        KeyboardThemePreset(
            id = "sakura_blossom",
            nameBn = "শিমুল গোলাপি",
            nameEn = "Sakura Blossom",
            subtitleBn = "গোলাপি ও ল্যাভেন্ডার আভা",
            subtitleEn = "Soft blush & lavender",
            isDark = false,
            boardBackground = 0xFFFAD0E4,
            boardGradientEnd = 0xFFE3D7FA,
            stripBackground = 0xFFFDF0F6,
            keyBackground = 0xFFFFFFFF,
            keyPressed = 0xFFF7CFE2,
            specialKeyBackground = 0xFFEED3E6,
            actionKeyBackground = 0xFFC02673,
            actionKeyContent = 0xFFFFFFFF,
            keyText = 0xFF331426,
            keyHintText = 0xFF804B69,
            keyBorder = 0xFFE6BFD4,
            suggestionChipBg = 0xFFF9E0ED,
            previewBadgeColor = 0xFFC02673
        ),
        KeyboardThemePreset(
            id = "neon_synth",
            nameBn = "নিয়ন রাত",
            nameEn = "Neon Synth",
            subtitleBn = "গাঢ় বেগুনি ও ইলেকট্রিক পিংক",
            subtitleEn = "Midnight plum & magenta",
            isDark = true,
            boardBackground = 0xFF1B1033,
            boardGradientEnd = 0xFF311B6B,
            stripBackground = 0xFF221440,
            keyBackground = 0xFF2E1D54,
            keyPressed = 0xFF472C82,
            specialKeyBackground = 0xFF241645,
            actionKeyBackground = 0xFFFF4D9D,
            actionKeyContent = 0xFFFFFFFF,
            keyText = 0xFFF9F2FF,
            keyHintText = 0xFFC0A5E6,
            keyBorder = 0xFF4B3085,
            suggestionChipBg = 0xFF372063,
            previewBadgeColor = 0xFFFF4D9D
        )
    )

    fun byId(id: String?): KeyboardThemePreset = All.firstOrNull { it.id == id } ?: All.first()

    fun isDarkColor(argb: Long): Boolean {
        val r = ((argb shr 16) and 0xFF) / 255.0
        val g = ((argb shr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        val luminance = 0.299 * r + 0.587 * g + 0.114 * b
        return luminance < 0.5
    }

    fun blend(colorA: Long, colorB: Long, ratio: Float): Long {
        val inv = 1f - ratio
        val r = (((colorA shr 16) and 0xFF) * inv + ((colorB shr 16) and 0xFF) * ratio).toLong().coerceIn(0, 255)
        val g = (((colorA shr 8) and 0xFF) * inv + ((colorB shr 8) and 0xFF) * ratio).toLong().coerceIn(0, 255)
        val b = ((colorA and 0xFF) * inv + (colorB and 0xFF) * ratio).toLong().coerceIn(0, 255)
        return (0xFFL shl 24) or (r shl 16) or (g shl 8) or b
    }
}

data class KeyboardSettings(
    val activeThemeId: String = "ivory_emerald",
    val appLanguage: AppLanguage = AppLanguage.BN,
    val defaultMode: InputMode = InputMode.PHONETIC,
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.MEDIUM,
    val keyCornerRadiusDp: Int = 8,
    val useCustomColors: Boolean = false,
    val customAccentColorHex: Long = 0xFF006B5E,
    val customBoardColorHex: Long = 0xFFEDEAE3,
    val customGradientEndHex: Long? = null,
    val customBackgroundPath: String? = null,
    val customBackgroundDimPercent: Int = 45,
    val keycapOpacityPercent: Int = 88,
    val showKeyBorders: Boolean = true,
    val showKeyPopup: Boolean = true,
    val showNumberRow: Boolean = true,
    val showConjunctRow: Boolean = true,
    val showSuggestionStrip: Boolean = true,
    val autoCommitPhonetic: Boolean = true,
    val useBengaliDigits: Boolean = true,
    val hapticEnabled: Boolean = true,
    val hapticStyle: HapticStyle = HapticStyle.CRISP,
    val hapticDurationMs: Int = 18,
    val hapticAmplitude: Int = 140,
    val soundEnabled: Boolean = false,
    val keySoundStyle: KeySoundStyle = KeySoundStyle.CLASSIC,
    val soundVolumePercent: Int = 65,
    val perKeySounds: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val quickPhrases: List<String> = DefaultQuickPhrases,
    val customShortcuts: Map<String, String> = DefaultShortcuts,
    val learnedWordCounts: Map<String, Int> = emptyMap(),
    val clipboardHistory: List<ClipboardEntry> = DefaultClipboardSamples,
    val clipboardAutoSave: Boolean = true
) {
    val hasCustomPhoto: Boolean
        get() = !customBackgroundPath.isNullOrBlank()

    val activeTheme: KeyboardThemePreset
        get() {
            val base = KeyboardThemes.byId(activeThemeId)
            if (!useCustomColors) return base

            val boardIsDark = KeyboardThemes.isDarkColor(customBoardColorHex)
            val accentIsDark = KeyboardThemes.isDarkColor(customAccentColorHex)
            val stripBg = if (boardIsDark) {
                KeyboardThemes.blend(customBoardColorHex, 0xFFFFFFFF, 0.06f)
            } else {
                KeyboardThemes.blend(customBoardColorHex, 0xFFFFFFFF, 0.55f)
            }
            val keyBg = if (boardIsDark) {
                KeyboardThemes.blend(customBoardColorHex, 0xFFFFFFFF, 0.14f)
            } else {
                0xFFFFFFFF
            }
            val specialBg = if (boardIsDark) {
                KeyboardThemes.blend(customBoardColorHex, 0xFFFFFFFF, 0.08f)
            } else {
                KeyboardThemes.blend(customBoardColorHex, 0xFF000000, 0.08f)
            }
            val keyPressed = KeyboardThemes.blend(keyBg, customAccentColorHex, 0.25f)
            val border = if (boardIsDark) {
                KeyboardThemes.blend(customBoardColorHex, 0xFFFFFFFF, 0.20f)
            } else {
                KeyboardThemes.blend(customBoardColorHex, 0xFF000000, 0.14f)
            }
            val suggestionBg = KeyboardThemes.blend(stripBg, customAccentColorHex, 0.18f)

            return base.copy(
                nameBn = if (customGradientEndHex != null) "কাস্টম গ্রেডিয়েন্ট" else "কাস্টম থিম",
                nameEn = if (customGradientEndHex != null) "Custom Gradient" else "Custom Theme",
                subtitleBn = "আপনার নির্বাচিত রঙ",
                subtitleEn = "Your custom palette",
                isDark = boardIsDark,
                boardBackground = customBoardColorHex,
                boardGradientEnd = customGradientEndHex,
                stripBackground = stripBg,
                keyBackground = keyBg,
                keyPressed = keyPressed,
                specialKeyBackground = specialBg,
                actionKeyBackground = customAccentColorHex,
                actionKeyContent = if (accentIsDark) 0xFFFFFFFF else 0xFF111816,
                keyText = if (boardIsDark) 0xFFF2F6F5 else 0xFF172220,
                keyHintText = if (boardIsDark) 0xFF9FB5AF else 0xFF5A6D67,
                keyBorder = border,
                suggestionChipBg = suggestionBg,
                previewBadgeColor = customAccentColorHex
            )
        }
}

val DefaultQuickPhrases: List<String> = listOf(
    "কেমন আছো?",
    "ভালো আছি 😊",
    "কী করছো এখন?",
    "পরে কথা হবে",
    "অনেক ধন্যবাদ!",
    "শুভ সকাল ☀️",
    "শুভ রাত্রি 🌙",
    "আসসালামু আলাইকুম",
    "আলহামদুলিল্লাহ",
    "ইনশাআল্লাহ",
    "আসছি একটু পর",
    "ভালো থাকো ❤️"
)

val DefaultShortcuts: Map<String, String> = linkedMapOf(
    "brb" to "একটু পরে আসছি",
    "salam" to "আসসালামু আলাইকুম",
    "gm" to "শুভ সকাল ☀️",
    "gn" to "শুভ রাত্রি 🌙",
    "tnx" to "অনেক ধন্যবাদ!"
)

val DefaultClipboardSamples: List<ClipboardEntry> = listOf(
    ClipboardEntry(
        id = "seed_1",
        text = "আসসালামু আলাইকুম, কেমন আছেন?",
        isPinned = true,
        label = "সালাম",
        isQuickReply = true,
        timestampMillis = System.currentTimeMillis() - 120_000L
    ),
    ClipboardEntry(
        id = "seed_2",
        text = "আমি একটু পরে কল করছি।",
        isPinned = false,
        label = "কল",
        isQuickReply = true,
        timestampMillis = System.currentTimeMillis() - 300_000L
    ),
    ClipboardEntry(
        id = "seed_3",
        text = "ধন্যবাদ, খুব উপকার হলো!",
        isPinned = true,
        label = "ধন্যবাদ",
        isQuickReply = true,
        timestampMillis = System.currentTimeMillis() - 600_000L
    )
)

data class ChatMessage(
    val id: Long,
    val text: String,
    val isFromMe: Boolean,
    val timestampLabel: String
)
