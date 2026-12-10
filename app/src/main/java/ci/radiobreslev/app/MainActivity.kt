package ci.radiobreslev.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ci.radiobreslev.app.data.Http
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.data.Store
import ci.radiobreslev.app.data.Wellness
import ci.radiobreslev.app.data.Prefs
import ci.radiobreslev.app.player.PlayerHub
import ci.radiobreslev.app.ui.App
import ci.radiobreslev.app.ui.RadioTheme
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade

/** Application native (Jetpack Compose) : la radio joue dans PlaybackService, même écran éteint. */
class MainActivity : ComponentActivity() {

    companion object {
        /** Ouvre l’application et lance le direct (bouton « Continuer avec la radio » du réveil). */
        const val EXTRA_LISTEN = "ecouter"
    }

    private lateinit var hub: PlayerHub

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        Http.init(applicationContext)
        Prefs.init(applicationContext)
        Store.init(applicationContext)
        Local.init(applicationContext)
        Wellness.init(applicationContext)
        Alarms.rescheduleAll(applicationContext)
        // Pochettes RadioKing : chargement par le même client réseau que l’application, avec cache.
        SingletonImageLoader.setSafe { ctx ->
            ImageLoader.Builder(ctx)
                .components { add(OkHttpNetworkFetcherFactory(Http.client)) }
                .crossfade(true)
                .build()
        }
        hub = PlayerHub(this)
        if (intent?.getBooleanExtra(EXTRA_LISTEN, false) == true) hub.play()
        setContent {
            RadioTheme {
                App(hub)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        hub.connect()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_LISTEN, false)) hub.playLive()
    }

    override fun onResume() {
        super.onResume()
        // Le réveil sonne pendant que l’on ouvre l’application : on montre l’écran pour l’arrêter.
        if (WakeService.instance?.isRinging == true) {
            startActivity(android.content.Intent(this, WakeActivity::class.java))
        }
    }

    override fun onStop() {
        hub.disconnect()
        super.onStop()
    }
}
