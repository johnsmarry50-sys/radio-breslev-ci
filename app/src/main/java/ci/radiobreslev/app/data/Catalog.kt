package ci.radiobreslev.app.data

/**
 * Un livre de la bibliothèque. [ref] est le titre exact sur Sefaria.
 * [count] = nombre de chapitres (ou de pages pour le Talmud) ; 0 = structure lue sur Sefaria.
 */
data class Book(
    val fr: String,
    val he: String,
    val ref: String,
    val count: Int = 0,
    val note: String = "",
    val daf: Boolean = false,
)

data class Category(
    val id: String,
    val fr: String,
    val he: String,
    val blurb: String,
    val books: List<Book>,
)

object Catalog {
    private fun b(fr: String, he: String, ref: String, count: Int = 0, note: String = "") = Book(fr, he, ref, count, note)
    private fun d(fr: String, he: String, ref: String, count: Int) = Book(fr, he, ref, count, daf = true)

    val categories: List<Category> = listOf(
        Category("breslev", "Rabbi Na’hman de Breslev", "ברסלב", "Les enseignements, les contes et les prières de Breslev", listOf(
            b("Likoutei Moharan", "ליקוטי מוהר״ן", "Likutei Moharan", 286, "Ses enseignements"),
            b("Likoutei Moharan II", "ליקוטי מוהר״ן תנינא", "Likutei Moharan, Part II", 125, "Seconde partie"),
            b("Sippourei Maassiot", "סיפורי מעשיות", "Sippurei Maasiyot", 13, "Les contes"),
            b("Si’hot HaRan", "שיחות הר״ן", "Sichot HaRan", 307, "Ses conversations"),
            b("Likoutei Tefilot I", "ליקוטי תפילות א", "Likutei Tefilot, Volume I", 152, "Les prières de Rabbi Nathan"),
            b("Likoutei Tefilot II", "ליקוטי תפילות ב", "Likutei Tefilot, Volume II", 59, "Les prières, suite"),
            b("Sefer HaMidot", "ספר המידות", "Sefer HaMiddot", 0, "Les traits de caractère"),
            b("Likoutei Etsot", "ליקוטי עצות", "Likkutei Etzot", 0, "Les conseils"),
            b("’Hayei Moharan", "חיי מוהר״ן", "Chayei Moharan", 0, "Sa vie"),
            b("Chiv’hei HaRan", "שבחי הר״ן", "Shivchei HaRan", 0, "Ses louanges"),
            b("Likoutei Halakhot", "ליקוטי הלכות", "Likutei Halakhot", 0, "Les lois selon Breslev"),
        )),
        Category("torah", "Torah", "תורה", "Les cinq livres de Moïse", listOf(
            b("Berechit", "בראשית", "Genesis", 50, "La Genèse"),
            b("Chemot", "שמות", "Exodus", 40, "L’Exode"),
            b("Vayikra", "ויקרא", "Leviticus", 27, "Le Lévitique"),
            b("Bamidbar", "במדבר", "Numbers", 36, "Les Nombres"),
            b("Devarim", "דברים", "Deuteronomy", 34, "Le Deutéronome"),
        )),
        Category("neviim", "Prophètes", "נביאים", "Les livres des prophètes", listOf(
            b("Yehochoua", "יהושע", "Joshua", 24), b("Choftim", "שופטים", "Judges", 21),
            b("Chmouel I", "שמואל א", "I Samuel", 31), b("Chmouel II", "שמואל ב", "II Samuel", 24),
            b("Melakhim I", "מלכים א", "I Kings", 22), b("Melakhim II", "מלכים ב", "II Kings", 25),
            b("Yecha’yahou", "ישעיהו", "Isaiah", 66), b("Yirmeyahou", "ירמיהו", "Jeremiah", 52),
            b("Ye’hezkel", "יחזקאל", "Ezekiel", 48), b("Hochéa", "הושע", "Hosea", 14),
            b("Yoël", "יואל", "Joel", 4), b("Amos", "עמוס", "Amos", 9), b("Ovadia", "עובדיה", "Obadiah", 1),
            b("Yona", "יונה", "Jonah", 4), b("Mikha", "מיכה", "Micah", 7), b("Na’houm", "נחום", "Nahum", 3),
            b("’Havakouk", "חבקוק", "Habakkuk", 3), b("Tsefania", "צפניה", "Zephaniah", 3),
            b("’Hagaï", "חגי", "Haggai", 2), b("Zekharia", "זכריה", "Zechariah", 14), b("Malakhi", "מלאכי", "Malachi", 3),
        )),
        Category("ketouvim", "Écrits", "כתובים", "Tehilim, Michlé et les cinq rouleaux", listOf(
            b("Tehilim", "תהילים", "Psalms", 150, "Les Psaumes"), b("Michlé", "משלי", "Proverbs", 31, "Les Proverbes"),
            b("Iyov", "איוב", "Job", 42), b("Chir HaChirim", "שיר השירים", "Song of Songs", 8, "Le Cantique des cantiques"),
            b("Ruth", "רות", "Ruth", 4), b("Ei’kha", "איכה", "Lamentations", 5, "Les Lamentations"),
            b("Kohélet", "קהלת", "Ecclesiastes", 12, "L’Ecclésiaste"), b("Esther", "אסתר", "Esther", 10),
            b("Daniel", "דניאל", "Daniel", 12), b("Ezra", "עזרא", "Ezra", 10), b("Ne’hemia", "נחמיה", "Nehemiah", 13),
            b("Divré HaYamim I", "דברי הימים א", "I Chronicles", 29), b("Divré HaYamim II", "דברי הימים ב", "II Chronicles", 36),
        )),
        Category("michna", "Michna", "משנה", "La loi orale mise par écrit", listOf(
            b("Pirké Avot", "פרקי אבות", "Pirkei Avot", 6, "Les maximes des Pères"),
            b("Berakhot", "ברכות", "Mishnah Berakhot", 9), b("Péa", "פאה", "Mishnah Peah", 8),
            b("Chabbat", "שבת", "Mishnah Shabbat", 24), b("Erouvin", "עירובין", "Mishnah Eruvin", 10),
            b("Pessa’him", "פסחים", "Mishnah Pesachim", 10), b("Yoma", "יומא", "Mishnah Yoma", 8),
            b("Soukka", "סוכה", "Mishnah Sukkah", 5), b("Roch HaChana", "ראש השנה", "Mishnah Rosh Hashanah", 4),
            b("Méguila", "מגילה", "Mishnah Megillah", 4), b("Ketoubot", "כתובות", "Mishnah Ketubot", 13),
            b("Baba Kama", "בבא קמא", "Mishnah Bava Kamma", 10), b("Baba Metsia", "בבא מציעא", "Mishnah Bava Metzia", 10),
            b("Baba Batra", "בבא בתרא", "Mishnah Bava Batra", 10), b("Sanhédrin", "סנהדרין", "Mishnah Sanhedrin", 11),
        )),
        Category("talmud", "Talmud Bavli", "תלמוד בבלי", "Le Talmud de Babylone, page par page", listOf(
            d("Berakhot", "ברכות", "Berakhot", 64), d("Chabbat", "שבת", "Shabbat", 157), d("Erouvin", "עירובין", "Eruvin", 105),
            d("Pessa’him", "פסחים", "Pesachim", 121), d("Yoma", "יומא", "Yoma", 88), d("Soukka", "סוכה", "Sukkah", 56),
            d("Beitsa", "ביצה", "Beitzah", 40), d("Roch HaChana", "ראש השנה", "Rosh Hashanah", 35), d("Taanit", "תענית", "Taanit", 31),
            d("Méguila", "מגילה", "Megillah", 32), d("Moëd Katan", "מועד קטן", "Moed Katan", 29), d("Ketoubot", "כתובות", "Ketubot", 112),
            d("Kidouchin", "קידושין", "Kiddushin", 82), d("Baba Kama", "בבא קמא", "Bava Kamma", 119), d("Baba Metsia", "בבא מציעא", "Bava Metzia", 119),
            d("Baba Batra", "בבא בתרא", "Bava Batra", 176), d("Sanhédrin", "סנהדרין", "Sanhedrin", 113), d("Makot", "מכות", "Makkot", 24),
            d("Avoda Zara", "עבודה זרה", "Avodah Zarah", 76), d("’Houlin", "חולין", "Chullin", 142),
        )),
        Category("halakha", "Halakha", "הלכה", "La loi juive au quotidien", listOf(
            b("Kitsour Choul’han Aroukh", "קיצור שולחן ערוך", "Kitzur Shulchan Arukh", 221, "L’abrégé du Choul’han Aroukh"),
            b("Ora’h ’Hayim", "אורח חיים", "Shulchan Arukh, Orach Chayim", 697, "Choul’han Aroukh : la vie quotidienne"),
            b("Yoré Déa", "יורה דעה", "Shulchan Arukh, Yoreh De'ah", 403, "Choul’han Aroukh : interdits et cacherout"),
            b("Even HaEzer", "אבן העזר", "Shulchan Arukh, Even HaEzer", 178, "Choul’han Aroukh : le mariage"),
            b("’Hochen Michpat", "חושן משפט", "Shulchan Arukh, Choshen Mishpat", 427, "Choul’han Aroukh : le droit"),
            b("Fondements de la Torah", "יסודי התורה", "Mishneh Torah, Foundations of the Torah", 10, "Rambam, Michné Torah"),
            b("Les comportements", "דעות", "Mishneh Torah, Human Dispositions", 7, "Rambam, Michné Torah"),
            b("L’étude de la Torah", "תלמוד תורה", "Mishneh Torah, Torah Study", 7, "Rambam, Michné Torah"),
            b("La Téchouva", "תשובה", "Mishneh Torah, Repentance", 10, "Rambam, Michné Torah"),
            b("La prière", "תפילה", "Mishneh Torah, Prayer and the Priestly Blessing", 15, "Rambam, Michné Torah"),
            b("Le Chabbat", "שבת", "Mishneh Torah, Sabbath", 30, "Rambam, Michné Torah"),
            b("Les rois et les guerres", "מלכים ומלחמות", "Mishneh Torah, Kings and Wars", 12, "Rambam, Michné Torah"),
        )),
        Category("midrach", "Midrach", "מדרש", "Récits et enseignements des Sages", listOf(
            b("Berechit Rabba", "בראשית רבה", "Bereshit Rabbah", 100), b("Chemot Rabba", "שמות רבה", "Shemot Rabbah", 52),
            b("Vayikra Rabba", "ויקרא רבה", "Vayikra Rabbah", 37), b("Bamidbar Rabba", "במדבר רבה", "Bamidbar Rabbah", 23),
            b("Devarim Rabba", "דברים רבה", "Devarim Rabbah", 11), b("Midrach Tehilim", "מדרש תהילים", "Midrash Tehillim", 150),
            b("Pirké de Rabbi Eliézer", "פרקי דרבי אליעזר", "Pirkei DeRabbi Eliezer", 54),
        )),
        Category("hassidout", "Hassidout", "חסידות", "Les grands maîtres hassidiques", listOf(
            b("Tanya", "תניא", "Tanya, Part I; Likkutei Amarim", 53, "Likoutei Amarim"),
            b("Kedouchat Lévi", "קדושת לוי", "Kedushat Levi", 0, "Rabbi Lévi Its’hak de Berditchev"),
            b("Noam Elimelekh", "נועם אלימלך", "Noam Elimelekh", 0, "Rabbi Elimelekh de Lizensk"),
            b("Méor Einayim", "מאור עינים", "Me'or Einayim", 0, "Rabbi Mena’hem Na’houm de Tchernobyl"),
            b("Sefat Emet", "שפת אמת", "Sefat Emet", 0, "Rabbi Yehouda Arié Leib de Gour"),
        )),
        Category("moussar", "Moussar", "מוסר", "Le perfectionnement de soi", listOf(
            b("Messilat Yecharim", "מסילת ישרים", "Mesillat Yesharim", 0, "Le sentier de rectitude"),
            b("Or’hot Tsadikim", "ארחות צדיקים", "Orchot Tzadikim", 0, "Les voies des justes"),
            b("’Hovot HaLevavot", "חובות הלבבות", "Duties of the Heart", 0, "Les devoirs du cœur"),
            b("Iguéret HaRamban", "אגרת הרמב״ן", "Iggeret HaRamban", 0, "La lettre du Ramban"),
        )),
        Category("kabbale", "Kabbale", "קבלה", "La dimension intérieure de la Torah", listOf(
            b("Zohar", "זוהר", "Zohar", 0, "Le livre de la splendeur"),
            b("Sefer Yetsira", "ספר יצירה", "Sefer Yetzirah", 0, "Le livre de la formation"),
        )),
    )

    val breslev: Category get() = categories.first()

    private val prefixes: List<Pair<String, String>> by lazy {
        val list = categories.flatMap { c -> c.books.map { it.ref to it.fr } }.toMutableList()
        list += listOf(
            "Mishneh Torah" to "Michné Torah",
            "Shulchan Arukh" to "Choul’han Aroukh",
            "Arukh HaShulchan" to "Aroukh HaChoul’han",
            "Jerusalem Talmud" to "Talmud de Jérusalem",
            "Tanya, Part I; Likkutei Amarim" to "Tanya",
        )
        list.sortedByDescending { it.first.length }
    }

    /** « Genesis 41:1 » → « Berechit 41:1 ». */
    fun frLabel(ref: String): String {
        for ((en, fr) in prefixes) {
            if (ref == en) return fr
            if (ref.startsWith("$en ") || ref.startsWith("$en,")) return fr + ref.substring(en.length)
        }
        return ref
    }

    fun search(q: String): List<Pair<Book, Category>> {
        val n = norm(q)
        if (n.length < 2) return emptyList()
        return categories.flatMap { c -> c.books.map { it to c } }
            .filter { (b, _) -> norm(b.fr).startsWith(n) || norm(b.ref).startsWith(n) || b.he.startsWith(q.trim()) || norm(b.fr).contains(" $n") }
            .take(6)
    }

    fun norm(s: String): String = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
        .replace(Regex("[\\u0300-\\u036f’'`\\-·,]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .lowercase()
}
