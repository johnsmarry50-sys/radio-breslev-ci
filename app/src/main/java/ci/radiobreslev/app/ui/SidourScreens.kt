package ci.radiobreslev.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.Bloc
import ci.radiobreslev.app.data.BlocTitle
import ci.radiobreslev.app.data.BlocWords
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.data.Sidour
import ci.radiobreslev.app.data.SidourPrayer

@Composable
private fun rememberSidourIndex(): Sidour.Index? {
    val idx by produceState<Sidour.Index?>(null) { value = try { Sidour.index() } catch (e: Exception) { null } }
    return idx
}

@Composable
fun RiteSelector(modifier: Modifier = Modifier) {
    Segmented(Sidour.RITES, selected = Local.rite, onSelect = { Local.updateRite(it) }, modifier = modifier)
}

@Composable
fun SidourHomeScreen(nav: Nav) {
    val idx = rememberSidourIndex()
    ModulePage("Sidour complet", nav, he = "סידור") {
        item {
            InfoCard {
                Text(
                    "Chaque prière, mot à mot : l’hébreu, la phonétique séfarade et le français. Tout est dans le téléphone : le sidour s’ouvre même sans Internet.",
                    color = C.Ink, style = MaterialTheme.typography.bodyMedium,
                )
                Text("Rite", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
                RiteSelector()
            }
        }
        if (idx == null) {
            item { Loading() }
        } else {
            item { SectionTitle("Les offices", Modifier.padding(horizontal = 20.dp)) }
            items(idx.offices, key = { it.id }) { o ->
                ListRow(o.fr, "${o.prayers.size} prières", o.he, leading = { IconBadge(Icons.AutoMirrored.Rounded.MenuBook, size = 40.dp) }) {
                    nav.stack.push(Page.SidourOfficeList(o.id))
                }
            }
            item { SectionTitle("Prières et bénédictions", Modifier.padding(horizontal = 20.dp)) }
            items(idx.prayers, key = { "p-" + it.office }) { p ->
                ListRow(p.fr, "", p.he) { nav.stack.push(Page.SidourReader(p.kind, p.office, p.n)) }
            }
        }
    }
}

@Composable
fun SidourOfficeScreen(officeId: String, nav: Nav) {
    val idx = rememberSidourIndex()
    val office = idx?.offices?.firstOrNull { it.id == officeId }
    ModulePage(office?.fr ?: "Sidour", nav, he = office?.he ?: "") {
        if (office == null) {
            item { Loading() }
        } else {
            item { RiteSelector(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) }
            itemsIndexed(office.prayers, key = { _, p -> p.n }) { i, p ->
                val missing = !p.rites.contains(Local.rite)
                ListRow(
                    p.fr,
                    if (missing) "Texte du rite ${if (p.rites.firstOrNull() == "ach") "achkénaze" else "séfarade"}" else "",
                    p.he,
                    leading = { NumberBadge("${i + 1}") },
                ) { nav.stack.push(Page.SidourReader(p.kind, p.office, p.n)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SidourReaderScreen(page: Page.SidourReader, nav: Nav) {
    val idx = rememberSidourIndex()
    val list: List<SidourPrayer> = when {
        idx == null -> emptyList()
        page.kind == "prieres" -> idx.prayers
        else -> idx.offices.firstOrNull { it.id == page.office }?.prayers ?: emptyList()
    }
    val pos = list.indexOfFirst { it.office == page.office && it.n == page.n }
    val prayer = list.getOrNull(pos)
    val blocs by produceState<List<Bloc>?>(null, prayer, Local.rite) {
        value = null
        value = if (prayer == null) null else try { Sidour.blocs(prayer, Local.rite) } catch (e: Exception) { emptyList() }
    }
    val state = rememberLazyListState()
    LaunchedEffect(page) { state.scrollToItem(0) }
    val show = Local.sidourShow

    ModulePage(prayer?.fr ?: "Prière", nav, he = prayer?.he ?: "", state = state, actions = { TextSizeButtons(); Spacer(Modifier.width(8.dp)) }) {
        item {
            ChipRow {
                ChoiceChip("Mot à mot", Local.wordByWord) { Local.updateWordByWord(!Local.wordByWord) }
                ChoiceChip("Hébreu", "he" in show) { Local.toggleShow("he") }
                ChoiceChip("Phonétique", "ph" in show) { Local.toggleShow("ph") }
                ChoiceChip("Français", "fr" in show) { Local.toggleShow("fr") }
            }
        }
        if (prayer != null && prayer.rites.size > 1) {
            item { RiteSelector(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) }
        }
        val b = blocs
        when {
            b == null -> item { Loading() }
            b.isEmpty() -> item { InfoCard { Text("Ce texte n’a pas pu être ouvert.", color = C.Muted) } }
            else -> items(b.size) { i ->
                when (val x = b[i]) {
                    is BlocTitle -> Text(
                        x.text, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = heSize(), color = C.Gold,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                    )
                    is BlocWords -> if (Local.wordByWord) WordByWord(x) else BlocText(x, show)
                }
            }
        }
        if (prayer != null && list.size > 1) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val prev = list.getOrNull(pos - 1)
                    val next = list.getOrNull(pos + 1)
                    Box(Modifier.weight(1f)) {
                        if (prev != null) NavCard("Précédente", prev.fr) { nav.stack.replace(Page.SidourReader(prev.kind, prev.office, prev.n)) }
                    }
                    Box(Modifier.weight(1f)) {
                        if (next != null) NavCard("Suivante", next.fr) { nav.stack.replace(Page.SidourReader(next.kind, next.office, next.n)) }
                    }
                }
            }
        }
    }
}

@Composable
fun NavCard(label: String, title: String, onClick: () -> Unit) {
    Card3D(Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(14.dp)) {
            Text(label, color = C.Gold, style = MaterialTheme.typography.labelMedium)
            Text(title, color = C.Ink, style = MaterialTheme.typography.titleSmall, maxLines = 2)
        }
    }
}

@Composable
private fun BlocText(x: BlocWords, show: Set<String>) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        if ("he" in show) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    x.he, fontFamily = Serif, fontSize = heSize(), lineHeight = heLine(), color = C.Ink,
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                    textAlign = TextAlign.Right, modifier = Modifier.weight(1f),
                )
                if (x.num.isNotBlank()) {
                    Text(x.num, color = C.Gold, fontFamily = Serif, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp, top = 6.dp))
                }
            }
        }
        if ("ph" in show && x.ph.isNotBlank()) {
            Text(
                x.ph, fontSize = frSize(), lineHeight = frLine(), fontStyle = FontStyle.Italic, color = C.GoldLight.copy(alpha = 0.9f),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if ("fr" in show && x.fr.isNotBlank()) {
            Text(x.fr, fontSize = frSize(), lineHeight = frLine(), color = C.Muted, modifier = Modifier.padding(top = 6.dp))
        }
        Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(1.dp).background(C.Line.copy(alpha = 0.5f)))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordByWord(x: BlocWords) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                x.words.forEach { w ->
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(C.Surface2)
                            .border(1.dp, C.Line, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(w.he, fontFamily = Serif, fontSize = heSize(), color = C.Ink)
                        if (w.ph.isNotBlank()) Text(w.ph, fontSize = 12.sp, fontStyle = FontStyle.Italic, color = C.GoldLight)
                        if (w.fr.isNotBlank()) Text(w.fr, fontSize = 12.sp, color = C.Muted, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (x.fr.isNotBlank()) {
            Text(x.fr, fontSize = frSize(), lineHeight = frLine(), color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(top = 10.dp, start = 6.dp, end = 6.dp))
        }
        Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(1.dp).background(C.Line.copy(alpha = 0.5f)))
    }
}
