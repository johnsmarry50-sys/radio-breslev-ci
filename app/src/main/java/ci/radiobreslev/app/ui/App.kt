package ci.radiobreslev.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import ci.radiobreslev.app.data.Book
import ci.radiobreslev.app.data.Category
import ci.radiobreslev.app.data.Radio
import ci.radiobreslev.app.player.PlayerHub
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Tab(val label: String, val icon: ImageVector) {
    Direct("Direct", Icons.Rounded.Radio),
    Pray("Prier", Icons.Rounded.WbTwilight),
    Study("Étudier", Icons.Rounded.AutoStories),
    Library("Livres", Icons.Rounded.LocalLibrary),
    More("Plus", Icons.Rounded.Apps),
}

/** Navigation de l’application : quatre onglets, des pages qui glissent et des feuilles en bas d’écran. */
class Nav {
    var tab by mutableStateOf(Tab.Direct)
    var reader by mutableStateOf<String?>(null)
    var category by mutableStateOf<Category?>(null)
    var book by mutableStateOf<Book?>(null)
    var player by mutableStateOf(false)
    var sheet by mutableStateOf<String?>(null)
    /** Rubriques ouvertes au-dessus des onglets (sidour, musique, calendrier…). */
    val stack = PageStack()

    fun open(ref: String) { book = null; reader = ref }
}

@Composable
fun App(hub: PlayerHub) {
    val nav = remember { Nav() }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // Le titre en cours et l’état du lecteur ne sont mis à jour que lorsque l’écran est visible.
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch { Radio.pollLoop() }
            while (true) {
                hub.refresh()
                delay(1000)
            }
        }
    }

    BackHandler(enabled = nav.player) { nav.player = false }
    BackHandler(enabled = !nav.player && nav.reader != null) { nav.reader = null }
    BackHandler(enabled = !nav.player && nav.reader == null && nav.category != null) { nav.category = null }
    BackHandler(enabled = !nav.player && nav.reader == null && nav.category == null && nav.stack.pages.isNotEmpty()) { nav.stack.pop() }
    BackHandler(enabled = !nav.player && nav.reader == null && nav.category == null && nav.stack.pages.isEmpty() && nav.tab != Tab.Direct) { nav.tab = Tab.Direct }
    BackHandler(enabled = !nav.player && nav.reader == null && nav.category == null && nav.stack.pages.isEmpty() && nav.tab == Tab.Direct) {
        (context as? Activity)?.moveTaskToBack(true)
    }

    Box(Modifier.fillMaxSize().background(C.night)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = nav.tab,
                    transitionSpec = { (fadeIn(tween(260)) + scaleIn(initialScale = 0.98f, animationSpec = tween(260))) togetherWith fadeOut(tween(140)) },
                    label = "tabs",
                ) { tab ->
                    when (tab) {
                        Tab.Direct -> DirectScreen(hub, nav)
                        Tab.Pray -> PrayScreen(nav)
                        Tab.Study -> StudyScreen(nav)
                        Tab.Library -> LibraryScreen(nav)
                        Tab.More -> MoreScreen(nav)
                    }
                }

                PageHost(nav, hub)

                var lastCategory by remember { mutableStateOf<Category?>(null) }
                nav.category?.let { lastCategory = it }
                androidx.compose.animation.AnimatedVisibility(
                    visible = nav.category != null,
                    enter = slideInHorizontally(tween(300)) { it } + fadeIn(tween(300)),
                    exit = slideOutHorizontally(tween(260)) { it } + fadeOut(tween(260)),
                ) {
                    lastCategory?.let { CategoryScreen(it, nav) }
                }

                var lastRef by rememberSaveable { mutableStateOf("") }
                nav.reader?.let { lastRef = it }
                androidx.compose.animation.AnimatedVisibility(
                    visible = nav.reader != null,
                    enter = slideInHorizontally(tween(300)) { it } + fadeIn(tween(300)),
                    exit = slideOutHorizontally(tween(260)) { it } + fadeOut(tween(260)),
                ) {
                    ReaderScreen(lastRef, nav)
                }
            }

            AnimatedVisibility(
                visible = (nav.tab != Tab.Direct || nav.reader != null || nav.category != null || nav.stack.pages.isNotEmpty() || hub.musicMode) &&
                    nav.stack.pages.lastOrNull() != Page.Songs,
                enter = slideInVertically(tween(260)) { it } + fadeIn(),
                exit = slideOutVertically(tween(200)) { it } + fadeOut(),
            ) {
                MiniPlayer(hub) {
                    if (hub.musicMode) { nav.reader = null; nav.category = null; nav.stack.push(Page.Songs) } else nav.player = true
                }
            }
            BottomBar(nav)
        }

        AnimatedVisibility(
            visible = nav.player,
            enter = slideInVertically(tween(340)) { it },
            exit = slideOutVertically(tween(280)) { it },
        ) {
            PlayerScreen(hub, nav)
        }

        nav.book?.let { BookSheet(it, nav) }
        when (nav.sheet) {
            "sleep" -> SleepSheet(hub) { nav.sheet = null }
            "eq" -> EqSheet(hub) { nav.sheet = null }
            "lang" -> LangSheet { nav.sheet = null }
        }
    }
}

@Composable
private fun BottomBar(nav: Nav) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(C.Night)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val shape = RoundedCornerShape(24.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(C.Surface3, C.Surface)))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)), shape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { t ->
                val on = t == nav.tab && nav.reader == null && nav.category == null
                val pill by animateColorAsState(if (on) C.Gold.copy(alpha = 0.18f) else Color.Transparent, tween(240), label = "pill")
                val fg by animateColorAsState(if (on) C.Gold else C.Muted, tween(240), label = "fg")
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            nav.reader = null
                            nav.category = null
                            nav.stack.clear()
                            nav.tab = t
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(pill).padding(horizontal = 18.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(t.icon, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(t.label, color = fg, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MiniPlayer(hub: PlayerHub, onOpen: () -> Unit) {
    val track = Radio.now
    val song = hub.song
    Row(
        Modifier
            .fillMaxWidth()
            .background(C.Night)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpen)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverImage(
                song?.cover ?: track?.cover ?: Radio.STATION_COVER,
                Modifier.size(48.dp).shadow(8.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song?.title ?: track?.title?.ifBlank { null } ?: Radio.STATION,
                    color = C.Ink, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EqBars(hub.isPlaying)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        song?.artist ?: track?.artist?.ifBlank { null } ?: "En direct",
                        color = C.Gold, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        PlayButton3D(playing = hub.isPlaying, busy = hub.busy, size = 50.dp) { hub.toggle() }
    }
}
