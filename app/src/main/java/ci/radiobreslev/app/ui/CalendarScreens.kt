package ci.radiobreslev.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.Fete
import ci.radiobreslev.app.data.Jewish
import ci.radiobreslev.app.data.Local

/* ===================================================== cartes réutilisables */

/** Date du jour, civile et hébraïque, avec la fête ou le Omer du jour. */
@Composable
fun TodayCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val city = Jewish.city(Local.city)
    val today = remember(Local.city) { Jewish.today(city) }
    val h = remember(today) { Jewish.hebrewDate(today) }
    val fetes = remember(today) { Jewish.on(today) }
    val omer = remember(today) { Jewish.omer(today) }
    Card3D(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), brush = Brush.linearGradient(Tints.royal), corner = 26.dp, onClick = onClick) {
        Column(Modifier.padding(18.dp)) {
            Text(Jewish.day(today), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
            if (h != null) {
                Text(h.fr, color = Color.White, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 4.dp))
                if (h.monthHe.isNotBlank()) Text(h.he, fontFamily = Serif, fontSize = 22.sp, color = C.GoldLight, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right)
            }
            fetes.forEach { f ->
                Text("Aujourd’hui : ${f.name}", color = C.GoldLight, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
            }
            if (omer > 0) Text("Compte du Omer : ${omer}e jour (compté hier soir)", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Parasha de la semaine et horaires du Chabbat pour la ville choisie. */
@Composable
fun WeekCard(nav: Nav, modifier: Modifier = Modifier) {
    val city = Jewish.city(Local.city)
    val today = remember(Local.city) { Jewish.today(city) }
    val p = remember(today) { Jewish.parasha(today) }
    val ch = remember(today, Local.city) { Jewish.chabbat(city, today) }
    Card3D(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), brush = Brush.linearGradient(Tints.fire), corner = 26.dp) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Cette semaine", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text("Chabbat ${Jewish.shortDay(ch.friday.plusDays(1))}", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
            }
            if (p != null) {
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(p.name, color = Color.White, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (p.he.isNotBlank()) Text(p.he, fontFamily = Serif, fontSize = 21.sp, color = C.GoldLight)
                }
                if (p.special.isNotBlank() && p.indices.isNotEmpty()) Text("Chabbat ${p.special}", color = C.GoldLight, style = MaterialTheme.typography.labelLarge)
                if (p.summary.isNotBlank()) Text(p.summary, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeBox("Allumage", Jewish.time(ch.candles, city), Modifier.weight(1f))
                TimeBox("Havdala", Jewish.time(ch.havdala, city), Modifier.weight(1f))
            }
            Text("${city.name} · heures indicatives", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (p != null && p.indices.isNotEmpty()) {
                    Text("La parasha", color = C.GoldLight, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable { nav.stack.push(Page.ParashaWeek(p.indices.first())) }.padding(vertical = 4.dp))
                }
                Text("Tous les horaires", color = C.GoldLight, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable { nav.stack.push(Page.Times) }.padding(vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun TimeBox(label: String, time: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.25f)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
        Text(time, color = Color.White, style = MaterialTheme.typography.headlineSmall)
    }
}

/* ========================================================== calendrier */

@Composable
fun CalendarScreen(nav: Nav) {
    val city = Jewish.city(Local.city)
    val today = remember(Local.city) { Jewish.today(city) }
    val list = remember(today) { Jewish.upcoming(today, 60) }
    ModulePage("Calendrier juif", nav, he = "לוח השנה") {
        item { TodayCard() }
        item { WeekCard(nav) }
        item { SectionTitle("Fêtes et dates à venir", Modifier.padding(horizontal = 20.dp)) }
        items(list, key = { it.key + it.start }) { f -> FeteCard(f) }
        item {
            Text(
                "Calendrier de la diaspora. Les fêtes commencent la veille au soir.",
                color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun FeteCard(f: Fete) {
    var open by rememberSaveable(f.key + f.start) { mutableStateOf(false) }
    val accent = when (f.kind) {
        "jeune" -> Color(0xFF9AAFEF)
        "breslev" -> C.Fire
        "mois" -> C.Muted
        else -> C.Gold
    }
    Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp), onClick = { open = !open }) {
        Row(Modifier.padding(16.dp).animateContentSize(), verticalAlignment = Alignment.Top) {
            Box(Modifier.width(4.dp).height(44.dp).clip(RoundedCornerShape(2.dp)).background(accent))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.name, color = C.Ink, style = MaterialTheme.typography.titleMedium)
                Text(Jewish.range(f), color = accent, style = MaterialTheme.typography.labelMedium)
                Text(f.frDate, color = C.Muted, style = MaterialTheme.typography.labelSmall)
                if (f.desc.isNotBlank()) {
                    Text(
                        f.desc, color = C.Muted, style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (open) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            Text(f.heDate, fontFamily = Serif, fontSize = 15.sp, color = C.GoldLight, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/* ============================================================ horaires */

@Composable
fun CityChips() {
    ChipRow {
        Jewish.cities.forEach { c -> ChoiceChip(c.name, c.id == Local.city) { Local.updateCity(c.id) } }
    }
}

@Composable
fun TimesScreen(nav: Nav) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val city = Jewish.city(Local.city)
    val day = remember(Local.city, offset) { Jewish.today(city).plusDays(offset.toLong()) }
    val zmanim = remember(Local.city, day) { Jewish.zmanim(city, day) }
    val ch = remember(Local.city, day) { Jewish.chabbat(city, day) }
    val h = remember(day) { Jewish.hebrewDate(day) }
    ModulePage("Horaires et Chabbat", nav, he = "זמנים") {
        item { Text("Ville", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 20.dp, top = 8.dp)) }
        item { CityChips() }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { offset -= 1 }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Jour précédent", tint = C.Ink) }
                Column(Modifier.weight(1f).clickable { offset = 0 }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Jewish.day(day), color = C.Ink, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    if (h != null) Text(h.fr, color = C.Gold, style = MaterialTheme.typography.labelMedium)
                    if (offset != 0) Text("Revenir à aujourd’hui", color = C.Muted, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { offset += 1 }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Jour suivant", tint = C.Ink) }
            }
        }
        item {
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    zmanim.forEach { z ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(z.label, color = C.Ink, style = MaterialTheme.typography.titleSmall)
                                if (z.note.isNotBlank()) Text(z.note, color = C.Muted, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(Jewish.time(z.time, city), color = C.Gold, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), brush = Brush.linearGradient(Tints.fire)) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.WbTwilight, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Chabbat", color = Color.White, style = MaterialTheme.typography.titleLarge)
                            Text("${Jewish.shortDay(ch.friday)} → ${Jewish.shortDay(ch.friday.plusDays(1))}", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TimeBox("Allumage des bougies", Jewish.time(ch.candles, city), Modifier.weight(1f))
                        TimeBox("Havdala", Jewish.time(ch.havdala, city), Modifier.weight(1f))
                    }
                    Text(
                        "Allumage 18 minutes avant le coucher du soleil, havdala à la sortie des étoiles.",
                        color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }
        item {
            Text(
                "Heures INDICATIVES, calculées par la position du soleil (formules de la NOAA) pour ${city.name}. Les usages varient selon les communautés : pour un cas précis, demandez au Rav.",
                color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            )
        }
    }
}

/* ============================================================== parasha */

@Composable
fun ParashaScreen(index: Int, nav: Nav) {
    val info = remember(index) { Jewish.parashaInfo(index) }
    val sections = rememberSections()
    val libItem = sections?.firstOrNull { it.id == "torah" }?.groups?.flatMap { it.items }?.getOrNull(index)
    ModulePage(info?.fr ?: "Parasha", nav, he = info?.he ?: "") {
        if (info == null) {
            item { Loading() }
            return@ModulePage
        }
        item {
            InfoCard {
                Text("Résumé", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                Text(info.longSummary.ifBlank { info.summary }, color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                if (info.verses.isNotBlank()) Text("Versets ${info.verses}", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
            }
        }
        if (libItem != null) {
            item {
                Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), brush = C.gold, onClick = { nav.stack.push(Page.LibraryBook("torah", libItem.id)) }) {
                    Text(
                        "Lire la parasha : texte, Rachi et français", color = C.Night, style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )
                }
            }
        }
        if (info.breslevThought.isNotBlank()) item {
            InfoCard {
                Text("Dans l’esprit de Breslev", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                Text(info.breslevThought, color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (info.teaching.isNotBlank()) item {
            InfoCard {
                Text("L’enseignement de Rabbi Na’hman", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                Text(info.teaching, color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                if (info.source.isNotBlank()) Text(info.source, color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (info.practice.isNotBlank()) item {
            InfoCard {
                Text("À vivre cette semaine", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                Text(info.practice, color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (info.question.isNotBlank()) item {
            InfoCard {
                Text("Une question pour la table du Chabbat", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                Text(info.question, color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (info.prayer.isNotBlank()) item {
            InfoCard {
                Text("Prière", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                Text(info.prayer, color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val prev = Jewish.parashaInfo(index - 1)
                val next = Jewish.parashaInfo(index + 1)
                Box(Modifier.weight(1f)) { if (index > 0 && prev != null) NavCard("Précédente", prev.fr) { nav.stack.replace(Page.ParashaWeek(index - 1)) } }
                Box(Modifier.weight(1f)) { if (next != null) NavCard("Suivante", next.fr) { nav.stack.replace(Page.ParashaWeek(index + 1)) } }
            }
        }
    }
}
