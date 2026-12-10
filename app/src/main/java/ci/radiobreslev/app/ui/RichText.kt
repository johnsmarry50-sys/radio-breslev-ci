package ci.radiobreslev.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.em
import ci.radiobreslev.app.data.hebrewNumber

/** Un verset (ou une michna) : numéro, texte mis en forme et éventuelle montée (שני, שלישי…). */
data class Verse(val chapter: Int, val verse: Int, val label: String, val text: AnnotatedString, val marker: String)

/**
 * Textes de la bibliothèque hors ligne (HTML simple) mis en forme pour Compose :
 * numéros de versets en or, montées, Rachi, consignes en français, passages propres à certains jours.
 */
object Rich {
    private val TOKEN = Regex("<[^>]+>|[^<]+")
    private val CLASS = Regex("class\\s*=\\s*\"([^\"]*)\"")
    private val CONDITIONAL = setOf(
        "optional", "yom", "jours_penitence", "soukot", "pessah", "roch_hodech", "hanouka",
        "chabbat", "fetes", "omer", "taanit", "jour_normal",
    )

    val conditionalColor = Color(0xFF9AAFEF)
    private val noteColor = Color(0xFFB9C1D9)

    fun decode(s: String): String = s
        .replace("&nbsp;", " ").replace("&gt;", ">").replace("&lt;", "<")
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&")
        .replace("\uFEFF", "")

    private data class Tag(val name: String, val classes: Set<String>)

    private fun parseTag(token: String): Pair<Boolean, Tag> {
        val closing = token.startsWith("</")
        val name = token.trim('<', '>', '/', ' ').split(' ', '\n', '\t').first().lowercase()
        val classes = CLASS.find(token)?.groupValues?.get(1)?.split(' ')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        return closing to Tag(name, classes)
    }

    private fun styleFor(stack: List<Tag>, gold: Color): SpanStyle? {
        var style: SpanStyle? = null
        fun merge(s: SpanStyle) { style = style?.merge(s) ?: s }
        for (t in stack) {
            when (t.name) {
                "b", "strong" -> merge(SpanStyle(fontWeight = FontWeight.Bold))
                "i", "em" -> merge(SpanStyle(fontStyle = FontStyle.Italic))
                "h5", "h4" -> merge(SpanStyle(fontWeight = FontWeight.Bold, color = gold, fontSize = 1.05.em))
            }
            for (c in t.classes) {
                when {
                    c == "rachi" -> merge(SpanStyle(fontWeight = FontWeight.Bold, color = gold))
                    c == "informatif" || c == "text-fr" -> merge(SpanStyle(fontStyle = FontStyle.Italic, color = noteColor, fontSize = 0.72.em, fontWeight = FontWeight.Normal))
                    c == "indice" -> merge(SpanStyle(fontSize = 0.7.em, baselineShift = BaselineShift.Superscript))
                    c in CONDITIONAL -> merge(SpanStyle(color = conditionalColor))
                }
            }
        }
        return style
    }

    private fun has(stack: List<Tag>, cls: String) = stack.any { cls in it.classes }

    /** Texte entier mis en forme (prières, haftara…). Les numéros de versets restent dans le texte, en or. */
    fun annotate(html: String, gold: Color): AnnotatedString = buildAnnotatedString {
        val stack = ArrayList<Tag>()
        for (m in TOKEN.findAll(html)) {
            val tok = m.value
            if (tok.startsWith("<")) {
                val (closing, tag) = parseTag(tok)
                when (tag.name) {
                    "br", "hr" -> append('\n')
                    "span", "b", "strong", "i", "em", "div", "h5", "h4", "p", "td", "tr", "table", "u", "small" -> {
                        if (closing) {
                            val i = stack.indexOfLast { it.name == tag.name }
                            if (i >= 0) stack.removeAt(i)
                            if (tag.name in setOf("div", "h5", "h4", "p", "tr")) append('\n')
                            if (tag.name == "td") append("  ")
                        } else {
                            stack.add(tag)
                        }
                    }
                }
                continue
            }
            val text = decode(tok)
            when {
                has(stack, "passouk") || has(stack, "michna") -> {
                    val start = length
                    append(text.trim()); append(' ')
                    addStyle(SpanStyle(color = gold, fontSize = 0.62.em, fontWeight = FontWeight.Bold), start, length)
                }
                has(stack, "chapitre") -> {
                    if (length > 0 && toAnnotatedString().text.last() != '\n') append('\n')
                    val start = length
                    append("פרק ${text.trim()}\n")
                    addStyle(SpanStyle(color = gold, fontWeight = FontWeight.Bold, fontSize = 0.8.em), start, length)
                }
                has(stack, "montee") -> {
                    if (length > 0 && toAnnotatedString().text.last() != '\n') append('\n')
                    val start = length
                    append(text.trim()); append('\n')
                    addStyle(SpanStyle(color = C.Fire, fontWeight = FontWeight.Bold, fontSize = 0.8.em), start, length)
                }
                has(stack, "grd_espace") || has(stack, "pti_espace") -> append(' ')
                else -> {
                    val start = length
                    append(text)
                    styleFor(stack, gold)?.let { addStyle(it, start, length) }
                }
            }
        }
    }.trimmed()

    /** Découpe en paragraphes (sur les lignes vides) pour une liste fluide. */
    fun paragraphs(text: AnnotatedString): List<AnnotatedString> {
        val out = ArrayList<AnnotatedString>()
        var start = 0
        val s = text.text
        while (start < s.length) {
            var end = s.indexOf("\n\n", start)
            if (end < 0) end = s.length
            val part = text.subSequence(start, end)
            if (part.text.isNotBlank()) out.add(part.trimmed())
            start = end + 2
        }
        return out
    }

    /**
     * Découpe en versets d’après les balises « passouk » (ou « michna ») et « chapitre ».
     * Sans balise de chapitre, un numéro de verset qui redescend ouvre le chapitre suivant
     * ({@code prevVerse} : dernier verset du passage précédent, pour enchaîner les montées).
     */
    fun verses(html: String, startChapter: Int, gold: Color, prevVerse: Int = 0, rollover: Boolean = true): List<Verse> {
        val out = ArrayList<Verse>()
        val stack = ArrayList<Tag>()
        var chapter = startChapter
        var pendingChapter = -1
        var marker = ""
        var curVerse = 0
        var curLabel = ""
        var curMarker = ""
        var curChapter = startChapter
        var last = prevVerse
        var b = AnnotatedString.Builder()

        fun flush() {
            val t = b.toAnnotatedString().trimmed()
            if (t.text.isNotBlank() || curVerse > 0) out.add(Verse(curChapter, curVerse, curLabel, t, curMarker))
            b = AnnotatedString.Builder()
        }

        for (m in TOKEN.findAll(html)) {
            val tok = m.value
            if (tok.startsWith("<")) {
                val (closing, tag) = parseTag(tok)
                when (tag.name) {
                    "br", "hr" -> b.append('\n')
                    "span", "b", "strong", "i", "em", "div", "h5", "h4", "p", "td", "tr", "table", "u", "small" -> {
                        if (closing) {
                            val i = stack.indexOfLast { it.name == tag.name }
                            if (i >= 0) stack.removeAt(i)
                            if (tag.name in setOf("div", "h5", "h4", "p", "tr")) b.append('\n')
                        } else {
                            stack.add(tag)
                        }
                    }
                }
                continue
            }
            val text = decode(tok)
            when {
                has(stack, "chapitre") -> {
                    val n = hebrewNumber(text)
                    if (n > 0) pendingChapter = n
                }
                has(stack, "montee") -> marker = text.trim()
                has(stack, "passouk") || has(stack, "michna") -> {
                    val label = text.trim().trim('(', ')', ' ')
                    val n = hebrewNumber(label)
                    if (n <= 0) continue
                    if (n == curVerse && pendingChapter < 0) continue // même verset (commentaires successifs)
                    flush()
                    when {
                        pendingChapter > 0 -> { chapter = pendingChapter; pendingChapter = -1 }
                        rollover && last > 0 && n < last -> chapter += 1
                    }
                    curChapter = chapter
                    curVerse = n
                    last = n
                    curLabel = label
                    curMarker = marker
                    marker = ""
                }
                has(stack, "grd_espace") || has(stack, "pti_espace") -> b.append(' ')
                else -> {
                    val start = b.length
                    b.append(text)
                    styleFor(stack, gold)?.let { b.addStyle(it, start, b.length) }
                }
            }
        }
        flush()
        return out
    }

    private fun AnnotatedString.trimmed(): AnnotatedString {
        val s = text
        var a = 0
        var z = s.length
        while (a < z && s[a].isWhitespace()) a++
        while (z > a && s[z - 1].isWhitespace()) z--
        return if (a == 0 && z == s.length) this else subSequence(a, z)
    }
}
