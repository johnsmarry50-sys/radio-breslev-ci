package ci.radiobreslev.app.data

import org.json.JSONObject

/* =================================================================== sidour */

data class SidourPrayer(
    val kind: String,      // « sidour » ou « prieres »
    val office: String,    // s-cha-harit, t-avdala…
    val n: Int,
    val fr: String,
    val he: String,
    val rites: List<String>,
)

data class SidourOffice(val id: String, val fr: String, val he: String, val prayers: List<SidourPrayer>)

data class Word(val he: String, val ph: String, val fr: String)

sealed interface Bloc
data class BlocTitle(val text: String) : Bloc
data class BlocWords(val num: String, val words: List<Word>, val fr: String) : Bloc {
    val he: String get() = words.joinToString(" ") { it.he }
    val ph: String get() = words.joinToString(" ") { it.ph }
}

/** Sidour complet mot à mot : hébreu, phonétique et français (rites séfarade et achkénaze). */
object Sidour {
    val RITES = listOf("sef" to "Séfarade", "ach" to "Achkénaze")

    data class Index(val offices: List<SidourOffice>, val prayers: List<SidourPrayer>)

    suspend fun index(): Index {
        val j = Store.obj("sidour/index.json")
        val offices = j.optJSONArray("sidour").objs().map { o ->
            val id = o.str("id")
            SidourOffice(
                id, o.str("fr"), o.str("he"),
                o.optJSONArray("prieres").objs().map { p ->
                    SidourPrayer("sidour", id, p.optInt("n"), p.str("fr"), p.str("he"), p.optJSONArray("rites").strs())
                },
            )
        }
        val prayers = j.optJSONArray("prieres").objs().map { p ->
            SidourPrayer("prieres", p.str("id"), 0, p.str("fr"), p.str("he"), p.optJSONArray("rites").strs())
        }
        return Index(offices, prayers)
    }

    fun riteFor(p: SidourPrayer, wanted: String): String =
        if (p.rites.contains(wanted)) wanted else p.rites.firstOrNull() ?: "tous"

    suspend fun blocs(p: SidourPrayer, rite: String): List<Bloc> {
        val file = "sidour/${p.kind}__${p.office}__${p.n}__${riteFor(p, rite)}.json"
        val j = Store.obj(file)
        return j.optJSONArray("blocs").objs().map { b ->
            if (b.has("t")) BlocTitle(b.str("t"))
            else BlocWords(
                b.str("n"),
                b.optJSONArray("m").arrs().map { w -> Word(w.optString(0, ""), w.optString(1, ""), w.optString(2, "")) },
                b.str("fr"),
            )
        }
    }
}

/* ============================================================ bibliothèque */

data class LibItem(
    val section: String,
    val id: String,
    val fr: String,
    val he: String,
    val sf: String = "",
    val n: Int = 0,
    val group: String = "",
)

data class LibGroup(val fr: String, val he: String, val items: List<LibItem>)
data class LibSection(val id: String, val fr: String, val he: String, val groups: List<LibGroup>) {
    val count: Int get() = groups.sumOf { it.items.size }
}

data class Lecture(val n: String, val ref: String, val he: String, val rachi: String)
data class Parasha(val fr: String, val he: String, val book: String, val sf: String, val lectures: List<Lecture>, val haftara: String)
data class RitePrayer(val id: String, val fr: String, val he: String, val rites: Map<String, String>)

/** Bibliothèque hors ligne : Torah avec Rachi, Prophètes, Écrits, Michna, Sidour et prières. */
object Biblio {
    val blurbs = mapOf(
        "torah" to "Les 54 parachiot, les 7 montées, Rachi et la haftara",
        "neviim" to "Les Prophètes, chapitre par chapitre, avec le français",
        "ketouvim" to "Psaumes, Proverbes, Job, les Méguilot…",
        "michna" to "Les six ordres de la Michna",
        "sidour" to "Le texte intégral des offices, selon le rite",
        "prieres" to "Bénédictions et prières des grands moments",
    )

    suspend fun sections(): List<LibSection> {
        val j = Store.obj("biblio/index.json")
        return j.optJSONArray("sections").objs().map { s ->
            val id = s.str("id")
            val groups = when (id) {
                "torah" -> s.optJSONArray("livres").objs().map { l ->
                    LibGroup(l.str("fr"), l.str("he"), l.optJSONArray("parachiot").objs().map { p ->
                        LibItem(id, p.str("id"), p.str("fr"), p.str("he"), l.str("sf"), p.optInt("n"), l.str("fr"))
                    })
                }
                "michna" -> s.optJSONArray("ordres").objs().map { o ->
                    LibGroup(o.str("fr"), o.str("he"), o.optJSONArray("traites").objs().map { t ->
                        LibItem(id, t.str("id"), t.str("fr"), t.str("he"), "", t.optInt("n"), o.str("fr"))
                    })
                }
                "sidour" -> listOf(LibGroup("", "", s.optJSONArray("offices").objs().map { o ->
                    LibItem(id, o.str("id"), o.str("fr"), o.str("he"), "", o.optInt("n"))
                }))
                "prieres" -> listOf(LibGroup("", "", s.optJSONArray("prieres").objs().map { o ->
                    LibItem(id, o.str("id"), o.str("fr"), o.str("he"))
                }))
                else -> listOf(LibGroup("", "", s.optJSONArray("livres").objs().map { o ->
                    LibItem(id, o.str("id"), o.str("fr"), o.str("he"), o.str("sf"), o.optInt("n"))
                }))
            }
            LibSection(id, s.str("fr"), s.str("he"), groups)
        }
    }

    /** Rang de la parasha (0 = Béréchit), dans l’ordre du calendrier. */
    suspend fun torahIndex(id: String): Int =
        sections().firstOrNull { it.id == "torah" }?.groups?.flatMap { it.items }?.indexOfFirst { it.id == id } ?: -1

    /** Premier chapitre de la parasha (« 22:2-25:9 » → 22). */
    suspend fun torahStartChapter(id: String): Int {
        val i = torahIndex(id)
        return Jewish.parashaInfo(i)?.verses?.substringBefore(':')?.toIntOrNull() ?: 1
    }

    suspend fun find(section: String, id: String): LibItem? =
        sections().firstOrNull { it.id == section }?.groups?.flatMap { it.items }?.firstOrNull { it.id == id }

    private suspend fun doc(item: LibItem): JSONObject = Store.obj("biblio/${item.section}/${item.id}.json")

    suspend fun parasha(item: LibItem): Parasha {
        val j = doc(item)
        return Parasha(
            j.str("fr"), j.str("he"), j.str("livre"), j.str("sf"),
            j.optJSONArray("lectures").objs().map { Lecture(it.optString("n", ""), it.str("ref"), it.str("he"), it.str("rachi")) },
            j.str("haftara"),
        )
    }

    suspend fun chapters(item: LibItem): List<String> = doc(item).optJSONArray("chapitres").strs()

    suspend fun ritePrayers(item: LibItem): List<RitePrayer> {
        val j = doc(item)
        return if (item.section == "prieres") {
            listOf(RitePrayer(item.id, j.str("fr"), j.str("he"), ritesOf(j.optJSONObject("rites"))))
        } else {
            j.optJSONArray("prieres").objs().map { RitePrayer(it.str("id"), it.str("fr"), it.str("he"), ritesOf(it.optJSONObject("rites"))) }
        }
    }

    private fun ritesOf(o: JSONObject?): Map<String, String> =
        if (o == null) emptyMap() else o.keyList().associateWith { o.optString(it, "") }

    /** Traduction française (Bible du Rabbinat, domaine public) : chapitres → versets. */
    suspend fun french(sf: String): List<List<String>> {
        if (sf.isBlank()) return emptyList()
        val path = "biblio/francais/${sf.replace(' ', '_')}.json"
        if (!Store.exists(path)) return emptyList()
        return Store.obj(path).optJSONArray("t").arrs().map { it.strs() }
    }
}
