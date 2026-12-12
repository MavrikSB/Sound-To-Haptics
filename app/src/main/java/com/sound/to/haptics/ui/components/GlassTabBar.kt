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

@Composable
fun GlassTabBar(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    ExpandedTabBar(tabs, selectedIndex, onSelect, backdrop, modifier)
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
        modifier = modifier
            .fillMaxWidth()
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .padding(horizontal = GLASS_TAB_BAR_GUTTER, vertical = GLASS_TAB_BAR_LIFT),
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
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .padding(horizontal = GLASS_TAB_BAR_GUTTER, vertical = GLASS_TAB_BAR_LIFT)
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
