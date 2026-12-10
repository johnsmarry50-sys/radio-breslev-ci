package ci.radiobreslev.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.data.Tikoun
import ci.radiobreslev.app.data.hebrewLetters
import kotlinx.coroutines.launch

@Composable
fun TikounScreen(nav: Nav) {
    val psalms = remember { Tikoun.psalms }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val show = Local.sidourShow
    // Position de chaque psaume dans la liste (3 éléments d’en-tête, puis titre + versets + français).
    val starts = remember(psalms) {
        var i = 3
        psalms.map { p -> i.also { i += 2 + p.he.size } }
    }

    ModulePage("Tikoun Haklali", nav, he = "תיקון הכללי", state = state, actions = { TextSizeButtons(); Spacer(Modifier.width(8.dp)) }) {
        item {
            InfoCard {
                Text("La réparation générale", style = MaterialTheme.typography.titleLarge, color = C.Ink)
                Text(
                    "Les dix psaumes révélés par Rabbi Na’hman de Breslev : 16, 32, 41, 42, 59, 77, 90, 105, 137 et 150. On les dit chaque jour si possible, avec joie et en prenant son temps. Hébreu, phonétique et français, sans Internet.",
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    "Prière d’ouverture « Haréni mekachèr », mot à mot",
                    color = C.Gold, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 12.dp).clickableNoRipple { nav.stack.push(Page.SidourReader("prieres", "t-tikoun-aklali", 0)) },
                )
            }
        }
        item {
            ChipRow {
                ChoiceChip("Hébreu", "he" in show) { Local.toggleShow("he") }
                ChoiceChip("Phonétique", "ph" in show) { Local.toggleShow("ph") }
                ChoiceChip("Français", "fr" in show) { Local.toggleShow("fr") }
            }
        }
        item {
            ChipRow {
                psalms.forEachIndexed { i, p ->
                    ChoiceChip("Ps. ${p.n}", false) { scope.launch { state.animateScrollToItem(starts[i]) } }
                }
            }
        }
        psalms.forEachIndexed { pi, p ->
            item(key = "t${p.n}") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumberBadge("${pi + 1}")
                    Spacer(Modifier.width(12.dp))
                    Text("Psaume ${p.n}", style = MaterialTheme.typography.headlineSmall, color = C.Ink, modifier = Modifier.weight(1f))
                    Text("תהלים ${hebrewLetters(p.n)}", fontFamily = Serif, fontSize = 20.sp, color = C.Gold)
                }
            }
            items(p.he.size) { i ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 7.dp)) {
                    if ("he" in show) {
                        Text(
                            p.he[i], fontFamily = Serif, fontSize = heSize(), lineHeight = heLine(), color = C.Ink,
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                            textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val ph = p.ph.getOrNull(i)
                    if ("ph" in show && !ph.isNullOrBlank()) {
                        Text(ph, fontSize = frSize(), lineHeight = frLine(), fontStyle = FontStyle.Italic, color = C.GoldLight.copy(alpha = 0.9f), modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            item(key = "f${p.n}") {
                if ("fr" in show && p.fr.isNotBlank()) {
                    Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("En français", color = C.Gold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(p.fr, fontSize = frSize(), lineHeight = frLine(), color = C.Ink, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                } else {
                    Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(1.dp).background(C.Line.copy(alpha = 0.5f)))
                }
            }
        }
    }
}

/** Clic sans effet d’onde (liens dans un texte). */
fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = composed {
    clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
}
