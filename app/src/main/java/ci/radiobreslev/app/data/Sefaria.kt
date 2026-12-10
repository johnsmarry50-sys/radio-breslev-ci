package ci.radiobreslev.app.data

import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

data class Seg(val n: String, val html: String)

data class Version(
    val lang: String,
    val title: String,
    val license: String,
    val rtl: Boolean,
    val isSource: Boolean,
    val segs: List<Seg>,
)

data class TextDoc(
    val ref: String,
    val heRef: String,
    val next: String?,
    val prev: String?,
    val source: Version?,
    val translation: Version?,
    val offset: Int,
)

data class CalItem(
    val title: String,
    val heTitle: String,
    val value: String,
    val heValue: String,
    val ref: String,
    val category: String,
    val description: String,
)

data class Suggestion(val label: String, val ref: String, val isBook: Boolean)

/** Une partie d’un livre et ses chapitres (libellé affiché, référence Sefaria). */
data class Part(val title: String, val sections: List<Pair<String, String>>)

/** API publique de Sefaria (sans clé) : https://www.sefaria.org/api/ */
object Sefaria {
    const val BASE = "https://www.sefaria.org"

    private val memo = object : LinkedHashMap<String, String>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 60
    }

    private suspend fun cached(url: String): String {
        synchronized(memo) { memo[url] }?.let { return it }
        val body = Http.get(url)
        synchronized(memo) { memo[url] = body }
        return body
    }

    fun webUrl(ref: String) = "$BASE/" + enc(ref.replace(" ", "_").replace(":", ".")).replace("%2C", ",")

    /* ------------------------------------------------------- programme du jour */

    suspend fun calendar(timezone: String): List<CalItem> {
        val j = JSONObject(cached("$BASE/api/calendars?diaspora=1&timezone=${enc(timezone)}"))
        val arr = j.optJSONArray("calendar_items") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.mapNotNull { o ->
            val ref = o.str("ref")
            if (ref.isBlank()) return@mapNotNull null
            val t = o.optJSONObject("title") ?: JSONObject()
            val dv = o.optJSONObject("displayValue") ?: JSONObject()
            val desc = o.optJSONObject("description")
            CalItem(t.str("en"), t.str("he"), dv.str("en"), dv.str("he"), ref, o.str("category"), desc?.str("en") ?: "")
        }
    }

    /* ------------------------------------------------------------- textes */

    private fun textUrl(ref: String, versions: String) =
        "$BASE/api/v3/texts/${enc(ref)}?$versions&return_format=strip_only_footnotes"

    private suspend fun fetch(ref: String, versions: String): JSONObject? = try {
        JSONObject(cached(textUrl(ref, versions)))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun flatten(v: Any?, prefix: String, out: MutableList<Seg>) {
        when (v) {
            is JSONArray -> for (i in 0 until v.length()) {
                flatten(v.opt(i), if (prefix.isEmpty()) "${i + 1}" else "$prefix:${i + 1}", out)
            }
            is String -> out += Seg(prefix, v)
            null, JSONObject.NULL -> {}
            else -> out += Seg(prefix, v.toString())
        }
    }

    private fun versions(j: JSONObject?): List<Version> {
        val arr = j?.optJSONArray("versions") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { v ->
            val segs = mutableListOf<Seg>()
            flatten(v.opt("text"), "", segs)
            Version(
                lang = v.str("actualLanguage").ifBlank { v.str("language") },
                title = v.str("versionTitle"),
                license = v.str("license"),
                rtl = v.str("direction") == "rtl",
                isSource = v.optBoolean("isSource", false),
                segs = segs,
            )
        }
    }

    private fun hasText(j: JSONObject?) = versions(j).any { v -> v.segs.any { it.html.isNotBlank() } }

    suspend fun text(ref: String): TextDoc {
        val all = "version=source&version=french&version=english"
        var j = fetch(ref, all)
        if (!hasText(j)) {
            val first = j?.str("firstAvailableSectionRef").orEmpty()
            if (first.isNotBlank() && first != ref) j = fetch(first, all)
        }
        if (!hasText(j) && ref.none { it.isDigit() }) j = fetch("$ref 1", all)
        if (j == null || !hasText(j)) throw IOException("Texte introuvable")

        val vs = versions(j)
        val source = vs.firstOrNull { it.isSource } ?: vs.firstOrNull { it.rtl }
        var others = vs.filter { it !== source }
        if (others.isEmpty()) others = versions(fetch(j.str("ref").ifBlank { ref }, "version=translation")).filter { !it.isSource }
        val translation = others.firstOrNull { it.lang.startsWith("fr") }
            ?: others.firstOrNull { it.lang.startsWith("en") }
            ?: others.firstOrNull()

        val sections = j.optJSONArray("sections")
        val depth = j.optInt("textDepth", 0)
        val offset = if (sections != null && depth > 0 && sections.length() >= depth) {
            ((sections.optString(sections.length() - 1).toIntOrNull() ?: 1) - 1).coerceAtLeast(0)
        } else 0

        return TextDoc(
            ref = j.str("ref").ifBlank { ref },
            heRef = j.str("heRef"),
            next = j.str("next").ifBlank { null },
            prev = j.str("prev").ifBlank { null },
            source = source,
            translation = translation,
            offset = offset,
        )
    }

    /* ----------------------------------------------------------- recherche */

    suspend fun names(q: String): List<Suggestion> {
        val j = JSONObject(Http.get("$BASE/api/name/${enc(q)}?limit=8"))
        val out = mutableListOf<Suggestion>()
        if (j.optBoolean("is_ref") && j.str("ref").isNotBlank()) {
            out += Suggestion(j.str("ref"), j.str("ref"), j.optBoolean("is_book"))
        }
        val arr = j.optJSONArray("completion_objects") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.str("type") != "ref") continue
            out += Suggestion(o.str("title"), o.str("key").ifBlank { o.str("title") }, true)
        }
        return out.distinctBy { it.ref }.take(8)
    }

    /* ------------------------------------------------- structure d’un livre */

    suspend fun shape(title: String): List<Part> {
        val arr = JSONArray(cached("$BASE/api/shape/${enc(title)}"))
        val parts = mutableListOf<Part>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val nodeTitle = o.str("title").ifBlank { title }
            val ch = o.optJSONArray("chapters") ?: continue
            val sections = mutableListOf<Pair<String, String>>()
            for (k in 0 until ch.length()) {
                val c = ch.opt(k)
                val empty = (c is Number && c.toInt() == 0) || (c is JSONArray && c.length() == 0)
                if (!empty) sections += "${k + 1}" to "$nodeTitle ${k + 1}"
            }
            if (sections.isNotEmpty()) parts += Part(nodeTitle, sections)
        }
        if (parts.isEmpty()) throw IOException("Structure introuvable")
        return parts
    }
}
