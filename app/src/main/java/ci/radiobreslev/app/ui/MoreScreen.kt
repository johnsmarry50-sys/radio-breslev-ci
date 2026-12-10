package ci.radiobreslev.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.BuildConfig
import ci.radiobreslev.app.R
import ci.radiobreslev.app.data.Prefs
import ci.radiobreslev.app.data.Translate
import kotlinx.coroutines.launch

@Composable
fun MoreScreen(nav: Nav) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item { PageHeader("Plus") }
        item { SectionTitle("Rubriques", Modifier.padding(horizontal = 20.dp).padding(top = 0.dp)) }
        tileGrid(moreTiles(nav))

        item {
            Card3D(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                brush = Brush.linearGradient(listOf(Color(0xFF6B4A12), Color(0xFF1F160A))),
                corner = 26.dp,
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.VolunteerActivism, size = 50.dp)
                        Spacer(Modifier.width(14.dp))
                        Text("Soutenir la radio", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    }
                    Text(
                        "Radio Breslev Côte d’Ivoire vit grâce à vous. Vos dons servent à louer la bande passante de diffusion chez RadioKing, pour que la radio reste en ligne jour et nuit, et à améliorer nos outils de travail. Chaque don, même petit, garde cette lumière allumée : merci de nous soutenir régulièrement.",
                        color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp),
                    )
                    BigButton("Faire un don", gold = true, modifier = Modifier.padding(top = 16.dp)) { openUrl(context, Links.DON, false) }
                    BigButton("Don important : écrire sur WhatsApp", gold = false, modifier = Modifier.padding(top = 10.dp)) { openUrl(context, Links.WHATSAPP_DON, false) }
                    Text(
                        "Pour un petit don de charité, passez par Chariow avec « Faire un don ». Pour un don important, écrivez-nous d’abord sur WhatsApp : nous échangerons avec vous avant votre don.",
                        color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }

        item { SectionTitle("Rejoindre la famille", Modifier.padding(horizontal = 20.dp)) }
        item {
            InviteCard(
                image = R.drawable.whatsapp_groupe,
                title = "Rejoignez la famille Radio Breslev Côte d’Ivoire",
                text = "Une parole qui élève, un chant qui réchauffe, des amis qui avancent ensemble. Notre groupe WhatsApp, c’est la radio au creux de la main.",
                points = listOf("Les nouvelles et les rendez-vous de la radio", "Des paroles de Torah et de Rabbi Na’hman", "Une communauté chaleureuse, unie dans la joie"),
                button = "Rejoindre le groupe",
                note = "Gratuit · vous pouvez quitter le groupe à tout moment.",
            ) { openUrl(context, Links.GROUP, false) }
        }
        item {
            InviteCard(
                image = R.drawable.tiktok,
                title = "Retrouvez David Ben Avraham sur TikTok",
                text = "Des chants qui touchent le cœur, des instants de foi et de joie, à regarder et à partager.",
                points = emptyList(),
                button = "Suivre sur TikTok",
                note = "",
            ) { openUrl(context, Links.TIKTOK, false) }
        }
        item {
            InviteCard(
                image = R.drawable.whatsapp,
                title = "Nous écrire",
                text = "Pour tout renseignement, écrivez-nous sur WhatsApp au +225 07 08 27 80 01.",
                points = emptyList(),
                button = "Écrire sur WhatsApp",
                note = "",
            ) { openUrl(context, Links.WHATSAPP, false) }
        }

        item { SectionTitle("Partager", Modifier.padding(horizontal = 20.dp)) }
        item {
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column {
                    SettingRow(Icons.AutoMirrored.Rounded.Send, "Envoyer l’application", "Le fichier d’installation, à envoyer par WhatsApp") { scope.launch { shareApk(context) } }
                    SettingRow(Icons.Rounded.IosShare, "Partager le lien de la radio", "radiobreslevci.com") { shareText(context, Links.SHARE_TEXT) }
                    SettingRow(Icons.Rounded.Public, "Site de la radio", "radiobreslevci.com") { openUrl(context, Links.SITE, true) }
                }
            }
        }

        item { SectionTitle("Réglages", Modifier.padding(horizontal = 20.dp)) }
        item {
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column {
                    val lang = Translate.lang(Prefs.lang)
                    SettingRow(Icons.Rounded.Translate, "Langue de traduction", "${lang.native} · traduction Google") { nav.sheet = "lang" }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Translate, size = 38.dp, brush = Brush.linearGradient(listOf(C.Surface3, C.Surface3)), tint = C.Gold)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Traduction automatique", color = C.Ink, style = MaterialTheme.typography.titleSmall)
                            Text("Traduire les textes dès leur ouverture", color = C.Muted, style = MaterialTheme.typography.labelMedium)
                        }
                        Switch(
                            checked = Prefs.autoTranslate, onCheckedChange = { Prefs.updateAuto(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = C.Night, checkedTrackColor = C.Gold),
                        )
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.TextFields, size = 38.dp, brush = Brush.linearGradient(listOf(C.Surface3, C.Surface3)), tint = C.Gold)
                            Spacer(Modifier.width(14.dp))
                            Text("Taille du texte d’étude", color = C.Ink, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            StepButton("A−") { Prefs.updateFont(Prefs.fontStep - 1) }
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                val (he, tr) = listOf(21 to 15, 23 to 16, 26 to 17, 29 to 19, 33 to 21)[Prefs.fontStep]
                                Text("בְּרֵאשִׁית", fontFamily = Serif, fontSize = he.sp, color = C.Ink)
                                Text("Au commencement", fontSize = tr.sp, color = C.Muted, textAlign = TextAlign.Center)
                            }
                            StepButton("A+") { Prefs.updateFont(Prefs.fontStep + 1) }
                        }
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("Affichage des textes", color = C.Ink, style = MaterialTheme.typography.titleSmall)
                        Segmented(
                            listOf("both" to "Les deux", "he" to "Hébreu", "tr" to "Traduction"),
                            selected = Prefs.mode, onSelect = { Prefs.updateMode(it) },
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
            }
        }

        item { SectionTitle("À propos", Modifier.padding(horizontal = 20.dp)) }
        item {
            Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "Depuis Abidjan, Radio Breslev Côte d’Ivoire diffuse en continu une lumière douce : celle de la foi, de la joie et de l’espérance. Web radio communautaire, elle rythme vos journées de prières, de cours de Torah, de musique juive et de moments de partage : jeux-concours, podcasts, témoignages. La nuit venue, place aux mélodies seules, comme une berceuse pour l’âme.",
                        color = C.Ink, style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Textes d’étude : Sefaria, bibliothèque libre de textes juifs (version et licence indiquées sous chaque texte), et Beth HaMidrash (bethamidrash.org). Traduction : Google. Diffusion : RadioKing.",
                        color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp),
                    )
                    Text("Version ${BuildConfig.VERSION_NAME}", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
    }
}

@Composable
private fun BigButton(text: String, gold: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp))
            .background(if (gold) C.gold else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.06f))))
            .border(1.dp, if (gold) C.Gold else Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (gold) C.Night else Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun InviteCard(image: Int, title: String, text: String, points: List<String>, button: String, note: String, onClick: () -> Unit) {
    Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Image(painterResource(image), contentDescription = null, modifier = Modifier.size(54.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = C.Ink, style = MaterialTheme.typography.titleLarge)
                    Text(text, color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                    points.forEach {
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 8.dp).size(6.dp).clip(RoundedCornerShape(3.dp)).background(C.Gold))
                            Spacer(Modifier.width(8.dp))
                            Text(it, color = C.Ink, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            BigButton(button, gold = true, modifier = Modifier.padding(top = 14.dp), onClick = onClick)
            if (note.isNotBlank()) Text(note, color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, size = 38.dp, brush = Brush.linearGradient(listOf(C.Surface3, C.Surface3)), tint = C.Gold)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = C.Ink, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, color = C.Muted, style = MaterialTheme.typography.labelMedium)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = C.Muted)
    }
}

@Composable
private fun StepButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)).background(C.Surface2).border(1.dp, C.Line, RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = C.Ink, style = MaterialTheme.typography.titleMedium) }
}

@Suppress("unused")
private val arrangement = Arrangement.Center
