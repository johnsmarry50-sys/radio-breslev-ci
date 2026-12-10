package ci.radiobreslev.app.data

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Données hors ligne livrées avec l’application (dossier assets) : bibliothèque, sidour,
 * Tikoun Haklali, calendrier, jeux, chants… Tout se lit sans Internet.
 */
object Store {
    private lateinit var app: Context
    private val cache = LruCache<String, Any>(40)

    fun init(context: Context) {
        if (!::app.isInitialized) app = context.applicationContext
    }

    fun exists(path: String): Boolean = try {
        app.assets.open(path).close()
        true
    } catch (e: Exception) {
        false
    }

    private fun read(path: String): String =
        app.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }.removePrefix("﻿")

    /** Lecture synchrone (fichiers courts, déjà en cache le plus souvent). */
    fun objNow(path: String): JSONObject {
        (cache.get(path) as? JSONObject)?.let { return it }
        return JSONObject(read(path)).also { cache.put(path, it) }
    }

    fun arrNow(path: String): JSONArray {
        (cache.get(path) as? JSONArray)?.let { return it }
        return JSONArray(read(path)).also { cache.put(path, it) }
    }

    suspend fun obj(path: String): JSONObject = withContext(Dispatchers.IO) { objNow(path) }
    suspend fun arr(path: String): JSONArray = withContext(Dispatchers.IO) { arrNow(path) }
}

/* ------------------------------------------------------------ aides JSON */

fun JSONArray?.objs(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

fun JSONArray?.strs(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { optString(it, "") }

fun JSONArray?.arrs(): List<JSONArray> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONArray(it) }

fun JSONObject.keyList(): List<String> {
    val out = ArrayList<String>()
    val it = keys()
    while (it.hasNext()) out.add(it.next())
    return out
}

/** Valeur numérique d’un nombre écrit en lettres hébraïques (א = 1, יב = 12, קמג = 143). */
fun hebrewNumber(s: String): Int {
    var n = 0
    for (ch in s) {
        n += when (ch) {
            'א' -> 1; 'ב' -> 2; 'ג' -> 3; 'ד' -> 4; 'ה' -> 5; 'ו' -> 6; 'ז' -> 7; 'ח' -> 8; 'ט' -> 9
            'י' -> 10; 'כ', 'ך' -> 20; 'ל' -> 30; 'מ', 'ם' -> 40; 'נ', 'ן' -> 50; 'ס' -> 60; 'ע' -> 70
            'פ', 'ף' -> 80; 'צ', 'ץ' -> 90; 'ק' -> 100; 'ר' -> 200; 'ש' -> 300; 'ת' -> 400
            else -> 0
        }
    }
    return n
}

/** Nombre écrit en lettres hébraïques, avec guerchayim (15 → ט״ו, 16 → ט״ז). */
fun hebrewLetters(value: Int): String {
    if (value <= 0) return ""
    var n = value % 1000
    val sb = StringBuilder()
    val hundreds = listOf(400 to "ת", 300 to "ש", 200 to "ר", 100 to "ק")
    for ((v, l) in hundreds) while (n >= v) { sb.append(l); n -= v }
    if (n == 15) { sb.append("טו"); n = 0 }
    if (n == 16) { sb.append("טז"); n = 0 }
    val tens = listOf(90 to "צ", 80 to "פ", 70 to "ע", 60 to "ס", 50 to "נ", 40 to "מ", 30 to "ל", 20 to "כ", 10 to "י")
    for ((v, l) in tens) if (n >= v) { sb.append(l); n -= v }
    val units = listOf("", "א", "ב", "ג", "ד", "ה", "ו", "ז", "ח", "ט")
    sb.append(units[n])
    val s = sb.toString()
    return if (s.length == 1) "$s׳" else s.dropLast(1) + "״" + s.last()
}
