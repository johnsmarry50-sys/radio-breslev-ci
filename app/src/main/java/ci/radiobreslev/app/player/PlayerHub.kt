package ci.radiobreslev.app.player

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import ci.radiobreslev.app.PlaybackService
import ci.radiobreslev.app.data.Music
import ci.radiobreslev.app.data.Song
import com.google.common.util.concurrent.ListenableFuture
import org.json.JSONObject

data class EqInfo(val ok: Boolean, val presets: List<String>, val current: Int)

/** Relie l’interface au service de lecture (Media3) : lecture, pause, minuteur, égaliseur. */
class PlayerHub(private val context: Context) {
    var isPlaying by mutableStateOf(false)
        private set
    var wantPlay by mutableStateOf(false)
        private set
    var error by mutableStateOf(false)
        private set
    var retry by mutableIntStateOf(0)
        private set
    var sleepAt by mutableLongStateOf(0L)
        private set

    /* Chants de la bibliothèque musicale */
    var musicMode by mutableStateOf(false)
        private set
    var songIndex by mutableIntStateOf(-1)
        private set
    var position by mutableLongStateOf(0L)
        private set
    var duration by mutableLongStateOf(0L)
        private set
    var queue by mutableStateOf(listOf<Song>())
        private set
    private var pendingSongs: Pair<List<Song>, Int>? = null

    val song: Song? get() = if (musicMode) queue.ifEmpty { Music.songs }.getOrNull(songIndex) else null

    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingPlay = false

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = refresh()
    }

    fun connect() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val f = MediaController.Builder(context, token).buildAsync()
        future = f
        f.addListener({
            if (future !== f) return@addListener
            controller = try { f.get() } catch (e: Exception) { null }
            controller?.addListener(listener)
            pendingSongs?.let { (list, i) ->
                pendingSongs = null
                playSongs(list, i)
            }
            if (pendingPlay) {
                pendingPlay = false
                controller?.play()
            }
            refresh()
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        controller?.removeListener(listener)
        controller = null
        future?.let { MediaController.releaseFuture(it) }
        future = null
    }

    fun refresh() {
        val c = controller
        val s = PlaybackService.instance
        isPlaying = c?.isPlaying == true
        wantPlay = c?.playWhenReady == true || pendingPlay
        error = c?.playerError != null
        retry = s?.retry ?: 0
        sleepAt = s?.sleepAt ?: 0L
        musicMode = s?.music == true
        if (musicMode && c != null) {
            songIndex = c.currentMediaItemIndex
            position = c.currentPosition.coerceAtLeast(0L)
            val d = c.duration
            duration = if (d == androidx.media3.common.C.TIME_UNSET || d < 0) 0L else d
        }
    }

    /** Joue les chants à partir de {@code index} (la notification permet de passer d’un chant à l’autre). */
    fun playSongs(list: List<Song>, index: Int) {
        val s = PlaybackService.instance
        if (s == null || controller == null) {
            pendingSongs = list to index
            return
        }
        queue = list
        s.playMusic(list.map { arrayOf(it.url, it.title, it.artist, it.artwork) }.toTypedArray(), index)
        musicMode = true
        songIndex = index
        wantPlay = true
    }

    /** Revient au direct de la radio et le lance. */
    fun playLive() {
        val s = PlaybackService.instance
        if (s != null && s.music) {
            s.backToLive()
            musicMode = false
            wantPlay = true
        } else {
            play()
        }
    }

    /** Bouton du direct : en mode chants, il ramène au direct ; sinon lecture ou pause. */
    fun toggleLive() = if (musicMode) playLive() else toggle()

    fun next() { controller?.seekToNextMediaItem() }
    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 4000) c.seekTo(0) else c.seekToPreviousMediaItem()
    }
    fun seekTo(ms: Long) { controller?.seekTo(ms); position = ms }

    fun play() {
        val c = controller
        if (c == null) pendingPlay = true else c.play()
        wantPlay = true
    }

    fun pause() {
        pendingPlay = false
        controller?.pause()
        wantPlay = false
    }

    fun toggle() = if (wantPlay || isPlaying) pause() else play()

    val busy: Boolean get() = wantPlay && !isPlaying

    val status: String
        get() = when {
            musicMode && isPlaying -> "Chants de la radio · touchez pour revenir au direct"
            musicMode -> "Touchez pour revenir au direct"
            isPlaying -> "En direct depuis Abidjan"
            wantPlay && (error || retry > 0) -> "En attente d’Internet (essai n° ${maxOf(1, retry)})"
            wantPlay -> "Connexion au direct…"
            error -> "Impossible d’écouter la radio. Vérifiez votre connexion."
            else -> "Appuyez pour écouter le direct"
        }

    fun setSleep(minutes: Int) {
        PlaybackService.instance?.setSleep(minutes)
        refresh()
    }

    fun eqInfo(): EqInfo = try {
        val j = JSONObject(PlaybackService.instance?.eqJson() ?: "{}")
        val arr = j.optJSONArray("presets")
        EqInfo(
            ok = j.optBoolean("ok"),
            presets = if (arr == null) emptyList() else (0 until arr.length()).map { arr.optString(it) },
            current = j.optInt("current", -1),
        )
    } catch (e: Exception) {
        EqInfo(false, emptyList(), -1)
    }

    fun setEq(preset: Int) {
        PlaybackService.instance?.setEq(preset)
    }
}
