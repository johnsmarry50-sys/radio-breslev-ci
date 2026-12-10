package ci.radiobreslev.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.Games
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.data.Question

private const val ROUND = 10
private val Good = Color(0xFF3FB27F)
private val Bad = Color(0xFFE5534B)

private fun catIcon(id: String) = when (id) {
    "alefbeth" -> Icons.Rounded.TextFields
    "torah" -> Icons.Rounded.AutoStories
    "prieres" -> Icons.Rounded.Spa
    "lois" -> Icons.Rounded.Balance
    "cacheroute" -> Icons.Rounded.Restaurant
    "sagesse" -> Icons.Rounded.Lightbulb
    else -> Icons.Rounded.Shuffle
}

private fun catTint(id: String) = when (id) {
    "alefbeth" -> Tints.royal
    "torah" -> Tints.fire
    "prieres" -> Tints.teal
    "lois" -> Tints.plum
    "cacheroute" -> Tints.cedar
    "sagesse" -> Tints.gold
    else -> Tints.ruby
}

private fun catName(id: String) = Games.categories.firstOrNull { it.first == id }?.second ?: "Grand mélange"

@Composable
fun GamesScreen(nav: Nav) {
    ModulePage("Jeux", nav, he = "משחקים") {
        item {
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.EmojiEvents, size = 46.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Apprendre en jouant", color = C.Ink, style = MaterialTheme.typography.titleLarge)
                        Text("${Games.bank.values.sumOf { it.size }} questions · tradition séfarade", color = C.Muted, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text(
                    "Dix questions par partie, une explication après chaque réponse. Votre meilleur score est gardé dans le téléphone.",
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
        tileGrid(
            (Games.categories + ("tout" to "Grand mélange")).map { (id, name) ->
                val best = Local.scores[id]
                TileSpec(name, if (best != null) "Meilleur score : $best / $ROUND" else "${Games.bank[id]?.size ?: Games.bank.values.sumOf { it.size }} questions", catIcon(id), catTint(id)) {
                    nav.stack.push(Page.QuizGame(id))
                }
            } + TileSpec("L’Alef-Beth", "Les 22 lettres et les voyelles", Icons.Rounded.Star, Tints.slate) { nav.stack.push(Page.AlefBeth) }
        )
    }
}

private fun newRound(cat: String): List<Question> {
    val pool = if (cat == "tout") Games.bank.values.flatten() else Games.bank[cat].orEmpty()
    return pool.filter { it.choices.size >= 2 || it.fragments.size >= 2 }.shuffled().take(ROUND)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizScreen(cat: String, nav: Nav) {
    var round by remember { mutableIntStateOf(0) }
    val questions = remember(cat, round) { newRound(cat) }
    var index by rememberSaveable(cat, round) { mutableIntStateOf(0) }
    var score by rememberSaveable(cat, round) { mutableIntStateOf(0) }
    var picked by rememberSaveable(cat, round, index) { mutableStateOf<String?>(null) }
    val order = remember(questions, index) { questions.getOrNull(index)?.choices?.shuffled().orEmpty() }
    val built = remember(questions, index) { mutableStateListOf<String>() }
    val pieces = remember(questions, index) { questions.getOrNull(index)?.fragments?.shuffled().orEmpty() }

    ModulePage(catName(cat), nav) {
        val q = questions.getOrNull(index)
        if (q == null) {
            item {
                LaunchedScore(cat, score)
                InfoCard {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        IconBadge(Icons.Rounded.EmojiEvents, size = 70.dp)
                        Text("$score / ${questions.size}", style = MaterialTheme.typography.displaySmall, color = C.Gold, modifier = Modifier.padding(top = 14.dp))
                        Text(
                            when {
                                score == questions.size -> "Parfait ! Kol hakavod !"
                                score * 10 >= questions.size * 7 -> "Très bien, continuez ainsi !"
                                score * 2 >= questions.size -> "Bon début : chaque partie fait grandir."
                                else -> "Ce n’est qu’un début : on apprend en recommençant."
                            },
                            color = C.Ink, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
                        )
                        Text("Meilleur score : ${Local.scores[cat] ?: score} / $ROUND", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            item {
                GameButton("Rejouer", gold = true) { round += 1 }
                GameButton("Choisir un autre jeu", gold = false) { nav.stack.pop() }
            }
            return@ModulePage
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Question ${index + 1} / ${questions.size}", color = C.Muted, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text("Score : $score", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                }
                Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(C.Line)) {
                    Box(Modifier.fillMaxWidth((index + 1f) / questions.size).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Brush.horizontalGradient(listOf(C.Gold, C.Fire))))
                }
                Row(Modifier.padding(top = 8.dp)) {
                    repeat(q.level.coerceIn(1, 5)) { Icon(Icons.Rounded.Star, contentDescription = null, tint = C.Gold, modifier = Modifier.size(14.dp)) }
                    if (q.law) Text("  Loi juive", color = C.Muted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            InfoCard {
                Text(q.text, color = C.Ink, style = MaterialTheme.typography.titleMedium)
                if (q.he.isNotBlank()) Text(q.he, fontFamily = Serif, fontSize = 30.sp, color = C.GoldLight, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
                if (q.ph.isNotBlank() && q.fragments.isEmpty()) Text(q.ph, color = C.Muted, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
            }
        }
        if (q.fragments.isNotEmpty() && q.choices.size < 2) {
            val complete = picked != null
            val right = picked == "ok"
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("Touchez les morceaux dans le bon ordre :", color = C.Muted, style = MaterialTheme.typography.labelMedium)
                    Box(
                        Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(if (!complete) C.Surface else if (right) Good.copy(alpha = 0.18f) else Bad.copy(alpha = 0.18f))
                            .border(1.dp, if (!complete) C.Line else if (right) Good else Bad, RoundedCornerShape(16.dp)).padding(14.dp),
                    ) {
                        Text(if (built.isEmpty()) "…" else built.joinToString("  ·  "), color = C.Ink, style = MaterialTheme.typography.titleSmall)
                    }
                    FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pieces.forEach { p ->
                            val used = built.count { it == p } >= pieces.count { it == p }
                            ChoiceChip(p, used) {
                                if (!used && !complete) {
                                    built.add(p)
                                    if (built.size == q.fragments.size) {
                                        val ok = built.toList() == q.fragments
                                        picked = if (ok) "ok" else "x"
                                        if (ok) score += 1
                                    }
                                }
                            }
                        }
                    }
                    if (!complete && built.isNotEmpty()) {
                        Text("Effacer", color = C.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp).clickable { built.clear() })
                    }
                }
            }
            if (complete) item { Explain(right, q, onNext = { index += 1 }) }
        } else {
            items(order) { opt ->
                val state = when {
                    picked == null -> 0
                    opt == q.answer -> 1
                    opt == picked -> 2
                    else -> 3
                }
                AnswerButton(opt, state) {
                    if (picked == null) {
                        picked = opt
                        if (opt == q.answer) score += 1
                    }
                }
            }
            if (picked != null) item { Explain(picked == q.answer, q, onNext = { index += 1 }) }
        }
    }
}

@Composable
private fun LaunchedScore(cat: String, score: Int) {
    androidx.compose.runtime.LaunchedEffect(cat, score) { Local.saveScore(cat, score) }
}

@Composable
private fun AnswerButton(text: String, state: Int, onClick: () -> Unit) {
    val bg by animateColorAsState(
        when (state) { 1 -> Good.copy(alpha = 0.22f); 2 -> Bad.copy(alpha = 0.22f); else -> C.Surface2 }, tween(250), label = "answer",
    )
    val border = when (state) { 1 -> Good; 2 -> Bad; else -> C.Line }
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp).clip(RoundedCornerShape(16.dp)).background(bg)
            .border(1.dp, border, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(16.dp),
    ) {
        Text(text, color = if (state == 3) C.Muted else C.Ink, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun Explain(right: Boolean, q: Question, onNext: () -> Unit) {
    Column {
        InfoCard {
            Text(if (right) "Bonne réponse !" else "Pas tout à fait…", color = if (right) Good else Bad, style = MaterialTheme.typography.titleMedium)
            if (!right && q.answer.isNotBlank() && q.choices.size >= 2) Text("Réponse : ${q.answer}", color = C.Ink, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
            if (!right && q.choices.size < 2 && q.fragments.isNotEmpty()) Text("Le bon ordre : ${q.fragments.joinToString("  ·  ")}", color = C.Ink, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
            if (q.explain.isNotBlank()) Text(q.explain, color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        }
        GameButton("Question suivante", gold = true, onClick = onNext)
    }
}

@Composable
private fun GameButton(text: String, gold: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).height(52.dp).clip(RoundedCornerShape(16.dp))
            .background(if (gold) C.gold else Brush.linearGradient(listOf(C.Surface2, C.Surface2)))
            .border(1.dp, if (gold) C.Gold else C.Line, RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (gold) C.Night else C.Ink, style = MaterialTheme.typography.labelLarge) }
}

/* ============================================================ Alef-Beth */

@Composable
fun AlefBethScreen(nav: Nav) {
    var tab by rememberSaveable { mutableStateOf("lettres") }
    val list = if (tab == "lettres") Games.letters else Games.vowels
    ModulePage("L’Alef-Beth", nav, he = "אלף בית") {
        item { Segmented(listOf("lettres" to "Les 22 lettres", "voyelles" to "Les voyelles"), tab, { tab = it }, Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) }
        items(list) { l ->
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.size(78.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(Tints.royal)),
                        contentAlignment = Alignment.Center,
                    ) { Text(l.glyph, fontFamily = Serif, fontSize = if (l.glyph.length > 3) 22.sp else 36.sp, color = C.GoldLight, textAlign = TextAlign.Center) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(l.name, color = C.Ink, style = MaterialTheme.typography.titleMedium)
                        val sub = listOf(l.sound, if (tab == "lettres" && l.value.isNotBlank()) "Valeur : ${l.value}" else l.value).filter { it.isNotBlank() }.joinToString(" · ")
                        if (sub.isNotBlank()) Text(sub, color = C.Gold, style = MaterialTheme.typography.labelMedium)
                        Text(l.text, color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                        if (l.shape.isNotBlank()) Text(l.shape, color = C.Muted.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}
