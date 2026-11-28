package com.sound.to.haptics.ui

import com.sound.to.haptics.ui.liquid.components.LiquidToggle
import com.sound.to.haptics.ui.liquid.components.LiquidSlider
import com.sound.to.haptics.ui.liquid.components.LiquidButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.apple.AppleSliderRow
import com.sound.to.haptics.ui.liquid.LiquidGlassRenderer
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.layerBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop
import com.sound.to.haptics.ui.theme.GlassAccentRed
import com.sound.to.haptics.ui.theme.LocalGlassRenderer
import com.sound.to.haptics.ui.theme.glassSurface

fun glassFrost(level: Float): Float = ((level - 0.4f) / 0.6f).coerceIn(0f, 1f)

fun glassFrostOver(base: Color, level: Float, light: Boolean): Color =
    androidx.compose.ui.graphics.lerp(base, if (light) Color(0xFFE5E5EA).copy(alpha = 0.82f) else Color(0xFF3A3A3C).copy(alpha = 0.62f), glassFrost(level))

fun glassTintColor(level: Float, light: Boolean): Color =
    if (light) glassFrostOver(Color(0xFFFAFAFA).copy(alpha = (level * 1.5f).coerceIn(0f, 0.6f)), level, true)
    else glassFrostOver(Color(0xFF121212).copy(alpha = level.coerceIn(0f, 0.4f)), level, false)

@Composable
fun glassTintLevel(): Float = AppSettings.state.collectAsState().value.glassTint

@Composable
fun glassVeilAlpha(base: Float): Float = base + (0.42f - base).coerceAtLeast(0f) * glassFrost(glassTintLevel())

@Composable
fun GlassTintSetting() {
    val level = AppSettings.state.collectAsState().value.glassTint
    Column(Modifier.fillMaxWidth()) {
        AppleSliderRow(
            title = "Glass Tint",
            valueText = "${(level * 100).toInt()}%",
            value = level,
            onValueChange = AppSettings::setGlassTint,
            subtitle = "How much colour the liquid glass adds over what's behind it",
        )
        GlassTintPreview(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
    }
}

@Composable
private fun GlassTintPreview(modifier: Modifier = Modifier) {
    val backdrop = rememberLayerBackdrop()
    val ink = Color.White
    var playing by remember { mutableStateOf(false) }
    var toggled by remember { mutableStateOf(true) }
    var slider by remember { mutableFloatStateOf(0.6f) }
    var picked by remember { mutableStateOf<String?>(null) }
    Box(modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(20.dp))) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(Brush.linearGradient(listOf(Color(0xFFFA2D48), Color(0xFFFF9F0A), Color(0xFF5E5CE6), Color(0xFF0A84FF)))),
        ) {
            Box(Modifier.offset(x = 40.dp, y = 30.dp).size(90.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.55f)))
            Box(Modifier.align(Alignment.BottomEnd).offset(x = (-30).dp, y = (-24).dp).size(70.dp).clip(CircleShape).background(Color(0xFF1C1C1E).copy(alpha = 0.6f)))
            Box(Modifier.align(Alignment.Center).fillMaxWidth().height(14.dp).background(Color.White.copy(alpha = 0.35f)))
        }
        CompositionLocalProvider(LocalGlassRenderer provides remember(backdrop) { LiquidGlassRenderer(backdrop) }) {
            Row(
                Modifier.fillMaxSize().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.Start,
                ) {
                    LiquidButton(onClick = { playing = !playing }, backdrop = backdrop) {
                        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (playing) "Pause" else "Play", style = MaterialTheme.typography.titleSmall, color = ink, maxLines = 1, softWrap = false)
                    }
                    LiquidToggle(selected = { toggled }, onSelect = { toggled = it }, backdrop = backdrop)
                    LiquidSlider(
                        value = { slider },
                        onValueChange = { slider = it },
                        valueRange = 0f..1f,
                        visibilityThreshold = 0.001f,
                        backdrop = backdrop,
                        accent = GlassAccentRed,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                }
                Column(Modifier.width(150.dp).glassSurface(RoundedCornerShape(16.dp)).padding(vertical = 6.dp)) {
                    MenuLine(Icons.Rounded.PlayArrow, "Play Next", ink, picked == "Play Next") { picked = "Play Next" }
                    MenuLine(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist", ink, picked == "Add to Playlist") { picked = "Add to Playlist" }
                    MenuLine(Icons.Rounded.Share, "Share", ink, picked == "Share") { picked = "Share" }
                }
            }
        }
    }
}

@Composable
private fun MenuLine(icon: ImageVector, label: String, ink: Color, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ink, maxLines = 1)
    }
}
