package com.sound.to.haptics.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.sound.to.haptics.settings.ThemeStyle

@Composable
fun HapticStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeStyle: ThemeStyle = ThemeStyle.STANDARD,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalLiquidGlass provides (themeStyle == ThemeStyle.LIQUID_GLASS)) {
        MaterialTheme(
            colorScheme = if (darkTheme) LiquidGlassDarkColors else LiquidGlassLightColors,
            typography = com.sound.to.haptics.ui.apple.appTypography(com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.appFontLegacy),
            shapes = Shapes,
            content = content
        )
    }
}
