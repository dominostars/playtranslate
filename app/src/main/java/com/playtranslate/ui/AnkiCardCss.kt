package com.playtranslate.ui

/**
 * Kotlin-side dictionary-CSS scoper for Anki cards — the counterpart of the
 * page-side legacy scoper in [DefinitionsDocument], needed because card
 * HTML is generated with no browser engine available. Same contract:
 * per-selector prefixing (escape-proof by construction — every emitted
 * selector carries the scope), `@media` recursed one level, every other
 * at-rule dropped, the dictionary's own `&`-nested rules lost. Cards and
 * the in-app legacy path therefore degrade identically.
 *
 * The tokenizer is quote- and comment-aware (a `}` inside a string or
 * comment is content, not structure), so a stray brace can only ever
 * terminate a rule early — the text after it parses as new rules, each of
 * which gets the prefix like any other.
 */
internal object AnkiCardCss {

    /**
     * The scope of a dictionary's stylesheet in OUR card markup (the word
     * card's panel and the words table): the `.gl-sc` wrapper a structured
     * glossary is drawn in, so the rules reach the dictionary's own content
     * and none of the row around it (its number, its label).
     * [dictionary] is the `data-dictionary` value, the dictionary's title.
     */
    fun ownScope(dictionary: String): String =
        ".gl-sc[data-dictionary=\"${cssString(dictionary)}\"]"

    /**
     * The scope in Yomitan's card markup: the list item of
     * `.yomitan-glossary`, which is where Yomitan scopes it too
     * ([CardGlossary.yomitanHtml]).
     */
    fun yomitanScope(dictionary: String): String =
        ".yomitan-glossary [data-dictionary=\"${cssString(dictionary)}\"]"

    /**
     * [s] as the content of a double-quoted CSS string. A title is the
     * importer's text: a backslash or a quote would end or bend the string,
     * and a raw line break is an error that drops the whole rule, so each
     * is written as its escape (a hex escape ends at the space after it).
     * The `</` a title may carry is the neutralizer's, run over the whole
     * block in [styleBlocks].
     */
    internal fun cssString(s: String): String {
        val out = StringBuilder(s.length)
        for (c in s) {
            when (c) {
                '\\' -> out.append("\\\\")
                '"' -> out.append("\\\"")
                '\n' -> out.append("\\a ")
                '\r' -> out.append("\\d ")
                '\u000C' -> out.append("\\c ")
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    /**
     * One inline `<style>` block per dictionary with a stylesheet, each
     * rule prefixed with that dictionary's scope. [scopeByDictId] is the
     * dictionaries to style, in order, each with its scope ([ownScope] or
     * [yomitanScope]); [dictStyles] is dict id to raw styles.css. Empty
     * string when nothing applies.
     */
    fun styleBlocks(scopeByDictId: Map<String, String>, dictStyles: Map<String, String>): String {
        val sb = StringBuilder()
        for ((dictId, scope) in scopeByDictId) {
            val css = dictStyles[dictId]?.takeIf { it.isNotBlank() } ?: continue
            val scoped = neutralizeRawTextBreakouts(scoped(css, scope))
            // Belt behind the neutralizer: no payload may carry the
            // raw-text terminator into the HTML boundary, ever.
            if (RAW_TEXT_TERMINATOR.containsMatchIn(scoped)) continue
            if (scoped.isNotBlank()) {
                sb.append("<style>").append(scoped).append("</style>")
            }
        }
        return sb.toString()
    }

    /**
     * What a card field ships when it draws an image its dictionary marks
     * monochrome ([YomitanContentHtml.MONOCHROME]): a black shape meant to
     * take the text's colour, which a card draws as the file it is. On a
     * card in the Anki app's night mode it would be black on the dark
     * card, so there it is drawn inverted. Keyed on the two night-mode
     * classes our own note types' dark palette is keyed on
     * ([PtCardTemplates]), and shipped in the field, as a dictionary's
     * stylesheet is, because a note type's own CSS is written once, when
     * the note type is made. Not keyed on `prefers-color-scheme`, which
     * says nothing of another note type's colours: a card that is dark by
     * that query alone keeps its black images.
     *
     * A plain image and this rule, not a mask in the text's colour:
     * whether a card's WebView loads a mask image from the media folder
     * was not tried on any Anki client, and where it does not, the image
     * is hidden in every theme, while this rule failing leaves the image
     * as drawn.
     */
    const val MONOCHROME_NIGHT_STYLE =
        "<style>.night_mode .gloss-image[data-appearance=\"monochrome\"]," +
            ".nightMode .gloss-image[data-appearance=\"monochrome\"]{filter:invert(1);}</style>"

    private val RAW_TEXT_TERMINATOR = Regex("</style", RegexOption.IGNORE_CASE)

    /**
     * HTML raw-text breakout neutralization (Codex adversarial catch):
     * `<style>` content is RAW TEXT — the HTML parser ends it at the first
     * literal `</style` no matter what the CSS around it says, so a hostile
     * stylesheet carrying `</style><script>…` would escape into the card's
     * markup; selector scoping can't help because HTML parses before CSS.
     * Rewriting every `</` as `<\/` closes the class losslessly: inside CSS
     * strings `\/` is a valid escape meaning exactly `/` (the JSON
     * `<\/script>` trick), and outside strings a `</` was never valid CSS.
     * Comments — the other place `</` could legally sit — are stripped
     * before this point.
     */
    private fun neutralizeRawTextBreakouts(css: String): String =
        css.replace("</", "<\\/")

    /** Rewrites [css] so every rule's selectors are prefixed with [scope]. */
    fun scoped(css: String, scope: String): String {
        val out = StringBuilder()
        emitRules(stripComments(css), scope, out)
        return out.toString()
    }

    // ── Tokenizer ───────────────────────────────────────────────────────

    /** Removes /* */ comments, respecting strings (a comment opener inside
     *  quotes is content). */
    private fun stripComments(css: String): String {
        val out = StringBuilder(css.length)
        var i = 0
        var quote: Char? = null
        while (i < css.length) {
            val c = css[i]
            when {
                quote != null -> {
                    out.append(c)
                    if (c == '\\' && i + 1 < css.length) {
                        out.append(css[i + 1]); i++
                    } else if (c == quote) quote = null
                }
                c == '"' || c == '\'' -> { quote = c; out.append(c) }
                c == '/' && i + 1 < css.length && css[i + 1] == '*' -> {
                    val end = css.indexOf("*/", i + 2)
                    i = if (end < 0) css.length - 1 else end + 1
                }
                else -> out.append(c)
            }
            i++
        }
        return out.toString()
    }

    /** Walks top-level rules of [css], emitting prefixed forms into [out]. */
    private fun emitRules(css: String, scope: String, out: StringBuilder) {
        var i = 0
        while (i < css.length) {
            // Skip whitespace and stray semicolons/braces between rules —
            // a stray '}' here is an escape attempt's tail; ignoring it
            // means the following rules still parse and still get scoped.
            while (i < css.length && (css[i].isWhitespace() || css[i] == ';' || css[i] == '}')) i++
            if (i >= css.length) break
            val braceOpen = indexOfTopLevel(css, i, '{')
            if (braceOpen == null) {
                // A brace-less at-statement (@import …;) or trailing junk:
                // skip past its ';' and keep walking — the rules AFTER it
                // must still parse (and still get scoped).
                val semi = indexOfTopLevel(css, i, ';') ?: break
                i = semi + 1
                continue
            }
            val prelude = css.substring(i, braceOpen).trim()
            val bodyEnd = matchBrace(css, braceOpen)
            val body = css.substring(braceOpen + 1, bodyEnd)
            when {
                prelude.startsWith("@media") -> {
                    val inner = StringBuilder()
                    emitRules(body, scope, inner)
                    if (inner.isNotBlank()) {
                        out.append(prelude).append("{").append(inner).append("}")
                    }
                }
                prelude.startsWith("@") -> Unit // @import/@font-face/@keyframes… dropped
                prelude.isNotEmpty() -> {
                    out.append(prefixSelectors(prelude, scope))
                        .append("{").append(filterDeclarations(body)).append("}")
                }
            }
            i = bodyEnd + 1
        }
    }

    /**
     * Declaration-level filter for card CSS (deliberately NOT an
     * allowlist — that's the native-subset-engine trap; layout mischief
     * inside the reviewer is the user's own dictionary choice). Exactly
     * two things drop:
     *  - fetch-capable values (`url(` / `image-set(` outside quotes, any
     *    property): a card is re-reviewed forever and syncs across
     *    devices, so a remote reference is a persistent silent beacon —
     *    the in-app WebView blocks this class via its interceptor; cards
     *    have no such shield;
     *  - `position:` — the one-word spoof lever that can pin content over
     *    the whole reviewer.
     */
    private fun filterDeclarations(body: String): String {
        val out = StringBuilder(body.length)
        var start = 0
        var i = 0
        var quote: Char? = null
        var depth = 0
        fun emit(end: Int) {
            val decl = body.substring(start, end)
            start = end + 1
            if (decl.isBlank()) return
            val prop = decl.substringBefore(':').trim().lowercase()
            val fetchy = FETCH_VALUE.containsMatchIn(stripQuoted(decl))
            if (!fetchy && prop != "position") out.append(decl).append(';')
        }
        while (i < body.length) {
            val c = body[i]
            when {
                quote != null -> {
                    if (c == '\\') i++
                    else if (c == quote) quote = null
                }
                c == '"' || c == '\'' -> quote = c
                c == '(' -> depth++
                c == ')' -> if (depth > 0) depth--
                c == ';' && depth == 0 -> emit(i)
            }
            i++
        }
        if (start < body.length) emit(body.length)
        return out.toString()
    }

    private val FETCH_VALUE = Regex("(?:url|image-set)\\s*\\(", RegexOption.IGNORE_CASE)

    /** [decl] with quoted spans blanked, so `content: "url(x)"` (inert
     *  text) doesn't trip the fetch check. */
    private fun stripQuoted(decl: String): String {
        val out = StringBuilder(decl.length)
        var quote: Char? = null
        var i = 0
        while (i < decl.length) {
            val c = decl[i]
            when {
                quote != null -> {
                    if (c == '\\') i++
                    else if (c == quote) quote = null
                }
                c == '"' || c == '\'' -> quote = c
                else -> out.append(c)
            }
            i++
        }
        return out.toString()
    }

    /** First [target] at paren/bracket/quote depth zero from [from], or null. */
    private fun indexOfTopLevel(css: String, from: Int, target: Char): Int? {
        var i = from
        var quote: Char? = null
        var depth = 0
        while (i < css.length) {
            val c = css[i]
            when {
                quote != null -> {
                    if (c == '\\') i++
                    else if (c == quote) quote = null
                }
                c == '"' || c == '\'' -> quote = c
                c == '(' || c == '[' -> depth++
                c == ')' || c == ']' -> if (depth > 0) depth--
                c == target && depth == 0 -> return i
                // A ';' before any '{' = an at-statement like @import; the
                // caller's skip loop swallows it next pass.
                c == ';' && target == '{' && depth == 0 -> return null
            }
            i++
        }
        return null
    }

    /** Index of the '}' matching the '{' at [open] (string-aware); the end
     *  of input when unbalanced. */
    private fun matchBrace(css: String, open: Int): Int {
        var i = open + 1
        var depth = 1
        var quote: Char? = null
        while (i < css.length) {
            val c = css[i]
            when {
                quote != null -> {
                    if (c == '\\') i++
                    else if (c == quote) quote = null
                }
                c == '"' || c == '\'' -> quote = c
                c == '{' -> depth++
                c == '}' -> { depth--; if (depth == 0) return i }
            }
            i++
        }
        return css.length
    }

    /** `a, b:hover > c` → `SCOPE a, SCOPE b:hover > c` (commas split at
     *  paren/bracket depth zero — `:is(a, b)` stays intact). */
    private fun prefixSelectors(prelude: String, scope: String): String {
        val parts = mutableListOf<String>()
        var start = 0
        var i = 0
        var quote: Char? = null
        var depth = 0
        while (i < prelude.length) {
            val c = prelude[i]
            when {
                quote != null -> {
                    if (c == '\\') i++
                    else if (c == quote) quote = null
                }
                c == '"' || c == '\'' -> quote = c
                c == '(' || c == '[' -> depth++
                c == ')' || c == ']' -> if (depth > 0) depth--
                c == ',' && depth == 0 -> {
                    parts.add(prelude.substring(start, i)); start = i + 1
                }
            }
            i++
        }
        parts.add(prelude.substring(start))
        return parts
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ") { "$scope $it" }
    }
}
