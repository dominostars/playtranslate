package com.playtranslate.language

/**
 * Zhuyin (Bopomofo) as the numbered pinyin the ZH pack stores: "ㄉㄨㄥ˙ㄒㄧ"
 * is "dong1 xi5". An imported dictionary may write its readings in Zhuyin
 * (CC-CEDICT Zhuyin), and the app tells a word's entries apart by pinyin,
 * so [PinyinFormatter.canonicalPinyin] reads a Zhuyin reading through here
 * before it compares.
 *
 * A syllable is an optional initial, an optional medial (ㄧ ㄨ ㄩ) and an
 * optional final, then its tone: none is the first, ˊ ˇ ˋ the next three,
 * and the neutral tone's ˙ stands BEFORE its syllable (one after the
 * reading's last syllable is read too). ˙ㄦ is the erhua the pack writes
 * "r5". Dictionaries write the syllables of a word with nothing between
 * them, so each is read as long as it can be; where a medial and the final
 * after it make no syllable (ㄧㄦˋ, yī èr) the syllable ends at the medial.
 * That cut is not always the word's: the first tone has no mark, so ㄓㄨˊ
 * is zhú here and zhī wú in 支吾. A wrong cut gives pinyin no entry of the
 * word has, which leaves its row where it was before this existed.
 *
 * Characters that are not Zhuyin (Latin letters, digits, a comma, a middle
 * dot) pass through as written, and whitespace only separates. Pure.
 */
internal object Zhuyin {

    private val INITIALS = mapOf(
        'ㄅ' to "b", 'ㄆ' to "p", 'ㄇ' to "m", 'ㄈ' to "f", 'ㄉ' to "d", 'ㄊ' to "t", 'ㄋ' to "n", 'ㄌ' to "l",
        'ㄍ' to "g", 'ㄎ' to "k", 'ㄏ' to "h", 'ㄐ' to "j", 'ㄑ' to "q", 'ㄒ' to "x",
        'ㄓ' to "zh", 'ㄔ' to "ch", 'ㄕ' to "sh", 'ㄖ' to "r", 'ㄗ' to "z", 'ㄘ' to "c", 'ㄙ' to "s",
    )
    private const val MEDIALS = "ㄧㄨㄩ"
    private val FINALS = mapOf(
        'ㄚ' to "a", 'ㄛ' to "o", 'ㄜ' to "e", 'ㄝ' to "ê", 'ㄞ' to "ai", 'ㄟ' to "ei", 'ㄠ' to "ao", 'ㄡ' to "ou",
        'ㄢ' to "an", 'ㄣ' to "en", 'ㄤ' to "ang", 'ㄥ' to "eng", 'ㄦ' to "er",
    )
    private val TONES = mapOf('ˊ' to 2, 'ˇ' to 3, 'ˋ' to 4)
    private const val NEUTRAL = '˙'

    /** The initials that are a syllable with nothing after them (zhi, si). */
    private val STANDS_ALONE = setOf("zh", "ch", "sh", "r", "z", "c", "s")
    private val TAKES_PLAIN_U = setOf("j", "q", "x")

    /**
     * A medial and a final (either may be missing) to the rime they are
     * after an initial and the syllable they are with none. ü is written
     * "u:", the pack's spelling. The one entry with no syllable of its own
     * is the empty rime of zhi and si.
     */
    private val RIMES: Map<String, Pair<String, String?>> = mapOf(
        "" to ("i" to null),
        "a" to ("a" to "a"), "o" to ("o" to "o"), "e" to ("e" to "e"),
        "ai" to ("ai" to "ai"), "ei" to ("ei" to "ei"), "ao" to ("ao" to "ao"), "ou" to ("ou" to "ou"),
        "an" to ("an" to "an"), "en" to ("en" to "en"), "ang" to ("ang" to "ang"), "eng" to ("eng" to "eng"),
        "er" to ("er" to "er"),
        "ㄧ" to ("i" to "yi"), "ㄧa" to ("ia" to "ya"), "ㄧo" to ("io" to "yo"), "ㄧê" to ("ie" to "ye"),
        "ㄧao" to ("iao" to "yao"), "ㄧou" to ("iu" to "you"), "ㄧan" to ("ian" to "yan"), "ㄧen" to ("in" to "yin"),
        "ㄧang" to ("iang" to "yang"), "ㄧeng" to ("ing" to "ying"),
        "ㄨ" to ("u" to "wu"), "ㄨa" to ("ua" to "wa"), "ㄨo" to ("uo" to "wo"), "ㄨai" to ("uai" to "wai"),
        "ㄨei" to ("ui" to "wei"), "ㄨan" to ("uan" to "wan"), "ㄨen" to ("un" to "wen"),
        "ㄨang" to ("uang" to "wang"), "ㄨeng" to ("ong" to "weng"),
        "ㄩ" to ("u:" to "yu"), "ㄩê" to ("u:e" to "yue"), "ㄩan" to ("u:an" to "yuan"), "ㄩen" to ("u:n" to "yun"),
        "ㄩeng" to ("iong" to "yong"),
    )

    /**
     * [reading] as numbered pinyin, one syllable a token, tokens a space
     * apart ("ㄙㄢC" is "san1 C"); null when it holds no Zhuyin letter or a
     * run of them that is no syllable (a dialect sound: ㄇˊ, ㄏㄫ), so the
     * caller keeps the reading as it was written.
     */
    fun toNumberedPinyin(reading: String): String? {
        if (reading.none(::isLetter)) return null
        val tokens = mutableListOf<String>()
        val other = StringBuilder()
        fun flushOther() {
            if (other.isNotEmpty()) tokens += other.toString()
            other.setLength(0)
        }
        var i = 0
        while (i < reading.length) {
            val neutralBefore = reading[i] == NEUTRAL && reading.getOrNull(i + 1)?.let(::isLetter) == true
            if (neutralBefore) i++
            val c = reading[i]
            if (!isLetter(c)) {
                if (c.isWhitespace()) flushOther() else other.append(c)
                i++
                continue
            }
            flushOther()
            val initial = INITIALS[reading[i]]?.also { i++ }
            val medial = reading.getOrNull(i)?.takeIf { it in MEDIALS }?.also { i++ }
            val final = reading.getOrNull(i)?.let(FINALS::get)?.takeIf { rimeKey(medial, it) in RIMES }?.also { i++ }
            var tone = if (neutralBefore) 5 else 1
            val mark = reading.getOrNull(i)
            if (!neutralBefore && mark != null) {
                val marked = TONES[mark]
                if (marked != null) {
                    tone = marked
                    i++
                } else if (mark == NEUTRAL && reading.getOrNull(i + 1)?.let(::isLetter) != true) {
                    tone = 5
                    i++
                }
            }
            tokens += (syllable(initial, medial, final, tone) ?: return null) + tone
        }
        flushOther()
        return tokens.joinToString(" ")
    }

    private fun syllable(initial: String?, medial: Char?, final: String?, tone: Int): String? {
        val (afterInitial, alone) = RIMES[rimeKey(medial, final)] ?: return null
        if (initial == null) return if (medial == null && final == "er" && tone == 5) "r" else alone
        if (medial == null && final == null && initial !in STANDS_ALONE) return null
        return initial + if (initial in TAKES_PLAIN_U) afterInitial.replace("u:", "u") else afterInitial
    }

    private fun rimeKey(medial: Char?, final: String?): String = (medial?.toString() ?: "") + (final ?: "")

    private fun isLetter(c: Char): Boolean = c in INITIALS || c in MEDIALS || c in FINALS
}
