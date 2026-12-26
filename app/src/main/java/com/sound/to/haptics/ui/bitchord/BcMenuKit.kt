package com.sound.to.haptics.ui.bitchord

import com.sound.to.haptics.ui.apple.panelFrost
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.sound.to.haptics.ui.apple.InOverlay
import com.sound.to.haptics.ui.apple.glassCard
import kotlin.math.roundToInt

private val LocalMenuBlend = androidx.compose.runtime.staticCompositionLocalOf { false }

internal object MenuInk {
    val label @Composable get() = if (LocalMenuBlend.current) Color.White.copy(alpha = 0.75f) else Color.White
    val secondary @Composable get() = Color.White.copy(alpha = if (LocalMenuBlend.current) 0.60f else 0.70f)
    val separator = Color.White.copy(alpha = 0.10f)
    val pressed = Color.White.copy(alpha = 0.10f)
}

private val MENU_SHAPE = com.kyant.shapes.RoundedRectangle(30.dp)

private fun Modifier.addedToBackdrop(): Modifier = drawWithCache {
    val layer = obtainGraphicsLayer().apply { blendMode = androidx.compose.ui.graphics.BlendMode.Plus }
    onDrawWithContent {
        layer.record { this@onDrawWithContent.drawContent() }
        drawLayer(layer)
    }
}

private val MENU_WIDTH = 256.dp

@Composable
fun MenuSeparator() {
    Box(Modifier.fillMaxWidth().height(17.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(MenuInk.separator))
    }
}

@Composable
fun MenuQuickActions(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(66.dp).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

@Composable
fun RowScope.MenuQuickAction(icon: ImageVector, label: String, tint: Color? = null, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) MenuInk.pressed else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint ?: MenuInk.label, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = MenuInk.label, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MenuRow(
    label: String,
    icon: ImageVector?,
    onClick: (() -> Unit)?,
    description: String? = null,
    value: String? = null,
    iconTint: Color? = null,
    valueColor: Color? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.4f
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) MenuInk.pressed else Color.Transparent)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick) else Modifier)
            .heightIn(min = 44.dp)
            .padding(start = 12.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (icon != null) Icon(icon, contentDescription = null, tint = (iconTint ?: MenuInk.label).let { it.copy(alpha = it.alpha * alpha) }, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                label,
                color = MenuInk.label.let { it.copy(alpha = it.alpha * alpha) },
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 21.sp, letterSpacing = (-0.3).sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Text(description, color = MenuInk.secondary.copy(alpha = MenuInk.secondary.alpha * alpha), fontSize = 14.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(value, color = (valueColor ?: Color.White).copy(alpha = alpha), fontSize = 15.sp, maxLines = 1)
        }
        trailing?.invoke()
    }
}

@Composable
fun MenuPopover(open: Boolean, anchor: Rect?, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            shown = true
            progress.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f))
        } else if (shown) {
            progress.animateTo(0f, tween(170, easing = FastOutSlowInEasing))
            shown = false
        }
    }
    if (!open && !shown) return
    InOverlay { com.sound.to.haptics.ui.apple.PlayerStyle {
        if (open) BackHandler(onBack = onDismiss)
        var backdropReady by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            androidx.compose.runtime.withFrameNanos { }
            androidx.compose.runtime.withFrameNanos { }
            backdropReady = true
        }
        var overlayOffset by remember { mutableStateOf(Offset.Zero) }
        val insets = WindowInsets.safeDrawing
        Layout(
            modifier = Modifier.fillMaxSize().onGloballyPositioned { overlayOffset = it.positionInWindow() },
            content = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                        .background(Color.Black.copy(alpha = 0.30f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = open, onClick = onDismiss),
                )
                Box(Modifier.shadow(24.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black.copy(alpha = 0.30f), spotColor = Color.Black.copy(alpha = 0.30f)))
                Box(Modifier.pointerInput(Unit) {}.panelFrost(MENU_SHAPE, 0.60f).border(0.5.dp, Color.White.copy(alpha = 0.10f), MENU_SHAPE), propagateMinConstraints = true) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalMenuBlend provides true) {
                        Column(Modifier.addedToBackdrop().padding(vertical = 8.dp).verticalScroll(rememberScrollState())) { content() }
                    }
                }
            },
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val margin = 14.dp.roundToPx()
            val top = insets.getTop(this) + 8.dp.roundToPx()
            val bottom = height - insets.getBottom(this) - 12.dp.roundToPx()
            val scrim = measurables[0].measure(Constraints.fixed(width, height))
            val panelWidth = MENU_WIDTH.roundToPx().coerceAtMost(width - margin * 2)
            val panel = measurables[2].measure(Constraints(minWidth = panelWidth, maxWidth = panelWidth, maxHeight = (bottom - top).coerceAtLeast(0)))
            val plate = measurables[1].measure(Constraints.fixed(panel.width, panel.height))
            val bounds = anchor?.translate(-overlayOffset)
            val right = bounds?.right?.roundToInt() ?: (width - margin)
            val x = (right - panel.width).coerceIn(margin, (width - margin - panel.width).coerceAtLeast(margin))
            val lowest = (bottom - panel.height).coerceAtLeast(top)
            val hangsDown = bounds != null && bounds.center.y < height / 2f
            val y = if (hangsDown) bounds.top.roundToInt().coerceIn(top, lowest) else lowest
            layout(width, height) {
                scrim.place(0, 0)
                val growth: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {
                    val p = progress.value
                    alpha = if (backdropReady) (p * 2.5f).coerceIn(0f, 1f) else 0f
                    transformOrigin = TransformOrigin(1f, if (hangsDown) 0f else 1f)
                    val scale = lerp(0.3f, 1f, p)
                    scaleX = scale
                    scaleY = scale
                }
                plate.placeWithLayer(x, y, layerBlock = growth)
                panel.placeWithLayer(x, y) {
                    growth()
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                }
            }
        }
    } }
}

fun Modifier.anchorFor(onBounds: (Rect) -> Unit): Modifier = onGloballyPositioned { c ->
    val pos = c.positionInWindow()
    onBounds(Rect(pos, androidx.compose.ui.geometry.Size(c.size.width.toFloat(), c.size.height.toFloat())))
}

@Composable
fun SongInfoCard(rows: List<Pair<String, String?>>, title: String, artist: String, onDismiss: () -> Unit) {
    InOverlay { com.sound.to.haptics.ui.apple.PlayerStyle {
        BackHandler(onBack = onDismiss)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.width(270.dp).pointerInput(Unit) {}.clip(RoundedCornerShape(14.dp)).background(Color(0xFF0D0D0F))) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Song Info", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W600), color = Color.White, textAlign = TextAlign.Center)
                    Text(title, modifier = Modifier.padding(top = 4.dp), fontSize = 13.sp, lineHeight = 17.sp, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (artist.isNotBlank()) Text(artist, fontSize = 13.sp, lineHeight = 17.sp, color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                rows.forEachIndexed { i, (label, value) ->
                    if (i > 0) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, fontSize = 15.sp, color = Color.White.copy(alpha = 0.6f))
                        Spacer(Modifier.width(12.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            if (value == null) MenuSpinner() else Text(value, fontSize = 15.sp, color = Color.White, textAlign = TextAlign.End)
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                Box(
                    Modifier.fillMaxWidth().height(44.dp).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text("Done", fontSize = 17.sp, fontWeight = FontWeight.W600, color = Color.White) }
            }
        }
    } }
}

@Composable
internal fun MenuSpinner() = com.sound.to.haptics.ui.apple.AppleSpinner(color = MenuInk.secondary, modifier = Modifier.size(16.dp))

@Composable
internal fun AutomixMenuRow(onClose: () -> Unit) {
    if (com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.automix) {
        MenuRow("Automix overview", com.sound.to.haptics.ui.icons.SfIcons.GraphicEq, onClick = {
            onClose()
            com.sound.to.haptics.haptics.automix.MixOverview.open.value = true
        })
    } else {
        MenuRow("Automix", com.sound.to.haptics.ui.icons.SfIcons.GraphicEq, value = "Off", onClick = { com.sound.to.haptics.settings.AppSettings.setAutomix(true) })
    }
}
