package com.sound.to.haptics.ui.apple

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sound.to.haptics.R

val PlayerFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.W400),
    Font(R.font.inter_regular, FontWeight.W500),
    Font(R.font.inter_medium, FontWeight.W600),
    Font(R.font.inter_semibold, FontWeight.W700),
    Font(R.font.inter_bold, FontWeight.W800),
    Font(R.font.inter_extrabold, FontWeight.W900),
)

private fun style(weight: Int, size: Float, tracking: Float) =
    TextStyle(fontFamily = PlayerFontFamily, fontWeight = FontWeight(weight), fontSize = size.sp, letterSpacing = tracking.sp)

private val PlayerScale = Typography(
    displayLarge = style(800, 34f, -0.5f),
    displayMedium = style(800, 30f, -0.4f),
    displaySmall = style(700, 24f, -0.3f),
    headlineLarge = style(800, 30f, -0.4f),
    headlineMedium = style(700, 22f, -0.25f),
    headlineSmall = style(700, 20f, -0.2f),
    titleLarge = style(700, 20f, -0.2f),
    titleMedium = style(600, 16f, 0.05f),
    titleSmall = style(600, 14f, 0.1f),
    bodyLarge = style(400, 16f, 0.2f),
    bodyMedium = style(400, 14f, 0.3f),
    bodySmall = style(400, 12f, 0.3f),
    labelLarge = style(600, 14f, 0.1f),
    labelMedium = style(600, 12f, 0.25f),
    labelSmall = style(600, 11f, 0.3f),
)

@Composable
fun PlayerTypography(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography = PlayerScale,
        content = content,
    )
}
