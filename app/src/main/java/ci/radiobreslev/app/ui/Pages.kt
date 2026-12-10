package ci.radiobreslev.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.player.PlayerHub

/** Rubriques natives reprises de l’application d’origine. Chaque page s’empile au-dessus des onglets. */
sealed interface Page {
    data object SidourHome : Page
    data class SidourOfficeList(val officeId: String) : Page
    data class SidourReader(val kind: String, val office: String, val n: Int) : Page
    data object TikounHome : Page
    data object LibraryHome : Page
    data class LibrarySection(val id: String) : Page
    data class LibraryBook(val section: String, val id: String) : Page
    data class LibraryText(val section: String, val id: String, val part: Int) : Page
    data object Songs : Page
    data object CalendarHome : Page
    data object Times : Page
    data class ParashaWeek(val index: Int) : Page
    data object GamesHome : Page
    data class QuizGame(val cat: String) : Page
    data object AlefBeth : Page
    data object NahmanHome : Page
    data class TaleRead(val n: Int) : Page
    data object DailyLife : Page
    data object NotesHome : Page
    data class NoteEditor(val id: Long) : Page
    data object Shows : Page
    data object WakeAndReminders : Page
    data object Sleep : Page
    data object Sport : Page
    data object RavQuestions : Page
}

class PageStack {
    val pages = mutableStateListOf<Page>()
    fun push(p: Page) { pages.add(p) }
    fun pop() { if (pages.isNotEmpty()) pages.removeAt(pages.size - 1) }
    fun replace(p: Page) { if (pages.isNotEmpty()) pages[pages.size - 1] = p else pages.add(p) }
    fun clear() { pages.clear() }
}

@Composable
fun PageHost(nav: Nav, hub: PlayerHub) {
    val holder = rememberSaveableStateHolder()
    val target = nav.stack.pages.lastOrNull() to nav.stack.pages.size
    AnimatedContent(
        targetState = target,
        transitionSpec = {
            if (targetState.second >= initialState.second) {
                (slideInHorizontally(tween(300)) { it } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(tween(300)) { -it / 5 } + fadeOut(tween(220)))
            } else {
                (slideInHorizontally(tween(300)) { -it / 5 } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(tween(260)) { it } + fadeOut(tween(260)))
            }
        },
        label = "pages",
    ) { (page, depth) ->
        if (page != null) {
            holder.SaveableStateProvider("$depth:$page") {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(C.night)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                ) {
                    PageContent(page, nav, hub)
                }
            }
        }
    }
}

@Composable
private fun PageContent(page: Page, nav: Nav, hub: PlayerHub) {
    when (page) {
        Page.SidourHome -> SidourHomeScreen(nav)
        is Page.SidourOfficeList -> SidourOfficeScreen(page.officeId, nav)
        is Page.SidourReader -> SidourReaderScreen(page, nav)
        Page.TikounHome -> TikounScreen(nav)
        Page.LibraryHome -> OfflineLibraryScreen(nav)
        is Page.LibrarySection -> LibrarySectionScreen(page.id, nav)
        is Page.LibraryBook -> LibraryBookScreen(page.section, page.id, nav)
        is Page.LibraryText -> LibraryTextScreen(page, nav)
        Page.Songs -> SongsScreen(hub, nav)
        Page.CalendarHome -> CalendarScreen(nav)
        Page.Times -> TimesScreen(nav)
        is Page.ParashaWeek -> ParashaScreen(page.index, nav)
        Page.GamesHome -> GamesScreen(nav)
        is Page.QuizGame -> QuizScreen(page.cat, nav)
        Page.AlefBeth -> AlefBethScreen(nav)
        Page.NahmanHome -> NahmanScreen(nav)
        is Page.TaleRead -> TaleScreen(page.n, nav)
        Page.DailyLife -> DailyLifeScreen(nav)
        Page.NotesHome -> NotesScreen(nav)
        is Page.NoteEditor -> NoteEditorScreen(page.id, nav)
        Page.Shows -> ShowsScreen(nav)
        Page.WakeAndReminders -> WakeSettingsScreen(nav)
        Page.Sleep -> SleepScreen(hub, nav)
        Page.Sport -> SportScreen(hub, nav)
        Page.RavQuestions -> RavScreen(nav)
    }
}

/* ===================================================== éléments communs */

@Composable
fun ModuleTopBar(title: String, he: String = "", onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(C.Night, C.Night.copy(alpha = 0.92f))))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = C.Ink) }
        Text(title, style = MaterialTheme.typography.titleLarge, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (he.isNotBlank()) Text(he, fontFamily = Serif, fontSize = 19.sp, color = C.Gold, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp))
        actions()
    }
}

/** Page de rubrique : barre de titre et liste défilante. */
@Composable
fun ModulePage(
    title: String,
    nav: Nav,
    he: String = "",
    state: LazyListState = rememberLazyListState(),
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        ModuleTopBar(title, he, onBack = { nav.stack.pop() }, actions = actions)
        LazyColumn(state = state, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), content = content)
    }
}

@Composable
fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = C.Gold)
    }
}

/** Grande tuile de rubrique (dégradé, icône dorée). */
@Composable
fun ModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card3D(modifier.height(150.dp), brush = Brush.linearGradient(colors), onClick = onClick) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            IconBadge(icon, size = 42.dp)
            Spacer(Modifier.weight(1f))
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Grille de tuiles, deux par ligne. */
fun LazyListScope.tileGrid(tiles: List<TileSpec>) {
    tiles.chunked(2).forEach { row ->
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { t -> ModuleTile(t.title, t.subtitle, t.icon, t.colors, Modifier.weight(1f), t.onClick) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

data class TileSpec(val title: String, val subtitle: String, val icon: ImageVector, val colors: List<Color>, val onClick: () -> Unit)

object Tints {
    val royal = listOf(Color(0xFF2E4A9E), Color(0xFF131C3A))
    val fire = listOf(Color(0xFFB4501A), Color(0xFF2A1208))
    val gold = listOf(Color(0xFF8A6418), Color(0xFF221707))
    val teal = listOf(Color(0xFF167A78), Color(0xFF0A2624))
    val plum = listOf(Color(0xFF6A2B7A), Color(0xFF1E0D24))
    val ruby = listOf(Color(0xFF9B2335), Color(0xFF260A10))
    val cedar = listOf(Color(0xFF1F6B45), Color(0xFF0A2016))
    val slate = listOf(Color(0xFF3B4A63), Color(0xFF151B26))
}

/** Ligne de liste : titre, sous-titre et nom hébreu à droite. */
@Composable
fun ListRow(title: String, subtitle: String = "", he: String = "", leading: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = C.Ink, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, color = C.Muted, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (he.isNotBlank()) Text(he, fontFamily = Serif, fontSize = 19.sp, color = C.Gold, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = C.Muted, modifier = Modifier.padding(start = 4.dp))
    }
}

/** Pastille ronde numérotée. */
@Composable
fun NumberBadge(text: String, size: androidx.compose.ui.unit.Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(50)).background(C.Gold.copy(alpha = 0.16f)).border(1.dp, C.Gold.copy(alpha = 0.4f), RoundedCornerShape(50)),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = C.Gold, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
}

@Composable
fun ChoiceChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) C.Gold else C.Surface2, tween(200), label = "chip")
    val fg by animateColorAsState(if (selected) C.Night else C.Ink, tween(200), label = "chipText")
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, if (selected) C.Gold else C.Line, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
}

@Composable
fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Boutons A− / A+ de la taille du texte des rubriques d’étude et de prière. */
@Composable
fun TextSizeButtons() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SmallSquare("A−") { Local.updateText(Local.textStep - 1) }
        Spacer(Modifier.width(6.dp))
        SmallSquare("A+") { Local.updateText(Local.textStep + 1) }
    }
}

@Composable
fun SmallSquare(text: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(C.Surface2).border(1.dp, C.Line, RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = C.Ink, style = MaterialTheme.typography.labelLarge) }
}

fun heSize(): TextUnit = listOf(20, 22, 25, 28, 32, 37)[Local.textStep].sp
fun heLine(): TextUnit = listOf(32, 36, 41, 46, 52, 59)[Local.textStep].sp
fun frSize(): TextUnit = listOf(14, 15, 16, 18, 20, 23)[Local.textStep].sp
fun frLine(): TextUnit = listOf(21, 23, 25, 28, 31, 35)[Local.textStep].sp

@Composable
fun InfoCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card3D(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        Column(Modifier.padding(18.dp)) { content() }
    }
}

@Composable
fun Bullet(text: String, color: Color = C.Gold, textColor: Color = C.Ink) {
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 8.dp).size(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(10.dp))
        Text(text, color = textColor, style = MaterialTheme.typography.bodyMedium)
    }
}
