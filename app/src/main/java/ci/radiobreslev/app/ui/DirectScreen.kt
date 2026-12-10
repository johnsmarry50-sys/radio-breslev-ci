package ci.radiobreslev.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ci.radiobreslev.app.R
import ci.radiobreslev.app.data.Prefs
import ci.radiobreslev.app.data.Radio
import ci.radiobreslev.app.data.Track
import ci.radiobreslev.app.player.PlayerHub
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun DirectScreen(hub: PlayerHub, nav: Nav) {
    val context = LocalContext.current
    val track = Radio.now
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item { TopHeader(hub, nav) }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    LivePill()
                    Spacer(Modifier.weight(1f))
                    AbidjanClock()
                }
                Cover3D(
                    url = track?.cover ?: Radio.STATION_COVER,
                    playing = hub.isPlaying,
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .aspectRatio(1f)
                        .padding(top = 22.dp, bottom = 10.dp)
                        .clickable { nav.player = true },
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    track?.title?.ifBlank { null } ?: Radio.STATION,
                    style = MaterialTheme.typography.headlineMedium, color = C.Ink,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track?.artist?.ifBlank { null } ?: "Musique, Torah et prières depuis Abidjan",
                    style = MaterialTheme.typography.titleMedium, color = C.Gold,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
                TrackProgress(track, Modifier.padding(top = 18.dp))
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoundAction(Icons.Rounded.Bedtime, "Minuteur de sommeil", active = hub.sleepAt > 0) { nav.sheet = "sleep" }
                    val liked = Prefs.isLiked(track)
                    RoundAction(
                        if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "J’aime ce titre",
                        active = liked, tint = if (liked) C.Heart else C.Ink,
                    ) {
                        track?.let { if (Prefs.toggleLike(it)) toast(context, "Ajouté à vos titres aimés") }
                    }
                    PlayButton3D(playing = hub.isPlaying && !hub.musicMode, busy = hub.busy && !hub.musicMode, size = 88.dp) { hub.toggleLive() }
                    RoundAction(Icons.Rounded.GraphicEq, "Égaliseur") { nav.sheet = "eq" }
                    RoundAction(Icons.Rounded.IosShare, "Partager") { shareText(context, Links.SHARE_TEXT) }
                }
                Text(
                    hub.status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hub.error || hub.retry > 0) Color(0xFFFF9D93) else C.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }

        item { OnAirCard(nav) }
        item { SongsCard(hub, nav) }
        item { WeekCard(nav, Modifier.padding(top = 8.dp)) }

        if (Radio.history.isNotEmpty()) {
            item { SectionTitle("Passés à l’antenne", Modifier.padding(horizontal = 20.dp)) }
            item {
                CoverFlow(Radio.history, itemWidth = 150.dp) { t -> HistoryCard(t) }
            }
        }

        item { SectionTitle("La famille de la radio", Modifier.padding(horizontal = 20.dp)) }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FamilyTile(Modifier.weight(1f), "Groupe WhatsApp", "Nouvelles et rendez-vous", image = R.drawable.whatsapp_groupe) {
                    openUrl(context, Links.GROUP, false)
                }
                FamilyTile(Modifier.weight(1f), "TikTok", "Les chants de David Ben Avraham", image = R.drawable.tiktok) {
                    openUrl(context, Links.TIKTOK, false)
                }
                FamilyTile(Modifier.weight(1f), "Faire un don", "Garder la radio en ligne", image = null) {
                    nav.tab = Tab.More
                }
            }
        }

        item {
            Card3D(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 26.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("À propos de la radio", style = MaterialTheme.typography.titleLarge, color = C.Ink)
                    Text(
                        "Le cœur battant de la communauté juive ivoirienne : une musique qui élève l’âme, une Torah qui éclaire chaque pas, une espérance qui ne s’éteint jamais. Ici, on chante, on apprend, on partage.",
                        style = MaterialTheme.typography.bodyMedium, color = C.Muted, modifier = Modifier.padding(top = 8.dp),
                    )
                    Row(
                        Modifier.padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).clickable { openUrl(context, Links.SITE, true) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("radiobreslevci.com", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = C.Gold, modifier = Modifier.padding(start = 4.dp).size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun TopHeader(hub: PlayerHub, nav: Nav) {
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(42.dp).shadow(10.dp, RoundedCornerShape(13.dp)).clip(RoundedCornerShape(13.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF3A2410), Color(0xFF161210)))),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.flamme), contentDescription = null, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Radio Breslev", style = MaterialTheme.typography.titleLarge, color = C.Ink, maxLines = 1)
            Text("Côte d’Ivoire", style = MaterialTheme.typography.labelMedium, color = C.Gold)
        }
        if (hub.sleepAt > 0) {
            val left by produceState(0L, hub.sleepAt) {
                while (true) {
                    value = hub.sleepAt - System.currentTimeMillis()
                    delay(15_000)
                }
            }
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(C.Gold.copy(alpha = 0.18f)).clickable { nav.sheet = "sleep" }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Bedtime, contentDescription = "Minuteur", tint = C.Gold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("${maxOf(1L, (left + 59_999) / 60_000)} min", color = C.Gold, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun AbidjanClock() {
    val time by produceState("") {
        val f = SimpleDateFormat("HH:mm", Locale.FRANCE).apply { timeZone = TimeZone.getTimeZone("Africa/Abidjan") }
        while (true) {
            value = f.format(Date())
            delay(10_000)
        }
    }
    Text("Abidjan · $time", color = C.Muted, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun HistoryCard(t: Track) {
    Column {
        CoverImage(
            t.cover,
            Modifier.fillMaxWidth().aspectRatio(1f).shadow(16.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)),
        )
        Text(t.title, color = C.Ink, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
        Text(
            listOfNotNull(t.artist.ifBlank { null }, hourOf(t.start)).joinToString(" · "),
            color = C.Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun hourOf(t: Long): String? = if (t <= 0) null else SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(t))

@Composable
private fun FamilyTile(modifier: Modifier, title: String, text: String, image: Int?, onClick: () -> Unit) {
    Card3D(modifier.height(158.dp), onClick = onClick) {
        Column(Modifier.padding(14.dp)) {
            if (image != null) {
                Image(painterResource(image), contentDescription = null, modifier = Modifier.size(44.dp))
            } else {
                IconBadge(Icons.Rounded.VolunteerActivism, size = 44.dp)
            }
            Text(title, color = C.Ink, style = MaterialTheme.typography.titleSmall, maxLines = 2, modifier = Modifier.padding(top = 10.dp))
            Text(text, color = C.Muted, style = MaterialTheme.typography.labelSmall, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Petites barres animées « en cours de lecture ». */
@Composable
fun EqBars(active: Boolean) {
    val t = rememberInfiniteTransition(label = "eq")
    val h = listOf(0, 300, 600).map { delayMs ->
        t.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(520, delayMillis = delayMs), RepeatMode.Reverse),
            label = "bar",
        )
    }
    Row(Modifier.height(11.dp), verticalAlignment = Alignment.Bottom) {
        h.forEach { v ->
            Box(
                Modifier
                    .padding(end = 2.dp)
                    .width(3.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleY = if (active) v.value else 0.3f
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(CircleShape)
                    .background(C.Gold),
            )
        }
    }
}
