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
        // Pochettes RadioKing : chargement par le même client réseau que l’application, avec cache.
        SingletonImageLoader.setSafe { ctx ->
            ImageLoader.Builder(ctx)
                .components { add(OkHttpNetworkFetcherFactory(Http.client)) }
                .crossfade(true)
                .build()
        }
        hub = PlayerHub(this)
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

    override fun onStop() {
        hub.disconnect()
        super.onStop()
    }
}
