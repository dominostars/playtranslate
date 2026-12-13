package com.playtranslate.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YomitanContentHtmlTest {

    private fun render(glossaryJson: String, dictId: String = "d1") =
        YomitanContentHtml.glossaryHtml(glossaryJson, dictId)

    // ── Item shapes ─────────────────────────────────────────────────────

    @Test
    fun `bare strings render escaped with line breaks`() {
        val html = render("""["a <b> gloss\nline two"]""")!!
        assertTrue(html.contains("a &lt;b&gt; gloss<br>line two"))
    }

    @Test
    fun `text items render like strings`() {
        assertTrue(render("""[{"type":"text","text":"cat"}]""")!!.contains("cat"))
    }

    @Test
    fun `each item gets its own gloss-item block`() {
        val html = render("""["one","two"]""")!!
        assertEquals(2, Regex("class=\"gloss-item\"").findAll(html).count())
    }

    @Test
    fun `unparseable json returns null`() {
        assertNull(render("not json"))
        assertNull(render("""{"an":"object"}"""))
    }

    // ── Tag whitelist ───────────────────────────────────────────────────

    @Test
    fun `structured list renders ul li`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"ul","content":[{"tag":"li","content":"cat"},{"tag":"li","content":"feline"}]}}]"""
        )!!
        assertTrue(html.contains("<ul class=\"gloss-sc-ul\">"))
        assertEquals(2, Regex("<li class=\"gloss-sc-li\"").findAll(html).count())
    }

    @Test
    fun `unknown tags drop with their content`() {
        val html = render(
            """[{"type":"structured-content","content":[
                {"tag":"script","content":"alert(1)"},
                {"tag":"iframe","content":"x"},
                {"tag":"span","content":"kept"}]}]"""
        )!!
        assertFalse(html.contains("script"))
        assertFalse(html.contains("alert"))
        assertFalse(html.contains("iframe"))
        assertTrue(html.contains(">kept</span>"))
    }

    @Test
    fun `tables wrap in a scroll container`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"table","content":{"tag":"tr","content":[
                 {"tag":"th","content":"h"},{"tag":"td","colSpan":2,"content":"c"}]}}}]"""
        )!!
        assertTrue(html.contains("<div class=\"gloss-sc-table-container\"><table class=\"gloss-sc-table\">"))
        assertTrue(html.contains("colspan=\"2\""))
    }

    @Test
    fun `ruby annotations pass through`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"ruby","content":["猫",{"tag":"rt","content":"ねこ"}]}}]"""
        )!!
        assertTrue(html.contains("<ruby class=\"gloss-sc-ruby\">猫<rt class=\"gloss-sc-rt\">ねこ</rt></ruby>"))
    }

    // ── data / title / style attributes ─────────────────────────────────

    @Test
    fun `data maps to data-sc attributes with camel-to-kebab`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"span","data":{"content":"sense-group","fooBar":"x"},"content":"t"}}]"""
        )!!
        assertTrue(html.contains("data-sc-content=\"sense-group\""))
        assertTrue(html.contains("data-sc-foo-bar=\"x\""))
    }

    @Test
    fun `malformed data keys drop instead of emitting broken attributes`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"span","data":{"bad key":"x","also\"bad":"y","ok":"z"},"content":"t"}}]"""
        )!!
        assertFalse(html.contains("bad"))
        assertTrue(html.contains("data-sc-ok=\"z\""))
    }

    @Test
    fun `title escapes`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"span","title":"a\"b<c>","content":"t"}}]"""
        )!!
        assertTrue(html.contains("title=\"a&quot;b&lt;c&gt;\""))
    }

    @Test
    fun `whitelisted styles emit as css declarations`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"span","style":{"fontWeight":"bold","fontSize":"0.8em","marginTop":0.5},"content":"t"}}]"""
        )!!
        assertTrue(html.contains("font-weight:bold;"))
        assertTrue(html.contains("font-size:0.8em;"))
        assertTrue(html.contains("margin-top:0.5em;"))
    }

    @Test
    fun `non-whitelisted style properties never emit`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"span","style":{"position":"fixed","display":"none","zIndex":"9999","color":"red"},"content":"t"}}]"""
        )!!
        assertFalse(html.contains("position"))
        assertFalse(html.contains("display"))
        assertFalse(html.contains("z-index"))
        assertTrue(html.contains("color:red;"))
    }

    @Test
    fun `style values carrying declaration terminators drop whole`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"span","style":{"color":"red;position:fixed","fontWeight":"bold"},"content":"t"}}]"""
        )!!
        assertFalse(html.contains("position"))
        assertFalse(html.contains("red"))
        assertTrue(html.contains("font-weight:bold;"))
    }

    @Test
    fun `textDecorationLine array joins`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"span","style":{"textDecorationLine":["underline","overline"]},"content":"t"}}]"""
        )!!
        assertTrue(html.contains("text-decoration-line:underline overline;"))
    }

    // ── Links ───────────────────────────────────────────────────────────

    @Test
    fun `external links render as real anchors`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"a","href":"https://example.com/x","content":"source"}}]"""
        )!!
        assertTrue(html.contains("<a class=\"gloss-link\" href=\"https://example.com/x\">source</a>"))
    }

    @Test
    fun `external link hrefs are attribute-escaped`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"a","href":"https://example.com/x?a=1&b=\"2\"","content":"source"}}]"""
        )!!
        assertTrue(html.contains("href=\"https://example.com/x?a=1&amp;b=&quot;2&quot;\""))
    }

    @Test
    fun `internal search links unwrap to their text`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"a","href":"?query=%E7%8C%AB&wildcards=off","content":"猫"}}]"""
        )!!
        assertTrue(html.contains("猫"))
        assertFalse(html.contains("gloss-link"))
    }

    // ── Links to another word, where the caller follows them ────────────

    private fun followed(
        glossaryJson: String,
        refs: YomitanContentHtml.References = YomitanContentHtml.References(),
    ) = YomitanContentHtml.glossaryHtml(glossaryJson, "d1", references = refs)!!

    private fun link(href: String, text: String = "猫") =
        """{"tag":"a","href":"$href","content":"$text"}"""

    // Mutations: the link keeps an href; the reading is dropped; the link's
    // own language is dropped.
    @Test
    fun `a followed link to a word reports the word and its reading, and navigates nowhere`() {
        val html = followed(
            """[{"type":"structured-content","content":
               {"tag":"a","lang":"ja",
                "href":"?query=%E7%99%BD%E3%81%91%E3%82%8B&wildcards=off&primary_reading=%E3%81%97%E3%82%89%E3%81%91%E3%82%8B",
                "content":[{"tag":"ruby","content":["白",{"tag":"rt","content":"しら"}]},"ける"]}}]"""
        )
        val act = DefAction.reference(0, "白ける", "しらける")
        assertTrue(html, html.contains("<a class=\"gloss-link\" role=\"link\" data-act=\"$act\" lang=\"ja\">"))
        assertFalse(html, html.contains("href"))
        assertTrue("the link's text is drawn as it was", html.contains("<rt class=\"gloss-sc-rt\">しら</rt>"))
        assertEquals(DefAction.Reference("白ける", "しらける"), DefAction.referenceOf(act))
    }

    // Mutation: every link of a row is numbered 0, so two links to one word
    // are one target.
    @Test
    fun `followed links are numbered over everything one counter is handed to`() {
        val refs = YomitanContentHtml.References()
        val first = followed(
            """[{"type":"structured-content","content":[${link("?query=%E7%8C%AB")}," and ",${link("?query=%E7%8C%AB")}]}]""",
            refs,
        )
        val second = followed("""[{"type":"structured-content","content":${link("?query=%E7%8A%AC", "犬")}}]""", refs)
        assertTrue(first, first.contains("data-act=\"${DefAction.reference(0, "猫", null)}\""))
        assertTrue(first, first.contains("data-act=\"${DefAction.reference(1, "猫", null)}\""))
        assertTrue(second, second.contains("data-act=\"${DefAction.reference(2, "犬", null)}\""))
    }

    @Test
    fun `a followed link's term is read as a query string is`() {
        val spaced = followed("""[{"type":"structured-content","content":${link("?wildcards=off&query=ice+cream%21")}}]""")
        assertTrue(spaced, spaced.contains("data-act=\"${DefAction.reference(0, "ice cream!", null)}\""))
        assertEquals(DefAction.Reference("ice cream!", null), YomitanContentHtml.referenceOf("?query=ice+cream%21"))
        assertEquals(DefAction.Reference("猫", "ねこ"), YomitanContentHtml.referenceOf("?primary_reading=%E3%81%AD%E3%81%93&query=%E7%8C%AB"))
    }

    // Mutation: any internal href becomes a link, whatever it names.
    @Test
    fun `an internal link that names no word stays its text, followed or not`() {
        for (href in listOf("?query=", "?query=%20", "?query=%ZZ", "?wildcards=off", "?", "#top", "javascript:alert(1)", "")) {
            assertNull(href, YomitanContentHtml.referenceOf(href))
            val html = followed("""[{"type":"structured-content","content":${link(href)}}]""")
            assertTrue(href, html.contains("猫"))
            assertFalse(href, html.contains("gloss-link") || html.contains("data-act"))
        }
    }

    @Test
    fun `a link out of the app is the same anchor whether links to words are followed or not`() {
        val json = """[{"type":"structured-content","content":${link("https://example.com/x", "source")}}]"""
        assertEquals(render(json), followed(json))
    }

    @Test
    fun `javascript hrefs render text only`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"a","href":"javascript:alert(1)","content":"x"}}]"""
        )!!
        assertFalse(html.contains("javascript"))
        assertTrue(html.contains("x"))
    }

    // ── Images ──────────────────────────────────────────────────────────

    @Test
    fun `images resolve to the media origin with encoded path`() {
        val html = render(
            """[{"type":"structured-content","content":
               {"tag":"img","path":"jitendex/graphics/ca t.avif","width":253.12,"height":250.0,"sizeUnits":"px"}}]""",
            dictId = "abc123",
        )!!
        assertTrue(html.contains("src=\"https://pt-media.internal/media/abc123/jitendex/graphics/ca%20t.avif\""))
        assertTrue(html.contains("width:min(100%,253.12px)"))
        assertTrue(html.contains("aspect-ratio:253.12/250"))
    }

    @Test
    fun `image glossary items render`() {
        val html = render("""[{"type":"image","path":"img/x.png","width":32,"height":32}]""")!!
        assertTrue(html.contains("gloss-image"))
        assertTrue(html.contains("/media/d1/img/x.png"))
    }

    @Test
    fun `pathless images render nothing`() {
        assertNull(render("""[{"type":"image"}]"""))
    }

    // ── Images on an Anki card ──────────────────────────────────────────

    private fun card(names: CardDictImages) = YomitanContentHtml.Images.Card(names)

    /** A card for which the Anki app holds `img/x.png` of d1. */
    private val named = card(CardDictImages.stored(mapOf(DictImage("d1", "img/x.png") to "ptdict_ab12_77.png")))

    // Mutation: an image with no name is written with an empty address.
    @Test
    fun `a card leaves out an image it has no name for and keeps everything else`() {
        val html = YomitanContentHtml.glossaryHtml(
            """[{"type":"structured-content","content":[
                {"tag":"ul","content":[{"tag":"li","content":"cat"}]},
                {"tag":"img","path":"img/x.png","width":16,"height":16}]}]""",
            "d1",
            card(CardDictImages.NONE),
        )!!
        assertTrue(html.contains("<li class=\"gloss-sc-li\">cat</li>"))
        assertFalse(html.contains("<img"))
        assertFalse(html.contains("pt-media.internal"))
    }

    @Test
    fun `a card's glossary of one image it has no name for renders nothing`() {
        assertNull(
            YomitanContentHtml.glossaryHtml(
                """[{"type":"image","path":"img/x.png"}]""", "d1", card(CardDictImages.NONE),
            ),
        )
    }

    @Test
    fun `a card - an image with no name nested in a container leaves no empty wrapper`() {
        // Codex P2: the wrapper of an image that is not drawn has no text;
        // the item must drop so a wrapper-only glossary falls back to flat
        // text.
        assertNull(
            YomitanContentHtml.glossaryHtml(
                """[{"type":"structured-content","content":
                   {"tag":"div","content":{"tag":"img","path":"img/x.png","width":8,"height":8}}}]""",
                "d1", card(CardDictImages.NONE),
            ),
        )
        // Mixed glossary: the text item survives, the wrapper-only one drops.
        val html = YomitanContentHtml.glossaryHtml(
            """["a gloss",{"type":"structured-content","content":
               {"tag":"div","content":{"tag":"img","path":"img/x.png"}}}]""",
            "d1", card(CardDictImages.NONE),
        )!!
        assertEquals(1, Regex("class=\"gloss-item\"").findAll(html).count())
        assertTrue(html.contains("a gloss"))
    }

    @Test
    fun `app mode - image-only containers still render`() {
        val html = YomitanContentHtml.glossaryHtml(
            """[{"type":"structured-content","content":
               {"tag":"div","content":{"tag":"img","path":"img/x.png","width":8,"height":8}}}]""",
            "d1",
        )!!
        assertTrue(html.contains("<img"))
    }

    // Mutations: the card writes the page's address; it writes our path in
    // place of the Anki app's name; it drops the declared size.
    @Test
    fun `a card draws an image under the name the Anki app holds it by`() {
        val html = YomitanContentHtml.glossaryHtml(
            """[{"type":"structured-content","content":["sense ",
                {"tag":"span","content":{"tag":"img","path":"img/x.png","width":2,"height":1,
                 "sizeUnits":"em","title":"one"}}]}]""",
            "d1", named,
        )!!

        assertTrue(
            html,
            html.contains(
                "<img class=\"gloss-image\" src=\"ptdict_ab12_77.png\" title=\"one\"" +
                    " style=\"width:min(100%,2em);aspect-ratio:2/1;\">",
            ),
        )
        assertFalse(html, html.contains("pt-media.internal"))
        assertFalse(html, html.contains("img/x.png"))
    }

    // An image of another dictionary, or another path, has no name here.
    // Mutation: the name is looked up by the path alone.
    @Test
    fun `a name belongs to one image of one dictionary`() {
        val json = """["a",{"type":"image","path":"img/x.png"}]"""

        assertTrue(YomitanContentHtml.glossaryHtml(json, "d1", named)!!.contains("ptdict_ab12_77.png"))
        assertFalse(YomitanContentHtml.glossaryHtml(json, "d2", named)!!.contains("<img"))
        assertFalse(
            YomitanContentHtml.glossaryHtml("""["a",{"type":"image","path":"img/y.png"}]""", "d1", named)!!
                .contains("<img"),
        )
    }

    // An illustration is an item of its own. Mutation: a card's item is
    // kept only for its text, and the picture the card could draw is lost.
    @Test
    fun `a card keeps an item that is one image it draws`() {
        val alone = YomitanContentHtml.glossaryHtml("""[{"type":"image","path":"img/x.png"}]""", "d1", named)!!
        assertTrue(alone, alone.contains("src=\"ptdict_ab12_77.png\""))

        val wrapped = YomitanContentHtml.glossaryHtml(
            """[{"type":"structured-content","content":{"tag":"div","content":{"tag":"img","path":"img/x.png"}}}]""",
            "d1", named,
        )!!
        assertTrue(wrapped, wrapped.contains("<div class=\"gloss-sc-div\"><img"))
    }

    // Mutations: every card image is marked; the mark is read off another
    // property; a page is marked too.
    @Test
    fun `a card marks the image its dictionary calls monochrome, and a page marks none`() {
        fun json(appearance: String) =
            """[{"type":"structured-content","content":{"tag":"img","path":"img/x.png","appearance":"$appearance"}}]"""

        val mono = YomitanContentHtml.glossaryHtml(json("monochrome"), "d1", named)!!
        assertTrue(mono, mono.contains("src=\"ptdict_ab12_77.png\" data-appearance=\"monochrome\""))
        assertTrue(YomitanContentHtml.drawsMonochrome(mono))

        val auto = YomitanContentHtml.glossaryHtml(json("auto"), "d1", named)!!
        assertFalse(auto, auto.contains("data-appearance"))
        assertFalse(YomitanContentHtml.drawsMonochrome(auto))

        val page = YomitanContentHtml.glossaryHtml(json("monochrome"), "d1")!!
        assertFalse(page, page.contains("data-appearance"))
    }

    // A dictionary's own text and attributes are escaped, so they cannot
    // pass for the mark. Mutation: the mark is looked for without its
    // quotes, and a definition that mentions it reads as an image.
    @Test
    fun `text that spells the monochrome mark is no image`() {
        val html = YomitanContentHtml.glossaryHtml(
            """[{"type":"structured-content","content":{"tag":"span",
                "title":" data-appearance=\"monochrome\"",
                "data":{"appearance":"monochrome"},
                "content":" data-appearance=\"monochrome\""}}]""",
            "d1", named,
        )!!

        assertFalse(html, YomitanContentHtml.drawsMonochrome(html))
    }

    // The Anki app's name is its own text. Mutation: it is written raw.
    @Test
    fun `the name is escaped for the attribute`() {
        val quoted = card(CardDictImages.stored(mapOf(DictImage("d1", "img/x.png") to "a\"b<c.png")))

        val html = YomitanContentHtml.glossaryHtml("""[{"type":"image","path":"img/x.png"}]""", "d1", quoted)!!

        assertTrue(html, html.contains("src=\"a&quot;b&lt;c.png\""))
    }

    // The images a card draws are the ones its fields hold a name for, so
    // the probe must name exactly what the tag switch draws. Mutations: an
    // image under a tag that is dropped is named; an image with no path is.
    @Test
    fun `a probing card names each image it draws, once, and no other`() {
        val probe = CardDictImages.probing()

        val html = YomitanContentHtml.glossaryHtml(
            """[{"type":"image","path":"top.svg"},
                {"type":"structured-content","content":[
                  {"tag":"span","content":{"tag":"img","path":"nested.svg"}},
                  {"tag":"span","content":{"tag":"img","path":"nested.svg"}},
                  {"tag":"script","content":{"tag":"img","path":"dropped.svg"}},
                  {"tag":"img"}]}]""",
            "d1", card(probe),
        )!!

        assertEquals(
            setOf(DictImage("d1", "top.svg"), DictImage("d1", "nested.svg")),
            probe.drawnIn(listOf(html)),
        )
        assertEquals("one name, written where each is drawn", 3, Regex("<img ").findAll(html).count())
    }

    // ── The real thing ──────────────────────────────────────────────────

    @Test
    fun `jitendex-shaped entry renders its landmark pieces`() {
        // Condensed from the 馬酔木 specimen: tag chips with data/title,
        // nested sense group, glossary list, forms table, image, link.
        val html = render(JITENDEX_SPECIMEN)!!
        assertTrue(html.contains("data-sc-content=\"part-of-speech-info\""))
        assertTrue(html.contains("title=\"word usually written using kana alone\""))
        assertTrue(html.contains("<ul class=\"gloss-sc-ul\" data-sc-content=\"glossary\">"))
        assertTrue(html.contains("Japanese andromeda"))
        assertTrue(html.contains("gloss-sc-table-container"))
        assertTrue(html.contains("data-sc-content=\"forms-header-row\""))
        assertTrue(html.contains("/media/d1/jitendex/graphics/bb51.avif"))
        assertTrue(
            html.contains(
                "<a class=\"gloss-link\" href=\"https://commons.wikimedia.org/wiki/User:Stan_Shebs\">Stan Shebs</a>",
            ),
        )
    }

    private val JITENDEX_SPECIMEN = """
    [{"type":"structured-content","content":[
      {"tag":"div","data":{"content":"sense-group"},"content":[
        {"tag":"span","title":"noun (common) (futsuumeishi)","data":{"class":"tag","code":"n","content":"part-of-speech-info"},"content":"noun"},
        {"tag":"span","title":"word usually written using kana alone","data":{"class":"tag","code":"uk","content":"misc-info"},"content":"kana"},
        {"tag":"div","data":{"content":"sense"},"content":[
          {"tag":"ul","data":{"content":"glossary"},"content":[
            {"tag":"li","content":"Japanese andromeda (Pieris japonica)"},
            {"tag":"li","content":"lily-of-the-valley"}]},
          {"tag":"div","data":{"content":"extra-info"},"content":{"tag":"div","content":{"tag":"div","data":{"content":"graphic"},"content":[
            {"tag":"img","height":250.0,"width":253.12,"sizeUnits":"px","appearance":"auto","background":true,"path":"jitendex/graphics/bb51.avif"},
            {"tag":"div","data":{"content":"graphic-attribution"},"content":[
              {"tag":"a","href":"https://commons.wikimedia.org/wiki/User:Stan_Shebs","content":"Stan Shebs"}]}]}}}]}]},
      {"tag":"div","data":{"content":"forms"},"content":[
        {"tag":"table","content":[
          {"tag":"tr","data":{"content":"forms-header-row"},"content":[
            {"tag":"th"},{"tag":"th","content":"馬酔木"}]},
          {"tag":"tr","content":[
            {"tag":"th","content":"あせび"},
            {"tag":"td","data":{"class":"form-valid"},"content":{"tag":"span","title":"valid form/reading combination"}}]}]}]}]}]
    """.trimIndent()
}
