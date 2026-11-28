package com.sound.to.haptics.bitchord.data.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionArtworkTest {
    @Test
    fun youtubeTitlesAreCleanedBeforeSearching() {
        assertEquals("Tamally Maak", cleanTrackText("Tamally Maak (Official Video) [4K]"))
        assertEquals("Song", cleanTrackText("Song | Live at Wembley"))
    }

    @Test
    fun artistCreditsSplitIntoNormalizedNames() {
        assertEquals(listOf("drake", "rihanna"), splitArtists("Drake feat. Rihanna"))
        assertEquals(listOf("a", "b", "c"), splitArtists("A, B & C"))
        assertEquals("beyonce s song", "Beyonce's Song (Remix)".normalizeForMatch())
    }

    @Test
    fun matchRejectsTheWrongArtistOrTitle() {
        val clip = MotionArtwork("u", title = "Blinding Lights", artist = "The Weeknd")
        assertTrue(clip.matches("Blinding Lights", "The Weeknd"))
        assertFalse(clip.matches("Blinding Lights", "Someone Else"))
        assertFalse(clip.matches("Save Your Tears", "The Weeknd"))
        assertTrue(MotionArtwork("u").matches("Anything", "Anyone"))
    }

    @Test
    fun tidalVideoCoverIdBecomesAnMp4Url() {
        assertEquals("https://resources.tidal.com/videos/a/b/c/d/e/1280x1280.mp4", TidalMotion.coverUrl("a-b-c-d-e"))
        assertNull(TidalMotion.coverUrl("bad-id"))
    }
}
