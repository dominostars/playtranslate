package com.playtranslate.ui

import com.playtranslate.R
import com.playtranslate.language.SourceLangId
import com.playtranslate.yomitan.YomitanCategory
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Yomitan page's section headers by source language
 *  ([yomitanCategoryTitle]). */
class YomitanCategoryTitleTest {

    private val chinese = setOf(SourceLangId.ZH, SourceLangId.ZH_HANT)

    @Test
    fun `the character sections say Hanzi under both Chinese scripts`() {
        for (source in chinese) {
            assertEquals(
                "$source",
                R.string.word_detail_group_hanzi,
                yomitanCategoryTitle(YomitanCategory.KANJI, source),
            )
            assertEquals(
                "$source",
                R.string.yomitan_category_hanzi_frequency,
                yomitanCategoryTitle(YomitanCategory.KANJI_FREQUENCY, source),
            )
        }
    }

    @Test
    fun `the character sections say Kanji under every other source language`() {
        for (source in SourceLangId.entries - chinese) {
            assertEquals(
                "$source",
                R.string.yomitan_category_kanji,
                yomitanCategoryTitle(YomitanCategory.KANJI, source),
            )
            assertEquals(
                "$source",
                R.string.yomitan_category_kanji_frequency,
                yomitanCategoryTitle(YomitanCategory.KANJI_FREQUENCY, source),
            )
        }
    }

    @Test
    fun `the other sections keep one header whatever the source language`() {
        val others = YomitanCategory.entries -
            setOf(YomitanCategory.KANJI, YomitanCategory.KANJI_FREQUENCY)
        for (category in others) {
            val titles = SourceLangId.entries.map { yomitanCategoryTitle(category, it) }.toSet()
            assertEquals("$category", 1, titles.size)
        }
    }
}
