package com.sound.to.haptics.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.layerBackdrop
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sound.to.haptics.BuildConfig
import com.sound.to.haptics.MainViewModel
import com.sound.to.haptics.debug.DebugToolsScreen
import com.sound.to.haptics.debug.DebugToolsViewModel
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.icons.BitChordLogo
import com.sound.to.haptics.ui.motion.reducedMotionTransition
import com.sound.to.haptics.ui.motion.sharedAxisXTransition
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class BottomTab(val label: String, val debugOnly: Boolean = false)

private val bottomTabs = buildList {
    add(BottomTab("Offline"))
    add(BottomTab("BitChord"))
    add(BottomTab("Settings"))
    if (BuildConfig.DEBUG) add(BottomTab("Debug", debugOnly = true))
}
private const val OFFLINE_TAB_INDEX = 0
private const val BITCHORD_TAB_INDEX = 1
private const val SETTINGS_TAB_INDEX = 2

@Composable
fun RootScreen() {
    var selectedTab by rememberSaveable("navigation_functional_v3") { mutableIntStateOf(OFFLINE_TAB_INDEX) }
    val tabStack = remember { mutableStateListOf(selectedTab) }
    var navForward by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val backProgress = remember { Animatable(0f) }

    LaunchedEffect(bottomTabs.size) {
        if (selectedTab !in bottomTabs.indices) {
            selectedTab = OFFLINE_TAB_INDEX
            tabStack.clear()
            tabStack.add(OFFLINE_TAB_INDEX)
        }
    }

    val offlineViewModel: MainViewModel = viewModel()
    var debugOpened by rememberSaveable { mutableStateOf(false) }
    val onDebugTab = bottomTabs.getOrNull(selectedTab)?.debugOnly == true
    LaunchedEffect(onDebugTab) { if (onDebugTab) debugOpened = true }
    val debugViewModel: DebugToolsViewModel? = if (debugOpened || onDebugTab) viewModel() else null
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val offlineState by offlineViewModel.uiState.collectAsState()
    val appSettings by AppSettings.state.collectAsState()
    var interactionToken by remember { mutableIntStateOf(0) }

    fun stopLeavingTab(leaving: Int) {
        if (leaving == OFFLINE_TAB_INDEX) offlineViewModel.stopPlayback()
    }

    fun navigateTo(index: Int) {
        if (index == selectedTab) return
        navForward = index > selectedTab
        stopLeavingTab(selectedTab)
        tabStack.add(index)
        selectedTab = index
        interactionToken++
    }

    val canGoBack = tabStack.size > 1
    PredictiveBackHandler(enabled = canGoBack) { progress ->
        scope.launch {
            try {
                progress.collect { event -> backProgress.snapTo(event.progress) }
                if (tabStack.size > 1) {
                    val leaving = tabStack.removeAt(tabStack.lastIndex)
                    navForward = false
                    stopLeavingTab(leaving)
                    selectedTab = tabStack.last()
                }
            } finally {
                withContext(NonCancellable) { backProgress.snapTo(0f) }
            }
        }
    }

    val backScale = 1f - backProgress.value * 0.05f
    val backTranslation = backProgress.value * 48f

    CompositionLocalProvider(LocalAmbientInteraction provides { interactionToken++ }) {
        val ambientInteraction = LocalAmbientInteraction.current
        Box(
            Modifier
                .fillMaxSize()

                .background(MaterialTheme.colorScheme.background)
        ) {
            val barSpace = com.sound.to.haptics.ui.components.glassTabBarSpace()
            val hideBar = com.sound.to.haptics.ui.components.AppChrome.playerExpanded
            val rootBackdrop = com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop()
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize().layerBackdrop(rootBackdrop).graphicsLayer {
                        scaleX = backScale
                        scaleY = backScale
                        translationX = backTranslation
                    },
                ) {
                    Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.background))
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            if (appSettings.reduceMotion) reducedMotionTransition()
                            else sharedAxisXTransition(forward = navForward)
                        },
                        label = "TabTransition",
                    ) { tab ->
                      androidx.compose.runtime.CompositionLocalProvider(
                        com.sound.to.haptics.ui.components.LocalBottomChromeInset provides if (hideBar) 0.dp else barSpace,
                      ) {
                        when (tab) {
                            OFFLINE_TAB_INDEX -> HapticStudioScreen(offlineViewModel)
                            BITCHORD_TAB_INDEX -> BitChordUnavailablePlaceholder()
                            SETTINGS_TAB_INDEX -> SettingsScreen(
                                onClearHapticCache = { com.sound.to.haptics.haptics.TrackHapticCache(appContext).clearAll() },
                                onClearLibrary = offlineViewModel::clearLibrary,
                            )
                            else -> debugViewModel?.let { DebugToolsScreen(it) }
                        }
                      }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = !hideBar,
                    enter = androidx.compose.animation.slideInVertically { it } + fadeIn(),
                    exit = androidx.compose.animation.slideOutVertically { it } + fadeOut(),
                    modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
                ) {
                    com.sound.to.haptics.ui.components.GlassTabBar(
                        tabs = bottomTabs.mapIndexed { index, tab ->
                            com.sound.to.haptics.ui.components.GlassTab(tab.label) { tint, _ ->
                                when {
                                    tab.debugOnly -> Icon(Icons.Rounded.BugReport, contentDescription = tab.label, tint = tint)
                                    index == BITCHORD_TAB_INDEX -> BitChordLogo(modifier = Modifier.size(24.dp), tint = tint)
                                    index == SETTINGS_TAB_INDEX -> Icon(Icons.Rounded.Settings, contentDescription = tab.label, tint = tint)
                                    else -> Icon(Icons.Rounded.GraphicEq, contentDescription = tab.label, tint = tint)
                                }
                            }
                        },
                        selectedIndex = selectedTab,
                        onSelect = { index -> ambientInteraction(); navigateTo(index) },
                        backdrop = rootBackdrop,
                    )
                }
                androidx.compose.runtime.CompositionLocalProvider(com.sound.to.haptics.ui.liquid.LocalAppBackdrop provides rootBackdrop) {
                    com.sound.to.haptics.ui.apple.GlassOverlayHost()
                }
            }

            if (BuildConfig.DEBUG && debugViewModel != null) {
                val wireframe by debugViewModel.wireframeBounds.collectAsState()
                val grid by debugViewModel.alignmentGrid.collectAsState()
                val margins by debugViewModel.marginPaddingOverlay.collectAsState()
                DebugOverlay(wireframeBounds = wireframe, alignmentGrid = grid, marginPaddingOverlay = margins)
            }
        }
    }
}

@Composable
private fun BitChordUnavailablePlaceholder() {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Box(Modifier.clip(com.sound.to.haptics.ui.apple.GroupShape).background(cs.surfaceVariant)) {
            androidx.compose.foundation.layout.Column(Modifier.padding(32.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                BitChordLogo(modifier = Modifier.size(42.dp), tint = com.sound.to.haptics.ui.theme.GlassAccentRed)
                Text("BitChord mode", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface, modifier = Modifier.padding(top = 16.dp))
                Text("Still Work In Progress!", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}
