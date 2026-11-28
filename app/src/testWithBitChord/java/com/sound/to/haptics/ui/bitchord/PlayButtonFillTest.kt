package com.sound.to.haptics.ui.bitchord

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayButtonFillTest {
    @Test
    fun darkAccentsNeverMakeABlackPlayButton() {
        val orange = Color(0xFFFFC777)
        assertEquals(orange, playButtonFill(orange, Color(0xFF5A3B1C)))
        val sand = Color(0xFFE8D6B0)
        assertEquals(sand, playButtonFill(Color(0xFF111111), sand))
        assertEquals(Color.White, playButtonFill(Color(0xFF000000), Color(0xFF202020)))
    }
}
