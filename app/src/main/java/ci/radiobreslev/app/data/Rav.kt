package ci.radiobreslev.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

data class RavQuestion(
    val text: String,
    val answer: String,
    val name: String,
    val at: Long,
    val toRav: Boolean,
    val byRav: Boolean,
)

/**
 * « Question au Rav » : les questions publiées par les auditeurs (site et applications) et leurs réponses,
 * lues dans la base Firebase de la radio (lecture publique de ce qui est publié).
 */
object Rav {
    private const val PROJECT = "radiobreslevci-729b0"
    private const val KEY = "AIzaSyC4A_VlRlD08UrHPV6U7G-tBgTiUB8n7qA"
    private const val URL = "https://firestore.googleapis.com/v1/projects/$PROJECT/databases/(default)/documents:runQuery?key=$KEY"

    suspend fun published(): List<RavQuestion> {
        val query = JSONObject().put(
            "structuredQuery", JSONObject()
                .put("from", JSONArray().put(JSONObject().put("collectionId", "questionsRav")))
                .put(
                    "where", JSONObject().put(
                        "fieldFilter", JSONObject()
                            .put("field", JSONObject().put("fieldPath", "pub"))
                            .put("op", "EQUAL")
                            .put("value", JSONObject().put("booleanValue", true))
                    )
                )
                .put("limit", 80)
        )
        val out = JSONArray(Http.postJson(URL, query.toString()))
        return out.objs().mapNotNull { it.optJSONObject("document")?.optJSONObject("fields") }.map { f ->
            RavQuestion(
                text = f.value("texte"),
                answer = f.value("reponse"),
                name = firstName(f.value("nom")),
                at = time(f.optJSONObject("t")),
                toRav = f.value("cible") != "radio",
                byRav = f.value("repPar") != "radio",
            )
        }.filter { it.text.isNotBlank() }.sortedByDescending { it.at }
    }

    private fun JSONObject.value(key: String): String {
        val v = optJSONObject(key) ?: return ""
        return when {
            v.has("stringValue") -> v.optString("stringValue")
            v.has("integerValue") -> v.optString("integerValue")
            v.has("booleanValue") -> v.optBoolean("booleanValue").toString()
            else -> ""
        }
    }

    private fun time(v: JSONObject?): Long = try {
        when {
            v == null -> 0L
            v.has("timestampValue") -> Instant.parse(v.optString("timestampValue")).toEpochMilli()
            v.has("integerValue") -> v.optString("integerValue").toLong()
            v.has("doubleValue") -> v.optDouble("doubleValue").toLong()
            else -> 0L
        }
    } catch (e: Exception) { 0L }

    /** Seul le prénom est affiché. */
    private fun firstName(n: String): String =
        n.trim().split(' ').firstOrNull()?.replaceFirstChar { it.uppercase() }?.ifBlank { null } ?: "Un auditeur"
}
