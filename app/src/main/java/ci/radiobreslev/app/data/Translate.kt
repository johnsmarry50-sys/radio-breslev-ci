package ci.radiobreslev.app.data

import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ci.radiobreslev.app.BuildConfig
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

data class Lang(val code: String, val fr: String, val native: String, val rtl: Boolean = false)

/**
 * Traduction Google.
 * - Avec une clé Google Cloud Translation (secret GOOGLE_TRANSLATE_KEY) : traduction en ligne.
 * - Sinon : Google ML Kit, sur le téléphone (gratuit, le modèle de langue se télécharge une fois).
 */
object Translate {
    val langs = listOf(
        Lang("fr", "Français", "Français"),
        Lang("en", "Anglais", "English"),
        Lang("he", "Hébreu", "עברית", rtl = true),
        Lang("de", "Allemand", "Deutsch"),
        Lang("es", "Espagnol", "Español"),
        Lang("pt", "Portugais", "Português"),
        Lang("ru", "Russe", "Русский"),
        Lang("ar", "Arabe", "العربية", rtl = true),
        Lang("it", "Italien", "Italiano"),
    )

    fun lang(code: String) = langs.firstOrNull { it.code == code } ?: langs.first()

    /** Message affiché pendant le téléchargement du modèle de langue. */
    var status by mutableStateOf("")
        private set

    private val cloudKey: String = BuildConfig.TRANSLATE_KEY
    private val memo = LruCache<String, String>(3000)
    private val clients = HashMap<String, Translator>()
    private val ready = HashSet<String>()
    private val lock = Mutex()

    private fun base(code: String) = code.substringBefore('-').lowercase()

    /** Traduit une liste de textes simples ; renvoie les textes dans le même ordre. */
    suspend fun translate(texts: List<String>, from: String, to: String): List<String> {
        val src = base(from)
        val dst = base(to)
        if (src == dst || texts.isEmpty()) return texts
        val out = MutableList(texts.size) { i -> memo.get("$src|$dst|${texts[i]}") }
        val missing = texts.indices.filter { out[it] == null && texts[it].isNotBlank() }
        if (missing.isNotEmpty()) {
            val done = if (cloudKey.isNotBlank()) cloud(missing.map { texts[it] }, src, dst) else onDevice(missing.map { texts[it] }, src, dst)
            missing.forEachIndexed { k, i ->
                out[i] = done[k]
                memo.put("$src|$dst|${texts[i]}", done[k])
            }
        }
        return out.mapIndexed { i, s -> s ?: texts[i] }
    }

    suspend fun translateOne(text: String, from: String, to: String): String = translate(listOf(text), from, to).first()

    private suspend fun onDevice(texts: List<String>, src: String, dst: String): List<String> {
        val s = TranslateLanguage.fromLanguageTag(src) ?: return texts
        val d = TranslateLanguage.fromLanguageTag(dst) ?: return texts
        val key = "$s>$d"
        val client = lock.withLock {
            val c = clients.getOrPut(key) {
                Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(s).setTargetLanguage(d).build())
            }
            if (key !in ready) {
                status = "Téléchargement du traducteur Google (${lang(dst).fr})…"
                try {
                    c.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
                    ready += key
                } finally {
                    status = ""
                }
            }
            c
        }
        return texts.map { t -> client.translate(t).await() }
    }

    private suspend fun cloud(texts: List<String>, src: String, dst: String): List<String> {
        val out = mutableListOf<String>()
        texts.chunked(100).forEach { chunk ->
            val fields = chunk.map { "q" to it } + listOf("source" to src, "target" to dst, "format" to "text")
            val j = JSONObject(Http.postForm("https://translation.googleapis.com/language/translate/v2?key=$cloudKey", fields))
            val arr = j.getJSONObject("data").getJSONArray("translations")
            for (i in 0 until arr.length()) out += arr.getJSONObject(i).str("translatedText")
        }
        return out
    }
}
