package com.sound.to.haptics.ui.bitchord

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsDirectionTest {
    @Test
    fun arabicLyricsReadRightToLeft() {
        assertTrue(readsRightToLeft(listOf("حلوة الأيام", "يا حبيبي")))
        assertTrue(readsRightToLeft(listOf("حلوة الأيام baby", "يا حبيبي")))
        assertTrue(readsRightToLeft(listOf("שלום עולם")))
    }

    @Test
    fun englishLyricsReadLeftToRight() {
        assertFalse(readsRightToLeft(listOf("Hello darkness, my old friend", "I've come to talk with you again")))
        assertFalse(readsRightToLeft(listOf("123 ...", "")))
        assertFalse(readsRightToLeft(emptyList()))
    }
}
