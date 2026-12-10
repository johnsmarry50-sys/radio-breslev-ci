package ci.radiobreslev.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.Catalog
import ci.radiobreslev.app.data.Prefs
import ci.radiobreslev.app.data.Sefaria
import ci.radiobreslev.app.data.TextDoc
import ci.radiobreslev.app.data.Translate
import kotlinx.coroutines.CancellationException

private val SIZES = listOf(21 to 15, 23 to 16, 26 to 17, 29 to 19, 33 to 21)

@Composable
fun ReaderScreen(ref: String, nav: Nav) {
    val context = LocalContext.current
    var doc by remember(ref) { mutableStateOf<TextDoc?>(null) }
    var failed by remember(ref) { mutableStateOf(false) }
    var attempt by remember(ref) { mutableIntStateOf(0) }
    val translated = remember(ref) { mutableStateMapOf<Int, String>() }
    var showOriginal by remember(ref) { mutableStateOf(false) }
    var translating by remember(ref) { mutableStateOf(false) }
    val list = rememberLazyListState()

    LaunchedEffect(ref, attempt) {
        failed = false
        doc = null
        try {
            val d = Sefaria.text(ref)
            doc = d
            Prefs.addHistory(d.ref, d.heRef)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }

    // Traduction Google : quand la langue choisie n’est pas celle de la traduction Sefaria.
    val target = Prefs.lang
    val d = doc
    val trLang = d?.translation?.lang?.substringBefore('-') ?: ""
    val needsTranslation = d != null && Prefs.autoTranslate && target != "he" && trLang != target &&
        (d.translation != null || d.source != null)
    LaunchedEffect(d, target, Prefs.autoTranslate) {
        translated.clear()
        if (d == null || !needsTranslation) return@LaunchedEffect
        val from = d.translation ?: d.source ?: return@LaunchedEffect
        translating = true
        try {
            from.segs.indices.chunked(6).forEach { chunk ->
                val plain = chunk.map { htmlToPlain(from.segs[it].html) }
                val out = Translate.translate(plain, from.lang, target)
                chunk.forEachIndexed { k, i -> translated[i] = out[k] }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            toast(context, "Traduction Google indisponible pour le moment")
        } finally {
            translating = false
        }
    }

    val (heSize, trSize) = SIZES[Prefs.fontStep.coerceIn(0, SIZES.size - 1)]
    val targetLang = Translate.lang(target)

    Box(Modifier.fillMaxSize().background(C.Bg).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
        Column(Modifier.fillMaxSize()) {
            // Barre du haut
            Row(
                Modifier.fillMaxWidth().background(C.Surface).windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { nav.reader = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = C.Ink) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Catalog.frLabel(d?.ref ?: ref), style = MaterialTheme.typography.titleMedium, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!d?.heRef.isNullOrBlank()) Text(d!!.heRef, fontFamily = Serif, fontSize = 15.sp, color = C.Muted, maxLines = 1)
                }
                IconButton(onClick = { nav.sheet = "lang" }) { Icon(Icons.Rounded.Translate, contentDescription = "Langue de traduction", tint = C.Gold) }
                val marked = d != null && Prefs.isMarked(d.ref)
                IconButton(onClick = {
                    if (d != null) toast(context, if (Prefs.toggleMark(d.ref, d.heRef)) "Marque-page ajouté" else "Marque-page retiré")
                }) {
                    Icon(if (marked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, contentDescription = "Marque-page", tint = if (marked) C.Gold else C.Ink)
                }
                IconButton(onClick = { Prefs.updateFont((Prefs.fontStep + 1) % SIZES.size) }) {
                    Icon(Icons.Rounded.TextFields, contentDescription = "Taille du texte", tint = C.Ink)
                }
            }

            when {
                failed -> Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Texte indisponible", style = MaterialTheme.typography.headlineSmall, color = C.Ink)
                    Text(
                        "Le texte n’a pas pu être chargé. Vérifiez votre connexion, ou ouvrez-le sur Sefaria.",
                        color = C.Muted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
                    )
                    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SheetButton("Réessayer") { attempt++ }
                        SheetButton("Ouvrir sur Sefaria") { openUrl(context, Sefaria.webUrl(ref), true) }
                    }
                }
                d == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = C.Gold)
                }
                else -> LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 30.dp)) {
                    item {
                        Segmented(
                            listOf("both" to "Les deux", "he" to "Hébreu", "tr" to "Traduction"),
                            selected = Prefs.mode, onSelect = { Prefs.updateMode(it) },
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
                        )
                    }
                    item {
                        TranslationBanner(
                            needs = needsTranslation, translating = translating || Translate.status.isNotBlank(),
                            status = Translate.status, langName = targetLang.fr, hasTranslation = d.translation != null,
                            trIsTarget = trLang == target, showOriginal = showOriginal,
                            onToggle = { showOriginal = !showOriginal }, onLang = { nav.sheet = "lang" },
                        )
                    }
                    val src = d.source?.segs ?: emptyList()
                    val tr = d.translation?.segs ?: emptyList()
                    val count = maxOf(src.size, tr.size)
                    val rows = (0 until count).filter { i ->
                        (src.getOrNull(i)?.html?.isNotBlank() == true) || (tr.getOrNull(i)?.html?.isNotBlank() == true)
                    }
                    itemsIndexed(rows, key = { _, i -> i }) { _, i ->
                        val he = src.getOrNull(i)?.html?.takeIf { it.isNotBlank() }
                        val en = tr.getOrNull(i)?.html?.takeIf { it.isNotBlank() }
                        val n = (src.getOrNull(i) ?: tr.getOrNull(i))?.n ?: ""
                        val label = n.toIntOrNull()?.let { (it + d.offset).toString() } ?: n
                        // Texte traduit : la traduction Google de la traduction (ou de l’hébreu si elle manque)
                        val google = if (needsTranslation && !showOriginal) translated[i] else null
                        val transText = google ?: en?.let { htmlToAnnotated(it).text }
                        Segment(
                            number = label,
                            hebrew = he,
                            translation = if (google == null) en else null,
                            translatedPlain = google,
                            showHe = Prefs.mode != "tr" || transText == null,
                            showTr = Prefs.mode != "he" || he == null,
                            heSize = heSize, trSize = trSize,
                            rtlTranslation = google != null && targetLang.rtl,
                        )
                    }
                    item {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            NavButton("Précédent", d.prev, left = true, modifier = Modifier.weight(1f)) { nav.reader = it }
                            NavButton("Suivant", d.next, left = false, modifier = Modifier.weight(1f)) { nav.reader = it }
                        }
                    }
                    item {
                        val credits = listOfNotNull(
                            d.source?.let { "Hébreu : ${it.title}" },
                            d.translation?.let { "Traduction : ${it.title}" + if (it.license.isNotBlank()) " (${it.license})" else "" },
                            if (needsTranslation) "Traduction automatique en ${targetLang.fr.lowercase()} : Google" else null,
                        ).joinToString(" · ")
                        Text(
                            "$credits. Textes fournis par Sefaria.",
                            color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 10.dp).clip(RoundedCornerShape(12.dp))
                                .clickable { openUrl(context, Sefaria.webUrl(d.ref), true) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Ouvrir ce texte sur Sefaria", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                            Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = C.Gold, modifier = Modifier.padding(start = 4.dp).size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslationBanner(
    needs: Boolean, translating: Boolean, status: String, langName: String, hasTranslation: Boolean,
    trIsTarget: Boolean, showOriginal: Boolean, onToggle: () -> Unit, onLang: () -> Unit,
) {
    val text = when {
        trIsTarget -> "Traduction en $langName de Sefaria."
        needs && translating -> status.ifBlank { "Traduction Google en cours…" }
        needs && showOriginal -> if (hasTranslation) "Traduction d’origine affichée (anglais)." else "Texte original affiché."
        needs -> "Traduit en ${langName.lowercase()} par Google."
        !Prefs.autoTranslate -> "Traduction Google désactivée dans les réglages."
        else -> ""
    }
    if (text.isBlank()) return
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp).clip(RoundedCornerShape(14.dp))
            .background(C.Surface2).border(1.dp, C.Line, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Translate, contentDescription = null, tint = C.Gold, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        if (translating) CircularProgressIndicator(color = C.Gold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        else if (needs) Text(
            if (showOriginal) "Traduire" else "Original", color = C.Gold, style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggle).padding(6.dp),
        )
        else Text(
            "Langue", color = C.Gold, style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onLang).padding(6.dp),
        )
    }
}

@Composable
private fun Segment(
    number: String, hebrew: String?, translation: String?, translatedPlain: String?,
    showHe: Boolean, showTr: Boolean, heSize: Int, trSize: Int, rtlTranslation: Boolean,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
            Text(
                number, color = C.Gold, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.width(34.dp).padding(top = 6.dp),
            )
            Column(Modifier.weight(1f)) {
                if (hebrew != null && showHe) {
                    Text(
                        htmlToAnnotated(hebrew),
                        style = TextStyle(
                            fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = heSize.sp, lineHeight = (heSize * 1.75f).sp,
                            color = C.Ink, textDirection = TextDirection.Rtl, textAlign = TextAlign.Start,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (showTr) {
                    val style = TextStyle(
                        fontFamily = Sans, fontSize = trSize.sp, lineHeight = (trSize * 1.55f).sp,
                        color = C.Ink.copy(alpha = 0.92f),
                        textDirection = if (rtlTranslation) TextDirection.Rtl else TextDirection.Ltr,
                    )
                    when {
                        translatedPlain != null -> Text(translatedPlain, style = style, modifier = Modifier.padding(top = if (hebrew != null && showHe) 8.dp else 0.dp))
                        translation != null -> Text(htmlToAnnotated(translation), style = style, modifier = Modifier.padding(top = if (hebrew != null && showHe) 8.dp else 0.dp))
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line.copy(alpha = 0.6f)))
    }
}

@Composable
private fun NavButton(text: String, ref: String?, left: Boolean, modifier: Modifier, onGo: (String) -> Unit) {
    val enabled = ref != null
    Row(
        modifier.height(52.dp).clip(RoundedCornerShape(16.dp))
            .background(if (enabled) C.Surface2 else C.Surface)
            .border(1.dp, C.Line, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) { ref?.let(onGo) },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (enabled) C.Ink else C.Muted.copy(alpha = 0.5f)
        if (left) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = tint)
        Text(text, color = tint, style = MaterialTheme.typography.labelLarge)
        if (!left) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = tint)
    }
}
