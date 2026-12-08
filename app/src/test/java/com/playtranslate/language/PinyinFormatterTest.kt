package com.playtranslate.language

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins [PinyinFormatter.readingsEqual] — the bridge that lets a tone-marked ZH
 * reading hint (from the source dict) match the numbered pinyin stored in the
 * CFDICT/HanDeDict target packs, while staying an exact comparison for kana.
 */
class PinyinFormatterTest {

    @Test fun `numbered pinyin matches the tone-marked form`() {
        assertTrue(PinyinFormatter.readingsEqual("dong1 xi1", "dōng xī"))   // east-west
        assertTrue(PinyinFormatter.readingsEqual("dong1 xi5", "dōng xi"))   // thing (neutral tone)
        assertTrue(PinyinFormatter.readingsEqual("Bei3 jing1", "Běi jīng")) // capitalization preserved
    }

    @Test fun `distinct readings of the same surface do not match`() {
        // dōng xī (east-west) vs dōng xi (thing) — the case the heteronym fix exists for.
        assertFalse(PinyinFormatter.readingsEqual("dong1 xi1", "dōng xi"))
    }

    @Test fun `tone-marked hint compares idempotently against numbered`() {
        assertTrue(PinyinFormatter.readingsEqual("dōng xī", "dong1 xi1"))
    }

    @Test fun `kana readings compare exactly (normalization is a no-op)`() {
        assertTrue(PinyinFormatter.readingsEqual("たべる", "たべる"))
        assertFalse(PinyinFormatter.readingsEqual("たべる", "のむ"))
    }

    @Test fun `empty stored reading never matches a real hint`() {
        assertFalse(PinyinFormatter.readingsEqual("", "dōng xī"))
    }

    @Test fun `numberedToToneMarks is idempotent on tone-marked input`() {
        assertEquals("dōng xī", PinyinFormatter.numberedToToneMarks("dōng xī"))
    }

    @Test fun `numberedToToneMarks folds CC-CEDICT u colon to ü`() {
        assertEquals("nǚ", PinyinFormatter.numberedToToneMarks("nu:3"))        // 女
        assertEquals("lǜ", PinyinFormatter.numberedToToneMarks("lu:4"))        // 绿/律
        assertEquals("lǚ", PinyinFormatter.numberedToToneMarks("lu:3"))        // 旅
        assertEquals("nǚ rén", PinyinFormatter.numberedToToneMarks("nu:3 ren2")) // 女人
        assertEquals("Lǚ", PinyinFormatter.numberedToToneMarks("Lu:3"))        // 吕 (surname, capitalized)
        assertEquals("lü", PinyinFormatter.numberedToToneMarks("lu:5"))        // neutral tone keeps ü
    }

    @Test fun `numberedToToneMarks still folds legacy v to ü`() {
        assertEquals("lǜ", PinyinFormatter.numberedToToneMarks("lv4"))
    }

    @Test fun `numberedToToneMarks leaves unnumbered strings exact (no ü folding)`() {
        // ü folding must only happen on numbered pinyin syllables; an
        // unnumbered/non-pinyin token with a 'v' or 'u:' must pass through
        // verbatim (idempotency/exactness that readingsEqual relies on).
        assertEquals("version", PinyinFormatter.numberedToToneMarks("version"))
        assertEquals("vw", PinyinFormatter.numberedToToneMarks("vw"))
        assertEquals("u:x", PinyinFormatter.numberedToToneMarks("u:x"))
        assertTrue(PinyinFormatter.readingsEqual("version", "version"))
    }

    @Test fun `readingsEqual matches u colon numbered against tone-marked ü`() {
        assertTrue(PinyinFormatter.readingsEqual("nu:3", "nǚ"))
        assertTrue(PinyinFormatter.readingsEqual("nu:3", "nu:3"))
        assertFalse(PinyinFormatter.readingsEqual("nu:3", "nǔ:"))
    }

    @Test fun `canonicalReading lowercases and folds ü`() {
        assertEquals("nǚ", PinyinFormatter.canonicalReading("Nǚ"))
        assertEquals("dōng", PinyinFormatter.canonicalReading("DŌNG"))
    }

    @Test fun `canonical pinyin equates every format a dictionary writes a reading in`() {
        val forms = listOf("dong1 xi1", "dōng xī", "dōngxī", "dong1xi1", "dōng-xī", "do\u0304ng xi\u0304", " dōng xī ")
        for (form in forms) assertEquals(form, "dōngxī", PinyinFormatter.canonicalPinyin(form))
        assertEquals("Xīān", PinyinFormatter.canonicalPinyin("Xi1 an1"))
        assertEquals("Xīān", PinyinFormatter.canonicalPinyin("Xī'ān"))
    }

    @Test fun `canonical pinyin folds the umlaut spellings and keeps case`() {
        for (form in listOf("nu:3", "nv3", "nǚ")) assertEquals(form, "nǚ", PinyinFormatter.canonicalPinyin(form))
        assertEquals("Lǐ", PinyinFormatter.canonicalPinyin("Li3"))
        assertFalse(PinyinFormatter.canonicalPinyin("Li3") == PinyinFormatter.canonicalPinyin("li3"))
        // Neutral tone and a reading with no tone at all keep their letters.
        assertEquals("dōngxi", PinyinFormatter.canonicalPinyin("dong1 xi5"))
        assertEquals("ma", PinyinFormatter.canonicalPinyin("ma"))
    }

    // Mutations: a Zhuyin reading is keyed as written; its key is
    // capitalised like the proper noun's.
    @Test fun `canonical pinyin reads a Zhuyin reading as the pinyin it spells`() {
        // The readings CC-CEDICT Zhuyin writes beside the pack's.
        val pairs = listOf(
            "ㄉㄨㄥㄒㄧ" to "dong1 xi1", "ㄉㄨㄥ˙ㄒㄧ" to "dong1 xi5", "ㄕㄚˋ" to "sha4", "ㄏㄤˊ" to "hang2",
            "ㄒㄧㄥˊ" to "xing2", "ㄋㄩˇ" to "nu:3", "ㄌㄩㄝˋ" to "lu:e4", "ㄧㄒㄧㄚˋ˙ㄦ" to "yi1 xia4 r5",
            "ㄙㄢC" to "san1 C",
        )
        for ((zhuyin, pack) in pairs) {
            assertEquals(zhuyin, PinyinFormatter.canonicalPinyin(pack), PinyinFormatter.canonicalPinyin(zhuyin))
        }
        assertEquals("dōngxi", PinyinFormatter.canonicalPinyin("ㄉㄨㄥ˙ㄒㄧ"))
        // Zhuyin writes no capital: the surname's reading and the word's are
        // one key, the word's.
        assertEquals(PinyinFormatter.canonicalPinyin("sha1"), PinyinFormatter.canonicalPinyin("ㄕㄚ"))
        assertFalse(PinyinFormatter.canonicalPinyin("Sha1") == PinyinFormatter.canonicalPinyin("ㄕㄚ"))
        // A run that is no syllable stays as it was written.
        assertEquals("ㄇˊ", PinyinFormatter.canonicalPinyin("ㄇˊ"))
    }
}
