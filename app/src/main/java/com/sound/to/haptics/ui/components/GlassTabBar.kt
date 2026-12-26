package com.sound.to.haptics.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.togetherWith
import com.sound.to.haptics.ui.liquid.backdrop.Backdrop
import com.sound.to.haptics.ui.liquid.backdrop.drawBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.effects.blur
import com.sound.to.haptics.ui.liquid.backdrop.effects.colorControls
import com.sound.to.haptics.ui.liquid.backdrop.effects.lens
import com.sound.to.haptics.ui.liquid.backdrop.effects.vibrancy
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.size
import com.sound.to.haptics.ui.liquid.components.LiquidBottomTab
import com.sound.to.haptics.ui.liquid.components.LiquidBottomTabs
import com.sound.to.haptics.ui.theme.GlassAccentRed

val GLASS_TAB_BAR_HEIGHT = 64.dp
val GLASS_TAB_BAR_GUTTER = 20.dp
val GLASS_TAB_BAR_LIFT = 6.dp

@Composable
fun glassTabBarSpace(): Dp =
    GLASS_TAB_BAR_HEIGHT + GLASS_TAB_BAR_LIFT * 2 + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

class GlassTab(
    val label: String,
    val icon: @Composable (tint: Color, selected: Boolean) -> Unit,
)

val GLASS_TAB_INLINE_SIZE = 48.dp
val GLASS_TAB_INLINE_GUTTER = 28.dp
val GLASS_TAB_INLINE_SPACING = 14.dp
val GLASS_TAB_INLINE_LIFT = (GLASS_TAB_BAR_HEIGHT - GLASS_TAB_INLINE_SIZE) / 2

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun GlassTabBar(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.reduceMotion
    androidx.compose.animation.SharedTransitionLayout(
        modifier
            .fillMaxWidth()
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .padding(horizontal = GLASS_TAB_BAR_GUTTER, vertical = GLASS_TAB_BAR_LIFT),
    ) {
        androidx.compose.animation.AnimatedContent(
            targetState = AppChrome.navInline,
            transitionSpec = {
                if (reduceMotion) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                else androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut()
            },
            contentAlignment = Alignment.BottomStart,
            label = "tabBarInline",
        ) { inline ->
            val shared = Modifier.sharedElement(rememberSharedContentState("tabGroup"), this@AnimatedContent)
            if (inline) {
                InlineTab(tabs.getOrNull(selectedIndex), backdrop, shared) { AppChrome.navInline = false }
            } else {
                ExpandedTabBar(tabs, selectedIndex, onSelect, backdrop, shared)
            }
        }
    }
}

@Composable
private fun InlineTab(tab: GlassTab?, backdrop: Backdrop, modifier: Modifier, onClick: () -> Unit) {
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val liquid = com.sound.to.haptics.ui.theme.LocalLiquidGlass.current
    val surface = if (liquid) {
        val tintLevel = com.sound.to.haptics.ui.glassTintLevel()
        val frost = com.sound.to.haptics.ui.glassFrost(tintLevel)
        val container = com.sound.to.haptics.ui.glassFrostOver(
            (if (light) Color(0xFFFAFAFA) else Color(0xFF121212)).copy(alpha = tintLevel.coerceIn(0f, 0.4f)),
            tintLevel,
            light,
        )
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { com.kyant.shapes.Capsule() },
            effects = {
                vibrancy()
                if (frost > 0f) colorControls(saturation = 1f - 0.55f * frost)
                blur(8f.dp.toPx() + 14f.dp.toPx() * frost)
                lens(12f.dp.toPx(), 12f.dp.toPx())
            },
            onDrawSurface = { drawRect(container) },
        )
    } else {
        Modifier
            .shadow(12.dp, CircleShape)
            .clip(CircleShape)
            .background(if (light) Color(0xFFF9F9F9) else Color(0xFF1C1C1E))
            .border(0.5.dp, if (light) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.1f), CircleShape)
    }
    Box(
        Modifier
            .padding(start = GLASS_TAB_INLINE_GUTTER - GLASS_TAB_BAR_GUTTER, top = GLASS_TAB_INLINE_LIFT, bottom = GLASS_TAB_INLINE_LIFT)
            .then(modifier)
            .size(GLASS_TAB_INLINE_SIZE)
            .then(surface)
            .clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        tab?.icon?.invoke(GlassAccentRed, true)
    }
}

@Composable
private fun ExpandedTabBar(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier,
) {
    if (!com.sound.to.haptics.ui.theme.LocalLiquidGlass.current) {
        StandardTabBar(tabs, selectedIndex, onSelect, modifier)
        return
    }
    val selected by rememberUpdatedState(selectedIndex)
    val select by rememberUpdatedState(onSelect)
    val selectedLambda = remember { { selected } }
    val content = MaterialTheme.colorScheme.onBackground
    LiquidBottomTabs(
        selectedTabIndex = selectedLambda,
        onTabSelected = { select(it) },
        backdrop = backdrop,
        tabsCount = tabs.size,
        accent = GlassAccentRed,
        modifier = modifier.fillMaxWidth(),
    ) {
        tabs.forEachIndexed { index, tab ->
            LiquidBottomTab(onClick = { select(index) }) {
                tab.icon(content, index == selectedIndex)
                Text(
                    tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StandardTabBar(tabs: List<GlassTab>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val container = if (light) Color(0xFFF9F9F9) else Color(0xFF1C1C1E)
    val hairline = if (light) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.1f)
    val content = MaterialTheme.colorScheme.onBackground
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(GLASS_TAB_BAR_HEIGHT)
            .shadow(12.dp, CircleShape)
            .clip(CircleShape)
            .background(container)
            .border(0.5.dp, hairline, CircleShape)
            .padding(4.dp),
    ) {
        val tabWidth = maxWidth / tabs.size
        val pillX by animateDpAsState(
            tabWidth * selectedIndex,
            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            label = "tabPill",
        )
        Box(
            Modifier
                .offset(x = pillX)
                .width(tabWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(GlassAccentRed.copy(alpha = if (light) 0.12f else 0.18f)),
        )
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val tint by animateColorAsState(if (selected) GlassAccentRed else content, label = "tabTint")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    tab.icon(tint, selected)
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
