package ci.radiobreslev.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.CalItem
import ci.radiobreslev.app.data.Catalog
import ci.radiobreslev.app.data.Prefs
import ci.radiobreslev.app.data.Sefaria
import ci.radiobreslev.app.data.Suggestion
import ci.radiobreslev.app.data.Translate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class CalStyle(val label: String, val icon: ImageVector, val colors: List<Color>)

private fun calStyle(title: String): CalStyle {
    val royal = listOf(Color(0xFF2E4A9A), Color(0xFF111A38))
    val teal = listOf(Color(0xFF0F6A70), Color(0xFF0A1C28))
    val violet = listOf(Color(0xFF5E2E8C), Color(0xFF181033))
    val wine = listOf(Color(0xFF86304A), Color(0xFF1E0F1C))
    val amber = listOf(Color(0xFF9A5A14), Color(0xFF241509))
    val fire = listOf(Color(0xFFA9481A), Color(0xFF2A1208))
    return when (title) {
        "Parashat Hashavua" -> CalStyle("Paracha de la semaine", Icons.Rounded.AutoStories, royal)
        "Haftarah" -> CalStyle("Haftara", Icons.Rounded.RecordVoiceOver, violet)
        "Daf Yomi" -> CalStyle("Daf Yomi", Icons.Rounded.Forum, teal)
        "929" -> CalStyle("929 · Tanakh", Icons.Rounded.AutoStories, royal)
        "Daily Mishnah" -> CalStyle("Michna Yomit", Icons.Rounded.Layers, violet)
        "Daily Rambam" -> CalStyle("Rambam du jour", Icons.Rounded.Gavel, wine)
        "Daily Rambam (3 Chapters)" -> CalStyle("Rambam · 3 chapitres", Icons.Rounded.Gavel, wine)
        "Daf a Week" -> CalStyle("Daf de la semaine", Icons.Rounded.Forum, teal)
        "Halakhah Yomit" -> CalStyle("Halakha Yomit", Icons.Rounded.Balance, amber)
        "Arukh HaShulchan Yomi" -> CalStyle("Aroukh HaChoul’han", Icons.Rounded.Balance, amber)
        "Tanakh Yomi" -> CalStyle("Tanakh Yomi", Icons.Rounded.AutoStories, royal)
        "Tanya Yomi" -> CalStyle("Tanya du jour", Icons.Rounded.Spa, fire)
        "Yerushalmi Yomi" -> CalStyle("Yerouchalmi Yomi", Icons.Rounded.Forum, teal)
        else -> CalStyle(title, Icons.Rounded.Star, royal)
    }
}

private fun hebrewDate(): String = try {
    android.icu.text.SimpleDateFormat("d MMMM y", android.icu.util.ULocale("fr@calendar=hebrew")).format(Date())
} catch (e: Exception) {
    ""
}

@Composable
fun StudyScreen(nav: Nav) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    var retryKey by remember { mutableIntStateOf(0) }
    val calendar by produceState<List<CalItem>?>(null, retryKey) {
        value = try {
            Sefaria.calendar(TimeZone.getDefault().id ?: "Africa/Abidjan")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }
    val suggestions by produceState<List<Suggestion>>(emptyList(), query) {
        val q = query.trim()
        if (q.length < 2) {
            value = emptyList()
            return@produceState
        }
        val local = Catalog.search(q).map { (b, _) -> Suggestion(b.fr + "  ·  " + b.he, "book:" + b.ref, true) }
        value = local
        delay(300)
        val remote = try { Sefaria.names(q) } catch (e: CancellationException) { throw e } catch (e: Exception) { emptyList() }
        value = (local + remote).distinctBy { it.ref }.take(9)
    }

    fun openSuggestion(s: Suggestion) {
        focus.clearFocus()
        query = ""
        if (s.ref.startsWith("book:")) {
            val ref = s.ref.removePrefix("book:")
            Catalog.categories.flatMap { it.books }.firstOrNull { it.ref == ref }?.let { nav.book = it }
        } else {
            nav.open(s.ref)
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item { PageHeader("Étudier aujourd’hui") }
        item {
            Card3D(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                brush = Brush.linearGradient(listOf(Color(0xFF22336A), C.Night)),
            ) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRANCE).format(Date()).replaceFirstChar { it.uppercase() },
                            color = C.Muted, style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(hebrewDate(), color = C.GoldLight, style = MaterialTheme.typography.headlineSmall)
                    }
                    Text("לימוד", fontFamily = Serif, fontSize = 30.sp, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
        item {
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Un livre ou un passage : Tehilim 23…", color = C.Muted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = C.Gold) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Effacer", tint = C.Muted) }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { suggestions.firstOrNull()?.let { openSuggestion(it) } }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = C.Surface2,
                    unfocusedContainerColor = C.Surface2,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = C.Gold,
                    focusedTextColor = C.Ink,
                    unfocusedTextColor = C.Ink,
                ),
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp),
            )
        }
        if (suggestions.isNotEmpty()) {
            item {
                Card3D(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp), corner = 18.dp) {
                    Column {
                        suggestions.forEach { s ->
                            Row(
                                Modifier.fillMaxWidth().clickable { openSuggestion(s) }.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = C.Gold, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(Catalog.frLabel(s.label), color = C.Ink, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        item {
            BethCard(
                title = "Les études du jour sur Beth HaMidrash",
                text = "’Hok LeIsraël, Chnayim Mikra et la paracha de la semaine, en français avec le texte hébreu et les commentaires.",
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
            ) { openUrl(context, Links.BETH, true) }
        }

        item {
            BethCard(
                title = "Bibliothèque hors ligne",
                text = "Torah avec Rachi, Prophètes et Écrits en français, Michna, sidour : dans le téléphone, sans Internet.",
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
            ) { nav.stack.push(Page.LibraryHome) }
        }

        item { SectionTitle("Programme du jour", Modifier.padding(horizontal = 20.dp)) }
        val cal = calendar
        when {
            cal == null -> item {
                Text("Chargement du programme…", color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp))
            }
            cal.isEmpty() -> item {
                Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp), onClick = { retryKey++ }) {
                    Text(
                        "Le programme du jour n’a pas pu être chargé. Touchez ici pour réessayer.",
                        color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(18.dp),
                    )
                }
            }
            else -> {
                item { FeaturedStudy(cal.first()) { nav.open(cal.first().ref) } }
                items(cal.drop(1).chunked(2)) { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { c -> StudyTile(c, Modifier.weight(1f)) { nav.open(c.ref) } }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item { SectionTitle("Rabbi Na’hman de Breslev", Modifier.padding(horizontal = 20.dp)) }
        item {
            CoverFlow(Catalog.breslev.books, itemWidth = 136.dp) { b -> Book3D(b, onClick = { nav.book = b }) }
        }
        item {
            BethCard(
                title = "Les 13 contes de Rabbi Na’hman, expliqués",
                text = "Le conte, les notes de Rabbi Nathan, des clés de lecture et une mission pour la semaine.",
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
            ) { nav.stack.push(Page.NahmanHome) }
        }

        Prefs.history.firstOrNull()?.let { last ->
            item { SectionTitle("Reprendre la lecture", Modifier.padding(horizontal = 20.dp)) }
            item {
                Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp), onClick = { nav.open(last.ref) }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.History, size = 42.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(Catalog.frLabel(last.ref), color = C.Ink, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (last.he.isNotBlank()) Text(last.he, color = C.Muted, fontFamily = Serif, fontSize = 16.sp, maxLines = 1)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = C.Muted)
                    }
                }
            }
        }
    }
}

@Composable
fun PageHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.displaySmall,
        color = C.Ink,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
    )
}

@Composable
fun BethCard(title: String, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card3D(
        modifier.fillMaxWidth(),
        brush = Brush.linearGradient(listOf(Color(0xFF3A2E14), Color(0xFF1A1710))),
        onClick = onClick,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(C.Royal, Color(0xFFB18A42)))),
                contentAlignment = Alignment.Center,
            ) {
                Text("ב", fontFamily = Serif, fontSize = 28.sp, color = Color.White)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = C.GoldLight, style = MaterialTheme.typography.titleLarge)
                Text(text, color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = C.Gold)
        }
    }
}

@Composable
private fun FeaturedStudy(item: CalItem, onClick: () -> Unit) {
    val style = calStyle(item.title)
    val lang = Prefs.lang
    val description by produceState(item.description, item.description, lang) {
        if (item.description.isNotBlank() && lang != "en") {
            value = try { Translate.translateOne(item.description, "en", lang) } catch (e: CancellationException) { throw e } catch (e: Exception) { item.description }
        }
    }
    Card3D(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        brush = Brush.linearGradient(style.colors),
        corner = 26.dp,
        onClick = onClick,
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(style.icon, size = 46.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(style.label, color = C.GoldLight, style = MaterialTheme.typography.labelLarge)
                    Text(Catalog.frLabel(item.value), color = Color.White, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (item.heValue.isNotBlank()) {
                Text(
                    item.heValue, fontFamily = Serif, fontSize = 34.sp, color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Rtl),
                    textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
            if (description.isNotBlank()) {
                Text(
                    description, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium,
                    maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp),
                )
            }
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Lire " + Catalog.frLabel(item.ref), color = C.Gold, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = C.Gold)
            }
        }
    }
}

@Composable
private fun StudyTile(item: CalItem, modifier: Modifier, onClick: () -> Unit) {
    val style = calStyle(item.title)
    Card3D(modifier.height(176.dp), brush = Brush.linearGradient(style.colors), onClick = onClick) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            IconBadge(style.icon, size = 38.dp)
            Spacer(Modifier.height(10.dp))
            Text(style.label, color = C.GoldLight, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                Catalog.frLabel(item.value), color = Color.White, style = MaterialTheme.typography.titleMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.weight(1f))
            if (item.heValue.isNotBlank()) {
                Text(
                    item.heValue, fontFamily = Serif, fontSize = 18.sp, color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                    textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
