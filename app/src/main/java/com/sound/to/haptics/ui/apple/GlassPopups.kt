package com.sound.to.haptics.ui.apple

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule
import com.sound.to.haptics.ui.liquid.LocalAppBackdrop
import com.kyant.shapes.RoundedRectangle
import com.sound.to.haptics.ui.liquid.backdrop.drawBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.effects.blur
import com.sound.to.haptics.ui.liquid.backdrop.effects.colorControls
import com.sound.to.haptics.ui.liquid.backdrop.effects.lens
import com.sound.to.haptics.ui.liquid.backdrop.highlight.Highlight
import com.sound.to.haptics.ui.liquid.isLiquidGlassSupported
import com.sound.to.haptics.ui.theme.GlassAccentRed

private val overlays = mutableStateListOf<Pair<Any, @Composable () -> Unit>>()

@Composable
fun GlassOverlayHost() {
    overlays.toList().forEach { (id, content) -> key(id) { content() } }
}

@Composable
internal fun InOverlay(content: @Composable () -> Unit) {
    val id = remember { Any() }
    val latest by rememberUpdatedState(content)
    DisposableEffect(id) {
        overlays += id to @Composable { latest() }
        onDispose { overlays.removeAll { it.first === id } }
    }
}

@Composable
internal fun Modifier.glassCard(radius: Int, capsule: Boolean = false): Modifier {
    val cardShape = if (capsule) Capsule() else RoundedRectangle(radius.dp)
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val tintLevel = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.glassTint
    val container = com.sound.to.haptics.ui.glassTintColor(tintLevel, light)
    val frost = com.sound.to.haptics.ui.glassFrost(tintLevel)
    if (LocalPlayerFrost.current) {
        val rim = androidx.compose.foundation.BorderStroke(
            1.dp,
            androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.White.copy(alpha = 0.22f), 1f to Color.White.copy(alpha = 0.06f)),
        )
        if (!isLiquidGlassSupported()) return clip(cardShape).background(MenuFrostDark.copy(alpha = 0.97f)).border(rim, cardShape)
        return drawBackdrop(
            backdrop = LocalAppBackdrop.current,
            shape = { cardShape },
            effects = {
                colorControls(saturation = MENU_FROST_SATURATION)
                blur(MENU_FROST_BLUR.toPx())
            },
            highlight = null,
            onDrawSurface = { drawRect(MenuFrostDark.copy(alpha = MENU_FROST_ALPHA)) },
        ).border(rim, cardShape)
    }
    if (!isLiquidGlassSupported() || !com.sound.to.haptics.ui.theme.LocalLiquidGlass.current) {
        return clip(cardShape).background(if (light) Color(0xFFF2F2F7) else Color(0xFF1C1C1E))
    }
    val backdrop = LocalAppBackdrop.current
    return drawBackdrop(
        backdrop = backdrop,
        shape = { cardShape },
        effects = {
            colorControls(brightness = if (light) 0.2f else 0f, saturation = 1.5f * (1f - 0.55f * frost))
            blur((if (light) 16.dp.toPx() else 8.dp.toPx()) + 12.dp.toPx() * frost)
            lens(24.dp.toPx(), 48.dp.toPx(), depthEffect = true)
        },
        highlight = { Highlight.Plain },
        onDrawSurface = { drawRect(container) },
    )
}

@Composable
fun AlertShell(onDismiss: () -> Unit, content: @Composable ColumnScope.(close: (() -> Unit) -> Unit) -> Unit) {
    InOverlay {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val scope = rememberCoroutineScope()
        fun close(then: () -> Unit) {
            if (!shown) return
            shown = false
            scope.launch { kotlinx.coroutines.delay(170); then() }
        }
        BackHandler { close(onDismiss) }
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.Center) {
            AnimatedVisibility(shown, enter = fadeIn(tween(180)), exit = fadeOut(tween(140))) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close(onDismiss) },
                )
            }
            AnimatedVisibility(
                shown,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 1.12f, animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
                exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)),
            ) {
                PlayerStyle(on = isLiquidGlassSupported() && com.sound.to.haptics.ui.theme.LocalLiquidGlass.current) {
                    Column(
                        Modifier
                            .width(270.dp)
                            .glassCard(14)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                    ) { content(::close) }
                }
            }
        }
    }
}

@Composable
fun AlertHeader(title: String, message: String?) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W600),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (message != null) {
            Text(
                message,
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun AlertAction(label: String, emphasised: Boolean, onClick: () -> Unit, destructive: Boolean = false, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(if (pressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f) else Color.Transparent)
            .clickable(enabled = enabled, indication = null, interactionSource = interaction, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = if (emphasised) FontWeight.W600 else FontWeight.W400),
            color = (if (destructive) Color(0xFFFF3B30) else MaterialTheme.colorScheme.primary).copy(alpha = if (enabled) 1f else 0.4f),
        )
    }
}

@Composable
fun AlertRule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(0.5.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)))
}

@Composable
fun AppleAlert(
    title: String,
    message: String?,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    dismissLabel: String? = "Cancel",
) {
    AlertShell(onDismiss) { close ->
        AlertHeader(title, message)
        AlertRule()
        AlertAction(confirmLabel, emphasised = true, destructive = destructive, onClick = { close(onConfirm) })
        if (dismissLabel != null) {
            AlertRule()
            AlertAction(dismissLabel, emphasised = false, onClick = { close(onDismiss) })
        }
    }
}

@Composable
fun AppleSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    playerStyle: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    if (!visible && state.isIdle && !state.currentState) return
    InOverlay { PlayerStyle(playerStyle) {
        if (visible) BackHandler(onBack = onDismiss)
        val drag = remember { Animatable(0f) }
        var sheetHeight by remember { mutableIntStateOf(1) }
        LaunchedEffect(visible) { if (visible) drag.snapTo(0f) }
        val pulled = (drag.value / sheetHeight).coerceIn(0f, 1f)
        Box(modifier.fillMaxSize()) {
            AnimatedVisibility(state, enter = fadeIn(tween(200)), exit = fadeOut(tween(260))) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 1f - pulled }
                        .background(Color.Black.copy(alpha = 0.4f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = visible, onClick = onDismiss),
                )
            }
            AnimatedVisibility(
                state,
                enter = slideInVertically(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(160)),
                exit = slideOutVertically(spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeOut(tween(300, delayMillis = 60)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .then(if (playerStyle) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(10.dp))
                        .onSizeChanged { sheetHeight = it.height.coerceAtLeast(1) }
                        .swipeDownToDismiss(drag, threshold = sheetHeight * 0.25f, enabled = visible, onDismiss = onDismiss)
                        .offset { IntOffset(0, drag.value.roundToInt()) }
                        .then(if (playerStyle) Modifier.sheetFrost() else Modifier.glassCard(36))
                        .padding(top = 10.dp, bottom = 14.dp)
                        .then(if (playerStyle) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier),
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 36.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)),
                    )
                    Spacer(Modifier.height(8.dp))
                    content()
                }
            }
        }
    } }
}

@Composable
internal fun Modifier.panelFrost(shape: androidx.compose.ui.graphics.Shape, alpha: Float): Modifier =
    if (!isLiquidGlassSupported()) {
        clip(shape).background(MenuFrostDark)
    } else {
        drawBackdrop(
            backdrop = LocalAppBackdrop.current,
            shape = { shape },
            effects = {
                colorControls(saturation = 1.8f)
                blur(24.dp.toPx())
            },
            highlight = null,
            shadow = null,
            onDrawSurface = { drawRect(MenuFrostDark.copy(alpha = alpha)) },
        ).clip(shape)
    }

@Composable
private fun Modifier.sheetFrost(): Modifier {
    val shape = RoundedCornerShape(topStart = SHEET_CORNER, topEnd = SHEET_CORNER)
    if (!isLiquidGlassSupported()) return clip(shape).background(MenuFrostDark.copy(alpha = 0.97f))
    return drawBackdrop(
        backdrop = LocalAppBackdrop.current,
        shape = { shape },
        effects = {
            colorControls(saturation = MENU_FROST_SATURATION)
            blur(MENU_FROST_BLUR.toPx())
        },
        highlight = null,
        onDrawSurface = { drawRect(MenuFrostDark.copy(alpha = SHEET_FROST_ALPHA)) },
    )
}

private val SHEET_CORNER = 28.dp
private const val SHEET_FROST_ALPHA = 0.78f

@Composable
fun AppleFloatingBar(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    if (!visible && state.isIdle && !state.currentState) return
    InOverlay {
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                state,
                enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
                exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Box(modifier.fillMaxWidth().glassCard(32, capsule = true)) { content() }
            }
        }
    }
}

@Composable
fun PlayerStyle(on: Boolean = true, content: @Composable () -> Unit) {
    if (!on) { content(); return }
    MaterialTheme(colorScheme = com.sound.to.haptics.ui.theme.LiquidGlassDarkColors) {
        androidx.compose.runtime.CompositionLocalProvider(LocalPlayerFrost provides true) { PlayerTypography(content) }
    }
}

val LocalPlayerFrost = androidx.compose.runtime.compositionLocalOf { false }
val MenuFrostDark = Color(0xFF1C1C1E)
const val MENU_FROST_ALPHA = 0.55f
private const val MENU_FROST_SATURATION = 1.25f
private val MENU_FROST_BLUR = 40.dp
