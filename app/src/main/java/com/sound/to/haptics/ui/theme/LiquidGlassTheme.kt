package com.sound.to.haptics.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

val GlassAccentRed = Color(0xFFFA2D48)

val GlassSecondaryLabel = Color(0xFF8E8E93)

val LiquidGlassDarkColors: ColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF2C2C2E),
    onPrimaryContainer = Color.White,
    secondary = GlassAccentRed,
    onSecondary = Color.White,
    secondaryContainer = Color(0x33FFFFFF),
    onSecondaryContainer = Color.White,
    tertiary = GlassAccentRed,
    onTertiary = Color.White,
    tertiaryContainer = Color(0x40FA2D48),
    onTertiaryContainer = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0D0D0F),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = GlassSecondaryLabel,
    surfaceTint = Color.Transparent,
    inverseSurface = Color.White,
    inverseOnSurface = Color.Black,
    inversePrimary = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0D0D0F),
    surfaceContainer = Color(0xFF151517),
    surfaceContainerHigh = Color(0xFF1C1C1E),
    surfaceContainerHighest = Color(0xFF2C2C2E),
    outline = Color(0xFF2C2C2E),
    outlineVariant = Color(0xFF232325),
    scrim = Color.Black,
    error = Color(0xFFFF453A),
    onError = Color.White,
    errorContainer = Color(0x33FF453A),
    onErrorContainer = Color(0xFFFFB4AE),
)

val LiquidGlassLightColors: ColorScheme = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5E5EA),
    onPrimaryContainer = Color.Black,
    secondary = GlassAccentRed,
    onSecondary = Color.White,
    secondaryContainer = Color(0x14000000),
    onSecondaryContainer = Color.Black,
    tertiary = GlassAccentRed,
    onTertiary = Color.White,
    tertiaryContainer = Color(0x26FA2D48),
    onTertiaryContainer = Color.Black,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color(0xFFF7F7F9),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF6E6E73),
    surfaceTint = Color.Transparent,
    inverseSurface = Color.Black,
    inverseOnSurface = Color.White,
    inversePrimary = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F7F9),
    surfaceContainer = Color(0xFFF2F2F7),
    surfaceContainerHigh = Color(0xFFEBEBF0),
    surfaceContainerHighest = Color(0xFFE5E5EA),
    outline = Color(0xFFE5E5EA),
    outlineVariant = Color(0xFFEDEDF0),
    scrim = Color.Black,
    error = Color(0xFFFF3B30),
    onError = Color.White,
    errorContainer = Color(0x1FFF3B30),
    onErrorContainer = Color(0xFF8A1C15),
)

private val GlassFamily = FontFamily.SansSerif

val LiquidGlassTypography = Typography(
    displayLarge = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 41.sp, letterSpacing = (-0.6).sp),
    displayMedium = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    displaySmall = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp),
    headlineLarge = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 25.sp, letterSpacing = (-0.25).sp),
    titleMedium = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = (-0.1).sp),
    titleSmall = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = (-0.1).sp),
    bodyLarge = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
    bodyMedium = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = 0.05.sp),
    bodySmall = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp),
    labelLarge = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.05.sp),
    labelMedium = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp),
    labelSmall = TextStyle(fontFamily = GlassFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.15.sp),
)

val LocalLiquidGlass = staticCompositionLocalOf { false }

@Stable
interface GlassRenderer {
    @Composable
    fun render(modifier: Modifier, shape: Shape, tint: Color?): Modifier
}

object LightweightGlassRenderer : GlassRenderer {
    @Composable
    override fun render(modifier: Modifier, shape: Shape, tint: Color?): Modifier {
        val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val fill = tint ?: com.sound.to.haptics.ui.glassFrostOver(if (dark) Color(0xFF1C1C1E).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.94f), com.sound.to.haptics.ui.glassTintLevel(), !dark)
        return modifier
            .clip(shape)
            .background(fill, shape)
            .glassRim(shape)
    }
}

val LocalGlassRenderer = staticCompositionLocalOf<GlassRenderer> { LightweightGlassRenderer }

val GlassEdgeColor = Color.White.copy(alpha = 0.10f)
val GlassEdgeWidth = 0.5.dp

@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color? = null,
    fallback: Color = MaterialTheme.colorScheme.surfaceContainer,
): Modifier = if (LocalLiquidGlass.current) {
    LocalGlassRenderer.current.render(this, shape, tint)
} else {
    this.clip(shape).background(fallback, shape).border(GlassEdgeWidth, GlassEdgeColor, shape)
}

fun Modifier.glassRim(shape: Shape, strength: Float = 1f): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val stroke = Stroke(width = 1.dp.toPx())
    val rim = Brush.linearGradient(
        0f to Color.White.copy(alpha = 0.34f * strength),
        0.35f to Color.White.copy(alpha = 0.06f * strength),
        0.65f to Color.White.copy(alpha = 0.03f * strength),
        1f to Color.White.copy(alpha = 0.16f * strength),
        start = Offset.Zero,
        end = Offset(size.width, size.height),
    )
    onDrawWithContent {
        drawContent()
        drawOutline(outline, rim, style = stroke)
    }
}.border(GlassEdgeWidth, GlassEdgeColor, shape)

fun Modifier.ambientGlow(color: Color = GlassAccentRed, alpha: Float = 0.35f, radiusFraction: Float = 0.75f): Modifier =
    drawBehind {
        val radius = size.maxDimension * radiusFraction
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
    }

private val noiseTile: ImageBitmap by lazy {
    val size = 96
    val random = Random(0x5EED)
    val pixels = IntArray(size * size) {
        val v = random.nextInt(256)
        val a = random.nextInt(10, 26)
        (a shl 24) or (v shl 16) or (v shl 8) or v
    }
    Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

fun Modifier.glassNoise(alpha: Float = 1f): Modifier = drawWithCache {
    val brush = ShaderBrush(ImageShader(noiseTile, TileMode.Repeated, TileMode.Repeated))
    onDrawWithContent {
        drawContent()
        drawRect(brush, alpha = alpha)
    }
}

fun Modifier.ambientCanvas(accent: Color = GlassAccentRed, dark: Boolean = true): Modifier = drawBehind {
    drawRect(if (dark) Color.Black else Color.White)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.copy(alpha = if (dark) 0.20f else 0.10f), Color.Transparent),
            center = Offset(size.width * 0.12f, size.height * 0.02f),
            radius = size.width * 0.95f,
        ),
        radius = size.width * 0.95f,
        center = Offset(size.width * 0.12f, size.height * 0.02f),
    )
}

@Composable
fun GlassPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    height: Dp = 44.dp,
) {
    Row(
        modifier = modifier
            .glassSurface(CircleShape, fallback = MaterialTheme.colorScheme.inverseSurface)
            .padding(horizontal = 18.dp)
            .height(height),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val onPill = if (LocalLiquidGlass.current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.inverseOnSurface
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Box(Modifier) {
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = onPill,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun appleSwitchColors(): SwitchColors {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val offTrack = GlassSecondaryLabel.copy(alpha = if (dark) 0.36f else 0.22f)
    return SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = if (dark) Color(0xFF30D158) else Color(0xFF34C759),
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = offTrack,
        uncheckedBorderColor = Color.Transparent,
    )
}
