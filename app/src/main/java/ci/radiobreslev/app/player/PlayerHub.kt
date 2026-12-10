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
    }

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
