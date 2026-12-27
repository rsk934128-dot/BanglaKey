package com.example.engine

/**
 * Avro-inspired Bengali phonetic transliteration engine with a conversational
 * Bengali dictionary, rule-based conjunct handling, and next-word chat predictions.
 */
object BengaliPhoneticEngine {

    private data class Mapping(val pattern: String, val output: String, val isVowel: Boolean = false)

    private val conversationalDict: LinkedHashMap<String, List<String>> = linkedMapOf(
        "ami" to listOf("আমি"),
        "amra" to listOf("আমরা"),
        "amar" to listOf("আমার"),
        "amader" to listOf("আমাদের"),
        "amake" to listOf("আমাকে"),
        "tumi" to listOf("তুমি"),
        "tomar" to listOf("তোমার"),
        "tomra" to listOf("তোমরা"),
        "tomader" to listOf("তোমাদের"),
        "tomake" to listOf("তোমাকে"),
        "apni" to listOf("আপনি"),
        "apnar" to listOf("আপনার"),
        "apnara" to listOf("আপনারা"),
        "apnader" to listOf("আপনাদের"),
        "tui" to listOf("তুই"),
        "tor" to listOf("তোর"),
        "se" to listOf("সে"),
        "tini" to listOf("তিনি"),
        "tar" to listOf("তার"),
        "tara" to listOf("তারা"),
        "tader" to listOf("তাদের"),
        "ora" to listOf("ওরা"),
        "o" to listOf("ও", "অ"),
        "e" to listOf("এ"),
        "ei" to listOf("এই"),
        "oi" to listOf("ঐ", "ওই"),
        "kemon" to listOf("কেমন"),
        "ki" to listOf("কী", "কি"),
        "ke" to listOf("কে"),
        "keno" to listOf("কেন"),
        "kotha" to listOf("কথা"),
        "kothay" to listOf("কোথায়", "কোথায়"),
        "kobe" to listOf("কবে"),
        "kokhon" to listOf("কখন"),
        "koto" to listOf("কত"),
        "kivabe" to listOf("কীভাবে", "কিভাবে"),
        "kibhabe" to listOf("কীভাবে"),
        "acho" to listOf("আছো"),
        "achen" to listOf("আছেন"),
        "achi" to listOf("আছি"),
        "ache" to listOf("আছে"),
        "chilo" to listOf("ছিলো", "ছিল"),
        "chilam" to listOf("ছিলাম"),
        "valo" to listOf("ভালো"),
        "bhalo" to listOf("ভালো"),
        "valobashi" to listOf("ভালোবাসি"),
        "bhalobashi" to listOf("ভালোবাসি"),
        "valobasha" to listOf("ভালোবাসা"),
        "bhalobasha" to listOf("ভালোবাসা"),
        "kharap" to listOf("খারাপ"),
        "baje" to listOf("বাজে"),
        "sundor" to listOf("সুন্দর"),
        "shundor" to listOf("সুন্দর"),
        "khub" to listOf("খুব"),
        "onek" to listOf("অনেক"),
        "ektu" to listOf("একটু"),
        "ekhon" to listOf("এখন"),
        "akhon" to listOf("এখন"),
        "tokhon" to listOf("তখন"),
        "aj" to listOf("আজ"),
        "ajke" to listOf("আজকে"),
        "kal" to listOf("কাল"),
        "kalke" to listOf("কালকে"),
        "agamee" to listOf("আগামী"),
        "porshu" to listOf("পরশু"),
        "sokal" to listOf("সকাল"),
        "shokal" to listOf("সকাল"),
        "dupur" to listOf("দুপুর"),
        "bikal" to listOf("বিকাল"),
        "shondha" to listOf("সন্ধ্যা"),
        "raat" to listOf("রাত"),
        "rat" to listOf("রাত"),
        "ratri" to listOf("রাত্রি"),
        "din" to listOf("দিন"),
        "shuvo" to listOf("শুভ"),
        "shubho" to listOf("শুভ"),
        "bangla" to listOf("বাংলা"),
        "bangladesh" to listOf("বাংলাদেশ"),
        "dhaka" to listOf("ঢাকা"),
        "kolkata" to listOf("কলকাতা"),
        "chottogram" to listOf("চট্টগ্রাম"),
        "sylhet" to listOf("সিলেট"),
        "rajshahi" to listOf("রাজশাহী"),
        "khulna" to listOf("খুলনা"),
        "dhonnobad" to listOf("ধন্যবাদ"),
        "shukriya" to listOf("শুকরিয়া"),
        "sorry" to listOf("সরি", "sorry"),
        "dukkhito" to listOf("দুঃখিত"),
        "maaf" to listOf("মাফ"),
        "khoma" to listOf("ক্ষমা"),
        "bondhu" to listOf("বন্ধু"),
        "bondhura" to listOf("বন্ধুরা"),
        "prem" to listOf("প্রেম"),
        "mon" to listOf("মন"),
        "hasi" to listOf("হাসি"),
        "kanna" to listOf("কান্না"),
        "khobor" to listOf("খবর"),
        "shomoy" to listOf("সময়"),
        "somoy" to listOf("সময়"),
        "korcho" to listOf("করছো"),
        "korchen" to listOf("করছেন"),
        "korchi" to listOf("করছি"),
        "korbo" to listOf("করবো"),
        "koro" to listOf("করো"),
        "korun" to listOf("করুন"),
        "korte" to listOf("করতে"),
        "kore" to listOf("করে"),
        "korechi" to listOf("করেছি"),
        "korecho" to listOf("করেছো"),
        "jabo" to listOf("যাবো"),
        "jacchi" to listOf("যাচ্ছি"),
        "jaccho" to listOf("যাচ্ছো"),
        "jao" to listOf("যাও"),
        "jawa" to listOf("যাওয়া"),
        "jete" to listOf("যেতে"),
        "gese" to listOf("গেছে"),
        "gechi" to listOf("গেছি"),
        "gecho" to listOf("গেছো"),
        "aschi" to listOf("আসছি"),
        "asbo" to listOf("আসবো"),
        "ashe" to listOf("আসে"),
        "aso" to listOf("আসো"),
        "eseche" to listOf("এসেছে"),
        "esheche" to listOf("এসেছে"),
        "kheyecho" to listOf("খেয়েছো"),
        "kheyechi" to listOf("খেয়েছি"),
        "khabo" to listOf("খাবো"),
        "khete" to listOf("খেতে"),
        "khabar" to listOf("খাবার"),
        "khacchi" to listOf("খাচ্ছি"),
        "ghum" to listOf("ঘুম"),
        "ghuma" to listOf("ঘুমা"),
        "ghumacchi" to listOf("ঘুমাচ্ছি"),
        "ghumabo" to listOf("ঘুমাবো"),
        "bujhte" to listOf("বুঝতে"),
        "bujhi" to listOf("বুঝি"),
        "bujhechi" to listOf("বুঝেছি"),
        "parchi" to listOf("পারছি"),
        "parbo" to listOf("পারবো"),
        "paro" to listOf("পারো"),
        "paren" to listOf("পারেন"),
        "pare" to listOf("পারে"),
        "parina" to listOf("পারিনা"),
        "lagche" to listOf("লাগছে"),
        "lagbe" to listOf("লাগবে"),
        "lage" to listOf("লাগে"),
        "laage" to listOf("লাগে"),
        "chai" to listOf("চাই"),
        "chao" to listOf("চাও"),
        "chaichi" to listOf("চাইছি"),
        "thik" to listOf("ঠিক"),
        "hoye" to listOf("হয়ে"),
        "hoyeche" to listOf("হয়েছে"),
        "hoy" to listOf("হয়"),
        "hobe" to listOf("হবে"),
        "hobena" to listOf("হবে না", "হবেনা"),
        "holo" to listOf("হলো"),
        "hote" to listOf("হতে"),
        "pore" to listOf("পরে"),
        "age" to listOf("আগে"),
        "sathe" to listOf("সাথে"),
        "shathe" to listOf("সাথে"),
        "jonno" to listOf("জন্য"),
        "jonyo" to listOf("জন্য"),
        "kache" to listOf("কাছে"),
        "dure" to listOf("দূরে"),
        "upore" to listOf("উপরে"),
        "niche" to listOf("নিচে"),
        "vitore" to listOf("ভিতরে"),
        "baire" to listOf("বাইরে"),
        "sob" to listOf("সব"),
        "shob" to listOf("সব"),
        "sobai" to listOf("সবাই"),
        "shobai" to listOf("সবাই"),
        "kisu" to listOf("কিছু"),
        "kichu" to listOf("কিছু"),
        "na" to listOf("না"),
        "nai" to listOf("নাই"),
        "nei" to listOf("নেই"),
        "ha" to listOf("হ্যাঁ", "হা"),
        "hae" to listOf("হ্যাঁ"),
        "hyan" to listOf("হ্যাঁ"),
        "ji" to listOf("জি", "জী"),
        "besh" to listOf("বেশ"),
        "ar" to listOf("আর"),
        "ebong" to listOf("এবং"),
        "kintu" to listOf("কিন্তু"),
        "tobe" to listOf("তবে"),
        "tarpor" to listOf("তারপর"),
        "tai" to listOf("তাই"),
        "jodi" to listOf("যদি"),
        "tahole" to listOf("তাহলে"),
        "jokhon" to listOf("যখন"),
        "ekta" to listOf("একটা"),
        "ekti" to listOf("একটি"),
        "shotti" to listOf("সত্যি"),
        "sotti" to listOf("সত্যি"),
        "mitthe" to listOf("মিথ্যে"),
        "kaj" to listOf("কাজ"),
        "kaaj" to listOf("কাজ"),
        "bari" to listOf("বাড়ি"),
        "basa" to listOf("বাসা"),
        "ghor" to listOf("ঘর"),
        "bazar" to listOf("বাজার"),
        "school" to listOf("স্কুল"),
        "college" to listOf("কলেজ"),
        "office" to listOf("অফিস"),
        "phone" to listOf("ফোন"),
        "call" to listOf("কল"),
        "message" to listOf("মেসেজ"),
        "chat" to listOf("চ্যাট"),
        "photo" to listOf("ফটো"),
        "chobi" to listOf("ছবি"),
        "gaan" to listOf("গান"),
        "gan" to listOf("গান"),
        "boi" to listOf("বই"),
        "golpo" to listOf("গল্প"),
        "kobita" to listOf("কবিতা"),
        "bristi" to listOf("বৃষ্টি"),
        "akash" to listOf("আকাশ"),
        "chand" to listOf("চাঁদ"),
        "chad" to listOf("চাঁদ"),
        "ful" to listOf("ফুল"),
        "phul" to listOf("ফুল"),
        "pani" to listOf("পানি"),
        "jol" to listOf("জল"),
        "cha" to listOf("চা"),
        "bhat" to listOf("ভাত"),
        "taka" to listOf("টাকা"),
        "rasta" to listOf("রাস্তা"),
        "gari" to listOf("গাড়ি"),
        "baba" to listOf("বাবা"),
        "ma" to listOf("মা"),
        "amma" to listOf("আম্মা"),
        "abbu" to listOf("আব্বু"),
        "ammu" to listOf("আম্মু"),
        "bhai" to listOf("ভাই"),
        "vai" to listOf("ভাই"),
        "bhaiya" to listOf("ভাইয়া"),
        "vaiya" to listOf("ভাইয়া"),
        "bon" to listOf("বোন"),
        "apu" to listOf("আপু"),
        "didi" to listOf("দিদি"),
        "dada" to listOf("দাদা"),
        "salam" to listOf("সালাম"),
        "assalamualaikum" to listOf("আসসালামু আলাইকুম"),
        "walaikum" to listOf("ওয়ালাইকুম"),
        "alhamdulillah" to listOf("আলহামদুলিল্লাহ"),
        "inshallah" to listOf("ইনশাআল্লাহ"),
        "mashallah" to listOf("মাশাআল্লাহ"),
        "subhanallah" to listOf("সুবহানাল্লাহ"),
        "allah" to listOf("আল্লাহ"),
        "dua" to listOf("দোয়া"),
        "doa" to listOf("দোয়া"),
        "namaj" to listOf("নামাজ"),
        "eid" to listOf("ঈদ"),
        "mubarak" to listOf("মোবারক"),
        "taratari" to listOf("তাড়াতাড়ি"),
        "ekhoni" to listOf("এখনই"),
        "ekdom" to listOf("একদম"),
        "niye" to listOf("নিয়ে"),
        "diye" to listOf("দিয়ে"),
        "dekhe" to listOf("দেখে"),
        "dekho" to listOf("দেখো"),
        "dekhi" to listOf("দেখি"),
        "shuno" to listOf("শোনো"),
        "shune" to listOf("শুনে"),
        "bolo" to listOf("বলো"),
        "bolchi" to listOf("বলছি"),
        "bolbo" to listOf("বলবো"),
        "bole" to listOf("বলে"),
        "thako" to listOf("থাকো"),
        "thakbo" to listOf("থাকবো"),
        "thaki" to listOf("থাকি"),
        "thake" to listOf("থাকে"),
        "khushi" to listOf("খুশি"),
        "anondo" to listOf("আনন্দ"),
        "kosto" to listOf("কষ্ট"),
        "chinta" to listOf("চিন্তা"),
        "bhabna" to listOf("ভাবনা"),
        "asha" to listOf("আশা"),
        "shopno" to listOf("স্বপ্ন"),
        "bissas" to listOf("বিশ্বাস"),
        "bishwas" to listOf("বিশ্বাস"),
        "manush" to listOf("মানুষ"),
        "jibon" to listOf("জীবন"),
        "prithibi" to listOf("পৃথিবী"),
        "desh" to listOf("দেশ"),
        "basha" to listOf("বাসা", "ভাষা"),
        "bhasha" to listOf("ভাষা"),
        "nam" to listOf("নাম"),
        "naam" to listOf("নাম"),
        "porichoy" to listOf("পরিচয়"),
        "subechha" to listOf("শুভেচ্ছা"),
        "shuvechha" to listOf("শুভেচ্ছা"),
        "jonmodin" to listOf("জন্মদিন"),
        "biday" to listOf("বিদায়"),
        "hello" to listOf("হ্যালো"),
        "hi" to listOf("হাই"),
        "bye" to listOf("বাই"),
        "ok" to listOf("ওকে", "ঠিক আছে"),
        "okay" to listOf("ওকে"),
        "thanks" to listOf("থ্যাংকস", "ধন্যবাদ"),
        "please" to listOf("প্লিজ", "দয়া করে")
    )

    private val nextWordPredictions: Map<String, List<String>> = mapOf(
        "আমি" to listOf("ভালো", "এখন", "যাবো", "আছি", "করছি"),
        "তুমি" to listOf("কেমন", "কোথায়", "কী", "কখন", "ভালো"),
        "আপনি" to listOf("কেমন", "কোথায়", "কী", "কখন", "ভালো"),
        "কেমন" to listOf("আছো?", "আছেন?", "লাগছে?", "গেল?"),
        "ভালো" to listOf("আছি", "থাকো", "লাগছে", "বাসি", "হয়েছে"),
        "শুভ" to listOf("সকাল", "রাত্রি", "বিকাল", "জন্মদিন", "কামনা"),
        "অনেক" to listOf("ধন্যবাদ", "ভালোবাসা", "সুন্দর", "কষ্ট", "ভালো"),
        "কী" to listOf("করছো?", "করছেন?", "খবর?", "হয়েছে?", "বলছো?"),
        "পরে" to listOf("কথা", "হবে", "দেখছি", "আসছি", "জানাবো"),
        "কথা" to listOf("হবে", "বলছি", "বলি", "আছে", "ছিল"),
        "ঠিক" to listOf("আছে", "বলেছো", "করেছো", "হয়েছে", "সময়"),
        "এখন" to listOf("কোথায়?", "কী", "আসছি", "একটু", "ব্যস্ত"),
        "খুব" to listOf("সুন্দর", "ভালো", "কষ্ট", "খুশি", "মিস"),
        "আজকে" to listOf("বৃষ্টি", "সকালে", "রাতে", "অনেক", "দেখা"),
        "আসসালামু" to listOf("আলাইকুম"),
        "ওয়ালাইকুম" to listOf("আসসালাম"),
        "ঈদ" to listOf("মোবারক"),
        "দোয়া" to listOf("করি", "করো", "রইল", "রাখবেন"),
        "আমার" to listOf("নাম", "মন", "বাসা", "বন্ধু", "সাথে"),
        "তোমার" to listOf("খবর", "নাম", "কথা", "বাসা", "সাথে")
    )

    // Sorted longest-first for greedy matching in the phonetic engine
    private val multiCharPatterns: List<Mapping> = listOf(
        // Conjunct specials & long clusters
        Mapping("chh", "ছ"),
        Mapping("kkh", "ক্ষ"),
        Mapping("rri", "ঋ", isVowel = true),
        Mapping("shh", "ষ"),
        Mapping("Ng", "ঙ"),
        Mapping("NG", "ঞ"),
        Mapping("ng", "ং"),
        Mapping("kh", "খ"),
        Mapping("gh", "ঘ"),
        Mapping("ch", "চ"),
        Mapping("jh", "ঝ"),
        Mapping("Th", "ঠ"),
        Mapping("Dh", "ঢ"),
        Mapping("th", "থ"),
        Mapping("dh", "ধ"),
        Mapping("ph", "ফ"),
        Mapping("bh", "ভ"),
        Mapping("sh", "শ"),
        Mapping("Rh", "ঢ়"),
        // Double vowels
        Mapping("aa", "আ", isVowel = true),
        Mapping("ee", "ঈ", isVowel = true),
        Mapping("oo", "ঊ", isVowel = true),
        Mapping("oi", "ঐ", isVowel = true),
        Mapping("ou", "ঔ", isVowel = true),
        Mapping("OI", "ঐ", isVowel = true),
        Mapping("OU", "ঔ", isVowel = true),
        // Single vowels
        Mapping("A", "আ", isVowel = true),
        Mapping("a", "আ", isVowel = true),
        Mapping("I", "ঈ", isVowel = true),
        Mapping("i", "ই", isVowel = true),
        Mapping("U", "ঊ", isVowel = true),
        Mapping("u", "উ", isVowel = true),
        Mapping("E", "এ", isVowel = true),
        Mapping("e", "এ", isVowel = true),
        Mapping("O", "ও", isVowel = true),
        Mapping("o", "অ", isVowel = true),
        // Consonants
        Mapping("T", "ট"),
        Mapping("D", "ড"),
        Mapping("N", "ণ"),
        Mapping("S", "ষ"),
        Mapping("R", "ড়"),
        Mapping("Y", "য়"),
        Mapping("k", "ক"),
        Mapping("K", "ক"),
        Mapping("g", "গ"),
        Mapping("G", "গ"),
        Mapping("c", "চ"),
        Mapping("C", "চ"),
        Mapping("j", "জ"),
        Mapping("J", "জ"),
        Mapping("t", "ত"),
        Mapping("d", "দ"),
        Mapping("n", "ন"),
        Mapping("p", "প"),
        Mapping("P", "প"),
        Mapping("f", "ফ"),
        Mapping("F", "ফ"),
        Mapping("b", "ব"),
        Mapping("B", "ব"),
        Mapping("v", "ভ"),
        Mapping("V", "ভ"),
        Mapping("m", "ম"),
        Mapping("M", "ম"),
        Mapping("z", "য"),
        Mapping("Z", "য"),
        Mapping("y", "য"),
        Mapping("r", "র"),
        Mapping("l", "ল"),
        Mapping("L", "ল"),
        Mapping("s", "স"),
        Mapping("h", "হ"),
        Mapping("H", "হ"),
        Mapping("w", "ও"),
        Mapping("W", "ও"),
        Mapping("q", "ক"),
        Mapping("Q", "ক"),
        Mapping("x", "ক্স"),
        Mapping("X", "ক্স"),
        Mapping("`", "্"),
        Mapping(":", "ঃ"),
        Mapping("^", "ঁ")
    )

    private val vowelToKar: Map<String, String> = mapOf(
        "আ" to "া",
        "ই" to "ি",
        "ঈ" to "ী",
        "উ" to "ু",
        "ঊ" to "ূ",
        "ঋ" to "ৃ",
        "এ" to "ে",
        "ঐ" to "ৈ",
        "ও" to "ো",
        "ঔ" to "ৌ",
        "অ" to "" // inherent vowel
    )

    private fun isBengaliConsonant(ch: Char): Boolean {
        return ch in 'ক'..'হ' || ch in listOf('ড়', 'ঢ়', 'য়')
    }

    /**
     * Converts an English-letter phonetic string into Unicode Bengali text.
     */
    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        val lower = input.lowercase()
        conversationalDict[lower]?.firstOrNull()?.let { return it }

        val sb = StringBuilder()
        var idx = 0
        var lastWasConsonant = false
        var lastWasHasanta = false

        while (idx < input.length) {
            val ch = input[idx]

            // Handle digits -> Bengali digits if inside phonetic word
            if (ch in '0'..'9') {
                sb.append(('০'.code + (ch - '0')).toChar())
                lastWasConsonant = false
                lastWasHasanta = false
                idx++
                continue
            }

            // Punctuation shortcuts
            if (ch == '.') {
                sb.append('।')
                lastWasConsonant = false
                lastWasHasanta = false
                idx++
                continue
            }

            val remaining = input.substring(idx)
            var matched: Mapping? = null

            for (m in multiCharPatterns) {
                if (remaining.startsWith(m.pattern)) {
                    matched = m
                    break
                }
            }
            if (matched == null) {
                val remLower = remaining.lowercase()
                for (m in multiCharPatterns) {
                    if (remLower.startsWith(m.pattern.lowercase())) {
                        matched = m
                        break
                    }
                }
            }

            if (matched == null) {
                sb.append(ch)
                lastWasConsonant = false
                lastWasHasanta = false
                idx++
                continue
            }

            if (matched.isVowel) {
                if (lastWasConsonant && !lastWasHasanta) {
                    val kar = vowelToKar[matched.output]
                    if (kar != null) {
                        sb.append(kar)
                    } else {
                        sb.append(matched.output)
                    }
                } else {
                    // Word-initial 'a' after nothing stays 'আ', trailing 'o' stays 'ও'
                    val out = when {
                        matched.pattern == "a" && idx == 0 -> "আ"
                        matched.pattern == "o" && idx == 0 -> "অ"
                        else -> matched.output
                    }
                    sb.append(out)
                }
                lastWasConsonant = false
                lastWasHasanta = false
            } else {
                // Insert hasanta automatically for common consonant clusters inside a word
                val out = matched.output
                if (lastWasConsonant && out.isNotEmpty() && isBengaliConsonant(out[0]) &&
                    out != "ং" && out != "ঃ" && out != "ঁ" && matched.pattern != "h"
                ) {
                    // Smart rule: keep 'k+r' -> ক্র, 'p+r' -> প্র, 's+t' -> স্ত, 'n+d' -> ন্দ, 'k+t' -> ক্ত
                    if (shouldJoinConjunct(sb.last(), out[0])) {
                        sb.append('্')
                    }
                }
                if (out == "্") {
                    sb.append(out)
                    lastWasConsonant = false
                    lastWasHasanta = true
                } else {
                    sb.append(out)
                    lastWasConsonant = out.isNotEmpty() && isBengaliConsonant(out.last())
                    lastWasHasanta = false
                }
            }

            idx += matched.pattern.length
        }

        return sb.toString()
    }

    private fun shouldJoinConjunct(prev: Char, next: Char): Boolean {
        return when {
            next == 'র' && prev in listOf('ক', 'খ', 'গ', 'ঘ', 'ত', 'দ', 'ধ', 'প', 'ফ', 'ব', 'ভ', 'ম', 'শ', 'স', 'ট', 'ড') -> true
            next == 'য' && prev in listOf('ক', 'খ', 'গ', 'চ', 'জ', 'ত', 'থ', 'দ', 'ধ', 'ন', 'প', 'ব', 'ভ', 'ম', 'র', 'ল', 'শ', 'স', 'হ') -> true
            prev == 'ন' && next in listOf('ত', 'থ', 'দ', 'ধ', 'ন', 'ড', 'ট') -> true
            prev == 'ণ' && next in listOf('ট', 'ঠ', 'ড', 'ঢ', 'ণ') -> true
            prev == 'ম' && next in listOf('প', 'ফ', 'ব', 'ভ', 'ম') -> true
            prev == 'স' && next in listOf('ত', 'থ', 'ক', 'প', 'ন', 'ট', 'ম', 'ল') -> true
            prev == 'শ' && next in listOf('চ', 'ছ', 'র', 'ব', 'ম', 'ল') -> true
            prev == 'ষ' && next in listOf('ট', 'ঠ', 'ক', 'প', 'ণ', 'ম') -> true
            prev == 'ক' && next in listOf('ত', 'ক', 'ষ', 'ল', 'ম') -> true
            prev == 'ত' && next in listOf('ত', 'থ', 'ন', 'ম') -> true
            prev == 'দ' && next in listOf('দ', 'ধ', 'ব', 'ম') -> true
            prev == 'প' && next in listOf('ত', 'প', 'ল') -> true
            prev == 'ব' && next in listOf('দ', 'ধ', 'ব', 'ল') -> true
            prev == 'ল' && next in listOf('ক', 'গ', 'প', 'ল', 'ম') -> true
            prev == 'গ' && next in listOf('গ', 'ধ', 'ন', 'ম', 'ল') -> true
            prev == 'ঙ' && next in listOf('ক', 'খ', 'গ', 'ঘ') -> true
            else -> false
        }
    }

    /**
     * Returns ranked Bengali candidates for the currently composing phonetic token,
     * prioritizing personal shortcuts and learned frequent words.
     */
    fun getSuggestions(
        rawWord: String,
        customShortcuts: Map<String, String> = emptyMap(),
        learnedWordCounts: Map<String, Int> = emptyMap()
    ): List<String> {
        val cleaned = rawWord.trim()
        if (cleaned.isEmpty()) return emptyList()
        val lower = cleaned.lowercase()

        val results = LinkedHashSet<String>()

        // 0. Exact personal shortcut match always wins
        customShortcuts[lower]?.let { results.add(it) }

        // 1. Exact conversational dictionary matches
        conversationalDict[lower]?.forEach { results.add(it) }

        // 2. Algorithmic transliteration
        val algo = transliterate(cleaned)
        if (algo.isNotBlank()) results.add(algo)

        // 3. Learned frequent word prefix matches
        if (lower.length >= 2 && learnedWordCounts.isNotEmpty()) {
            learnedWordCounts.entries
                .sortedByDescending { it.value }
                .map { it.key }
                .filter { it.startsWith(algo, ignoreCase = true) || it.startsWith(lower, ignoreCase = true) }
                .take(3)
                .forEach { results.add(it) }
        }

        // 4. Shortcut prefix matches
        if (lower.length >= 2) {
            customShortcuts.entries
                .filter { it.key.startsWith(lower) && it.key != lower }
                .take(2)
                .forEach { results.add(it.value) }
        }

        // 5. Dictionary prefix matches for fast chat typing
        if (lower.length >= 2) {
            for ((key, values) in conversationalDict) {
                if (results.size >= 5) break
                if (key.startsWith(lower) && key != lower) {
                    values.firstOrNull()?.let { results.add(it) }
                }
            }
        }

        // 6. Raw English token fallback at the end
        if (results.size < 6) {
            results.add(cleaned)
        }

        // Preserve shortcut at index 0 if exact match, otherwise boost learned frequent candidates
        val list = results.toList()
        val hasExactShortcut = customShortcuts.containsKey(lower)
        val ranked = if (hasExactShortcut) {
            val head = list.first()
            val tail = list.drop(1).sortedByDescending { learnedWordCounts[it] ?: 0 }
            listOf(head) + tail
        } else {
            list.sortedByDescending { learnedWordCounts[it] ?: 0 }
        }
        return ranked.take(5)
    }

    /**
     * Returns friendly next-word chat suggestions based on the preceding word
     * and the user's learned frequent words.
     */
    fun getNextWordSuggestions(
        previousText: String,
        learnedWordCounts: Map<String, Int> = emptyMap()
    ): List<String> {
        val trimmed = previousText.trimEnd()
        val topLearned = learnedWordCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(3)

        if (trimmed.isEmpty()) {
            val combined = LinkedHashSet<String>()
            combined.addAll(topLearned)
            combined.addAll(listOf("কেমন আছো?", "হ্যালো", "আসসালামু আলাইকুম", "ভালো আছি", "কী করছো?"))
            return combined.take(5)
        }
        val lastWord = trimmed.substringAfterLast(' ').trim()
        val predicted = nextWordPredictions[lastWord]
        val combined = LinkedHashSet<String>()
        if (predicted != null) {
            combined.addAll(predicted)
        }
        combined.addAll(topLearned)
        combined.addAll(listOf("ভালো", "আমি", "তুমি", "ধন্যবাদ", "ঠিক আছে"))
        return combined.take(5)
    }
}
