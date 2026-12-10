package ci.radiobreslev.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.R

/** Palette Beth Midrash, version nuit : bleu nuit, or et la flamme de Breslev. */
object C {
    val Night = Color(0xFF0B1122)
    val Bg = Color(0xFF0D1324)
    val Surface = Color(0xFF151E34)
    val Surface2 = Color(0xFF1C2944)
    val Surface3 = Color(0xFF243356)
    val Line = Color(0xFF2A3858)
    val Ink = Color(0xFFEDF0FB)
    val Muted = Color(0xFFA7B0C9)
    val Gold = Color(0xFFE1B85F)
    val GoldLight = Color(0xFFF6DFA2)
    val GoldDeep = Color(0xFFA87924)
    val Brand = Color(0xFF9AAFEF)
    val Royal = Color(0xFF263F86)
    val Fire = Color(0xFFEE7D2B)
    val FireRed = Color(0xFFD8361F)
    val Live = Color(0xFFFF4D3D)
    val Heart = Color(0xFFFF6B81)

    val gold = Brush.linearGradient(listOf(GoldLight, Gold, GoldDeep))
    val night = Brush.verticalGradient(listOf(Color(0xFF1A2650), Bg, Night))
    val card = Brush.linearGradient(listOf(Surface2, Surface))
}

val Serif = FontFamily(
    Font(R.font.frank_medium, FontWeight.Medium),
    Font(R.font.frank_bold, FontWeight.Bold),
    Font(R.font.frank_black, FontWeight.Black),
)

val Sans = FontFamily(
    Font(R.font.assistant_regular, FontWeight.Normal),
    Font(R.font.assistant_semibold, FontWeight.SemiBold),
    Font(R.font.assistant_bold, FontWeight.Bold),
    Font(R.font.assistant_extrabold, FontWeight.ExtraBold),
)

@Composable
fun RadioTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = C.Gold,
        onPrimary = C.Night,
        secondary = C.Brand,
        onSecondary = C.Night,
        tertiary = C.Fire,
        background = C.Bg,
        onBackground = C.Ink,
        surface = C.Surface,
        onSurface = C.Ink,
        surfaceVariant = C.Surface2,
        onSurfaceVariant = C.Muted,
        surfaceContainer = C.Surface,
        surfaceContainerLow = C.Surface,
        surfaceContainerHigh = C.Surface2,
        surfaceContainerHighest = C.Surface3,
        outline = C.Line,
        outlineVariant = C.Line,
    )
    val typography = Typography(
        displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 38.sp),
        headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 32.sp),
        headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 28.sp),
        titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp),
        titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp),
        titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 25.sp),
        bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
        bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp),
        labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 15.sp),
    )
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
