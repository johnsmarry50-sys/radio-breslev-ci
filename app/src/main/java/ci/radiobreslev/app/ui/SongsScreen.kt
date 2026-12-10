package ci.radiobreslev.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ci.radiobreslev.app.data.Music
import ci.radiobreslev.app.data.Song
import ci.radiobreslev.app.player.PlayerHub
import java.text.Normalizer

private fun plain(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('’', '\'').lowercase()

@Composable
fun SongsScreen(hub: PlayerHub, nav: Nav) {
    val songs = remember { Music.songs }
    var query by rememberSaveable { mutableStateOf("") }
    val q = plain(query.trim())
    val shown = if (q.isEmpty()) songs else songs.filter { plain(it.title).contains(q) || plain(it.artist).contains(q) }

    ModulePage("Musique", nav, he = "שירים") {
        item { NowPlaying(hub) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPill("Tout écouter", Icons.Rounded.SkipNext, Modifier.weight(1f)) { hub.playSongs(songs, 0) }
                ActionPill("Au hasard", Icons.Rounded.Shuffle, Modifier.weight(1f)) { hub.playSongs(songs, songs.indices.random()) }
            }
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Chercher un chant", color = C.Muted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = C.Muted) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Effacer", tint = C.Muted) } },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = C.Gold, unfocusedBorderColor = C.Line, cursorColor = C.Gold,
                    focusedTextColor = C.Ink, unfocusedTextColor = C.Ink,
                    focusedContainerColor = C.Surface, unfocusedContainerColor = C.Surface,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
        item {
            Text(
                "${shown.size} chant${if (shown.size > 1) "s" else ""} · la notification permet de passer d’un chant à l’autre",
                color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
        items(shown, key = { it.id }) { s ->
            SongRow(s, current = hub.song?.id == s.id, playing = hub.isPlaying) { hub.playSongs(songs, songs.indexOf(s)) }
        }
    }
}

@Composable
private fun ActionPill(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(48.dp).clip(RoundedCornerShape(16.dp)).background(C.gold).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = C.Night, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = C.Night, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SongRow(s: Song, current: Boolean, playing: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).background(if (current) C.Gold.copy(alpha = 0.08f) else androidx.compose.ui.graphics.Color.Transparent)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverImage(s.cover, Modifier.size(54.dp).shadow(8.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, color = if (current) C.Gold else C.Ink, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(s.artist, color = C.Muted, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (current) EqBars(playing)
    }
}

@Composable
private fun NowPlaying(hub: PlayerHub) {
    val s = hub.song
    Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), corner = 26.dp) {
        Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (s == null) {
                Text("La bibliothèque musicale de la radio", style = MaterialTheme.typography.titleLarge, color = C.Ink, textAlign = TextAlign.Center)
                Text(
                    "Les chants de David Ben Avraham, à écouter quand vous voulez. Touchez un titre : il continue écran éteint, et la notification permet de passer au suivant.",
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
                )
                return@Column
            }
            Cover3D(s.cover, playing = hub.isPlaying, modifier = Modifier.fillMaxWidth(0.62f).aspectRatio(1f).padding(vertical = 8.dp))
            Text(s.title, style = MaterialTheme.typography.headlineSmall, color = C.Ink, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
            Text(s.artist, style = MaterialTheme.typography.titleSmall, color = C.Gold, textAlign = TextAlign.Center, maxLines = 1)
            var drag by remember { mutableStateOf<Float?>(null) }
            val dur = hub.duration.toFloat()
            if (dur > 0f) {
                Slider(
                    value = (drag ?: hub.position.toFloat()).coerceIn(0f, dur),
                    onValueChange = { drag = it },
                    onValueChangeFinished = { drag?.let { hub.seekTo(it.toLong()) }; drag = null },
                    valueRange = 0f..dur,
                    colors = SliderDefaults.colors(thumbColor = C.Gold, activeTrackColor = C.Gold, inactiveTrackColor = C.Line),
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(mmss((drag ?: hub.position.toFloat()).toLong()), color = C.Muted, style = MaterialTheme.typography.labelSmall)
                    Text(mmss(hub.duration), color = C.Muted, style = MaterialTheme.typography.labelSmall)
                }
            } else {
                Spacer(Modifier.height(16.dp))
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                RoundAction(Icons.Rounded.SkipPrevious, "Chant précédent") { hub.previous() }
                PlayButton3D(playing = hub.isPlaying, busy = hub.busy, size = 76.dp) { hub.toggle() }
                RoundAction(Icons.Rounded.SkipNext, "Chant suivant") { hub.next() }
            }
            Row(
                Modifier.padding(top = 14.dp).clip(RoundedCornerShape(50)).background(C.Surface2).clickable { hub.playLive() }.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Radio, contentDescription = null, tint = C.Gold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Revenir au direct", color = C.Ink, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
