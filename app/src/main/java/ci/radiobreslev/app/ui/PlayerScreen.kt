package ci.radiobreslev.app.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ci.radiobreslev.app.data.Prefs
import ci.radiobreslev.app.data.Radio
import ci.radiobreslev.app.data.Translate
import ci.radiobreslev.app.player.PlayerHub
import kotlinx.coroutines.launch

/** Lecteur plein écran : grande pochette 3D, fond flou aux couleurs de la pochette. */
@Composable
fun PlayerScreen(hub: PlayerHub, nav: Nav) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val track = Radio.now
    val cover = track?.cover ?: Radio.STATION_COVER

    Box(Modifier.fillMaxSize().background(C.Night).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
        if (Build.VERSION.SDK_INT >= 31) {
            CoverImage(cover, Modifier.fillMaxSize().graphicsLayer { alpha = 0.45f }.blur(60.dp))
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xCC1D2C5A), Color(0xE610182D), C.Night)),
            ),
        )
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { nav.player = false }) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Réduire", tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.weight(1f))
                LivePill()
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { shareText(context, Links.SHARE_TEXT) }) {
                    Icon(Icons.Rounded.IosShare, contentDescription = "Partager", tint = Color.White)
                }
            }
            Cover3D(
                url = cover, playing = hub.isPlaying,
                modifier = Modifier.fillMaxWidth(0.86f).aspectRatio(1f).padding(top = 26.dp, bottom = 8.dp),
            )
            Spacer(Modifier.height(26.dp))
            Text(
                track?.title?.ifBlank { null } ?: Radio.STATION,
                style = MaterialTheme.typography.headlineMedium, color = Color.White,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                track?.artist?.ifBlank { null } ?: "En direct depuis Abidjan",
                style = MaterialTheme.typography.titleMedium, color = C.Gold,
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp),
            )
            TrackProgress(track, Modifier.padding(top = 22.dp))
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundAction(Icons.Rounded.Bedtime, "Minuteur", active = hub.sleepAt > 0) { nav.sheet = "sleep" }
                val liked = Prefs.isLiked(track)
                RoundAction(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "J’aime", active = liked, tint = if (liked) C.Heart else C.Ink) {
                    track?.let { if (Prefs.toggleLike(it)) toast(context, "Ajouté à vos titres aimés") }
                }
                PlayButton3D(playing = hub.isPlaying && !hub.musicMode, busy = hub.busy && !hub.musicMode, size = 92.dp) { hub.toggleLive() }
                RoundAction(Icons.Rounded.GraphicEq, "Égaliseur") { nav.sheet = "eq" }
                RoundAction(Icons.AutoMirrored.Rounded.Send, "Envoyer l’application") { scope.launch { shareApk(context) } }
            }
            Text(
                hub.status, color = if (hub.error || hub.retry > 0) Color(0xFFFF9D93) else Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp),
            )
            if (hub.sleepAt > 0) {
                Text(
                    "La radio s’arrêtera dans ${maxOf(1L, (hub.sleepAt - System.currentTimeMillis() + 59_999) / 60_000)} min",
                    color = C.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(Modifier.height(30.dp))
            Text("Radio Breslev Côte d’Ivoire · en direct depuis Abidjan", color = Color.White.copy(alpha = 0.5f), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(20.dp))
        }
    }
}

/* ---------------------------------------------------------------- feuilles */

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepSheet(hub: PlayerHub, onClose: () -> Unit) {
    val context = LocalContext.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = state, containerColor = C.Surface) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
            Text("Minuteur de sommeil", style = MaterialTheme.typography.headlineSmall, color = C.Ink)
            Text("La radio baisse doucement puis s’arrête.", style = MaterialTheme.typography.bodyMedium, color = C.Muted, modifier = Modifier.padding(top = 4.dp))
            FlowRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(15, 30, 45, 60, 90, 120).forEach { m ->
                    Choice(if (m < 60) "$m min" else "${m / 60}${if (m % 60 == 30) ",5" else ""} h", selected = false) {
                        hub.setSleep(m)
                        toast(context, "La radio s’arrêtera dans " + if (m < 60) "$m min" else "${m / 60}${if (m % 60 == 30) ",5" else ""} h")
                        onClose()
                    }
                }
            }
            if (hub.sleepAt > 0) {
                Choice("Désactiver le minuteur", selected = false, modifier = Modifier.padding(top = 14.dp).fillMaxWidth()) {
                    hub.setSleep(0)
                    toast(context, "Minuteur désactivé")
                    onClose()
                }
            }
        }
    }
}

private val EQ_FR = mapOf(
    "Normal" to "Normal", "Classical" to "Classique", "Dance" to "Danse", "Flat" to "Plat", "Folk" to "Folk",
    "Heavy Metal" to "Métal", "Hip Hop" to "Hip-hop", "Jazz" to "Jazz", "Pop" to "Pop", "Rock" to "Rock",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqSheet(hub: PlayerHub, onClose: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val info = remember { hub.eqInfo() }
    var current by remember { mutableStateOf(info.current) }
    ModalBottomSheet(onDismissRequest = onClose, sheetState = state, containerColor = C.Surface) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
            Text("Égaliseur", style = MaterialTheme.typography.headlineSmall, color = C.Ink)
            if (!info.ok || info.presets.isEmpty()) {
                Text(
                    "L’égaliseur sera disponible dès que la radio joue. Lancez l’écoute puis réessayez.",
                    style = MaterialTheme.typography.bodyMedium, color = C.Muted, modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                Text("Choisissez un réglage du son. Il est gardé pour vos prochaines écoutes.", style = MaterialTheme.typography.bodyMedium, color = C.Muted, modifier = Modifier.padding(top = 4.dp))
                FlowRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Choice("Désactivé", selected = current < 0) { current = -1; hub.setEq(-1) }
                    info.presets.forEachIndexed { i, p ->
                        Choice(EQ_FR[p] ?: p, selected = current == i) { current = i; hub.setEq(i) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LangSheet(onClose: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = state, containerColor = C.Surface) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 30.dp).verticalScroll(rememberScrollState())) {
            Text("Langue de traduction", style = MaterialTheme.typography.headlineSmall, color = C.Ink)
            Text(
                "Les textes d’étude sont traduits par Google dans la langue choisie, quand Sefaria n’a pas de traduction dans cette langue.",
                style = MaterialTheme.typography.bodyMedium, color = C.Muted, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )
            Translate.langs.forEach { l ->
                val on = Prefs.lang == l.code
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (on) C.Gold.copy(alpha = 0.16f) else C.Surface2)
                        .border(1.dp, if (on) C.Gold else C.Line, RoundedCornerShape(16.dp))
                        .clickable { Prefs.updateLang(l.code); onClose() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(if (on) C.gold else Brush.linearGradient(listOf(C.Surface3, C.Surface3))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(l.code.uppercase(), color = if (on) C.Night else C.Ink, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(l.native, color = C.Ink, style = MaterialTheme.typography.titleMedium)
                        Text(l.fr, color = C.Muted, style = MaterialTheme.typography.labelMedium)
                    }
                    if (on) Icon(Icons.Rounded.Check, contentDescription = null, tint = C.Gold)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Traduction automatique", color = C.Ink, style = MaterialTheme.typography.titleMedium)
                    Text("Traduire les textes dès leur ouverture", color = C.Muted, style = MaterialTheme.typography.labelMedium)
                }
                Switch(
                    checked = Prefs.autoTranslate, onCheckedChange = { Prefs.updateAuto(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = C.Night, checkedTrackColor = C.Gold),
                )
            }
        }
    }
}

@Composable
fun Choice(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) C.gold else Brush.linearGradient(listOf(C.Surface3, C.Surface2)))
            .border(1.dp, if (selected) C.Gold else C.Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) C.Night else C.Ink, style = MaterialTheme.typography.labelLarge)
    }
}
