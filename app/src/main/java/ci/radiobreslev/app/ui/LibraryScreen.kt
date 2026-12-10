package ci.radiobreslev.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.Book
import ci.radiobreslev.app.data.Catalog
import ci.radiobreslev.app.data.Category
import ci.radiobreslev.app.data.Part
import ci.radiobreslev.app.data.Prefs
import ci.radiobreslev.app.data.Sefaria
import kotlinx.coroutines.CancellationException

fun categoryIcon(id: String): ImageVector = when (id) {
    "breslev" -> Icons.Rounded.LocalFireDepartment
    "torah" -> Icons.Rounded.AutoStories
    "neviim" -> Icons.Rounded.RecordVoiceOver
    "ketouvim" -> Icons.Rounded.LibraryMusic
    "michna" -> Icons.Rounded.Layers
    "talmud" -> Icons.Rounded.Forum
    "halakha" -> Icons.Rounded.Balance
    "midrach" -> Icons.Rounded.Lightbulb
    "hassidout" -> Icons.Rounded.Spa
    "moussar" -> Icons.Rounded.SelfImprovement
    else -> Icons.Rounded.AutoAwesome
}

fun categoryColors(id: String): List<Color> = when (id) {
    "breslev" -> listOf(Color(0xFFA9481A), Color(0xFF2A1208))
    "torah" -> listOf(Color(0xFF2E4A9A), Color(0xFF111A38))
    "neviim" -> listOf(Color(0xFF5E2E8C), Color(0xFF181033))
    "ketouvim" -> listOf(Color(0xFF1F6E8C), Color(0xFF0B1C2A))
    "michna" -> listOf(Color(0xFF6B3A8E), Color(0xFF1A1233))
    "talmud" -> listOf(Color(0xFF0F6A70), Color(0xFF0A1C28))
    "halakha" -> listOf(Color(0xFF9A5A14), Color(0xFF241509))
    "midrach" -> listOf(Color(0xFF86304A), Color(0xFF1E0F1C))
    "hassidout" -> listOf(Color(0xFF8C6A1E), Color(0xFF221A08))
    "moussar" -> listOf(Color(0xFF2F7A4E), Color(0xFF0C1E14))
    else -> listOf(Color(0xFF3B3F9A), Color(0xFF12123A))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(nav: Nav) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf("marks") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item { PageHeader("Bibliothèque") }
        item {
            Card3D(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                brush = Brush.linearGradient(listOf(Color(0xFF2E4A9A), Color(0xFF10182D))),
                corner = 28.dp,
            ) {
                Text(
                    "ספר", fontFamily = Serif, fontWeight = FontWeight.Black, fontSize = 120.sp,
                    color = C.Gold.copy(alpha = 0.1f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 6.dp),
                )
                Column(Modifier.padding(20.dp)) {
                    Box(
                        Modifier.size(58.dp).clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(C.Royal, Color(0xFFB18A42))))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text("ב", fontFamily = Serif, fontSize = 32.sp, color = Color.White) }
                    Text("Beth HaMidrash", style = MaterialTheme.typography.displaySmall, color = Color.White, modifier = Modifier.padding(top = 14.dp))
                    Text(
                        "La bibliothèque en français : Torah, Talmud et Bible avec le texte hébreu, une traduction et les commentaires.",
                        color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp),
                    )
                    FlowRow(
                        Modifier.padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Tanakh", "Talmud Bavli", "Talmud Yerouchalmi", "Michna", "Rambam", "Choul’han Aroukh", "Zohar", "Hassidout", "Moussar", "Midrach", "Tefilot").forEach {
                            Text(
                                it, color = Color.White, style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.1f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    Row(
                        Modifier.padding(top = 18.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp))
                            .background(C.gold).clickable { openUrl(context, Links.BETH, true) },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Ouvrir la bibliothèque", color = C.Night, style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = C.Night, modifier = Modifier.padding(start = 6.dp).size(18.dp))
                    }
                }
            }
        }

        item { SectionTitle("Sans Internet", Modifier.padding(horizontal = 20.dp)) }
        tileGrid(
            listOf(
                TileSpec("Torah et Rachi", "Les 54 parachiot, montée par montée", sectionIcon("torah"), sectionTint("torah")) { nav.stack.push(Page.LibrarySection("torah")) },
                TileSpec("Tehilim", "Les 150 psaumes, avec le français", sectionIcon("ketouvim"), sectionTint("ketouvim")) { nav.stack.push(Page.LibraryBook("ketouvim", "k-psaumes")) },
                TileSpec("Toute la bibliothèque", "Prophètes, Écrits, Michna, sidour", sectionIcon(""), sectionTint("neviim")) { nav.stack.push(Page.LibraryHome) },
                TileSpec("Sidour mot à mot", "Hébreu, phonétique et français", sectionIcon("sidour"), sectionTint("sidour")) { nav.stack.push(Page.SidourHome) },
            )
        )

        item { SectionTitle("Catalogue", Modifier.padding(horizontal = 20.dp)) }
        items(Catalog.categories.chunked(2)) { row ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { c -> CategoryTile(c, Modifier.weight(1f)) { nav.category = c } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        item { SectionTitle("Ma bibliothèque", Modifier.padding(horizontal = 20.dp)) }
        item {
            Segmented(
                listOf("marks" to "Marque-pages", "hist" to "Historique", "likes" to "Titres aimés"),
                selected = tab, onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        when (tab) {
            "likes" -> {
                if (Prefs.likes.isEmpty()) item { EmptyNote("Pendant l’écoute, touchez le cœur pour garder ici les titres que vous aimez.") }
                items(Prefs.likes, key = { "l" + it.title + it.artist }) { l ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoverImage(l.cover, Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(l.title, color = C.Ink, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(l.artist, color = C.Muted, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { Prefs.removeLike(l) }) { Icon(Icons.Rounded.Delete, contentDescription = "Retirer", tint = C.Muted) }
                    }
                }
            }
            else -> {
                val list = if (tab == "marks") Prefs.marks else Prefs.history
                if (list.isEmpty()) item {
                    EmptyNote(
                        if (tab == "marks") "Aucun marque-page. Dans un texte, touchez l’icône marque-page pour le retrouver ici."
                        else "Les textes que vous ouvrez apparaîtront ici.",
                    )
                }
                items(list, key = { tab + it.ref }) { m ->
                    Row(
                        Modifier.fillMaxWidth().clickable { nav.open(m.ref) }.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(Catalog.frLabel(m.ref), color = C.Ink, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (m.he.isNotBlank()) Text(m.he, color = C.Muted, fontFamily = Serif, fontSize = 16.sp, maxLines = 1)
                        }
                        if (tab == "marks") {
                            IconButton(onClick = { Prefs.removeMark(m.ref) }) { Icon(Icons.Rounded.Delete, contentDescription = "Retirer", tint = C.Muted) }
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = C.Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNote(text: String) {
    Text(text, color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp))
}

@Composable
private fun CategoryTile(c: Category, modifier: Modifier, onClick: () -> Unit) {
    Card3D(modifier.height(150.dp), brush = Brush.linearGradient(categoryColors(c.id)), onClick = onClick) {
        Text(
            c.he, fontFamily = Serif, fontWeight = FontWeight.Black, fontSize = 44.sp, color = Color.White.copy(alpha = 0.1f),
            maxLines = 1, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp),
        )
        Column(Modifier.padding(14.dp)) {
            IconBadge(categoryIcon(c.id), size = 40.dp)
            Text(c.fr, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
            Text("${c.books.size} livres", color = C.GoldLight, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/* ------------------------------------------------------------ une catégorie */

@Composable
fun CategoryScreen(c: Category, nav: Nav) {
    Box(Modifier.fillMaxSize().background(C.night).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { nav.category = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = C.Ink) }
                    Text(c.fr, style = MaterialTheme.typography.titleLarge, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(c.he, fontFamily = Serif, fontSize = 20.sp, color = C.Gold, modifier = Modifier.padding(end = 12.dp))
                }
            }
            item {
                Card3D(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    brush = Brush.linearGradient(categoryColors(c.id)),
                    corner = 26.dp,
                ) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(categoryIcon(c.id), size = 54.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.fr, color = Color.White, style = MaterialTheme.typography.headlineSmall)
                            Text(c.blurb, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item {
                CoverFlow(c.books, itemWidth = 136.dp, modifier = Modifier.padding(top = 6.dp)) { b -> Book3D(b, onClick = { nav.book = b }) }
            }
            item { SectionTitle("Tous les livres", Modifier.padding(horizontal = 20.dp)) }
            items(c.books, key = { it.ref }) { b ->
                Row(
                    Modifier.fillMaxWidth().clickable { nav.book = b }.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(b.fr, color = C.Ink, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val sub = listOfNotNull(
                            b.note.ifBlank { null },
                            when {
                                b.count > 0 && b.daf -> "${b.count - 1} pages"
                                b.count > 0 -> "${b.count} chapitres"
                                else -> null
                            },
                        ).joinToString(" · ")
                        if (sub.isNotBlank()) Text(sub, color = C.Muted, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(b.he, fontFamily = Serif, fontSize = 18.sp, color = C.Gold, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = C.Muted)
                }
            }
        }
    }
}

/* ------------------------------------------------------ choix du chapitre */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookSheet(book: Book, nav: Nav) {
    val context = LocalContext.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val parts by produceState<List<Part>?>(null, book) {
        value = if (book.count > 0) {
            val start = if (book.daf) 2 else 1
            listOf(Part(book.ref, (start..book.count).map { n -> "$n" to (book.ref + " " + n + if (book.daf) "a" else "") }))
        } else {
            try { Sefaria.shape(book.ref) } catch (e: CancellationException) { throw e } catch (e: Exception) { emptyList() }
        }
    }
    val last = Prefs.history.firstOrNull { it.ref == book.ref || it.ref.startsWith(book.ref + " ") }?.ref

    ModalBottomSheet(onDismissRequest = { nav.book = null }, sheetState = state, containerColor = C.Surface) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(book.fr, style = MaterialTheme.typography.headlineSmall, color = C.Ink)
                    if (book.note.isNotBlank()) Text(book.note, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                }
                Text(book.he, fontFamily = Serif, fontSize = 24.sp, color = C.Gold)
            }
            if (last != null) {
                Row(
                    Modifier.padding(top = 14.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(C.gold)
                        .clickable { nav.open(last) },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Reprendre : " + Catalog.frLabel(last), color = C.Night, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val p = parts
            when {
                p == null -> Text("Chargement des chapitres…", color = C.Muted, modifier = Modifier.padding(vertical = 24.dp))
                p.isEmpty() -> Column(Modifier.padding(vertical = 18.dp)) {
                    Text("Le sommaire de ce livre n’a pas pu être chargé.", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SheetButton("Ouvrir le début") { nav.open(book.ref) }
                        SheetButton("Voir sur Sefaria") { openUrl(context, Sefaria.webUrl(book.ref), true) }
                    }
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(58.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 30.dp),
                ) {
                    p.forEach { part ->
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                if (p.size > 1) Catalog.frLabel(part.title) else if (book.daf) "Choisissez une page (daf)" else "Choisissez un chapitre",
                                color = C.Muted, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        items(part.sections) { (label, ref) ->
                            val isLast = last != null && (last == ref || last.startsWith("$ref:"))
                            Box(
                                Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                                    .background(if (isLast) C.Gold.copy(alpha = 0.25f) else C.Surface2)
                                    .border(1.dp, if (isLast) C.Gold else C.Line, RoundedCornerShape(14.dp))
                                    .clickable { nav.open(ref) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, color = if (isLast) C.Gold else C.Ink, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SheetButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.height(46.dp).clip(RoundedCornerShape(14.dp)).background(C.Surface2).border(1.dp, C.Line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = C.Ink, style = MaterialTheme.typography.labelLarge) }
}
