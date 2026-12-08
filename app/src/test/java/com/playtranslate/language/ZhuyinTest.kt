package com.playtranslate.language

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * [Zhuyin.toNumberedPinyin]: a reading written in Zhuyin as the numbered
 * pinyin the ZH pack stores. The readings are the ones the CC-CEDICT Zhuyin
 * dictionary writes for these words, beside the pack's own spelling of
 * each.
 */
class ZhuyinTest {

    private fun pinyin(zhuyin: String) = Zhuyin.toNumberedPinyin(zhuyin)

    // Mutations: an unmarked syllable is the neutral tone; a tone mark is
    // read as the next syllable's; the rime after an initial is the one a
    // syllable has alone.
    @Test fun `a syllable is its initial, medial and final, and its tone the mark after it`() {
        assertEquals("sha1", pinyin("ㄕㄚ"))
        assertEquals("wen2", pinyin("ㄨㄣˊ"))
        assertEquals("li3", pinyin("ㄌㄧˇ"))
        assertEquals("sha4", pinyin("ㄕㄚˋ"))
        assertEquals("dong1 xi1", pinyin("ㄉㄨㄥㄒㄧ"))
        assertEquals("yin2 hang2", pinyin("ㄧㄣˊㄏㄤˊ"))
        // With an initial and with none: iu and you, ui and wei, ong and weng.
        assertEquals("liu2 you3", pinyin("ㄌㄧㄡˊㄧㄡˇ"))
        assertEquals("dui4 wei4", pinyin("ㄉㄨㄟˋㄨㄟˋ"))
        assertEquals("zhong1 weng1", pinyin("ㄓㄨㄥㄨㄥ"))
        assertEquals("xiong2 yong4", pinyin("ㄒㄩㄥˊㄩㄥˋ"))
        assertEquals("ye4 jie2", pinyin("ㄧㄝˋㄐㄧㄝˊ"))
        // A final with nothing before it is a syllable.
        assertEquals("ai4 er4 an1", pinyin("ㄞˋㄦˋㄢ"))
    }

    // Mutations: zhi is refused as a bare initial; a bare b is accepted.
    @Test fun `zhi and si stand on the initial alone, and no other initial does`() {
        assertEquals("zhi1 chi2 shi3 ri4", pinyin("ㄓㄔˊㄕˇㄖˋ"))
        assertEquals("zi1 ci2 si4", pinyin("ㄗㄘˊㄙˋ"))
        assertNull(pinyin("ㄇˊ"))
        assertNull(pinyin("˙ㄏㄫ"))
    }

    // Mutations: ü is written u after every initial; ü is written u: after j.
    @Test fun `ü is the pack's u colon, and a plain u after j, q and x`() {
        assertEquals("nu:3 lu:4", pinyin("ㄋㄩˇㄌㄩˋ"))
        assertEquals("lu:e4", pinyin("ㄌㄩㄝˋ"))
        assertEquals("ju1 quan2 xue2 xun4", pinyin("ㄐㄩㄑㄩㄢˊㄒㄩㄝˊㄒㄩㄣˋ"))
        assertEquals("yu3 yue4 yuan2 yun2", pinyin("ㄩˇㄩㄝˋㄩㄢˊㄩㄣˊ"))
    }

    // Mutations: the neutral mark is read as the syllable before it; a
    // neutral ㄦ is "er5"; a marked ㄦ is the erhua.
    @Test fun `the neutral tone's mark leads its syllable, and a neutral ㄦ is the erhua`() {
        assertEquals("dong1 xi5", pinyin("ㄉㄨㄥ˙ㄒㄧ"))
        assertEquals("yi1 ge5", pinyin("ㄧ˙ㄍㄜ"))
        assertEquals("pang4 zi5", pinyin("ㄆㄤˋ˙ㄗ"))
        assertEquals("ba5", pinyin("˙ㄅㄚ"))
        // After the reading's last syllable it is read too.
        assertEquals("ma5", pinyin("ㄇㄚ˙"))
        assertEquals("yi1 xia4 r5", pinyin("ㄧㄒㄧㄚˋ˙ㄦ"))
        assertEquals("r5", pinyin("˙ㄦ"))
        assertEquals("er2", pinyin("ㄦˊ"))
    }

    // Mutations: a medial takes any final after it; the cut is the shortest
    // syllable.
    @Test fun `a syllable is as long as it can be, and ends at a medial no final can follow`() {
        assertEquals("yi1 er4", pinyin("ㄧㄦˋ"))
        assertEquals("di1 ai3", pinyin("ㄉㄧㄞˇ"))
        assertEquals("xian1", pinyin("ㄒㄧㄢ"))
        // The first tone has no mark, so this is zhú and not 支吾's zhī wú:
        // a cut that is not the word's names no entry of the word.
        assertEquals("zhu2", pinyin("ㄓㄨˊ"))
        // A space between syllables is a cut the dictionary made.
        assertEquals("zhi1 wu2", pinyin("ㄓ ㄨˊ"))
    }

    // Mutations: a character that is not Zhuyin ends the reading; it is
    // joined to the syllable before it.
    @Test fun `what is not Zhuyin passes through as written`() {
        assertEquals("san1 C", pinyin("ㄙㄢC"))
        assertEquals("AA zhi4", pinyin("AAㄓˋ"))
        assertEquals("yi1 bu4 zuo4 , er4 bu4 xiu1", pinyin("ㄧㄅㄨˋㄗㄨㄛˋ,ㄦˋㄅㄨˋㄒㄧㄡ"))
        assertEquals("ya4 · a1", pinyin("ㄧㄚˋ·ㄚ"))
    }

    // Mutations: a reading with no Zhuyin letter is returned unchanged.
    @Test fun `a reading that holds no Zhuyin is not this function's`() {
        assertNull(pinyin("dōng xi"))
        assertNull(pinyin("dong1 xi5"))
        assertNull(pinyin("saa1"))
        assertNull(pinyin("ACG"))
        assertNull(pinyin(""))
        assertNull(pinyin("˙"))
    }
}
