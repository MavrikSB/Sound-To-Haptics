package com.sound.to.haptics.bitchord.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtistSignaturesTest {
    @Test
    fun baseUrlMustBeHttp() {
        assertNull(ArtistSignatureRepository.effectiveBaseUrl(true, "ftp://x"))
        assertEquals("https://sig.example", ArtistSignatureRepository.effectiveBaseUrl(true, " https://sig.example/ "))
        assertNull(ArtistSignatureRepository.effectiveBaseUrl(false, "https://sig.example"))
    }
}
