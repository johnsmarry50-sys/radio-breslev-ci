package ci.radiobreslev.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import ci.radiobreslev.app.data.Jewish
import ci.radiobreslev.app.data.Local
import ci.radiobreslev.app.data.Store
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Réglages du réveil radio et des rappels de prière (gardés sur le téléphone). */
object AlarmPrefs {
    private lateinit var sp: SharedPreferences

    var wakeOn by mutableStateOf(false)
        private set
    var hour by mutableIntStateOf(6)
        private set
    var minute by mutableIntStateOf(30)
        private set
    /** Jours du réveil (1 = lundi … 7 = dimanche) ; vide : une seule fois. */
    var days by mutableStateOf(setOf(1, 2, 3, 4, 5))
        private set
    var radio by mutableStateOf(true)
        private set
    var rising by mutableStateOf(true)
        private set
    var snoozeAt by mutableLongStateOf(0L)
        private set
    /** Rappels actifs : chaharit, minha, arvit, chabbat. */
    var prayers by mutableStateOf(setOf<String>())
        private set
    var advance by mutableIntStateOf(10)
        private set

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.applicationContext.getSharedPreferences("reveil", Context.MODE_PRIVATE)
        wakeOn = sp.getBoolean("on", false)
        hour = sp.getInt("h", 6)
        minute = sp.getInt("m", 30)
        days = (sp.getString("d", "1,2,3,4,5") ?: "").split(',').mapNotNull { it.toIntOrNull() }.toSet()
        radio = sp.getBoolean("radio", true)
        rising = sp.getBoolean("rise", true)
        snoozeAt = sp.getLong("snooze", 0L)
        prayers = (sp.getString("p", "") ?: "").split(',').filter { it.isNotBlank() }.toSet()
        advance = sp.getInt("adv", 10)
    }

    fun setWake(on: Boolean) { wakeOn = on; sp.edit().putBoolean("on", on).apply() }
    fun setTime(h: Int, m: Int) {
        hour = ((h % 24) + 24) % 24
        minute = ((m % 60) + 60) % 60
        sp.edit().putInt("h", hour).putInt("m", minute).apply()
    }
    fun toggleDay(d: Int) {
        days = if (d in days) days - d else days + d
        sp.edit().putString("d", days.sorted().joinToString(",")).apply()
    }
    fun updateRadio(v: Boolean) { radio = v; sp.edit().putBoolean("radio", v).apply() }
    fun updateRising(v: Boolean) { rising = v; sp.edit().putBoolean("rise", v).apply() }
    fun setSnooze(at: Long) { snoozeAt = at; sp.edit().putLong("snooze", at).apply() }
    fun togglePrayer(k: String) {
        prayers = if (k in prayers) prayers - k else prayers + k
        sp.edit().putString("p", prayers.joinToString(",")).apply()
    }
    fun updateAdvance(v: Int) { advance = v; sp.edit().putInt("adv", v).apply() }
}

/** Programmation des alarmes du téléphone : réveil radio et rappels de prière. */
object Alarms {
    const val CH_WAKE = "reveil"
    const val CH_PRAYER = "prieres"
    private const val REQ_WAKE = 7001
    private const val REQ_PRAYER = 7100

    val prayerNames = linkedMapOf(
        "chaharit" to "Cha’harit",
        "minha" to "Min’ha",
        "arvit" to "Arvit",
        "chabbat" to "Allumage du Chabbat",
    )

    fun init(context: Context) {
        Store.init(context)
        Local.init(context)
        AlarmPrefs.init(context)
        channels(context)
    }

    fun channels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val wake = NotificationChannel(CH_WAKE, "Réveil radio", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Le réveil avec Radio Breslev Côte d’Ivoire"
            setSound(null, null)
            enableVibration(true)
        }
        val prayer = NotificationChannel(CH_PRAYER, "Rappels de prière", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Cha’harit, Min’ha, Arvit et l’allumage du Chabbat"
        }
        nm.createNotificationChannel(wake)
        nm.createNotificationChannel(prayer)
    }

    private fun am(context: Context) = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canExact(context: Context): Boolean = Build.VERSION.SDK_INT < 31 || am(context).canScheduleExactAlarms()

    fun rescheduleAll(context: Context) {
        init(context)
        scheduleWake(context)
        schedulePrayers(context)
    }

    /* ------------------------------------------------------------ réveil */

    /** Prochaine sonnerie (ms), en heure du téléphone, en tenant compte du rappel « 10 minutes de plus ». */
    fun nextWake(now: Long = System.currentTimeMillis()): Long? {
        var best: Long? = null
        if (AlarmPrefs.wakeOn) {
            val zone = ZoneId.systemDefault()
            val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            for (i in 0..7) {
                val d = today.plusDays(i.toLong())
                val t = d.atTime(AlarmPrefs.hour, AlarmPrefs.minute).atZone(zone).toInstant().toEpochMilli()
                if (t <= now + 15_000) continue
                if (AlarmPrefs.days.isEmpty() || d.dayOfWeek.value in AlarmPrefs.days) { best = t; break }
            }
        }
        val s = AlarmPrefs.snoozeAt
        if (s > now && (best == null || s < best)) best = s
        return best
    }

    private fun wakeIntent(context: Context): PendingIntent {
        val i = Intent(context, WakeService::class.java).setAction(WakeService.ACTION_RING)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        return if (Build.VERSION.SDK_INT >= 26) PendingIntent.getForegroundService(context, REQ_WAKE, i, flags)
        else PendingIntent.getService(context, REQ_WAKE, i, flags)
    }

    fun scheduleWake(context: Context) {
        val am = am(context)
        val pi = wakeIntent(context)
        am.cancel(pi)
        val at = nextWake() ?: return
        val show = PendingIntent.getActivity(
            context, REQ_WAKE + 1, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        try {
            if (canExact(context)) am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    /* ----------------------------------------------------------- prières */

    /** Heure (ms) de la prière ce jour-là pour la ville choisie, ou null. */
    fun prayerTime(key: String, d: LocalDate): Long? {
        val city = Jewish.city(Local.city)
        return when (key) {
            "chaharit" -> Jewish.sunrise(city, d)
            "minha" -> Jewish.sunset(city, d)?.minus(30 * 60_000L)
            "arvit" -> Jewish.tzeit(city, d)
            "chabbat" -> if (d.dayOfWeek == DayOfWeek.FRIDAY) Jewish.sunset(city, d)?.minus(18 * 60_000L) else null
            else -> null
        }
    }

    /** Prochain rappel d’une prière : (heure du rappel, heure de la prière). */
    fun nextPrayer(key: String, now: Long = System.currentTimeMillis()): Pair<Long, Long>? {
        val city = Jewish.city(Local.city)
        val today = Jewish.today(city)
        for (i in 0..8) {
            val t = prayerTime(key, today.plusDays(i.toLong())) ?: continue
            val remind = t - AlarmPrefs.advance * 60_000L
            if (remind > now + 5_000) return remind to t
        }
        return null
    }

    private fun prayerIntent(context: Context, index: Int, key: String, at: Long): PendingIntent {
        val i = Intent(context, PrayerReceiver::class.java).putExtra("k", key).putExtra("t", at)
        return PendingIntent.getBroadcast(context, REQ_PRAYER + index, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun schedulePrayers(context: Context) {
        val am = am(context)
        prayerNames.keys.forEachIndexed { index, key ->
            am.cancel(prayerIntent(context, index, key, 0))
            if (key !in AlarmPrefs.prayers) return@forEachIndexed
            val (remind, at) = nextPrayer(key) ?: return@forEachIndexed
            val pi = prayerIntent(context, index, key, at)
            try {
                if (canExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, remind, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, remind, pi)
            } catch (e: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, remind, pi)
            }
        }
    }

    /** Vrai pendant le Chabbat (vendredi après l’allumage jusqu’à la sortie des étoiles samedi) : rappels silencieux. */
    fun inShabbat(now: Long = System.currentTimeMillis()): Boolean {
        val city = Jewish.city(Local.city)
        val d = Instant.ofEpochMilli(now).atZone(city.zone).toLocalDate()
        val ch = Jewish.chabbat(city, d)
        val start = ch.candles ?: return false
        val end = ch.havdala ?: return false
        return now in start until end
    }
}

/** Rappel de prière : notification à l’heure choisie, puis programmation du suivant. */
class PrayerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Alarms.init(context)
        val key = intent.getStringExtra("k") ?: return
        val at = intent.getLongExtra("t", 0L)
        val city = Jewish.city(Local.city)
        val name = Alarms.prayerNames[key] ?: key
        val time = Jewish.time(at, city)
        val left = ((at - System.currentTimeMillis()) / 60_000L).toInt()
        val text = when {
            key == "chabbat" -> "Allumage des bougies à $time (${city.name}). Chabbat Chalom !"
            left >= 1 -> "$name à $time (${city.name}), dans $left min"
            else -> "C’est l’heure de $name : $time (${city.name})"
        }
        val open = PendingIntent.getActivity(
            context, 7200, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, Alarms.CH_PRAYER)
            .setSmallIcon(R.drawable.ic_stat_flamme)
            .setContentTitle(if (key == "chabbat") "Chabbat" else "Rappel de prière : $name")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setSilent(key != "chabbat" && Alarms.inShabbat())
            .build()
        val nm = NotificationManagerCompat.from(context)
        try {
            if (nm.areNotificationsEnabled()) nm.notify(7300 + Alarms.prayerNames.keys.indexOf(key), n)
        } catch (e: SecurityException) {
        }
        Alarms.schedulePrayers(context)
    }
}

/** Après un redémarrage, une mise à jour ou un changement d’heure : on reprogramme tout. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Alarms.rescheduleAll(context)
    }
}
