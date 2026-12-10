package ci.radiobreslev.app.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.style.StyleSpan
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.FileProvider
import androidx.core.text.HtmlCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object Links {
    const val SITE = "https://radiobreslevci.com"
    const val BETH = "https://bethamidrash.org/"
    const val GROUP = "https://chat.whatsapp.com/IlaAc0lvQWg5Kj7YsJW7nT"
    const val TIKTOK = "https://www.tiktok.com/@david_ben_avraham_225"
    const val DON = "https://vmlzuqaj.mychariow.shop/prd_86hlxxcx"
    const val WHATSAPP = "https://wa.me/2250708278001"
    const val WHATSAPP_DON = "https://wa.me/2250708278001?text=" +
        "Bonjour%2C%20je%20souhaite%20soutenir%20Radio%20Breslev%20C%C3%B4te%20d%E2%80%99Ivoire."
    const val SHARE_TEXT = "Écoutez Radio Breslev Côte d’Ivoire en direct : musique juive, cours de Torah et prières, jour et nuit. https://radiobreslevci.com"
}

fun toast(context: Context, msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

/** Ouvre un lien : dans l’application (onglet intégré) ou dans l’application concernée (WhatsApp, TikTok…). */
fun openUrl(context: Context, url: String, inApp: Boolean) {
    val uri = Uri.parse(url)
    if (inApp) {
        try {
            val colors = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(0xFF10182D.toInt())
                .setNavigationBarColor(0xFF10182D.toInt())
                .build()
            CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colors)
                .setShowTitle(true)
                .build()
                .launchUrl(context, uri)
            return
        } catch (e: Exception) {
            // on essaie ensuite le navigateur
        }
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText("lien", url))
        toast(context, "Aucune application pour ouvrir ce lien. Le lien a été copié.")
    }
}

fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    try {
        context.startActivity(Intent.createChooser(send, "Partager").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        toast(context, "Aucune application disponible pour partager")
    }
}

/** Envoie le fichier d’installation de l’application (pratique par WhatsApp). */
suspend fun shareApk(context: Context) {
    val uri = withContext(Dispatchers.IO) {
        try {
            val src = File(context.applicationInfo.sourceDir)
            val dir = File(context.cacheDir, "partage").apply { mkdirs() }
            val out = File(dir, "Radio-Breslev-CI.apk")
            src.copyTo(out, overwrite = true)
            FileProvider.getUriForFile(context, context.packageName + ".partage", out)
        } catch (e: Exception) {
            null
        }
    }
    if (uri == null) {
        toast(context, "Partage impossible")
        return
    }
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/vnd.android.package-archive")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_TEXT, "Radio Breslev Côte d’Ivoire : ouvrez ce fichier pour installer l’application.")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(Intent.createChooser(send, "Envoyer l’application").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        toast(context, "Aucune application disponible pour partager")
    }
}

/** Texte Sefaria (HTML simple) → texte mis en forme : gras et italique conservés. */
fun htmlToAnnotated(html: String): AnnotatedString {
    val spanned = HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT)
    val raw = spanned.toString()
    val lead = raw.length - raw.trimStart().length
    val text = raw.trim()
    return buildAnnotatedString {
        append(text)
        spanned.getSpans(0, spanned.length, StyleSpan::class.java).forEach { span ->
            val start = (spanned.getSpanStart(span) - lead).coerceIn(0, text.length)
            val end = (spanned.getSpanEnd(span) - lead).coerceIn(0, text.length)
            if (end <= start) return@forEach
            val style = when (span.style) {
                android.graphics.Typeface.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                android.graphics.Typeface.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                android.graphics.Typeface.BOLD_ITALIC -> SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
                else -> null
            }
            if (style != null) addStyle(style, start, end)
        }
    }
}

fun htmlToPlain(html: String): String = HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
