package ci.radiobreslev.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/* ================================================================ musique */

data class Song(val id: String, val title: String, val artist: String, val url: String) {
    /** Pochette livrée avec l’application. */
    val cover: String get() = "file:///android_asset/musique/$id.webp"
    val artwork: String get() = "asset:///musique/$id.webp"
}

object Music {
    val songs: List<Song> by lazy {
        Store.arrNow("data/musique.json").objs().map { Song(it.str("id"), it.str("titre"), it.str("sous"), it.str("url")) }
    }
}

/* ========================================================== Tikoun Haklali */

data class Psalm(val n: Int, val he: List<String>, val ph: List<String>, val fr: String)

object Tikoun {
    val psalms: List<Psalm> by lazy {
        val j = Store.objNow("data/tikoun.json")
        j.keyList().map { k ->
            val p = j.getJSONObject(k)
            Psalm(k.toInt(), p.str("h").split('\n').filter { it.isNotBlank() }, p.str("p").split('\n').filter { it.isNotBlank() }, p.str("f"))
        }.sortedBy { it.n }
    }
}

/* ===================================================== Rabbi Na’hman, contes */

data class Note(val text: String, val ref: String)
data class Conte(
    val n: Int, val title: String, val alias: String, val he: String, val intro: String,
    val story: List<String>, val notes: List<Note>, val keys: List<String>, val lessons: List<String>, val mission: String,
)

data class Quote(val theme: String, val text: String)
data class Programme(val day: Int, val title: String, val host: String, val note: String, val text: String, val topics: List<String>)

object Breslev {
    private val contes by lazy { Store.objNow("data/contes.json") }
    private val core by lazy { Store.objNow("data/core.json") }

    val intro: String get() = contes.str("intro")
    val sefaria: String get() = contes.str("sefaria")

    val tales: List<Conte> by lazy {
        contes.optJSONArray("liste").objs().map { c ->
            Conte(
                c.optInt("n"), c.str("t"), c.str("aussi"), c.str("he"), c.str("dit"),
                c.optJSONArray("histoire").strs(),
                c.optJSONArray("notes").arrs().map { Note(it.optString(0, ""), it.optString(1, "")) },
                c.optJSONArray("cles").strs(), c.optJSONArray("lecons").strs(), c.str("mission"),
            )
        }
    }

    val themes: List<Pair<String, String>> by lazy {
        val t = core.optJSONObject("themes") ?: JSONObject()
        t.keyList().map { it to t.optString(it) }
    }

    val quotes: List<Quote> by lazy { core.optJSONArray("citations").objs().map { Quote(it.str("t"), it.str("q")) } }

    val programmes: List<Programme> by lazy {
        core.optJSONArray("programmes").objs().map {
            Programme(it.optInt("d"), it.str("t"), it.str("h"), it.str("g"), it.str("p"), it.optJSONArray("l").strs())
        }
    }
}

/* ========================================================== la vie juive */

data class Words3(val name: String, val he: String, val ph: String, val fr: String)
data class Step(
    val title: String, val moment: String, val icon: String, val text: String,
    val todo: List<String>, val avoid: List<String>, val prayers: List<Words3>, val source: String,
)
data class BrakhaRow(val food: String, val before: String, val after: String, val examples: String)
data class Parcours(
    val id: String, val tab: String, val title: String, val icon: String, val lead: String,
    val steps: List<Step>, val table: List<BrakhaRow>, val notes: List<String>, val source: String,
)

object Vie {
    private val j by lazy { Store.objNow("data/vie.json") }
    val warning: String get() = j.str("avertissement")
    val parcours: List<Parcours> by lazy {
        j.optJSONArray("parcours").objs().map { p ->
            Parcours(
                p.str("id"), p.str("t"), p.str("titre"), p.str("ic"), p.str("lead"),
                p.optJSONArray("etapes").objs().map { e ->
                    Step(
                        e.str("t"), e.str("moment"), e.str("ic"), e.str("txt"),
                        e.optJSONArray("faire").strs(), e.optJSONArray("eviter").strs(),
                        e.optJSONArray("prieres").objs().map { Words3(it.str("nom"), it.str("h"), it.str("p"), it.str("f")) },
                        e.str("src"),
                    )
                },
                p.optJSONArray("tableau").objs().map { BrakhaRow(it.str("a"), it.str("av"), it.str("ap"), it.str("ex")) },
                p.optJSONArray("notes").strs(), p.str("src"),
            )
        }
    }
}

/* ================================================================== jeux */

data class Question(
    val id: String, val level: Int, val text: String, val answer: String, val choices: List<String>,
    val explain: String, val he: String, val ph: String, val fragments: List<String>, val law: Boolean,
)

data class Letter(val glyph: String, val name: String, val value: String, val sound: String, val text: String, val shape: String)

object Games {
    private val j by lazy { Store.objNow("data/jeux.json") }

    val categories = listOf(
        "alefbeth" to "Alef-Beth",
        "torah" to "Torah",
        "prieres" to "Prières",
        "lois" to "Lois juives",
        "cacheroute" to "Cacheroute",
        "sagesse" to "Sagesse",
    )

    val bank: Map<String, List<Question>> by lazy {
        val b = j.optJSONObject("banque") ?: JSONObject()
        b.keyList().associateWith { k ->
            b.optJSONArray(k).objs().map { q ->
                val o = q.optJSONArray("o").strs()
                Question(
                    q.str("id"), q.optInt("d", 1), q.str("q"), o.firstOrNull() ?: "", o, q.str("e"),
                    q.str("h"), q.str("p"), q.optJSONArray("f").strs(), q.has("hal"),
                )
            }
        }
    }

    val letters: List<Letter> by lazy {
        j.optJSONArray("lettres").arrs().map { Letter(it.optString(0), it.optString(1), it.optString(2), it.optString(3), it.optString(4), it.optString(5)) }
    }

    val vowels: List<Letter> by lazy {
        j.optJSONArray("voyelles").arrs().map { Letter(it.optString(0), it.optString(1), it.optString(2), "", it.optString(3), "") }
    }
}

/* ========================================== réglages et notes de l’appareil */

data class UserNote(val id: Long, val title: String, val body: String, val at: Long)

/** Réglages des nouvelles rubriques et « Mes notes », gardés sur le téléphone. */
object Local {
    private lateinit var sp: SharedPreferences

    var city by mutableStateOf("abidjan")
        private set
    var rite by mutableStateOf("sef")
        private set
    /** Affichage du sidour : « he », « ph », « fr » (combinables) et « mot » pour le mot à mot. */
    var sidourShow by mutableStateOf(setOf("he", "ph", "fr"))
        private set
    var wordByWord by mutableStateOf(false)
        private set
    var textStep by mutableIntStateOf(2)
        private set
    var rachi by mutableStateOf(true)
        private set
    var french by mutableStateOf(true)
        private set
    var notes by mutableStateOf(listOf<UserNote>())
        private set
    var scores by mutableStateOf(mapOf<String, Int>())
        private set

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.getSharedPreferences("local", Context.MODE_PRIVATE)
        city = sp.getString("city", "abidjan") ?: "abidjan"
        rite = sp.getString("rite", "sef") ?: "sef"
        sidourShow = (sp.getString("show", "he,ph,fr") ?: "he,ph,fr").split(',').filter { it.isNotBlank() }.toSet()
        wordByWord = sp.getBoolean("mot", false)
        textStep = sp.getInt("ts", 2)
        rachi = sp.getBoolean("rachi", true)
        french = sp.getBoolean("fr", true)
        notes = readNotes()
        scores = try {
            val o = JSONObject(sp.getString("scores", "{}") ?: "{}")
            o.keyList().associateWith { o.optInt(it) }
        } catch (e: Exception) { emptyMap() }
    }

    fun updateCity(v: String) { city = v; sp.edit().putString("city", v).apply() }
    fun updateRite(v: String) { rite = v; sp.edit().putString("rite", v).apply() }
    fun toggleShow(v: String) {
        val next = if (sidourShow.contains(v)) sidourShow - v else sidourShow + v
        sidourShow = next.ifEmpty { setOf("he") }
        sp.edit().putString("show", sidourShow.joinToString(",")).apply()
    }
    fun updateWordByWord(v: Boolean) { wordByWord = v; sp.edit().putBoolean("mot", v).apply() }
    fun updateText(v: Int) { textStep = v.coerceIn(0, 5); sp.edit().putInt("ts", textStep).apply() }
    fun updateRachi(v: Boolean) { rachi = v; sp.edit().putBoolean("rachi", v).apply() }
    fun updateFrench(v: Boolean) { french = v; sp.edit().putBoolean("fr", v).apply() }

    fun saveScore(cat: String, score: Int) {
        if (score <= (scores[cat] ?: -1)) return
        scores = scores + (cat to score)
        val o = JSONObject()
        scores.forEach { (k, v) -> o.put(k, v) }
        sp.edit().putString("scores", o.toString()).apply()
    }

    fun saveNote(n: UserNote) {
        notes = (listOf(n) + notes.filterNot { it.id == n.id }).sortedByDescending { it.at }
        writeNotes()
    }

    fun deleteNote(id: Long) {
        notes = notes.filterNot { it.id == id }
        writeNotes()
    }

    private fun readNotes(): List<UserNote> = try {
        JSONArray(sp.getString("notes", "[]")).objs().map { UserNote(it.optLong("id"), it.str("t"), it.str("b"), it.optLong("at")) }
    } catch (e: Exception) { emptyList() }

    private fun writeNotes() {
        val a = JSONArray()
        notes.forEach { a.put(JSONObject().put("id", it.id).put("t", it.title).put("b", it.body).put("at", it.at)) }
        sp.edit().putString("notes", a.toString()).apply()
    }
}
