package ci.radiobreslev.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.Breslev
import ci.radiobreslev.app.data.Jewish
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.data.UserNote
import ci.radiobreslev.app.data.Vie
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Green = Color(0xFF3FB27F)
private val Red = Color(0xFFE5534B)

/* ======================================================== Rabbi Na’hman */

@Composable
fun NahmanScreen(nav: Nav) {
    val context = LocalContext.current
    var theme by rememberSaveable { mutableStateOf("") }
    val quotes = Breslev.quotes.filter { theme.isEmpty() || it.theme == theme }
    val week = remember { Jewish.parasha(Jewish.today(Jewish.city(Local.city))) }

    ModulePage("Rabbi Na’hman", nav, he = "רבי נחמן מברסלב") {
        item {
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), brush = Brush.linearGradient(Tints.fire), corner = 26.dp) {
                Column(Modifier.padding(20.dp)) {
                    Text("Les 13 contes, expliqués", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                    Text(Breslev.intro, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        items(Breslev.tales, key = { "c${it.n}" }) { c ->
            ListRow(c.title, c.alias, leading = { NumberBadge("${c.n}") }) { nav.stack.push(Page.TaleRead(c.n)) }
        }
        if (week != null && week.indices.isNotEmpty()) {
            item {
                Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), onClick = { nav.stack.push(Page.ParashaWeek(week.indices.first())) }) {
                    Column(Modifier.padding(18.dp)) {
                        Text("La parasha de la semaine selon Breslev", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                        Text(week.name, color = C.Ink, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
                        Text("Un enseignement, une pratique pour la semaine, une question et une prière.", color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        item { SectionTitle("Paroles de Rabbi Na’hman", Modifier.padding(horizontal = 20.dp)) }
        item {
            ChipRow {
                Breslev.themes.forEach { (k, v) -> ChoiceChip(v, k == theme) { theme = k } }
            }
        }
        items(quotes) { q ->
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp), onClick = { shareText(context, "« ${q.text} » — Rabbi Na’hman de Breslev\nRadio Breslev Côte d’Ivoire") }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.FormatQuote, contentDescription = null, tint = C.Gold, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(q.text, color = C.Ink, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.IosShare, contentDescription = "Partager", tint = C.Muted, modifier = Modifier.padding(start = 8.dp).size(18.dp))
                }
            }
        }
        item {
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 16.dp).clip(RoundedCornerShape(12.dp)).clickable { openUrl(context, Breslev.sefaria, true) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Les contes en hébreu sur Sefaria", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = C.Gold, modifier = Modifier.padding(start = 4.dp).size(18.dp))
            }
        }
    }
}

@Composable
fun TaleScreen(n: Int, nav: Nav) {
    val tales = Breslev.tales
    val i = tales.indexOfFirst { it.n == n }
    val c = tales.getOrNull(i)
    ModulePage(c?.title ?: "Conte", nav, actions = { TextSizeButtons(); Spacer(Modifier.width(8.dp)) }) {
        if (c == null) return@ModulePage
        item {
            InfoCard {
                Text("Conte n° ${c.n}", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                Text(c.title, color = C.Ink, style = MaterialTheme.typography.headlineSmall)
                if (c.alias.isNotBlank()) Text("Aussi appelé : ${c.alias}", color = C.Muted, style = MaterialTheme.typography.labelMedium)
                if (c.he.isNotBlank()) Text(c.he, fontFamily = Serif, fontSize = 20.sp, color = C.GoldLight, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Right)
                if (c.intro.isNotBlank()) Text(c.intro, color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            }
        }
        item { SectionTitle("Le conte", Modifier.padding(horizontal = 20.dp)) }
        items(c.story) { p ->
            Text(p, color = C.Ink, fontSize = frSize(), lineHeight = frLine(), modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        }
        if (c.notes.isNotEmpty()) {
            item { SectionTitle("Ce qu’en disent Rabbi Na’hman et Rabbi Nathan", Modifier.padding(horizontal = 20.dp)) }
            items(c.notes) { note ->
                InfoCard {
                    Text(note.text, color = C.Ink, fontSize = frSize(), lineHeight = frLine())
                    if (note.ref.isNotBlank()) Text(note.ref, color = C.Gold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        if (c.keys.isNotEmpty()) {
            item { SectionTitle("Clés de lecture", Modifier.padding(horizontal = 20.dp)) }
            item { InfoCard { c.keys.forEach { Bullet(it) } } }
        }
        if (c.lessons.isNotEmpty()) {
            item { SectionTitle("Pour aujourd’hui", Modifier.padding(horizontal = 20.dp)) }
            item { InfoCard { c.lessons.forEach { Bullet(it, color = C.Fire) } } }
        }
        if (c.mission.isNotBlank()) {
            item {
                Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), brush = Brush.linearGradient(Tints.gold)) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Ta mission de la semaine", color = C.GoldLight, style = MaterialTheme.typography.labelLarge)
                        Text(c.mission, color = Color.White, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val prev = tales.getOrNull(i - 1)
                val next = tales.getOrNull(i + 1)
                Box(Modifier.weight(1f)) { if (prev != null) NavCard("Conte précédent", prev.title) { nav.stack.replace(Page.TaleRead(prev.n)) } }
                Box(Modifier.weight(1f)) { if (next != null) NavCard("Conte suivant", next.title) { nav.stack.replace(Page.TaleRead(next.n)) } }
            }
        }
    }
}

/* ======================================================= la vie juive */

@Composable
fun DailyLifeScreen(nav: Nav) {
    val parcours = Vie.parcours
    var tab by rememberSaveable { mutableStateOf(parcours.firstOrNull()?.id ?: "") }
    val p = parcours.firstOrNull { it.id == tab } ?: parcours.firstOrNull()
    ModulePage("La vie juive au quotidien", nav) {
        item {
            ChipRow { parcours.forEach { x -> ChoiceChip("${x.icon} ${x.tab}", x.id == tab) { tab = x.id } } }
        }
        if (p == null) return@ModulePage
        item {
            InfoCard {
                Text(p.title, color = C.Ink, style = MaterialTheme.typography.titleLarge)
                if (p.lead.isNotBlank()) Text(p.lead, color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                Text(Vie.warning, color = C.Gold.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 10.dp))
            }
        }
        items(p.steps) { s ->
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(50)).background(C.Surface3), contentAlignment = Alignment.Center) { Text(s.icon, fontSize = 20.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, color = C.Ink, style = MaterialTheme.typography.titleMedium)
                        if (s.moment.isNotBlank()) Text(s.moment, color = C.Gold, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text(s.text, color = C.Ink.copy(alpha = 0.92f), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp))
                if (s.todo.isNotEmpty()) {
                    Text("À faire", color = Green, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp))
                    s.todo.forEach { Bullet(it, color = Green) }
                }
                if (s.avoid.isNotEmpty()) {
                    Text("À éviter", color = Red, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp))
                    s.avoid.forEach { Bullet(it, color = Red) }
                }
                s.prayers.forEach { w ->
                    Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface2).padding(12.dp)) {
                        if (w.name.isNotBlank()) Text(w.name, color = C.Gold, style = MaterialTheme.typography.labelMedium)
                        if (w.he.isNotBlank()) Text(
                            w.he, fontFamily = Serif, fontSize = heSize(), lineHeight = heLine(), color = C.Ink,
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl), textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth(),
                        )
                        if (w.ph.isNotBlank()) Text(w.ph, color = C.GoldLight, fontStyle = FontStyle.Italic, fontSize = frSize(), lineHeight = frLine(), modifier = Modifier.padding(top = 4.dp))
                        if (w.fr.isNotBlank()) Text(w.fr, color = C.Muted, fontSize = frSize(), lineHeight = frLine(), modifier = Modifier.padding(top = 4.dp))
                    }
                }
                if (s.source.isNotBlank()) Text(s.source, color = C.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 10.dp))
            }
        }
        items(p.table) { r ->
            InfoCard {
                Text(r.food, color = C.Ink, style = MaterialTheme.typography.titleMedium)
                if (r.examples.isNotBlank()) Text(r.examples, color = C.Muted, style = MaterialTheme.typography.labelMedium)
                Text("Avant : ${r.before}", color = C.Gold, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                Text("Après : ${r.after}", color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (p.notes.isNotEmpty() || p.source.isNotBlank()) {
            item {
                InfoCard {
                    p.notes.forEach { Bullet(it) }
                    if (p.source.isNotBlank()) Text(p.source, color = C.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
    }
}

/* ============================================================ mes notes */

private val noteDate = SimpleDateFormat("d MMM yyyy · HH:mm", Locale.FRANCE)

@Composable
fun NotesScreen(nav: Nav) {
    ModulePage("Mes notes", nav) {
        item {
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), brush = C.gold, onClick = { nav.stack.push(Page.NoteEditor(System.currentTimeMillis())) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null, tint = C.Night)
                    Spacer(Modifier.width(10.dp))
                    Text("Nouvelle note", color = C.Night, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (Local.notes.isEmpty()) {
            item {
                Text(
                    "Gardez ici vos pensées, vos questions pour le Rav, un passage qui vous a touché pendant un cours… Les notes restent dans votre téléphone.",
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp),
                )
            }
        }
        items(Local.notes, key = { it.id }) { n ->
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp), onClick = { nav.stack.push(Page.NoteEditor(n.id)) }) {
                Column(Modifier.padding(16.dp)) {
                    Text(n.title.ifBlank { n.body.lineSequence().firstOrNull()?.take(60) ?: "Sans titre" }, color = C.Ink, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (n.body.isNotBlank()) Text(n.body, color = C.Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    Text(noteDate.format(Date(n.at)), color = C.Gold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
fun NoteEditorScreen(id: Long, nav: Nav) {
    val context = LocalContext.current
    val existing = remember(id) { Local.notes.firstOrNull { it.id == id } }
    var title by rememberSaveable(id) { mutableStateOf(existing?.title ?: "") }
    var body by rememberSaveable(id) { mutableStateOf(existing?.body ?: "") }
    var deleted by remember { mutableStateOf(false) }
    val t by rememberUpdatedState(title)
    val b by rememberUpdatedState(body)
    // La note est enregistrée en quittant la page.
    DisposableEffect(id) {
        onDispose {
            if (!deleted && (t.isNotBlank() || b.isNotBlank()) && (t != existing?.title || b != existing?.body)) {
                Local.saveNote(UserNote(id, t.trim(), b.trim(), System.currentTimeMillis()))
            }
        }
    }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = C.Gold, unfocusedBorderColor = C.Line, cursorColor = C.Gold,
        focusedTextColor = C.Ink, unfocusedTextColor = C.Ink, focusedContainerColor = C.Surface, unfocusedContainerColor = C.Surface,
    )
    Column(Modifier.fillMaxSize()) {
        ModuleTopBar(if (existing == null) "Nouvelle note" else "Ma note", onBack = { nav.stack.pop() }) {
            IconButton(onClick = { shareText(context, listOf(title, body).filter { it.isNotBlank() }.joinToString("\n\n")) }) {
                Icon(Icons.Rounded.IosShare, contentDescription = "Partager", tint = C.Ink)
            }
            if (existing != null) {
                IconButton(onClick = { deleted = true; Local.deleteNote(id); nav.stack.pop() }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = C.Ink)
                }
            }
        }
        OutlinedTextField(
            value = title, onValueChange = { title = it }, placeholder = { Text("Titre", color = C.Muted) }, singleLine = true,
            shape = RoundedCornerShape(16.dp), colors = colors, textStyle = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        )
        OutlinedTextField(
            value = body, onValueChange = { body = it }, placeholder = { Text("Votre note…", color = C.Muted) },
            shape = RoundedCornerShape(16.dp), colors = colors, textStyle = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 200.dp).padding(horizontal = 20.dp, vertical = 6.dp),
        )
        Text(
            "Enregistrée automatiquement en revenant en arrière.",
            color = C.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )
    }
}

/* =========================================================== émissions */

@Composable
fun ShowsScreen(nav: Nav) {
    ModulePage("Les émissions", nav) {
        item {
            InfoCard {
                Text("À l’antenne de Radio Breslev Côte d’Ivoire", color = C.Ink, style = MaterialTheme.typography.titleLarge)
                Text("Cours de Torah, vie de couple, paroles de la rue… Les émissions passent à l’antenne : écoutez le direct pour les retrouver.", color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item { TodaySchedule() }
        item {
            InfoCard {
                Text("La semaine de la radio", color = C.Ink, style = MaterialTheme.typography.titleMedium)
                listOf(
                    "Du lundi au jeudi à 19:00 : l’émission du jour, rediffusée à 22:00",
                    "Du lundi au jeudi à 11:00 et 15:00 : Likouté Moharan",
                    "Du dimanche au jeudi à 21:00 : le conte de la semaine",
                    "Chaque jour d’ouverture : musique de 8:00 à 10:00 et de 16:00 à 17:40",
                    "De 1:00 à 5:00 : La Nuit Breslev, 100 % musique",
                    "Fermée pour Chabbat du vendredi 12:00 au dimanche 1:00, et chaque nuit de minuit à 1:00",
                ).forEach { Bullet(it) }
                Text("Heure d’Abidjan (UTC+0).", color = C.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
            }
        }
        item { SectionTitle("Les émissions", Modifier.padding(horizontal = 20.dp)) }
        items(Breslev.programmes) { p ->
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Mic, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(p.title, color = C.Ink, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                }
                if (p.host.isNotBlank()) Text(p.host, color = C.Gold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
                if (p.text.isNotBlank()) Text(p.text, color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                p.topics.forEach { Bullet(it) }
                if (p.note.isNotBlank()) Text(p.note, color = C.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}
