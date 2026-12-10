package ci.radiobreslev.app.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class City(val id: String, val name: String, val lat: Double, val lon: Double, val tz: String) {
    val zone: ZoneId get() = try { ZoneId.of(tz) } catch (e: Exception) { ZoneId.of("Africa/Abidjan") }
}

data class HDate(val day: Int, val monthFr: String, val monthHe: String, val year: Int, val yearHe: String) {
    val fr: String get() = "$day $monthFr $year"
    val he: String get() = "${hebrewLetters(day)} $monthHe $yearHe"
}

data class WeekParasha(
    val shabbat: LocalDate,
    val name: String,
    val he: String,
    val indices: List<Int>,
    val special: String,
    val summary: String,
)

data class Fete(
    val key: String,
    val name: String,
    val desc: String,
    val kind: String,
    val start: LocalDate,
    val end: LocalDate,
    val frDate: String,
    val heDate: String,
)

data class Zman(val label: String, val time: Long?, val note: String = "")
data class ChabbatTimes(val friday: LocalDate, val candles: Long?, val havdala: Long?)

/** Parasha au long cours : résumé, pensée de Breslev et enseignement de la semaine. */
data class ParashaInfo(
    val index: Int,
    val fr: String,
    val he: String,
    val summary: String,
    val verses: String,
    val longSummary: String,
    val breslevThought: String,
    val teaching: String,
    val source: String,
    val practice: String,
    val question: String,
    val prayer: String,
)

/**
 * Calendrier juif (diaspora) et horaires : données de l’application (2024 à 2042) et calcul
 * astronomique du soleil (formules de la NOAA). Heures indicatives.
 */
object Jewish {
    val cities: List<City> by lazy {
        Store.arrNow("data/villes.json").arrs().map {
            City(it.optString(0), it.optString(1), it.optDouble(2), it.optDouble(3), it.optString(4))
        }
    }

    fun city(id: String): City = cities.firstOrNull { it.id == id } ?: cities.first()

    private val fetes by lazy { Store.objNow("data/fetes.json") }
    private val par by lazy { Store.objNow("data/parasha.json") }

    fun today(city: City): LocalDate = LocalDate.now(city.zone)

    /* ------------------------------------------------------- date hébraïque */

    fun hebrewDate(d: LocalDate): HDate? {
        val months = fetes.optJSONArray("m").arrs()
        var best: org.json.JSONArray? = null
        for (m in months) {
            val start = LocalDate.parse(m.optString(0))
            if (!start.isAfter(d)) best = m else break
        }
        val m = best ?: return icuDate(d)
        val day = (d.toEpochDay() - LocalDate.parse(m.optString(0)).toEpochDay()).toInt() + 1
        if (day > m.optInt(6, 30)) return icuDate(d)
        return HDate(day, m.optString(3), m.optString(5), m.optInt(1), m.optString(7))
    }

    private fun icuDate(d: LocalDate): HDate? = try {
        val date = java.util.Date.from(d.atStartOfDay(ZoneOffset.UTC).toInstant())
        val fmt = android.icu.text.SimpleDateFormat("d|MMMM|y", android.icu.util.ULocale("fr@calendar=hebrew"))
        fmt.timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
        val p = fmt.format(date).split("|")
        HDate(p[0].toInt(), p[1], "", p[2].toInt(), "")
    } catch (e: Exception) {
        null
    }

    /* ---------------------------------------------------------------- parasha */

    fun shabbatOf(d: LocalDate): LocalDate = d.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))

    fun parasha(d: LocalDate): WeekParasha? {
        val sat = shabbatOf(d)
        val row = par.optJSONObject("tab")?.optJSONArray(sat.toString()) ?: return null
        val idx = row.optJSONArray(0).let { a -> (0 until (a?.length() ?: 0)).map { a!!.optInt(it) } }
        val special = row.optString(1, "")
        val list = par.optJSONArray("fr")
        val names = idx.mapNotNull { list?.optJSONArray(it) }
        return WeekParasha(
            shabbat = sat,
            name = if (names.isEmpty()) special else names.joinToString(" – ") { it.optString(0) },
            he = names.joinToString(" – ") { it.optString(1) },
            indices = idx,
            special = special,
            summary = names.firstOrNull()?.optString(2, "") ?: "",
        )
    }

    fun parashaInfo(i: Int): ParashaInfo? {
        val fr = par.optJSONArray("fr")?.optJSONArray(i) ?: return null
        val long = par.optJSONArray("long")?.optJSONArray(i)
        val br = par.optJSONArray("breslev")?.optJSONArray(i)
        return ParashaInfo(
            i, fr.optString(0), fr.optString(1), fr.optString(2), fr.optString(5),
            long?.optString(0, "") ?: "", long?.optString(1, "") ?: "",
            br?.optString(0, "") ?: "", br?.optString(1, "") ?: "", br?.optString(2, "") ?: "",
            br?.optString(3, "") ?: "", br?.optString(4, "") ?: "",
        )
    }

    val parashaCount: Int get() = par.optJSONArray("fr")?.length() ?: 0

    /* ------------------------------------------------------------------ fêtes */

    fun upcoming(from: LocalDate, max: Int = 40): List<Fete> = grouped().filter { !it.end.isBefore(from) }.take(max)

    fun on(d: LocalDate): List<Fete> = grouped().filter { !d.isBefore(it.start) && !d.isAfter(it.end) }

    private val groupedCache by lazy { buildGroups() }
    private fun grouped(): List<Fete> = groupedCache

    private fun buildGroups(): List<Fete> {
        val texts = fetes.optJSONObject("t")
        val out = ArrayList<Fete>()
        for (r in fetes.optJSONArray("l").arrs()) {
            val date = LocalDate.parse(r.optString(0))
            val key = r.optString(1)
            // Deux fêtes peuvent se chevaucher (’Hanoucca et Roch ’Hodech) : on prolonge la bonne.
            val open = (out.size - 1 downTo maxOf(0, out.size - 6)).firstOrNull { out[it].key == key && out[it].end.plusDays(1) == date }
            if (open != null) {
                out[open] = out[open].copy(end = date)
                continue
            }
            val t = texts?.optJSONObject(key)
            out.add(
                Fete(
                    key, t?.optString("n", key) ?: key, t?.optString("d", "") ?: "", t?.optString("k", "") ?: "",
                    date, date, r.optString(3), r.optString(5),
                )
            )
        }
        return out
    }

    /** Compte du Omer pour ce jour (il se dit la veille au soir), ou 0. */
    fun omer(d: LocalDate): Int = fetes.optJSONObject("o")?.optInt(d.toString(), 0) ?: 0

    /* ---------------------------------------------------------------- horaires */

    private fun sinD(x: Double) = sin(Math.toRadians(x))
    private fun cosD(x: Double) = cos(Math.toRadians(x))
    private fun tanD(x: Double) = tan(Math.toRadians(x))
    private fun norm360(x: Double) = ((x % 360.0) + 360.0) % 360.0

    /** Heure UTC (en heures) où le soleil atteint ce zénith ; null s’il ne l’atteint pas ce jour-là. */
    private fun sunUtc(date: LocalDate, lat: Double, lon: Double, zenith: Double, rising: Boolean): Double? {
        val n = date.dayOfYear
        val lngHour = lon / 15.0
        val t = n + ((if (rising) 6.0 else 18.0) - lngHour) / 24.0
        val m = 0.9856 * t - 3.289
        val l = norm360(m + 1.916 * sinD(m) + 0.020 * sinD(2 * m) + 282.634)
        var ra = norm360(Math.toDegrees(atan(0.91764 * tanD(l))))
        ra += floor(l / 90.0) * 90.0 - floor(ra / 90.0) * 90.0
        ra /= 15.0
        val sinDec = 0.39782 * sinD(l)
        val cosDec = cos(asin(sinDec))
        val cosH = (cosD(zenith) - sinDec * sinD(lat)) / (cosDec * cosD(lat))
        if (cosH > 1 || cosH < -1) return null
        val h = (if (rising) 360.0 - Math.toDegrees(acos(cosH)) else Math.toDegrees(acos(cosH))) / 15.0
        val tt = h + ra - 0.06571 * t - 6.622
        return (((tt - lngHour) % 24.0) + 24.0) % 24.0
    }

    fun sun(city: City, date: LocalDate, zenith: Double, rising: Boolean): Long? {
        val ut = sunUtc(date, city.lat, city.lon, zenith, rising) ?: return null
        var ms = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() + (ut * 3_600_000).toLong()
        val local = Instant.ofEpochMilli(ms).atZone(city.zone).toLocalDate()
        if (local.isAfter(date)) ms -= 86_400_000L else if (local.isBefore(date)) ms += 86_400_000L
        return ms
    }

    private const val HORIZON = 90.833

    fun sunrise(city: City, d: LocalDate) = sun(city, d, HORIZON, true)
    fun sunset(city: City, d: LocalDate) = sun(city, d, HORIZON, false)
    /** Sortie des étoiles : soleil à 8,5° sous l’horizon. */
    fun tzeit(city: City, d: LocalDate) = sun(city, d, 98.5, false)

    fun zmanim(city: City, d: LocalDate): List<Zman> {
        val rise = sunrise(city, d)
        val set = sunset(city, d)
        val hour = if (rise != null && set != null) (set - rise) / 12.0 else null
        fun after(h: Double): Long? = if (rise != null && hour != null) rise + (hour * h).toLong() else null
        return listOf(
            Zman("Aube (Alot ha-Cha’har)", sun(city, d, 106.1, true), "Soleil à 16,1° sous l’horizon"),
            Zman("Lever du soleil (Nets)", rise, "Heure de Cha’harit"),
            Zman("Fin du Chéma", after(3.0), "Selon le Gaon de Vilna"),
            Zman("Fin de la Tefila", after(4.0), "Selon le Gaon de Vilna"),
            Zman("Midi solaire (’Hatsot)", after(6.0)),
            Zman("Min’ha guedola", after(6.5)),
            Zman("Min’ha ketana", after(9.5)),
            Zman("Plag ha-Min’ha", after(10.75)),
            Zman("Min’ha (rappel)", set?.minus(30 * 60_000L), "30 minutes avant le coucher du soleil"),
            Zman("Coucher du soleil (Chkia)", set),
            Zman("Sortie des étoiles (Tsét)", tzeit(city, d), "Heure d’Arvit · soleil à 8,5° sous l’horizon"),
        )
    }

    /** Chabbat en cours ou à venir : allumage 18 minutes avant le coucher, havdala à la sortie des étoiles. */
    fun chabbat(city: City, from: LocalDate): ChabbatTimes {
        val friday = if (from.dayOfWeek == DayOfWeek.SATURDAY) from.minusDays(1) else from.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
        val candles = sunset(city, friday)?.minus(18 * 60_000L)
        return ChabbatTimes(friday, candles, tzeit(city, friday.plusDays(1)))
    }

    /* ---------------------------------------------------------------- affichage */

    private val hm = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)
    private val dayFmt = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)
    private val shortFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRANCE)

    fun time(ms: Long?, city: City): String = if (ms == null) "—" else Instant.ofEpochMilli(ms).atZone(city.zone).format(hm)
    fun day(d: LocalDate): String = d.format(dayFmt).replaceFirstChar { it.uppercase() }
    fun shortDay(d: LocalDate): String = d.format(shortFmt).replaceFirstChar { it.uppercase() }

    fun range(f: Fete): String = if (f.start == f.end) day(f.start) else "${shortDay(f.start)} → ${shortDay(f.end)}"
}
