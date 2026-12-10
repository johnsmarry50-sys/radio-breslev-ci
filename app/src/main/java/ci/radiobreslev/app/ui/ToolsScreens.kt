package ci.radiobreslev.app.ui

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import ci.radiobreslev.app.AlarmPrefs
import ci.radiobreslev.app.Alarms
import ci.radiobreslev.app.WakeService
import ci.radiobreslev.app.data.Jewish
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.data.RadioSchedule
import ci.radiobreslev.app.data.Rav
import ci.radiobreslev.app.data.RavQuestion
import ci.radiobreslev.app.data.Wellness
import ci.radiobreslev.app.data.enc
import ci.radiobreslev.app.player.PlayerHub
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private val Good = Color(0xFF3FB27F)

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = C.Ink, style = MaterialTheme.typography.titleSmall)
            if (subtitle.isNotBlank()) Text(subtitle, color = C.Muted, style = MaterialTheme.typography.labelMedium)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = C.Night, checkedTrackColor = C.Gold))
    }
}

@Composable
private fun GoldButton(text: String, modifier: Modifier = Modifier, gold: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().padding(top = 10.dp).height(50.dp).clip(RoundedCornerShape(16.dp))
            .background(if (gold) C.gold else Brush.linearGradient(listOf(C.Surface3, C.Surface3)))
            .border(1.dp, if (gold) C.Gold else C.Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (gold) C.Night else C.Ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }
}

private fun hasPermission(context: Context, p: String) =
    ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

/* ===================================================== réveil et rappels */

private val wakeFmt = DateTimeFormatter.ofPattern("EEEE d MMMM 'à' HH:mm", Locale.FRANCE)

@Composable
fun WakeSettingsScreen(nav: Nav) {
    val context = LocalContext.current
    var resumed by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumed++ }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { resumed++ }
    fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val city = Jewish.city(Local.city)
    val next = Alarms.nextWake()
    @Suppress("UNUSED_VARIABLE") val r = resumed
    val exactOk = Alarms.canExact(context)
    val notifOk = Build.VERSION.SDK_INT < 33 || hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
    val fullOk = Build.VERSION.SDK_INT < 34 || (context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() ?: true)

    ModulePage("Réveil et rappels", nav) {
        item {
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Alarm, size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Réveil radio", color = C.Ink, style = MaterialTheme.typography.titleLarge)
                        Text("Se réveiller avec Radio Breslev Côte d’Ivoire", color = C.Muted, style = MaterialTheme.typography.labelMedium)
                    }
                    Switch(
                        checked = AlarmPrefs.wakeOn,
                        onCheckedChange = { AlarmPrefs.setWake(it); if (it) askNotifications(); Alarms.scheduleWake(context) },
                        colors = SwitchDefaults.colors(checkedThumbColor = C.Night, checkedTrackColor = C.Gold),
                    )
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Stepper(
                        "%02d".format(AlarmPrefs.hour),
                        onMinus = { AlarmPrefs.setTime(AlarmPrefs.hour - 1, AlarmPrefs.minute); Alarms.scheduleWake(context) },
                        onPlus = { AlarmPrefs.setTime(AlarmPrefs.hour + 1, AlarmPrefs.minute); Alarms.scheduleWake(context) },
                    )
                    Text(":", color = C.Gold, fontSize = 44.sp, modifier = Modifier.padding(horizontal = 6.dp))
                    Stepper(
                        "%02d".format(AlarmPrefs.minute),
                        onMinus = { AlarmPrefs.setTime(AlarmPrefs.hour, AlarmPrefs.minute - 5); Alarms.scheduleWake(context) },
                        onPlus = { AlarmPrefs.setTime(AlarmPrefs.hour, AlarmPrefs.minute + 5); Alarms.scheduleWake(context) },
                    )
                }
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(1 to "L", 2 to "M", 3 to "M", 4 to "J", 5 to "V", 6 to "S", 7 to "D").forEach { (d, l) ->
                        val on = d in AlarmPrefs.days
                        Box(
                            Modifier.size(38.dp).clip(RoundedCornerShape(50)).background(if (on) C.Gold else C.Surface3)
                                .clickable { AlarmPrefs.toggleDay(d); Alarms.scheduleWake(context) },
                            contentAlignment = Alignment.Center,
                        ) { Text(l, color = if (on) C.Night else C.Ink, style = MaterialTheme.typography.labelLarge) }
                    }
                }
                Text(
                    if (AlarmPrefs.days.isEmpty()) "Aucun jour choisi : le réveil sonnera une seule fois." else "Les jours en or, chaque semaine.",
                    color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp),
                )
                Text("Ce qui sonne", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
                Segmented(
                    listOf("radio" to "La radio en direct", "tone" to "La sonnerie"),
                    selected = if (AlarmPrefs.radio) "radio" else "tone",
                    onSelect = { AlarmPrefs.updateRadio(it == "radio") },
                )
                SwitchRow("Son qui monte doucement", "Pendant 30 secondes", AlarmPrefs.rising) { AlarmPrefs.updateRising(it) }
                Text(
                    if (next != null) "Prochain réveil : ${Instant.ofEpochMilli(next).atZone(ZoneId.systemDefault()).format(wakeFmt)}" else "Réveil désactivé",
                    color = if (next != null) C.Gold else C.Muted, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp),
                )
                GoldButton("Essayer : sonner dans 1 minute", gold = false) {
                    askNotifications()
                    AlarmPrefs.setSnooze(System.currentTimeMillis() + 60_000L)
                    Alarms.scheduleWake(context)
                    toast(context, "Le réveil va sonner dans une minute")
                }
                if (WakeService.instance != null) {
                    GoldButton("Arrêter le réveil") { WakeService.send(context, WakeService.ACTION_STOP) }
                }
                Text(
                    "Si la radio ne répond pas (pas de connexion) ou si elle est fermée à cette heure (Chabbat, du vendredi 12 h au dimanche 1 h, et chaque nuit de minuit à 1 h, heure d’Abidjan), c’est la sonnerie d’alarme du téléphone qui retentit : vous vous réveillez quand même.",
                    color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        if (!exactOk || !notifOk || !fullOk) {
            item {
                InfoCard {
                    Text("Autorisations à donner", color = C.Gold, style = MaterialTheme.typography.titleSmall)
                    if (!notifOk) {
                        Text("Notifications : pour voir le réveil et recevoir les rappels.", color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                        GoldButton("Autoriser les notifications", gold = false) { askNotifications() }
                    }
                    if (!exactOk && Build.VERSION.SDK_INT >= 31) {
                        Text("Alarmes à l’heure exacte : sans elles, le téléphone peut retarder le réveil.", color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                        GoldButton("Autoriser les alarmes", gold = false) {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                        }
                    }
                    if (!fullOk && Build.VERSION.SDK_INT >= 34) {
                        Text("Plein écran : pour afficher le réveil sur l’écran verrouillé.", color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                        GoldButton("Autoriser le plein écran", gold = false) {
                            context.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}")))
                        }
                    }
                }
            }
        }
        item {
            InfoCard {
                Text("Rappels de prière", color = C.Ink, style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Text("Ville : ${city.name}", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text("Changer", color = C.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable { nav.stack.push(Page.Times) }.padding(6.dp))
                }
                val today = Jewish.today(city)
                Alarms.prayerNames.forEach { (k, name) ->
                    val t = if (k == "chabbat") Jewish.chabbat(city, today).candles else Alarms.prayerTime(k, today)
                    val sub = when (k) {
                        "chaharit" -> "Au lever du soleil · ${Jewish.time(t, city)}"
                        "minha" -> "30 minutes avant le coucher · ${Jewish.time(t, city)}"
                        "arvit" -> "À la sortie des étoiles · ${Jewish.time(t, city)}"
                        else -> "Vendredi · bougies à ${Jewish.time(t, city)}"
                    }
                    SwitchRow(name, sub, k in AlarmPrefs.prayers) {
                        AlarmPrefs.togglePrayer(k)
                        if (it) askNotifications()
                        Alarms.schedulePrayers(context)
                    }
                }
                Text("Prévenir", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 10.dp))
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "À l’heure", 5 to "5 min", 10 to "10 min", 15 to "15 min", 30 to "30 min").forEach { (v, l) ->
                        ChoiceChip(l, AlarmPrefs.advance == v, Modifier.weight(1f)) { AlarmPrefs.updateAdvance(v); Alarms.schedulePrayers(context) }
                    }
                }
                Text(
                    "Heures indicatives (position du soleil). Pendant le Chabbat, les rappels arrivent sans son.",
                    color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun Stepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        SmallSquare("+", onPlus)
        Text(value, color = C.Ink, fontSize = 46.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
        SmallSquare("−", onMinus)
    }
}

/* ============================================================== sommeil */

private val clock = SimpleDateFormat("HH:mm", Locale.FRANCE)
private val nightDay = SimpleDateFormat("EEE d MMM", Locale.FRANCE)

private fun hours(minutes: Long): String = "${minutes / 60} h ${"%02d".format(minutes % 60)}"

@Composable
fun SleepScreen(hub: PlayerHub, nav: Nav) {
    var night by remember { mutableStateOf(false) }
    val sleeping = Wellness.sleepStart > 0
    ModulePage("Sommeil", nav) {
        item {
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Bedtime, size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Le mode nuit", color = C.Ink, style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    "Il ne démarre que si vous le demandez : écran sombre, radio douce si vous le souhaitez (elle s’arrête toute seule), et la durée de votre nuit. Rien n’est envoyé.",
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        if (!sleeping) {
            item { Text("Radio pour s’endormir", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 20.dp, top = 10.dp)) }
            item {
                ChipRow {
                    listOf(0 to "Sans radio", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "1 heure", 90 to "1 h 30").forEach { (v, l) ->
                        ChoiceChip(l, Wellness.sleepRadio == v) { Wellness.updateSleepRadio(v) }
                    }
                }
            }
            item {
                GoldButton("Je vais dormir", Modifier.padding(horizontal = 20.dp)) {
                    Wellness.goToSleep()
                    if (Wellness.sleepRadio > 0) {
                        hub.playLive()
                        hub.setSleep(Wellness.sleepRadio)
                    }
                    night = true
                }
            }
        } else {
            item {
                InfoCard {
                    Text("Nuit commencée à ${clock.format(Date(Wellness.sleepStart))}", color = C.Ink, style = MaterialTheme.typography.titleMedium)
                    Text("Depuis ${hours((System.currentTimeMillis() - Wellness.sleepStart) / 60_000L)}", color = C.Muted, style = MaterialTheme.typography.labelMedium)
                    GoldButton("Je suis réveillé") { Wellness.wakeUp() }
                    GoldButton("Revenir au mode nuit", gold = false) { night = true }
                }
            }
        }
        item { SectionTitle("Mes dernières nuits", Modifier.padding(horizontal = 20.dp)) }
        if (Wellness.nights.isEmpty()) {
            item { Text("Aucune nuit enregistrée pour l’instant.", color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp)) }
        } else {
            item {
                val avg = Wellness.nights.take(7).map { it.minutes }.average().toLong()
                Text("Moyenne des 7 dernières nuits : ${hours(avg)}", color = C.Gold, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            }
            items(Wellness.nights) { n ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(nightDay.format(Date(n.start)).replaceFirstChar { it.uppercase() }, color = C.Ink, style = MaterialTheme.typography.titleSmall)
                        Text("${clock.format(Date(n.start))} → ${clock.format(Date(n.end))}", color = C.Muted, style = MaterialTheme.typography.labelMedium)
                    }
                    Text(hours(n.minutes), color = C.Gold, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        item { GoldButton("Régler le réveil radio", Modifier.padding(horizontal = 20.dp), gold = false) { nav.stack.push(Page.WakeAndReminders) } }
    }
    if (night) NightMode(onExit = { night = false }, onWake = { Wellness.wakeUp(); night = false })
}

@Composable
private fun NightMode(onExit: () -> Unit, onWake: () -> Unit) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val w = (context as? Activity)?.window
        val old = w?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (w != null) {
            val lp = w.attributes
            lp.screenBrightness = 0.02f
            w.attributes = lp
        }
        onDispose {
            if (w != null) {
                val lp = w.attributes
                lp.screenBrightness = old
                w.attributes = lp
            }
        }
    }
    val time by produceState(clock.format(Date())) {
        while (true) {
            value = clock.format(Date())
            delay(10_000)
        }
    }
    Dialog(onDismissRequest = onExit, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(time, color = Color.White.copy(alpha = 0.32f), fontSize = 72.sp)
                Text("Laila tov · bonne nuit", color = Color.White.copy(alpha = 0.22f), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(60.dp))
                Text(
                    "Je suis réveillé", color = Color.White.copy(alpha = 0.45f), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50)).clickable(onClick = onWake).padding(horizontal = 24.dp, vertical = 12.dp),
                )
                Text(
                    "Quitter le mode nuit", color = Color.White.copy(alpha = 0.3f), style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 18.dp).clickable(onClick = onExit).padding(10.dp),
                )
            }
        }
    }
}

/* ================================================================ sport */

private fun mmssd(ms: Long): String {
    val t = ms.coerceAtLeast(0)
    return "%02d:%02d,%d".format(t / 60_000, (t / 1000) % 60, (t / 100) % 10)
}

@Composable
fun SportScreen(hub: PlayerHub, nav: Nav) {
    ModulePage("Sport", nav) {
        item { PedometerCard() }
        item { StopwatchCard() }
        item { IntervalsCard() }
        item {
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Radio, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("La radio pendant l’effort", color = C.Ink, style = MaterialTheme.typography.titleMedium)
                }
                Text("Elle continue pendant le chronomètre et les intervalles.", color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldButton("Le direct", Modifier.weight(1f)) { hub.playLive() }
                    GoldButton("Les chants", Modifier.weight(1f), gold = false) { nav.stack.push(Page.Songs) }
                }
            }
        }
    }
}

@Composable
private fun PedometerCard() {
    val context = LocalContext.current
    val sm = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) }
    val needs = Build.VERSION.SDK_INT >= 29
    var granted by remember { mutableStateOf(!needs || hasPermission(context, Manifest.permission.ACTIVITY_RECOGNITION)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) Wellness.updateStepsOn(true)
    }
    val active = sensor != null && granted && Wellness.stepsOn
    if (active) {
        DisposableEffect(sensor) {
            val l = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) { Wellness.onStepTotal(e.values[0]) }
                override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
            }
            sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(l) }
        }
    }
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.AutoMirrored.Rounded.DirectionsWalk, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Text("Podomètre", color = C.Ink, style = MaterialTheme.typography.titleLarge)
        }
        when {
            sensor == null -> Text("Ce téléphone n’a pas de capteur de pas.", color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            !active -> {
                Text(
                    "Le capteur du téléphone compte vos pas en permanence, même application fermée ; à chaque ouverture, l’application ajoute les pas faits entre-temps. Rien n’est envoyé.",
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp),
                )
                GoldButton("Activer le podomètre") {
                    if (!granted) launcher.launch(Manifest.permission.ACTIVITY_RECOGNITION) else Wellness.updateStepsOn(true)
                }
            }
            else -> {
                val today = Wellness.today
                Text("$today", color = C.Gold, fontSize = 52.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                Text("pas aujourd’hui · environ ${"%.1f".format(today * 0.7 / 1000.0)} km", color = C.Muted, style = MaterialTheme.typography.labelLarge)
                val days = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
                val max = (days.maxOfOrNull { Wellness.steps[it.toString()] ?: 0 } ?: 0).coerceAtLeast(1)
                Row(Modifier.fillMaxWidth().height(110.dp).padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    days.forEach { d ->
                        val v = Wellness.steps[d.toString()] ?: 0
                        Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Box(
                                Modifier.fillMaxWidth().fillMaxHeight(0.78f * v / max + 0.02f).clip(RoundedCornerShape(6.dp))
                                    .background(if (d == LocalDate.now()) C.Gold else C.Surface3),
                            )
                            Text(d.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.FRANCE), color = C.Muted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text("Distance estimée (70 cm par pas).", color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun StopwatchCard() {
    var running by remember { mutableStateOf(false) }
    var acc by remember { mutableLongStateOf(0L) }
    var startedAt by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<Long>() }
    val now by produceState(SystemClock.elapsedRealtime(), running) {
        while (running) {
            value = SystemClock.elapsedRealtime()
            delay(50)
        }
    }
    val elapsed = acc + if (running) (now - startedAt).coerceAtLeast(0) else 0
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Timer, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Text("Chronomètre", color = C.Ink, style = MaterialTheme.typography.titleLarge)
        }
        Text(mmssd(elapsed), color = C.Ink, fontSize = 50.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton(if (running) "Pause" else if (elapsed > 0) "Reprendre" else "Démarrer", Modifier.weight(1f)) {
                if (running) { acc += SystemClock.elapsedRealtime() - startedAt; running = false }
                else { startedAt = SystemClock.elapsedRealtime(); running = true }
            }
            GoldButton("Tour", Modifier.weight(1f), gold = false) { if (running) laps.add(0, elapsed) }
            GoldButton("Zéro", Modifier.weight(1f), gold = false) { running = false; acc = 0; laps.clear() }
        }
        laps.forEachIndexed { i, t ->
            val prev = laps.getOrNull(i + 1) ?: 0L
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text("Tour ${laps.size - i}", color = C.Muted, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text("+${mmssd(t - prev)}", color = C.Muted, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 12.dp))
                Text(mmssd(t), color = C.Ink, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun IntervalsCard() {
    val context = LocalContext.current
    var effort by rememberSaveable { mutableIntStateOf(40) }
    var rest by rememberSaveable { mutableIntStateOf(20) }
    var sets by rememberSaveable { mutableIntStateOf(8) }
    var startAt by remember { mutableLongStateOf(0L) }
    val tone = remember { try { ToneGenerator(AudioManager.STREAM_MUSIC, 85) } catch (e: Exception) { null } }
    DisposableEffect(Unit) { onDispose { tone?.release() } }
    val now by produceState(SystemClock.elapsedRealtime(), startAt) {
        while (startAt > 0) {
            value = SystemClock.elapsedRealtime()
            delay(100)
        }
    }
    val cycle = (effort + rest).coerceAtLeast(1)
    val el = if (startAt > 0) ((now - startAt).coerceAtLeast(0) / 1000).toInt() else 0
    val total = sets * cycle - rest
    val done = startAt > 0 && el >= total
    val set = (el / cycle).coerceAtMost(sets - 1)
    val inCycle = el - set * cycle
    val isEffort = inCycle < effort
    val left = if (isEffort) effort - inCycle else cycle - inCycle
    val phaseKey = if (startAt == 0L) "" else if (done) "fin" else "$set-$isEffort"
    LaunchedEffect(phaseKey) {
        if (phaseKey.isEmpty()) return@LaunchedEffect
        tone?.startTone(if (phaseKey == "fin") ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP, 250)
        vibrate(context)
        if (phaseKey == "fin") { delay(4000); startAt = 0L }
    }
    InfoCard {
        Text("Intervalles", color = C.Ink, style = MaterialTheme.typography.titleLarge)
        if (startAt == 0L) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                MiniStepper("Effort", "$effort s", { effort = (effort - 5).coerceAtLeast(5) }, { effort = (effort + 5).coerceAtMost(600) })
                MiniStepper("Repos", "$rest s", { rest = (rest - 5).coerceAtLeast(0) }, { rest = (rest + 5).coerceAtMost(600) })
                MiniStepper("Séries", "$sets", { sets = (sets - 1).coerceAtLeast(1) }, { sets = (sets + 1).coerceAtMost(50) })
            }
            GoldButton("Démarrer") { startAt = SystemClock.elapsedRealtime() }
        } else {
            Text(
                if (done) "Bravo, c’est fini !" else if (isEffort) "Effort" else "Repos",
                color = if (done) Good else if (isEffort) C.Fire else Rich.conditionalColor,
                fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center,
            )
            if (!done) {
                Text("%02d:%02d".format(left / 60, left % 60), color = C.Ink, fontSize = 54.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text("Série ${set + 1} / $sets", color = C.Muted, style = MaterialTheme.typography.labelLarge, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            GoldButton("Arrêter", gold = false) { startAt = 0L }
        }
        Text("Un son et une vibration marquent chaque changement d’effort et de repos.", color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun MiniStepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = C.Muted, style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            SmallSquare("−", onMinus)
            Text(value, color = C.Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 8.dp))
            SmallSquare("+", onPlus)
        }
    }
}

private fun vibrate(context: Context) {
    try {
        val v = ContextCompat.getSystemService(context, Vibrator::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(220, VibrationEffect.DEFAULT_AMPLITUDE))
        else @Suppress("DEPRECATION") v.vibrate(220)
    } catch (e: Exception) {
    }
}

/* ========================================================= question au Rav */

private val ravDate = SimpleDateFormat("d MMM yyyy", Locale.FRANCE)

@Composable
fun RavScreen(nav: Nav) {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    var toRav by rememberSaveable { mutableStateOf(true) }
    var reload by remember { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableStateOf("") }
    val res by produceState<Pair<List<RavQuestion>, Boolean>?>(null, reload) {
        value = null
        value = try { Rav.published() to false } catch (e: Exception) { emptyList<RavQuestion>() to true }
    }
    val list = res?.first
    val failed = res?.second == true
    val shown = list.orEmpty().filter { filter.isBlank() || it.text.contains(filter, true) || it.answer.contains(filter, true) }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = C.Gold, unfocusedBorderColor = C.Line, cursorColor = C.Gold,
        focusedTextColor = C.Ink, unfocusedTextColor = C.Ink, focusedContainerColor = C.Surface, unfocusedContainerColor = C.Surface,
    )
    ModulePage("Question au Rav", nav) {
        item {
            InfoCard {
                Text("Posez votre question", color = C.Ink, style = MaterialTheme.typography.titleLarge)
                Text(
                    "Écrivez à la radio ou directement au Rav. Votre question part sur WhatsApp ; les questions publiées et leurs réponses apparaissent ci-dessous.",
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp),
                )
                Segmented(listOf("rav" to "Au Rav", "radio" to "À la radio"), if (toRav) "rav" else "radio", { toRav = it == "rav" }, Modifier.padding(top = 12.dp))
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, placeholder = { Text("Votre question…", color = C.Muted) },
                    shape = RoundedCornerShape(16.dp), colors = colors, minLines = 3,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
                GoldButton("Envoyer sur WhatsApp") {
                    if (text.isBlank()) { toast(context, "Écrivez d’abord votre question"); return@GoldButton }
                    val msg = (if (toRav) "Question au Rav : " else "Question à la radio : ") + text.trim()
                    openUrl(context, Links.WHATSAPP + "?text=" + enc(msg), false)
                }
            }
        }
        item { SectionTitle("Les questions des auditeurs", Modifier.padding(horizontal = 20.dp)) }
        item {
            OutlinedTextField(
                value = filter, onValueChange = { filter = it }, placeholder = { Text("Chercher dans les questions", color = C.Muted) },
                singleLine = true, shape = RoundedCornerShape(16.dp), colors = colors,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        when {
            list == null -> item { Loading() }
            failed -> item {
                InfoCard {
                    Text("Les questions n’ont pas pu être chargées (connexion ?).", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                    GoldButton("Réessayer", gold = false) { reload++ }
                }
            }
            shown.isEmpty() -> item {
                Text(
                    if (filter.isBlank()) "Aucune question publiée pour l’instant." else "Aucune question ne correspond à votre recherche.",
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            else -> items(shown) { q ->
                InfoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(q.name, color = C.Ink, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(if (q.toRav) "Au Rav" else "À la radio", color = C.Gold, style = MaterialTheme.typography.labelMedium)
                    }
                    if (q.at > 0) Text(ravDate.format(Date(q.at)), color = C.Muted, style = MaterialTheme.typography.labelSmall)
                    Text(q.text, color = C.Ink, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
                    if (q.answer.isNotBlank()) {
                        Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface2).padding(12.dp)) {
                            Text(if (q.byRav) "Réponse du Rav" else "Réponse de la radio", color = C.Gold, style = MaterialTheme.typography.labelLarge)
                            Text(q.answer, color = C.Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                        }
                    } else {
                        Text("En attente de réponse", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
    }
}

/* ======================================================= à l’antenne */

/** État de la radio selon son programme (heure d’Abidjan) : en direct, Likouté Moharan, musique, fermée… */
@Composable
fun OnAirCard(nav: Nav) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(30_000)
        }
    }
    val st = RadioSchedule.status(now)
    val next = RadioSchedule.next(now)
    Card3D(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), onClick = { nav.stack.push(Page.Shows) }) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(if (st.kind == "closed") C.Muted else C.Live))
                Spacer(Modifier.width(8.dp))
                Text("À l’antenne", color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text("Abidjan ${RadioSchedule.abidjan(now)}", color = C.Muted, style = MaterialTheme.typography.labelSmall)
            }
            Text(RadioSchedule.headline(now), color = C.Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            st.slot?.host?.takeIf { it.isNotBlank() }?.let { Text(it, color = C.Muted, style = MaterialTheme.typography.labelMedium) }
            if (next != null && st.kind != "closed") {
                val hint = RadioSchedule.localHint(next.first)
                Text(
                    "Ensuite : ${RadioSchedule.abidjan(next.first)} · ${next.second.title}" + if (hint.isNotBlank()) " ($hint)" else "",
                    color = C.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (st.kind == "closed") {
                Text("Pendant la fermeture, vous pouvez écouter les chants de la radio.", color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("Le programme", color = C.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable { nav.stack.push(Page.Shows) }.padding(vertical = 4.dp))
                Text("Réveil radio", color = C.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable { nav.stack.push(Page.WakeAndReminders) }.padding(vertical = 4.dp))
                if (st.kind == "closed") Text("Les chants", color = C.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable { nav.stack.push(Page.Songs) }.padding(vertical = 4.dp))
            }
        }
    }
}

/** Programme du jour à l’antenne, pour la page des émissions. */
@Composable
fun TodaySchedule() {
    val today = remember { Instant.now().atZone(RadioSchedule.ZONE).toLocalDate() }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val day = today.plusDays(offset.toLong())
    val slots = remember(day) { RadioSchedule.slots(day) }
    val nowMin = remember { Instant.now().atZone(RadioSchedule.ZONE).let { it.hour * 60 + it.minute } }
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (offset == 0) "Aujourd’hui à l’antenne" else Jewish.day(day), color = C.Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            SmallSquare("‹") { if (offset > 0) offset -= 1 }
            Spacer(Modifier.width(6.dp))
            SmallSquare("›") { if (offset < 6) offset += 1 }
        }
        Text("Heure d’Abidjan (UTC+0)", color = C.Muted, style = MaterialTheme.typography.labelSmall)
        if (slots.isEmpty()) {
            Text(
                if (day.dayOfWeek.value == 6) "Chabbat : la radio est fermée toute la journée. Réouverture dimanche à 01:00." else "Musique en continu.",
                color = C.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp),
            )
        }
        slots.forEach { s ->
            val current = offset == 0 && nowMin >= s.start && nowMin < s.end
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(if (current) C.Gold.copy(alpha = 0.14f) else Color.Transparent).padding(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(RadioSchedule.minutes(s.start), color = if (current) C.Gold else C.Ink, style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(56.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.title, color = C.Ink, style = MaterialTheme.typography.titleSmall)
                    val label = RadioSchedule.labels[s.kind] ?: ""
                    Text(listOf(label.takeIf { it != s.title }, s.host.ifBlank { null }).filterNotNull().joinToString(" · "), color = C.Muted, style = MaterialTheme.typography.labelMedium)
                }
                if (current) Text("en cours", color = C.Gold, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (day.dayOfWeek.value == 5) {
            Text("Fermeture pour Chabbat à 12:00, réouverture dimanche à 01:00.", color = C.Fire, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
