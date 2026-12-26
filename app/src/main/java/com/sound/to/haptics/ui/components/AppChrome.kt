package com.sound.to.haptics.ui.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AppChrome {
    var playerExpanded by mutableStateOf(false)
    var navInline by mutableStateOf(false)
}

val LocalBottomChromeInset = compositionLocalOf<Dp> { 0.dp }
