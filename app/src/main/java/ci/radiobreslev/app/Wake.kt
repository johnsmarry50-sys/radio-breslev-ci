package ci.radiobreslev.app

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import ci.radiobreslev.app.data.RadioSchedule
import ci.radiobreslev.app.ui.C as Palette
import ci.radiobreslev.app.ui.RadioTheme
import ci.radiobreslev.app.ui.Serif
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Réveil radio : à l’heure choisie, le téléphone joue le direct (son d’alarme) en montant doucement.
 * Sans Internet, ou quand la radio est fermée (Chabbat, chaque nuit de minuit à 1 h), la sonnerie d’alarme du téléphone retentit.
 */
class WakeService : Service() {
    companion object {
        const val ACTION_RING = "ci.radiobreslev.app.REVEIL"
        const val ACTION_STOP = "ci.radiobreslev.app.REVEIL_STOP"
        const val ACTION_SNOOZE = "ci.radiobreslev.app.REVEIL_PLUS_TARD"
        private const val NOTIF = 7400
        private const val MAX_MS = 30 * 60_000L

        @Volatile
        var instance: WakeService? = null
            private set

        /** « connexion », « radio » ou « sonnerie », pour l’écran de réveil. */
        var mode by mutableStateOf("")
            private set

        fun send(context: Context, action: String) {
            context.startService(Intent(context, WakeService::class.java).setAction(action))
        }

        /** Arrête la sonnerie tout de suite (même processus), sinon par message au service. */
        fun stopNow(context: Context) {
            val s = instance
            if (s != null) s.finish() else send(context, ACTION_STOP)
        }

        /** « 10 minutes de plus » tout de suite. */
        fun snoozeNow(context: Context) {
            val s = instance
            if (s != null) s.snooze() else send(context, ACTION_SNOOZE)
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private var exo: ExoPlayer? = null
    private var tone: MediaPlayer? = null
    private var step = 0
    private var ringing = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        Alarms.init(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> finish()
            ACTION_SNOOZE -> snooze()
            else -> ring()
        }
        return START_NOT_STICKY
    }

    private fun ring() {
        val now = System.currentTimeMillis()
        val snooze = AlarmPrefs.snoozeAt
        val wasSnooze = snooze > 0 && kotlin.math.abs(now - snooze) < 3 * 60_000L
        if (snooze in 1..(now + 60_000L)) AlarmPrefs.setSnooze(0L)
        // Réveil « une seule fois » : il se désactive après avoir sonné.
        if (!wasSnooze && AlarmPrefs.days.isEmpty()) AlarmPrefs.setWake(false)
        Alarms.scheduleWake(this)

        startInForeground(if (AlarmPrefs.radio) "Connexion à la radio…" else "C’est l’heure !")
        if (ringing) return
        ringing = true
        if (AlarmPrefs.radio && RadioSchedule.isOpen(now)) startRadio() else startTone()
        main.postDelayed({ finish() }, MAX_MS)
    }

    private fun startInForeground(text: String) {
        val full = PendingIntent.getActivity(
            this, 7401, Intent(this, WakeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun action(a: String, req: Int) = PendingIntent.getService(
            this, req, Intent(this, WakeService::class.java).setAction(a),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(this, Alarms.CH_WAKE)
            .setSmallIcon(R.drawable.ic_stat_flamme)
            .setContentTitle("Réveil radio · ${SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date())}")
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .addAction(0, "Arrêter", action(ACTION_STOP, 7402))
            .addAction(0, "10 minutes de plus", action(ACTION_SNOOZE, 7403))
            .build()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        ServiceCompat.startForeground(this, NOTIF, n, type)
    }

    private fun startRadio() {
        mode = "connexion"
        io.execute {
            val url = Net.resolveStream(Config.STREAM_PLAYLIST)
            main.post {
                if (!ringing) return@post
                if (url == null) { startTone(); return@post }
                val p = ExoPlayer.Builder(this).build()
                exo = p
                p.setAudioAttributes(
                    AudioAttributes.Builder().setUsage(C.USAGE_ALARM).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                    false,
                )
                p.setWakeMode(C.WAKE_MODE_NETWORK)
                p.volume = if (AlarmPrefs.rising) 0.12f else 1f
                p.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) { startTone() }
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying && mode != "radio") {
                            mode = "radio"
                            startInForeground("Radio Breslev Côte d’Ivoire en direct")
                        }
                    }
                })
                p.setMediaItem(MediaItem.fromUri(url))
                p.prepare()
                p.play()
                rise()
                // Pas de son au bout de 25 secondes : la sonnerie prend le relais.
                main.postDelayed({ if (ringing && exo?.isPlaying != true) startTone() }, 25_000)
            }
        }
    }

    private fun startTone() {
        if (!ringing || tone != null) return
        exo?.release()
        exo = null
        mode = "sonnerie"
        startInForeground("C’est l’heure ! (sonnerie du téléphone)")
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setDataSource(this, uri)
            mp.isLooping = true
            mp.prepare()
            val v = if (AlarmPrefs.rising) 0.12f else 1f
            mp.setVolume(v, v)
            mp.start()
            tone = mp
            step = 0
            rise()
        } catch (e: Exception) {
            tone = null
        }
    }

    /** Son qui monte doucement pendant 30 secondes. */
    private fun rise() {
        if (!AlarmPrefs.rising) return
        main.removeCallbacks(riseRun)
        step = 0
        main.post(riseRun)
    }

    private val riseRun = object : Runnable {
        override fun run() {
            if (!ringing) return
            step++
            val v = (0.12f + 0.88f * step / 30f).coerceAtMost(1f)
            exo?.volume = v
            tone?.setVolume(v, v)
            if (step < 30) main.postDelayed(this, 1000)
        }
    }

    fun snooze() {
        AlarmPrefs.setSnooze(System.currentTimeMillis() + 10 * 60_000L)
        Alarms.scheduleWake(this)
        finish()
    }

    fun finish() {
        ringing = false
        mode = ""
        main.removeCallbacksAndMessages(null)
        exo?.release()
        exo = null
        try { tone?.stop() } catch (e: Exception) { }
        tone?.release()
        tone = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        ringing = false
        main.removeCallbacksAndMessages(null)
        exo?.release()
        tone?.release()
        io.shutdownNow()
        instance = null
        mode = ""
        super.onDestroy()
    }

    val isRinging: Boolean get() = ringing
}

/** Écran de réveil, affiché par-dessus l’écran de verrouillage. */
class WakeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            RadioTheme {
                WakeScreen(
                    onStop = { WakeService.stopNow(this); finish() },
                    onSnooze = { WakeService.snoozeNow(this); finish() },
                    onListen = {
                        WakeService.stopNow(this)
                        startActivity(Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_LISTEN, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        finish()
                    },
                    onGone = { finish() },
                )
            }
        }
    }
}

@Composable
private fun WakeScreen(onStop: () -> Unit, onSnooze: () -> Unit, onListen: () -> Unit, onGone: () -> Unit) {
    val time by produceState(SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date())) {
        while (true) {
            value = SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date())
            kotlinx.coroutines.delay(5_000)
        }
    }
    // Le réveil a été arrêté ailleurs (notification) : l’écran se ferme.
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1_500)
        while (WakeService.instance != null) kotlinx.coroutines.delay(1_000)
        onGone()
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF3A1E0C), Palette.Night))), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            androidx.compose.foundation.Image(painterResource(R.drawable.flamme), contentDescription = null, modifier = Modifier.size(90.dp))
            Text(time, fontSize = 76.sp, color = Color.White, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 12.dp))
            Text("בֹּקֶר טוֹב", fontFamily = Serif, fontSize = 30.sp, color = Palette.GoldLight)
            Text("Bonjour ! Modé ani léfanékha…", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            Text(
                when (WakeService.mode) {
                    "radio" -> "Radio Breslev Côte d’Ivoire en direct"
                    "connexion" -> "Connexion à la radio…"
                    "sonnerie" -> "Sonnerie du téléphone (radio fermée ou pas de connexion)"
                    else -> ""
                },
                color = Palette.Gold, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp),
            )
            Spacer(Modifier.height(36.dp))
            WakeButton("Arrêter", gold = true, onClick = onStop)
            WakeButton("10 minutes de plus", gold = false, onClick = onSnooze)
            WakeButton("Continuer avec la radio", gold = false, onClick = onListen)
        }
    }
}

@Composable
private fun WakeButton(text: String, gold: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).height(60.dp).clip(RoundedCornerShape(20.dp))
            .background(if (gold) Palette.gold else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.06f))))
            .border(1.dp, if (gold) Palette.Gold else Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (gold) Palette.Night else Color.White, style = MaterialTheme.typography.titleMedium) }
}
