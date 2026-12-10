package ci.radiobreslev.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Programme de diffusion de la radio (heure d’Abidjan, UTC+0), repris de l’application d’origine :
 * ouverture chaque jour à 1 h, fermeture du vendredi 12 h au dimanche 1 h (Chabbat),
 * podcasts du lundi au jeudi à 19 h (rediffusion à 22 h), Likouté Moharan à 11 h et 15 h,
 * musique de 8 h à 10 h et de 16 h à 17 h 40, « La Nuit Breslev » de 1 h à 5 h, conte de la semaine à 21 h.
 */
object RadioSchedule {
    private const val OPEN = 60
    private const val FRIDAY_CLOSE_OLD = 900
    private const val FRIDAY_CLOSE = 720
    private val SCHED_FROM: LocalDate = LocalDate.parse("2026-10-25")
    private const val LIVE = 1140
    private const val RERUN = 1320
    private const val LM = 660
    private const val LM_RE = 900
    private const val DUR = 60
    private const val NIGHT = 60
    private const val NIGHT_END = 300
    private const val MUS = 480
    private const val MUS_END = 600
    private const val MUS2 = 960
    private const val MUS2_END = 1060
    private const val TALE_AT = 1260
    private val TALE_DAYS = setOf(0, 1, 2, 3, 4)
    private const val TALE_START = 1794096000000L

    val ZONE: ZoneId = ZoneOffset.UTC

    data class Slot(val start: Int, val end: Int, val kind: String, val title: String, val host: String)
    data class Status(val kind: String, val slot: Slot?, val startMs: Long, val endMs: Long)

    val labels = mapOf(
        "live" to "En direct", "re" to "Rediffusion", "lm" to "Likouté Moharan", "mu" to "Musique",
        "conte" to "Le conte", "cont" to "En antenne", "closed" to "Fermée",
    )

    /** Jour à la manière de JavaScript : 0 = dimanche … 6 = samedi. */
    private fun jsDay(d: LocalDate) = d.dayOfWeek.value % 7

    private fun fridayClose(d: LocalDate) = if (d.isBefore(SCHED_FROM)) FRIDAY_CLOSE_OLD else FRIDAY_CLOSE

    fun closedAt(d: LocalDate, minute: Int): Boolean {
        val day = jsDay(d)
        return day == 6 || minute < OPEN || (day == 5 && minute >= fridayClose(d))
    }

    /** Conte de la semaine : un des treize contes, à tour de rôle chaque dimanche. */
    fun taleOfWeek(d: LocalDate): Pair<Int, String> {
        val tales = Breslev.tales
        if (tales.isEmpty()) return 0 to ""
        val sunday = d.minusDays(jsDay(d).toLong())
        val ms = sunday.atStartOfDay(ZONE).toInstant().toEpochMilli()
        val n = Math.floorDiv(ms - TALE_START, 7L * 86_400_000L).toInt()
        val i = ((n % tales.size) + tales.size) % tales.size
        return (i + 1) to tales[i].title
    }

    fun slots(d: LocalDate): List<Slot> {
        val day = jsDay(d)
        val a = ArrayList<Slot>()
        if (day <= 5) {
            a.add(Slot(NIGHT, NIGHT_END, "mu", "La Nuit Breslev", "100 % musique, sans interruption"))
            a.add(Slot(MUS, MUS_END, "mu", "Partie musique", "Musique sans interruption"))
            a.add(Slot(MUS2, MUS2_END, "mu", "Partie musique", "Musique sans interruption"))
        }
        if (day in 1..4) {
            a.add(Slot(LM, LM + DUR, "lm", "Likouté Moharan", "Enseignements déjà enregistrés"))
            a.add(Slot(LM_RE, LM_RE + DUR, "lm", "Likouté Moharan", "Enseignements déjà enregistrés"))
        }
        Breslev.programmes.firstOrNull { it.day == day }?.let { p ->
            a.add(Slot(LIVE, LIVE + DUR, "live", p.title, p.host))
            a.add(Slot(RERUN, RERUN + DUR, "re", p.title, p.host))
        }
        if (day in TALE_DAYS) {
            val (n, t) = taleOfWeek(d)
            a.add(Slot(TALE_AT, TALE_AT + DUR, "conte", "Le conte de la semaine", if (t.isBlank()) "" else "Conte n° $n : $t"))
        }
        return a.filter { !closedAt(d, it.start) }.sortedBy { it.start }
    }

    private fun base(d: LocalDate): Long = d.atStartOfDay(ZONE).toInstant().toEpochMilli()

    fun status(nowMs: Long = System.currentTimeMillis()): Status {
        val t = Instant.ofEpochMilli(nowMs).atZone(ZONE)
        val d = t.toLocalDate()
        val m = t.hour * 60 + t.minute
        if (closedAt(d, m)) return Status("closed", null, 0, 0)
        val s = slots(d).firstOrNull { m >= it.start && m < it.end } ?: return Status("cont", null, 0, 0)
        return Status(s.kind, s, base(d) + s.start * 60_000L, base(d) + s.end * 60_000L)
    }

    fun isOpen(nowMs: Long = System.currentTimeMillis()) = status(nowMs).kind != "closed"

    /** Prochaine émission : heure (ms) et créneau. */
    fun next(nowMs: Long = System.currentTimeMillis()): Pair<Long, Slot>? {
        val d0 = Instant.ofEpochMilli(nowMs).atZone(ZONE).toLocalDate()
        for (i in 0..7) {
            val d = d0.plusDays(i.toLong())
            for (s in slots(d)) {
                val at = base(d) + s.start * 60_000L
                if (at > nowMs) return at to s
            }
        }
        return null
    }

    /** Prochaine ouverture (ms) si la radio est fermée. */
    fun nextOpen(nowMs: Long = System.currentTimeMillis()): Long? {
        val now = Instant.ofEpochMilli(nowMs).atZone(ZONE)
        for (i in 0..8) {
            val d = now.toLocalDate().plusDays(i.toLong())
            val day = jsDay(d)
            if (day == 6) continue
            val from = maxOf(OPEN, if (i == 0) now.hour * 60 + now.minute + 1 else 0)
            if (day == 5 && from >= fridayClose(d)) continue
            if (from <= 1439) return base(d) + from * 60_000L
        }
        return null
    }

    private val hm = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)
    private val dayHm = DateTimeFormatter.ofPattern("EEEE 'à' HH:mm", Locale.FRANCE)

    fun abidjan(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZONE).format(hm)
    fun abidjanDay(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZONE).format(dayHm)
    fun minutes(m: Int): String = "%02d:%02d".format(m / 60, m % 60)

    /** Heure du téléphone si elle diffère de celle d’Abidjan (« 20:00 chez vous »), sinon vide. */
    fun localHint(ms: Long): String {
        val local = ZoneId.systemDefault()
        val a = Instant.ofEpochMilli(ms).atZone(ZONE)
        val b = Instant.ofEpochMilli(ms).atZone(local)
        return if (a.offset == b.offset) "" else "${b.format(hm)} chez vous"
    }

    /** Phrase d’état : « En direct · Le Chemin des Justes », « Fermée · réouverture dimanche à 01:00 »… */
    fun headline(nowMs: Long = System.currentTimeMillis()): String {
        val s = status(nowMs)
        return when (s.kind) {
            "closed" -> nextOpen(nowMs)?.let { "Fermée · réouverture ${abidjanDay(it)}" } ?: "Fermée"
            "cont" -> "En antenne"
            else -> {
                val l = labels[s.kind] ?: ""
                val t = s.slot?.title ?: ""
                if (t.isBlank() || t == l) l else "$l · $t"
            }
        }
    }
}
