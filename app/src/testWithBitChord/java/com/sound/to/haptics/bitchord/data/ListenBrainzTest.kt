package com.sound.to.haptics.bitchord.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListenBrainzTest {
    @Test
    fun scrobblesAfterHalfTheSongOrFourMinutes() {
        assertFalse(ListenBrainz.shouldScrobble(89_000, 180_000))
        assertTrue(ListenBrainz.shouldScrobble(90_000, 180_000))
        assertTrue(ListenBrainz.shouldScrobble(240_000, 600_000))
        assertFalse(ListenBrainz.shouldScrobble(239_000, 600_000))
        assertFalse(ListenBrainz.shouldScrobble(29_000, 29_000))
    }

    @Test
    fun timingSettingsAndPrimaryArtistAreRespected() {
        assertFalse(ListenBrainz.shouldScrobble(50_000, 100_000, minSeconds = 120))
        assertTrue(ListenBrainz.shouldScrobble(25_000, 100_000, delayPercent = 25))
        assertTrue(ListenBrainz.shouldScrobble(60_000, 600_000, maxDelaySeconds = 60))
        org.junit.Assert.assertEquals("Drake", ListenBrainz.primaryArtist("Drake feat. Rihanna"))
        org.junit.Assert.assertEquals("Amr Diab", ListenBrainz.primaryArtist("Amr Diab"))
    }
}
