package com.example.engine

data class KeySpec(
    val output: String,
    val label: String = output,
    val hint: String? = null,
    val weight: Float = 1f,
    val isSpecial: Boolean = false
)

object KeyboardLayouts {

    val numberRowBengali: List<String> = listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")
    val numberRowEnglish: List<String> = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    /**
     * Large-digit 3x3 + bottom-row numpad specs shared by ComposeKeyboard and LikhonInputMethodService.
     */
    fun numpadDigitRows(useBengaliDigits: Boolean): List<List<KeySpec>> {
        val d = if (useBengaliDigits) numberRowBengali else numberRowEnglish
        return listOf(
            listOf(KeySpec(d[0]), KeySpec(d[1]), KeySpec(d[2])),
            listOf(KeySpec(d[3]), KeySpec(d[4]), KeySpec(d[5])),
            listOf(KeySpec(d[6]), KeySpec(d[7]), KeySpec(d[8])),
            listOf(KeySpec(if (useBengaliDigits) "৳" else "$"), KeySpec(d[9]), KeySpec("."))
        )
    }

    /**
     * Dedicated one-tap conjunct & modifier helper strip for Probhat and Jatiya Bengali modes.
     */
    val conjunctHelperRow: List<KeySpec> = listOf(
        KeySpec("্", "্‌", "যুক্ত"),
        KeySpec("্র", "্র", "র-ফলা"),
        KeySpec("্য", "্য", "য-ফলা"),
        KeySpec("ক্ষ", "ক্ষ"),
        KeySpec("জ্ঞ", "জ্ঞ"),
        KeySpec("ক্ত", "ক্ত"),
        KeySpec("ন্ত", "ন্ত"),
        KeySpec("ন্দ", "ন্দ"),
        KeySpec("স্ত", "স্ত"),
        KeySpec("ম্প", "ম্প"),
        KeySpec("ৎ", "ৎ"),
        KeySpec("ং", "ং"),
        KeySpec("ঃ", "ঃ"),
        KeySpec("ঁ", "ঁ")
    )

    private val phoneticHints: Map<String, String> = mapOf(
        "q" to "ক", "w" to "ও", "e" to "এ", "r" to "র", "t" to "ত",
        "y" to "য", "u" to "উ", "i" to "ই", "o" to "অ", "p" to "প",
        "a" to "আ", "s" to "স", "d" to "দ", "f" to "ফ", "g" to "গ",
        "h" to "হ", "j" to "জ", "k" to "ক", "l" to "ল",
        "z" to "য", "x" to "ক্স", "c" to "চ", "v" to "ভ", "b" to "ব",
        "n" to "ন", "m" to "ম"
    )

    private val qwertyRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    private val qwertyRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    private val qwertyRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

    fun phoneticRows(isShifted: Boolean): List<List<KeySpec>> {
        fun mapChar(c: String): KeySpec {
            val ch = if (isShifted) c.uppercase() else c
            val hint = when {
                isShifted && c == "t" -> "ট"
                isShifted && c == "d" -> "ড"
                isShifted && c == "n" -> "ণ"
                isShifted && c == "s" -> "ষ"
                isShifted && c == "r" -> "ড়"
                isShifted && c == "a" -> "আ"
                isShifted && c == "i" -> "ঈ"
                isShifted && c == "u" -> "ঊ"
                isShifted && c == "o" -> "ও"
                else -> phoneticHints[c]
            }
            return KeySpec(output = ch, label = ch, hint = hint)
        }
        return listOf(
            qwertyRow1.map(::mapChar),
            qwertyRow2.map(::mapChar),
            qwertyRow3.map(::mapChar)
        )
    }

    fun englishRows(isShifted: Boolean): List<List<KeySpec>> {
        fun mapChar(c: String): KeySpec {
            val ch = if (isShifted) c.uppercase() else c
            return KeySpec(output = ch, label = ch)
        }
        return listOf(
            qwertyRow1.map(::mapChar),
            qwertyRow2.map(::mapChar),
            qwertyRow3.map(::mapChar)
        )
    }

    /**
     * Probhat layout — phonetic-friendly direct Bengali keyboard.
     */
    fun probhatRows(isShifted: Boolean): List<List<KeySpec>> {
        return if (!isShifted) {
            listOf(
                listOf("া", "ি", "ু", "ে", "ো", "ক", "গ", "চ", "জ", "ত").map { KeySpec(it) },
                listOf("দ", "ন", "প", "ব", "ম", "য", "র", "ল", "স", "হ").map { KeySpec(it) },
                listOf("্", "ট", "ড", "ণ", "শ", "ষ", "য়").map {
                    KeySpec(output = it, label = if (it == "্") "্‌" else it, hint = if (it == "্") "যুক্ত" else null)
                }
            )
        } else {
            listOf(
                listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ").map { KeySpec(it) },
                listOf("ী", "ূ", "ৃ", "ৈ", "ৌ", "খ", "ঘ", "ছ", "ঝ", "থ").map { KeySpec(it) },
                listOf("ধ", "ফ", "ভ", "ঠ", "ঢ", "ড়", "ৎ").map { KeySpec(it) }
            )
        }
    }

    /**
     * Jatiya (Bangladesh National Standard) inspired Bengali layout — grouped
     * by classic consonant vargas & high-frequency vowel kar signs for rapid typing.
     */
    fun jatiyaRows(isShifted: Boolean): List<List<KeySpec>> {
        return if (!isShifted) {
            listOf(
                listOf("ঙ", "য", "ড", "প", "ট", "চ", "জ", "হ", "গ", "ড়").map { KeySpec(it) },
                listOf("ৃ", "ু", "ি", "া", "্", "ব", "ক", "ত", "দ", "স").map {
                    KeySpec(output = it, label = if (it == "্") "্‌" else it)
                },
                listOf("র", "ন", "ম", "ল", "শ", "ে", "ো").map { KeySpec(it) }
            )
        } else {
            listOf(
                listOf("ং", "য়", "ঢ", "ফ", "ঠ", "ছ", "ঝ", "ঞ", "ঘ", "ঢ়").map { KeySpec(it) },
                listOf("অ", "ঊ", "ঈ", "আ", "ঋ", "ভ", "খ", "থ", "ধ", "ষ").map { KeySpec(it) },
                listOf("ও", "ণ", "ই", "উ", "এ", "ঐ", "ৌ").map { KeySpec(it) }
            )
        }
    }

    fun symbolRows(useBengaliDigits: Boolean, pageTwo: Boolean): List<List<KeySpec>> {
        val digits = if (useBengaliDigits) numberRowBengali else numberRowEnglish
        return if (!pageTwo) {
            listOf(
                digits.map { KeySpec(it) },
                listOf("@", "#", "৳", "_", "&", "-", "+", "(", ")", "/").map { KeySpec(it) },
                listOf("*", "\"", "'", ":", ";", "!", "?").map { KeySpec(it) }
            )
        } else {
            listOf(
                listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆").map { KeySpec(it) },
                listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").map { KeySpec(it) },
                listOf("%", "©", "®", "™", "✓", "[", "]").map { KeySpec(it) }
            )
        }
    }

    /**
     * Finds the start index of the previous word (skipping trailing whitespace first)
     * for swipe-left-on-backspace whole-word deletion.
     */
    fun findPreviousWordStart(text: String, cursorPos: Int = text.length): Int {
        var idx = cursorPos.coerceIn(0, text.length)
        if (idx == 0) return 0
        while (idx > 0 && text[idx - 1].isWhitespace()) {
            idx--
        }
        while (idx > 0 && !text[idx - 1].isWhitespace()) {
            idx--
        }
        return idx
    }

    data class EmojiCategory(val label: String, val icon: String, val emojis: List<String>)

    val emojiCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            label = "হাসি",
            icon = "😊",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
                "🙂", "😉", "😊", "😇", "🥰", "😍", "🤩", "😘",
                "😋", "😜", "🤪", "🤗", "🤭", "🤔", "😴", "😎",
                "🥳", "🥺", "😢", "😭", "😮", "😳", "😌", "😏"
            )
        ),
        EmojiCategory(
            label = "ভালোবাসা",
            icon = "❤️",
            emojis = listOf(
                "❤️", "🧡", "💛", "💚", "💙", "💜", "🤍", "🖤",
                "💖", "💗", "💓", "💞", "💕", "💌", "💘", "💝",
                "🌹", "🌺", "🌸", "🌼", "💐", "✨", "🌟", "💫",
                "🌙", "☀️", "🌈", "☔", "🔥", "🎉", "🎁", "🫶"
            )
        ),
        EmojiCategory(
            label = "ইশারা",
            icon = "👍",
            emojis = listOf(
                "👍", "👎", "👌", "✌️", "🤞", "🤟", "👋", "🤚",
                "👏", "🙌", "🤝", "🙏", "💪", "✍️", "👀", "🫂",
                "☝️", "👆", "👇", "👉", "👈", "🫡", "🤲", "💯"
            )
        ),
        EmojiCategory(
            label = "আড্ডা",
            icon = "☕",
            emojis = listOf(
                "☕", "🍵", "🥤", "🍕", "🍔", "🍟", "🍛", "🍜",
                "🍰", "🎂", "🍫", "🍦", "🥭", "🍎", "🎶", "🎧",
                "📱", "💬", "📸", "⚽", "🏏", "✈️", "🚗", "🏠"
            )
        )
    )
}
