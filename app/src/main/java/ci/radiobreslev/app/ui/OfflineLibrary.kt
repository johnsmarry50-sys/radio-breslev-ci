package ci.radiobreslev.app.ui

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.Biblio
import ci.radiobreslev.app.data.LibItem
import ci.radiobreslev.app.data.LibSection
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.data.hebrewLetters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun sectionIcon(id: String): ImageVector = when (id) {
    "torah" -> Icons.Rounded.LocalFireDepartment
    "neviim" -> Icons.Rounded.AutoStories
    "ketouvim" -> Icons.Rounded.MusicNote
    "michna" -> Icons.Rounded.Balance
    "sidour" -> Icons.AutoMirrored.Rounded.MenuBook
    "prieres" -> Icons.Rounded.Star
    else -> Icons.AutoMirrored.Rounded.LibraryBooks
}

fun sectionTint(id: String) = when (id) {
    "torah" -> Tints.fire
    "neviim" -> Tints.royal
    "ketouvim" -> Tints.teal
    "michna" -> Tints.plum
    "sidour" -> Tints.gold
    "prieres" -> Tints.cedar
    else -> Tints.slate
}

@Composable
fun rememberSections(): List<LibSection>? {
    val s by produceState<List<LibSection>?>(null) { value = try { Biblio.sections() } catch (e: Exception) { emptyList() } }
    return s
}

@Composable
fun OfflineLibraryScreen(nav: Nav) {
    val sections = rememberSections()
    ModulePage("Bibliothèque hors ligne", nav, he = "ספרייה") {
        item {
            InfoCard {
                Text(
                    "Toute la Torah avec Rachi, les Prophètes et les Écrits avec la traduction française du Rabbinat, la Michna, le sidour et les prières. Ces textes sont dans le téléphone : ils s’ouvrent sans Internet.",
                    color = C.Ink, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (sections == null) item { Loading() }
        else tileGrid(sections.map { s ->
            TileSpec(s.fr, Biblio.blurbs[s.id] ?: "${s.count} textes", sectionIcon(s.id), sectionTint(s.id)) {
                nav.stack.push(Page.LibrarySection(s.id))
            }
        })
    }
}

@Composable
fun LibrarySectionScreen(id: String, nav: Nav) {
    val sections = rememberSections()
    val s = sections?.firstOrNull { it.id == id }
    ModulePage(s?.fr ?: "Bibliothèque", nav, he = s?.he ?: "") {
        if (s == null) {
            item { Loading() }
            return@ModulePage
        }
        s.groups.forEach { g ->
            if (g.fr.isNotBlank()) {
                item(key = "g" + g.fr) {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(g.fr, style = MaterialTheme.typography.headlineSmall, color = C.Ink, modifier = Modifier.weight(1f))
                        Text(g.he, fontFamily = Serif, fontSize = 20.sp, color = C.Gold)
                    }
                }
            }
            items(g.items, key = { it.id }) { item ->
                val sub = when (item.section) {
                    "torah" -> "7 montées et haftara"
                    "sidour" -> "${item.n} prières"
                    "prieres" -> ""
                    "michna" -> "${item.n} chapitres"
                    else -> "${item.n} chapitres"
                }
                ListRow(item.fr, sub, item.he) { openItem(item, nav) }
            }
        }
    }
}

fun openItem(item: LibItem, nav: Nav) {
    if (item.section == "prieres") nav.stack.push(Page.LibraryText(item.section, item.id, 0))
    else nav.stack.push(Page.LibraryBook(item.section, item.id))
}

@Composable
private fun rememberItem(section: String, id: String): LibItem? {
    val it by produceState<LibItem?>(null, section, id) { value = try { Biblio.find(section, id) } catch (e: Exception) { null } }
    return it
}

private val montees = listOf("Cohen", "Lévi", "Chelichi", "Revi’i", "’Hamichi", "Chichi", "Chevi’i")

private fun partTitle(item: LibItem, part: Int, names: List<String>): String = when (item.section) {
    "torah" -> if (part < 7) "${part + 1}${if (part == 0) "re" else "e"} montée · ${montees.getOrElse(part) { "" }}" else "Haftara"
    "sidour" -> names.getOrElse(part) { "Prière ${part + 1}" }
    "prieres" -> item.fr
    else -> "Chapitre ${part + 1}"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryBookScreen(section: String, id: String, nav: Nav) {
    val item = rememberItem(section, id)
    val names by produceState<List<String>>(emptyList(), item) {
        if (item?.section == "sidour") value = try { Biblio.ritePrayers(item).map { it.fr } } catch (e: Exception) { emptyList() }
    }
    ModulePage(item?.fr ?: "", nav, he = item?.he ?: "") {
        if (item == null) {
            item { Loading() }
            return@ModulePage
        }
        when (section) {
            "torah" -> {
                item { InfoCard { Text("${item.group} · lue chaque Chabbat en sept montées, avec Rachi et la haftara (lecture des Prophètes).", color = C.Muted, style = MaterialTheme.typography.bodyMedium) } }
                items(8) { i -> ListRow(partTitle(item, i, names), if (i < 7) "Texte, Rachi et français" else "Lecture des Prophètes", leading = { NumberBadge(if (i < 7) "${i + 1}" else "ה") }) {
                    nav.stack.push(Page.LibraryText(section, id, i))
                } }
            }
            "sidour" -> {
                item { RiteSelector(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) }
                if (names.isEmpty()) item { Loading() }
                itemsIndexed(names) { i, n -> ListRow(n, "", leading = { NumberBadge("${i + 1}") }) { nav.stack.push(Page.LibraryText(section, id, i)) } }
            }
            else -> {
                item { SectionTitle(if (section == "michna") "Chapitres (perakim)" else "Chapitres", Modifier.padding(horizontal = 20.dp)) }
                item {
                    FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (0 until item.n).forEach { i ->
                            Column(
                                Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(C.Surface2)
                                    .border(1.dp, C.Line, RoundedCornerShape(14.dp))
                                    .clickable { nav.stack.push(Page.LibraryText(section, id, i)) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(hebrewLetters(i + 1).replace("׳", "").replace("״", ""), fontFamily = Serif, fontSize = 18.sp, color = C.Gold)
                                Text("${i + 1}", color = C.Muted, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ============================================================ lecteur */

private data class ReadView(
    val verses: List<Verse> = emptyList(),
    val rachi: Map<Pair<Int, Int>, AnnotatedString> = emptyMap(),
    val french: List<List<String>> = emptyList(),
    val paragraphs: List<AnnotatedString> = emptyList(),
    val parts: Int = 1,
    val names: List<String> = emptyList(),
    val note: String = "",
)

private val REF = Regex("(\\d+):(\\d+)")

/** Rattache chaque commentaire de Rachi au verset du texte qui porte ce numéro, dans l’ordre de lecture. */
private fun alignRachi(hebrew: List<Verse>, rachi: List<Verse>): Map<Pair<Int, Int>, AnnotatedString> {
    val keys = hebrew.filter { it.verse > 0 }
    val out = LinkedHashMap<Pair<Int, Int>, AnnotatedString>()
    var ptr = 0
    for (r in rachi) {
        if (r.verse <= 0 || r.text.text.isBlank() || keys.isEmpty()) continue
        var j = ptr
        while (j < keys.size && keys[j].verse != r.verse) j++
        if (j < keys.size) ptr = j
        val k = keys[ptr].chapter to keys[ptr].verse
        out[k] = out[k]?.let { prev -> buildAnnotatedString { append(prev); append("\n"); append(r.text) } } ?: r.text
    }
    return out
}

@Composable
fun LibraryTextScreen(page: Page.LibraryText, nav: Nav) {
    val item = rememberItem(page.section, page.id)
    val gold = C.Gold
    val view by produceState<ReadView?>(null, item, page.part, Local.rite) {
        value = null
        val book = item ?: return@produceState
        value = try {
            withContext(Dispatchers.Default) {
                when (book.section) {
                    "torah" -> {
                        val p = Biblio.parasha(book)
                        if (page.part < p.lectures.size) {
                            // Les montées sans référence continuent là où la précédente s’arrête.
                            var chapter = Biblio.torahStartChapter(book.id)
                            var lastVerse = 0
                            var hebrew: List<Verse> = emptyList()
                            for (k in 0..page.part) {
                                val l = p.lectures[k]
                                val refChapter = REF.find(l.ref)?.groupValues?.get(1)?.toIntOrNull()
                                val vs = if (refChapter != null) Rich.verses(l.he, refChapter, gold) else Rich.verses(l.he, chapter, gold, lastVerse)
                                vs.lastOrNull { it.verse > 0 }?.let { chapter = it.chapter; lastVerse = it.verse }
                                if (k == page.part) hebrew = vs
                            }
                            val l = p.lectures[page.part]
                            ReadView(hebrew, alignRachi(hebrew, Rich.verses(l.rachi, 1, gold)), Biblio.french(p.sf), parts = p.lectures.size + 1, note = l.ref)
                        } else {
                            ReadView(paragraphs = Rich.paragraphs(Rich.annotate(p.haftara, gold)), parts = p.lectures.size + 1)
                        }
                    }
                    "neviim", "ketouvim" -> {
                        val ch = Biblio.chapters(book)
                        ReadView(Rich.verses(ch.getOrElse(page.part) { "" }, page.part + 1, gold, rollover = false), french = Biblio.french(book.sf), parts = ch.size)
                    }
                    "michna" -> {
                        val ch = Biblio.chapters(book)
                        ReadView(Rich.verses(ch.getOrElse(page.part) { "" }, page.part + 1, gold, rollover = false), parts = ch.size)
                    }
                    else -> {
                        val list = Biblio.ritePrayers(book)
                        val pr = list.getOrNull(page.part)
                        val html = pr?.rites?.get(Local.rite) ?: pr?.rites?.get("tous") ?: pr?.rites?.values?.firstOrNull() ?: ""
                        ReadView(paragraphs = Rich.paragraphs(Rich.annotate(html, gold)), parts = list.size, names = list.map { r -> r.fr })
                    }
                }
            }
        } catch (e: Exception) {
            ReadView(note = "Ce texte n’a pas pu être ouvert.")
        }
    }
    val state = rememberLazyListState()
    LaunchedEffect(page) { state.scrollToItem(0) }
    val title = if (item == null) "" else "${item.fr} · ${partTitle(item, page.part, view?.names ?: emptyList())}"

    ModulePage(title, nav, state = state, actions = { TextSizeButtons(); Spacer(Modifier.width(8.dp)) }) {
        val v = view
        if (item == null || v == null) {
            item { Loading() }
            return@ModulePage
        }
        val hasFrench = v.french.isNotEmpty()
        item {
            ChipRow {
                if (item.section == "torah" && page.part < 7) ChoiceChip("Rachi", Local.rachi) { Local.updateRachi(!Local.rachi) }
                if (hasFrench) ChoiceChip("Français", Local.french) { Local.updateFrench(!Local.french) }
                if (item.section == "sidour" || item.section == "prieres") {
                    ChoiceChip("Séfarade", Local.rite == "sef") { Local.updateRite("sef") }
                    ChoiceChip("Achkénaze", Local.rite == "ach") { Local.updateRite("ach") }
                }
            }
        }
        if (v.note.isNotBlank()) item { Text(v.note, color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
        if (item.section == "sidour" || item.section == "prieres") {
            item {
                Text(
                    "En bleu : passages réservés à certains jours (fêtes, Roch ’Hodech, jours de pénitence…).",
                    color = Rich.conditionalColor, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
        }
        items(v.verses.size) { i ->
            val x = v.verses[i]
            val fr = if (Local.french && x.verse > 0) v.french.getOrNull(x.chapter - 1)?.getOrNull(x.verse - 1) else null
            val ra = if (Local.rachi && x.verse > 0) v.rachi[x.chapter to x.verse] else null
            VerseItem(x, fr, ra)
        }
        items(v.paragraphs.size) { i ->
            Text(
                v.paragraphs[i], fontFamily = Serif, fontSize = heSize(), lineHeight = heLine(), color = C.Ink,
                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        if (v.parts > 1) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) {
                        if (page.part > 0) NavCard("Précédent", partTitle(item, page.part - 1, v.names)) { nav.stack.replace(page.copy(part = page.part - 1)) }
                    }
                    Box(Modifier.weight(1f)) {
                        if (page.part < v.parts - 1) NavCard("Suivant", partTitle(item, page.part + 1, v.names)) { nav.stack.replace(page.copy(part = page.part + 1)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerseItem(v: Verse, fr: String?, rachi: AnnotatedString?) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        if (v.marker.isNotBlank()) {
            Text(v.marker, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = C.Fire, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), textAlign = TextAlign.Right)
        }
        Row(verticalAlignment = Alignment.Top) {
            if (v.verse > 0) {
                Text("${v.chapter}:${v.verse}", color = C.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp, end = 8.dp))
            }
            Text(
                v.text, fontFamily = Serif, fontSize = heSize(), lineHeight = heLine(), color = C.Ink,
                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                textAlign = TextAlign.Right, modifier = Modifier.weight(1f),
            )
            if (v.label.isNotBlank()) {
                Text(v.label, fontFamily = Serif, fontSize = 15.sp, color = C.Gold, modifier = Modifier.padding(start = 8.dp, top = 6.dp))
            }
        }
        if (!fr.isNullOrBlank()) {
            Text(fr, fontSize = frSize(), lineHeight = frLine(), color = C.Muted, modifier = Modifier.padding(top = 6.dp))
        }
        if (rachi != null && rachi.text.isNotBlank()) {
            Column(
                Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface2).padding(12.dp),
            ) {
                Text("רש״י · Rachi", color = C.Gold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right)
                Text(
                    rachi, fontFamily = Serif, fontSize = frSize(), lineHeight = frLine(), color = C.Ink.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                    textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
    }
}
