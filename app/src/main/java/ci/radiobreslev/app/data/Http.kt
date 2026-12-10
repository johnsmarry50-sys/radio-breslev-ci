package ci.radiobreslev.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.time.OffsetDateTime
import java.util.concurrent.TimeUnit

/** Client HTTP unique de l’application (cache disque de 20 Mo). */
object Http {
    lateinit var client: OkHttpClient
        private set

    fun init(context: Context) {
        if (::client.isInitialized) return
        client = OkHttpClient.Builder()
            .cache(Cache(File(context.cacheDir, "http"), 20L * 1024 * 1024))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "RadioBreslevCI/4.0 (Android)")
                        .build()
                )
            }
            .build()
    }

    suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            r.body?.string() ?: ""
        }
    }

    suspend fun postJson(url: String, json: String): String = withContext(Dispatchers.IO) {
        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
        client.newCall(Request.Builder().url(url).post(body).build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            r.body?.string() ?: ""
        }
    }

    suspend fun postForm(url: String, fields: List<Pair<String, String>>): String = withContext(Dispatchers.IO) {
        val body = FormBody.Builder().apply { fields.forEach { (k, v) -> add(k, v) } }.build()
        client.newCall(Request.Builder().url(url).post(body).build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            r.body?.string() ?: ""
        }
    }
}

fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

fun JSONObject.str(key: String): String = if (!has(key) || isNull(key)) "" else optString(key, "")

/** Dates RadioKing : « 2026-12-09T23:43:04+0000 » ou « 2026-12-10T00:59:51.011425Z ». */
fun parseTime(s: String): Long = try {
    if (s.isBlank()) 0L
    else OffsetDateTime.parse(s.replace(Regex("([+-]\\d\\d)(\\d\\d)$"), "$1:$2")).toInstant().toEpochMilli()
} catch (e: Exception) {
    0L
}
