package com.sound.to.haptics.bitchord

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistFromSubtitleTest {
    @Test fun dropsTheKindAndCounts() {
        assertEquals("Amr Diab", artistFromSubtitle("Song • Amr Diab"))
        assertEquals("Amr Diab", artistFromSubtitle("Song • Amr Diab • 3.2M plays"))
        assertEquals("WXRTNAX, DJ HuTao", artistFromSubtitle("WXRTNAX, DJ HuTao"))
        assertEquals("Elektronomia", artistFromSubtitle("Video • Elektronomia • 3:40"))
    }
}
