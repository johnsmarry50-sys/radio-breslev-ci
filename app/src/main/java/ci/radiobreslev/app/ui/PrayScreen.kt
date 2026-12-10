package ci.radiobreslev.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ci.radiobreslev.app.data.Jewish
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.data.Music
import ci.radiobreslev.app.player.PlayerHub

/** Onglet « Prier » : date hébraïque, horaires du jour, sidour, Tikoun Haklali, Tehilim, calendrier. */
@Composable
fun PrayScreen(nav: Nav) {
    val city = Jewish.city(Local.city)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item { PageHeader("Prier") }
        item { TodayCard(onClick = { nav.stack.push(Page.CalendarHome) }) }
        item { DayTimesCard(nav) }
        item { SectionTitle("Prières et textes", Modifier.padding(horizontal = 20.dp)) }
        tileGrid(
            listOf(
                TileSpec("Sidour complet", "Mot à mot : hébreu, phonétique, français", Icons.AutoMirrored.Rounded.MenuBook, Tints.gold) { nav.stack.push(Page.SidourHome) },
                TileSpec("Tikoun Haklali", "Les dix psaumes de Rabbi Na’hman", Icons.Rounded.LocalFireDepartment, Tints.fire) { nav.stack.push(Page.TikounHome) },
                TileSpec("Tehilim", "Les 150 psaumes, avec le français", Icons.Rounded.MusicNote, Tints.teal) { nav.stack.push(Page.LibraryBook("ketouvim", "k-psaumes")) },
                TileSpec("Bénédictions", "Havdala, ’Hanouka, prière de la lune…", Icons.Rounded.Star, Tints.cedar) { nav.stack.push(Page.LibrarySection("prieres")) },
                TileSpec("Horaires et Chabbat", city.name, Icons.Rounded.WbTwilight, Tints.royal) { nav.stack.push(Page.Times) },
                TileSpec("Calendrier juif", "Fêtes, parasha, Omer", Icons.Rounded.CalendarMonth, Tints.plum) { nav.stack.push(Page.CalendarHome) },
                TileSpec("Rappels de prière", "Cha’harit, Min’ha, Arvit, Chabbat", Icons.Rounded.Alarm, Tints.ruby) { nav.stack.push(Page.WakeAndReminders) },
                TileSpec("Question au Rav", "Posez la vôtre, lisez les réponses", Icons.Rounded.QuestionAnswer, Tints.slate) { nav.stack.push(Page.RavQuestions) },
            )
        )
        item { WeekCard(nav, Modifier.padding(top = 10.dp)) }
        item {
            BethCard(
                title = "La vie juive au quotidien",
                text = "Du réveil au coucher : ce que l’on fait, ce que l’on évite et les paroles à dire, selon la tradition séfarade.",
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
            ) { nav.stack.push(Page.DailyLife) }
        }
    }
}

/** Les quatre heures de prière du jour pour la ville choisie. */
@Composable
fun DayTimesCard(nav: Nav) {
    val city = Jewish.city(Local.city)
    val today = remember(Local.city) { Jewish.today(city) }
    val rise = remember(Local.city, today) { Jewish.sunrise(city, today) }
    val set = remember(Local.city, today) { Jewish.sunset(city, today) }
    val tzeit = remember(Local.city, today) { Jewish.tzeit(city, today) }
    Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), onClick = { nav.stack.push(Page.Times) }) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Horaires du jour · ${city.name}", color = C.Ink, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("Changer", color = C.Gold, style = MaterialTheme.typography.labelLarge)
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniTime("Cha’harit", Jewish.time(rise, city), Modifier.weight(1f))
                MiniTime("Min’ha", Jewish.time(set?.minus(30 * 60_000L), city), Modifier.weight(1f))
                MiniTime("Coucher", Jewish.time(set, city), Modifier.weight(1f))
                MiniTime("Arvit", Jewish.time(tzeit, city), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniTime(label: String, time: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(C.Surface3).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = C.Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        Text(time, color = C.Gold, style = MaterialTheme.typography.titleMedium)
    }
}

/** Tuiles de l’onglet « Plus ». */
fun moreTiles(nav: Nav): List<TileSpec> = listOf(
    TileSpec("Musique", "Les chants de la radio", Icons.Rounded.MusicNote, Tints.ruby) { nav.stack.push(Page.Songs) },
    TileSpec("Jeux", "Quiz et Alef-Beth", Icons.Rounded.EmojiEvents, Tints.gold) { nav.stack.push(Page.GamesHome) },
    TileSpec("Rabbi Na’hman", "Les 13 contes et ses paroles", Icons.Rounded.LocalFireDepartment, Tints.fire) { nav.stack.push(Page.NahmanHome) },
    TileSpec("Vie juive", "Le quotidien, les bénédictions", Icons.Rounded.FamilyRestroom, Tints.cedar) { nav.stack.push(Page.DailyLife) },
    TileSpec("Bibliothèque", "Hors ligne : Torah, Michna…", Icons.AutoMirrored.Rounded.LibraryBooks, Tints.royal) { nav.stack.push(Page.LibraryHome) },
    TileSpec("Calendrier", "Fêtes, Chabbat, horaires", Icons.Rounded.CalendarMonth, Tints.plum) { nav.stack.push(Page.CalendarHome) },
    TileSpec("Mes notes", "Vos pensées, gardées ici", Icons.Rounded.EditNote, Tints.slate) { nav.stack.push(Page.NotesHome) },
    TileSpec("Émissions", "Le programme de la radio", Icons.Rounded.Mic, Tints.teal) { nav.stack.push(Page.Shows) },
    TileSpec("Réveil radio", "Et rappels de prière", Icons.Rounded.Alarm, Tints.ruby) { nav.stack.push(Page.WakeAndReminders) },
    TileSpec("Question au Rav", "Les réponses du Rav", Icons.Rounded.QuestionAnswer, Tints.royal) { nav.stack.push(Page.RavQuestions) },
    TileSpec("Sommeil", "Mode nuit et mes nuits", Icons.Rounded.Bedtime, Tints.plum) { nav.stack.push(Page.Sleep) },
    TileSpec("Sport", "Podomètre, chrono, intervalles", Icons.Rounded.FitnessCenter, Tints.cedar) { nav.stack.push(Page.Sport) },
)

/** Carte « La musique de la radio » de l’onglet Direct. */
@Composable
fun SongsCard(hub: PlayerHub, nav: Nav) {
    val songs = remember { Music.songs }
    Column(Modifier.fillMaxWidth()) {
        SectionTitle("La musique de la radio", Modifier.padding(horizontal = 20.dp)) {
            Text("Tout voir", color = C.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable { nav.stack.push(Page.Songs) }.padding(6.dp))
        }
        CoverFlow(songs.take(16), itemWidth = 140.dp) { s ->
            Column(Modifier.clickable { hub.playSongs(songs, songs.indexOf(s)); nav.stack.push(Page.Songs) }) {
                CoverImage(s.cover, Modifier.fillMaxWidth().aspectRatio(1f).shadow(14.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)))
                Text(s.title, color = C.Ink, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
            }
        }
        Card3D(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            brush = Brush.linearGradient(Tints.ruby),
            onClick = { nav.stack.push(Page.Songs) },
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.MusicNote, size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${songs.size} chants à écouter quand vous voulez", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Text("David Ben Avraham · en arrière-plan, écran éteint", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
