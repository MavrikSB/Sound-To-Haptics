package com.sound.to.haptics.ui.bitchord

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Composable
fun PlayerType(content: @Composable () -> Unit) = com.sound.to.haptics.ui.apple.PlayerTypography {
    if (com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.appFontLegacy) {
        val t = androidx.compose.material3.MaterialTheme.typography
        fun androidx.compose.ui.text.TextStyle.heavy() = copy(
            fontWeight = androidx.compose.ui.text.font.FontWeight(((fontWeight?.weight ?: 400) + 200).coerceAtMost(900)),
            letterSpacing = if (letterSpacing.isSp) (letterSpacing.value - 0.3f).sp else (-0.3f).sp,
        )
        androidx.compose.material3.MaterialTheme(
            colorScheme = androidx.compose.material3.MaterialTheme.colorScheme,
            shapes = androidx.compose.material3.MaterialTheme.shapes,
            typography = t.copy(
                displayLarge = t.displayLarge.heavy(), displayMedium = t.displayMedium.heavy(), displaySmall = t.displaySmall.heavy(),
                headlineLarge = t.headlineLarge.heavy(), headlineMedium = t.headlineMedium.heavy(), headlineSmall = t.headlineSmall.heavy(),
                titleLarge = t.titleLarge.heavy(), titleMedium = t.titleMedium.heavy(), titleSmall = t.titleSmall.heavy(),
                bodyLarge = t.bodyLarge.heavy(), bodyMedium = t.bodyMedium.heavy(), bodySmall = t.bodySmall.heavy(),
                labelLarge = t.labelLarge.heavy(), labelMedium = t.labelMedium.heavy(), labelSmall = t.labelSmall.heavy(),
            ),
            content = content,
        )
    } else {
        content()
    }
}

@Composable
fun rememberArtworkEdgeColor(url: String?): Color {
    val context = LocalContext.current
    var color by remember(url) { mutableStateOf(EDGE_FALLBACK) }
    LaunchedEffect(url) {
        val src = artworkAt(url, 64) ?: return@LaunchedEffect
        val bitmap = withContext(Dispatchers.IO) {
            val request = ImageRequest.Builder(context).data(src).size(48).allowHardware(false).build()
            (context.imageLoader.execute(request) as? SuccessResult)?.drawable?.let { (it as? android.graphics.drawable.BitmapDrawable)?.bitmap }
        } ?: return@LaunchedEffect
        color = edgeColor(bitmap)
    }
    return color
}

private val EDGE_FALLBACK = Color(0xFF3A3A3C)

internal fun edgeColor(bitmap: Bitmap): Color {
    val w = bitmap.width
    val h = bitmap.height
    if (w == 0 || h == 0) return EDGE_FALLBACK
    var r = 0L
    var g = 0L
    var b = 0L
    var n = 0L
    for (y in (h * 3 / 4) until h) for (x in 0 until w) {
        val p = bitmap.getPixel(x, y)
        r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF; n++
    }
    return pageTint((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
}

internal fun pageTint(r: Int, g: Int, b: Int): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(r, g, b, hsv)
    hsv[1] = (hsv[1] * 0.75f).coerceAtMost(0.55f)
    hsv[2] = hsv[2].coerceIn(0.18f, 0.42f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

val LYRICS_INTRO_LINES = listOf(
    "The beat is landing", "The song is starting", "Warming up", "Setting the mood",
    "Bass first, words later", "Wait for it", "Feel that build", "Just the groove for now",
    "The hook is on the way", "Let it breathe", "Cue the vocals", "First notes in",
)

val LYRICS_LOADING_LINES = listOf(
    "Getting the lyrics", "Finding the words", "Fetching the verses", "Lyrics are loading",
    "Checking the lyric sheet", "Searching the songbook", "Lining up the lyrics", "Words are on the way",
    "Checking the archives", "Finding the right words", "Lyrics are coming together", "Almost found the words",
)

val ArtLegibleShadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.45f), androidx.compose.ui.geometry.Offset.Zero, 10f)

fun androidx.compose.ui.text.TextStyle.legibleOnArt() = copy(shadow = ArtLegibleShadow)

@Composable
fun ink(alpha: Float): Color =
    if (com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.disableBlendEffects) {
        androidx.compose.ui.graphics.lerp(Color(0xFF2C2C2E), Color.White, alpha)
    } else {
        Color.White.copy(alpha = alpha)
    }
