package ci.radiobreslev.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.json.JSONArray
import org.json.JSONObject

data class Track(
    val title: String,
    val artist: String,
    val cover: String,
    val start: Long,
    val end: Long,
)

/** Le direct RadioKing : titre en cours et titres passés à l’antenne, avec leurs pochettes. */
object Radio {
    const val STATION = "Radio Breslev Côte d’Ivoire"
    private const val NOW = "https://api.radioking.io/widget/radio/breslev-cote-divoire/track/current"
    private const val HISTORY = "https://api.radioking.io/widget/radio/breslev-cote-divoire/track/ckoi?limit=15"

    /** Pochette par défaut envoyée par RadioKing (la flamme). */
    const val STATION_COVER =
        "https://image.radioking.io/radios/930386/coverdefault/a2982c87-45b3-4138-b5fe-c2f359769c50.png"

    var now by mutableStateOf<Track?>(null)
        private set
    var history by mutableStateOf<List<Track>>(emptyList())
        private set
    var online by mutableStateOf(true)
        private set

    private var lastKey = ""

    /** Interroge RadioKing tant que l’écran est visible, au rythme des changements de titre. */
    suspend fun pollLoop() {
        while (currentCoroutineContext().isActive) {
            var next = 25_000L
            try {
                val j = JSONObject(Http.get(NOW))
                val t = Track(
                    title = j.str("title"),
                    artist = j.str("artist"),
                    cover = j.str("cover").ifBlank { STATION_COVER },
                    start = parseTime(j.str("started_at")),
                    end = parseTime(j.str("end_at")),
                )
                now = t
                online = true
                if (t.end > 0) next = (t.end - System.currentTimeMillis() + 2_500L).coerceIn(6_000L, 30_000L)
                val key = t.title + "|" + t.artist
                if (key != lastKey) {
                    lastKey = key
                    loadHistory()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                online = false
                next = 20_000L
            }
            delay(next)
        }
    }

    private suspend fun loadHistory() {
        try {
            val arr = JSONArray(Http.get(HISTORY))
            val current = now
            history = (0 until arr.length())
                .mapNotNull { arr.optJSONObject(it) }
                .filter { it.str("type") != "ad" && it.str("title").isNotBlank() }
                .map {
                    Track(
                        title = it.str("title"),
                        artist = it.str("artist"),
                        cover = it.str("cover_url").ifBlank { it.str("cover") }.ifBlank { STATION_COVER },
                        start = parseTime(it.str("started_at")),
                        end = parseTime(it.str("end_at")),
                    )
                }
                .filter { current == null || !(it.title == current.title && it.artist == current.artist) }
                .take(12)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // L’historique est facultatif : on garde l’ancien.
        }
    }
}
