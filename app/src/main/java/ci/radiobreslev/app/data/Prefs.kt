package ci.radiobreslev.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

data class Mark(val ref: String, val he: String, val at: Long)
data class Liked(val title: String, val artist: String, val cover: String, val at: Long)

/** Réglages et « Ma bibliothèque », gardés sur le téléphone. */
object Prefs {
    private lateinit var sp: SharedPreferences

    var marks by mutableStateOf(listOf<Mark>())
        private set
    var history by mutableStateOf(listOf<Mark>())
        private set
    var likes by mutableStateOf(listOf<Liked>())
        private set

    /** Langue de traduction (catalogue de Translate.langs). */
    var lang by mutableStateOf("fr")
        private set
    var autoTranslate by mutableStateOf(true)
        private set
    var fontStep by mutableIntStateOf(2)
        private set
    /** « both », « he » ou « tr ». */
    var mode by mutableStateOf("both")
        private set

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        marks = readMarks("marks")
        history = readMarks("hist")
        likes = readLikes()
        lang = sp.getString("lang", "fr") ?: "fr"
        autoTranslate = sp.getBoolean("auto", true)
        fontStep = sp.getInt("fs", 2)
        mode = sp.getString("mode", "both") ?: "both"
    }

    fun updateLang(v: String) { lang = v; sp.edit().putString("lang", v).apply() }
    fun updateAuto(v: Boolean) { autoTranslate = v; sp.edit().putBoolean("auto", v).apply() }
    fun updateFont(v: Int) { fontStep = v.coerceIn(0, 4); sp.edit().putInt("fs", fontStep).apply() }
    fun updateMode(v: String) { mode = v; sp.edit().putString("mode", v).apply() }

    fun isMarked(ref: String) = marks.any { it.ref == ref }

    fun toggleMark(ref: String, he: String): Boolean {
        val on = isMarked(ref)
        marks = if (on) marks.filterNot { it.ref == ref } else (listOf(Mark(ref, he, System.currentTimeMillis())) + marks).take(200)
        writeMarks("marks", marks)
        return !on
    }

    fun removeMark(ref: String) { marks = marks.filterNot { it.ref == ref }; writeMarks("marks", marks) }

    fun addHistory(ref: String, he: String) {
        history = (listOf(Mark(ref, he, System.currentTimeMillis())) + history.filterNot { it.ref == ref }).take(40)
        writeMarks("hist", history)
    }

    fun isLiked(t: Track?) = t != null && likes.any { it.title == t.title && it.artist == t.artist }

    fun toggleLike(t: Track): Boolean {
        val on = isLiked(t)
        likes = if (on) likes.filterNot { it.title == t.title && it.artist == t.artist }
        else (listOf(Liked(t.title, t.artist, t.cover, System.currentTimeMillis())) + likes).take(300)
        writeLikes()
        return !on
    }

    fun removeLike(l: Liked) { likes = likes.filterNot { it.title == l.title && it.artist == l.artist }; writeLikes() }

    private fun readMarks(key: String): List<Mark> = try {
        val a = JSONArray(sp.getString(key, "[]"))
        (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { Mark(it.str("ref"), it.str("he"), it.optLong("at")) }
    } catch (e: Exception) { emptyList() }

    private fun writeMarks(key: String, list: List<Mark>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("ref", it.ref).put("he", it.he).put("at", it.at)) }
        sp.edit().putString(key, a.toString()).apply()
    }

    private fun readLikes(): List<Liked> = try {
        val a = JSONArray(sp.getString("likes", "[]"))
        (0 until a.length()).mapNotNull { a.optJSONObject(it) }
            .map { Liked(it.str("t"), it.str("a"), it.str("c"), it.optLong("at")) }
    } catch (e: Exception) { emptyList() }

    private fun writeLikes() {
        val a = JSONArray()
        likes.forEach { a.put(JSONObject().put("t", it.title).put("a", it.artist).put("c", it.cover).put("at", it.at)) }
        sp.edit().putString("likes", a.toString()).apply()
    }
}
