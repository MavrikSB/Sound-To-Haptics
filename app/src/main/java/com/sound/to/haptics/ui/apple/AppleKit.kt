package com.sound.to.haptics.ui.apple

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.emptyBackdrop
import com.sound.to.haptics.ui.liquid.components.LiquidSlider
import com.sound.to.haptics.ui.liquid.components.LiquidToggle
import com.sound.to.haptics.ui.pressScale
import com.sound.to.haptics.ui.theme.GlassAccentRed
import com.sound.to.haptics.ui.theme.LocalLiquidGlass
import com.sound.to.haptics.ui.theme.glassRim
import java.util.Locale

val GroupShape = RoundedCornerShape(14.dp)
val GROUP_INSET = 16.dp
val ROW_INSET = 16.dp
val ROW_ICON = 22.dp
val ROW_ICON_GAP = 14.dp
val TEXT_INSET = ROW_INSET + ROW_ICON + ROW_ICON_GAP

@Composable
fun AppleLargeTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 12.dp).padding(start = 20.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            trailing()
        }
        Text(
            title,
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp),
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
fun AppleGroup(
    header: String? = null,
    footer: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (header != null) {
            Text(
                header.uppercase(Locale.ROOT),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, letterSpacing = 0.4.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = GROUP_INSET + 4.dp, end = GROUP_INSET, top = 26.dp, bottom = 8.dp),
            )
        } else {
            Spacer(Modifier.height(26.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = GROUP_INSET)
                .clip(GroupShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .then(if (LocalLiquidGlass.current) Modifier.glassRim(GroupShape, strength = 0.5f) else Modifier),
            content = content,
        )
        if (footer != null) {
            Text(
                footer,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = GROUP_INSET + 4.dp, end = GROUP_INSET + 4.dp, top = 8.dp),
            )
        }
    }
}

@Composable
fun AppleDivider(inset: Dp = TEXT_INSET) {
    Box(
        Modifier
            .padding(start = inset)
            .fillMaxWidth()
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.outline),
    )
}

@Composable
fun AppleRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    value: String? = null,
    destructive: Boolean = false,
    accent: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val titleColor = when {
        destructive -> MaterialTheme.colorScheme.error
        accent -> GlassAccentRed
        else -> MaterialTheme.colorScheme.onBackground
    }
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = 52.dp)
            .padding(horizontal = ROW_INSET, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (destructive) titleColor else MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(ROW_ICON))
            Spacer(Modifier.width(ROW_ICON_GAP))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4)
            }
        }
        Spacer(Modifier.width(12.dp))
        when {
            trailing != null -> trailing()
            onClick != null && !destructive && !accent -> {
                if (value != null) {
                    Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Spacer(Modifier.width(4.dp))
                }
                AppleChevron()
            }
            value != null -> Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
fun AppleChevron() {
    Icon(
        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(22.dp),
    )
}

@Composable
fun AppleSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    if (!LocalLiquidGlass.current) {
        StandardSwitch(checked, onToggle = { onCheckedChange(!checked) }, enabled = enabled, modifier = modifier)
        return
    }
    val backdrop = remember { emptyBackdrop() }
    val checkedState = rememberUpdatedState(checked)
    val onChange = rememberUpdatedState(onCheckedChange)
    val enabledState = rememberUpdatedState(enabled)
    val selected = remember { { checkedState.value } }
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = enabled) {},
    ) {
        LiquidToggle(
            selected = selected,
            onSelect = { if (enabledState.value) onChange.value(it) },
            backdrop = backdrop,
        )
    }
}

@Composable
fun AppleToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    AppleRow(
        title = title,
        icon = icon,
        subtitle = subtitle,
        enabled = enabled,
        onClick = { onCheckedChange(!checked) },
        trailing = { AppleSwitch(checked, onCheckedChange, enabled = enabled) },
    )
}

@Composable
fun AppleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    accent: Color = GlassAccentRed,
) {
    if (!LocalLiquidGlass.current) {
        StandardSlider(value, onValueChange, valueRange, accent, modifier)
        return
    }
    val backdrop = remember { emptyBackdrop() }
    val valueState = rememberUpdatedState(value)
    val onChange = rememberUpdatedState(onValueChange)
    LiquidSlider(
        value = { valueState.value },
        onValueChange = { onChange.value(it) },
        valueRange = valueRange,
        visibilityThreshold = 0.001f,
        backdrop = backdrop,
        modifier = modifier.padding(horizontal = 10.dp),
        accent = accent,
    )
}

@Composable
fun SettingsSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    if (LocalLiquidGlass.current) {
        AppleSlider(value, onValueChange, modifier, valueRange)
        return
    }
    val context = LocalContext.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val scheme = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> MaterialTheme.colorScheme
        dark -> dynamicDarkColorScheme(context)
        else -> dynamicLightColorScheme(context)
    }
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        valueRange = valueRange,
        colors = SliderDefaults.colors(
            thumbColor = scheme.primary,
            activeTrackColor = scheme.primary,
            inactiveTrackColor = scheme.secondaryContainer,
        ),
    )
}

@Composable
fun AppleSliderRow(
    title: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    icon: ImageVector? = null,
    subtitle: String? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = ROW_INSET, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(ROW_ICON))
                Spacer(Modifier.width(ROW_ICON_GAP))
            }
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = if (icon != null) ROW_ICON + ROW_ICON_GAP else 0.dp, top = 2.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        SettingsSlider(value, onValueChange, Modifier.padding(start = if (icon != null) ROW_ICON + ROW_ICON_GAP else 0.dp), valueRange)
    }
}

@Composable
fun AppleSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val track = if (dark) Color(0xFF767680).copy(alpha = 0.24f) else Color(0xFF767680).copy(alpha = 0.12f)
    val thumb = if (dark) Color(0xFF636366) else Color.White
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(track)
            .padding(2.dp),
    ) {
        val segment = maxWidth / options.size.coerceAtLeast(1)
        val x by animateDpAsState(
            segment * selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
            spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
            label = "segment",
        )
        Box(
            Modifier
                .offset(x = x)
                .width(segment)
                .fillMaxHeight()
                .clip(RoundedCornerShape(7.dp))
                .background(thumb),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    Modifier
                        .width(segment)
                        .fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun AppleSegmentedRow(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    caption: String? = null,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = ROW_INSET, vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))
        AppleSegmented(options, selectedIndex, onSelect)
        if (caption != null) {
            Spacer(Modifier.height(8.dp))
            Text(caption, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ApplePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = true,
    enabled: Boolean = true,
    height: Dp = 50.dp,
) {
    if (LocalLiquidGlass.current && com.sound.to.haptics.ui.liquid.isLiquidGlassSupported()) {
        com.sound.to.haptics.ui.liquid.components.LiquidButton(
            onClick = { if (enabled) onClick() },
            backdrop = com.sound.to.haptics.ui.liquid.LocalAppBackdrop.current,
            tint = if (filled) GlassAccentRed else Color.Unspecified,
            surfaceColor = if (filled) Color.Unspecified else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
            modifier = modifier.height(height).alpha(if (enabled) 1f else 0.4f),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (filled) Color.White else GlassAccentRed, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = if (filled) Color.White else GlassAccentRed, maxLines = 1)
        }
        return
    }
    val interaction = remember { MutableInteractionSource() }
    val container = GlassAccentRed.copy(alpha = if (filled) 0.22f else 0.14f)
    val content = GlassAccentRed
    Row(
        modifier
            .height(height)
            .pressScale(interaction, pressedScale = 0.96f)
            .clip(CircleShape)
            .background(container)
            .then(if (LocalLiquidGlass.current && !filled) Modifier.glassRim(CircleShape, 0.6f) else Modifier)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = content, maxLines = 1)
    }
}

@Composable
fun accentText(selected: Boolean): Color =
    animateColorAsState(if (selected) GlassAccentRed else MaterialTheme.colorScheme.onBackground, label = "accentText").value

@Composable
fun AppleSpinner(color: Color, modifier: Modifier = Modifier) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "spinner")
    val step by transition.animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(800, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "spinnerStep",
    )
    androidx.compose.foundation.Canvas(modifier) {
        val lead = step.toInt() % 8
        val r = size.minDimension / 2f
        val w = r * 0.22f
        for (i in 0 until 8) {
            val age = (lead - i + 8) % 8
            val angle = Math.toRadians(i * 45.0 - 90.0)
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            drawLine(
                color = color.copy(alpha = (1f - age / 8f).coerceAtLeast(0.18f)),
                start = center + androidx.compose.ui.geometry.Offset(cos * r * 0.45f, sin * r * 0.45f),
                end = center + androidx.compose.ui.geometry.Offset(cos * (r - w / 2), sin * (r - w / 2)),
                strokeWidth = w,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
        }
    }
}

@Composable
fun AppleProgressRing(progress: Float, color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = size.minDimension * 0.11f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(color.copy(alpha = 0.18f), style = stroke, radius = size.minDimension / 2f - stroke.width / 2)
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(stroke.width / 2, stroke.width / 2),
            size = androidx.compose.ui.geometry.Size(size.width - stroke.width, size.height - stroke.width),
            style = stroke,
        )
    }
}

@Composable
fun AppleCheckRow(title: String, selected: Boolean, onClick: () -> Unit, subtitle: String? = null, enabled: Boolean = true) {
    AppleRow(
        title = title,
        subtitle = subtitle,
        enabled = enabled,
        onClick = onClick,
        trailing = {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = GlassAccentRed,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Spacer(Modifier.size(22.dp))
            }
        },
    )
}

@Composable
fun ApplePageHeader(title: String, backLabel: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Row(
            Modifier
                .padding(start = 6.dp, top = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onBack)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                tint = GlassAccentRed,
                modifier = Modifier.size(28.dp),
            )
            Text(backLabel, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp), color = GlassAccentRed)
        }
        Text(
            title,
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 6.dp),
        )
    }
}
