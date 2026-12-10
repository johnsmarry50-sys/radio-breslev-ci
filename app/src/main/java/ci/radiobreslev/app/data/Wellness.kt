package ci.radiobreslev.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class Night(val start: Long, val end: Long) {
    val minutes: Long get() = (end - start) / 60_000L
}

/** Sommeil et podomètre : tout reste dans le téléphone, rien n’est envoyé. */
object Wellness {
    private lateinit var sp: SharedPreferences

    var sleepStart by mutableLongStateOf(0L)
        private set
    var nights by mutableStateOf(listOf<Night>())
        private set
    var sleepRadio by mutableIntStateOf(30)
        private set

    /** Pas par jour (« 2026-12-10 » → nombre), 14 derniers jours. */
    var steps by mutableStateOf(mapOf<String, Int>())
        private set
    var stepsOn by mutableStateOf(false)
        private set
    private var lastTotal = -1f

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.applicationContext.getSharedPreferences("bienetre", Context.MODE_PRIVATE)
        sleepStart = sp.getLong("dodo", 0L)
        sleepRadio = sp.getInt("dodoRadio", 30)
        nights = try {
            JSONArray(sp.getString("nuits", "[]")).objs().map { Night(it.optLong("a"), it.optLong("b")) }
        } catch (e: Exception) { emptyList() }
        steps = try {
            val o = JSONObject(sp.getString("pas", "{}") ?: "{}")
            o.keyList().associateWith { o.optInt(it) }
        } catch (e: Exception) { emptyMap() }
        stepsOn = sp.getBoolean("pasOn", false)
        lastTotal = sp.getFloat("pasTotal", -1f)
    }

    fun updateSleepRadio(minutes: Int) { sleepRadio = minutes; sp.edit().putInt("dodoRadio", minutes).apply() }

    fun goToSleep() { sleepStart = System.currentTimeMillis(); sp.edit().putLong("dodo", sleepStart).apply() }

    fun wakeUp() {
        val start = sleepStart
        sleepStart = 0L
        val end = System.currentTimeMillis()
        if (start > 0 && end - start >= 10 * 60_000L) {
            nights = (listOf(Night(start, end)) + nights).take(30)
            val a = JSONArray()
            nights.forEach { a.put(JSONObject().put("a", it.start).put("b", it.end)) }
            sp.edit().putString("nuits", a.toString()).apply()
        }
        sp.edit().putLong("dodo", 0L).apply()
    }

    fun clearNights() { nights = emptyList(); sp.edit().putString("nuits", "[]").apply() }

    fun updateStepsOn(v: Boolean) { stepsOn = v; sp.edit().putBoolean("pasOn", v).apply() }

    /**
     * Total du capteur de pas (depuis le démarrage du téléphone) : les pas faits depuis la dernière lecture
     * sont ajoutés à aujourd’hui ; après un redémarrage, le capteur repart de zéro.
     */
    fun onStepTotal(total: Float) {
        val today = LocalDate.now().toString()
        if (lastTotal < 0f) {
            lastTotal = total
            sp.edit().putFloat("pasTotal", total).apply()
            return
        }
        val delta = (if (total >= lastTotal) total - lastTotal else total).toInt()
        lastTotal = total
        if (delta <= 0) return
        val keep = LocalDate.now().minusDays(13).toString()
        steps = (steps + (today to (steps[today] ?: 0) + delta)).filterKeys { it >= keep }
        val o = JSONObject()
        steps.forEach { (k, v) -> o.put(k, v) }
        sp.edit().putString("pas", o.toString()).putFloat("pasTotal", total).apply()
    }

    val today: Int get() = steps[LocalDate.now().toString()] ?: 0
}
