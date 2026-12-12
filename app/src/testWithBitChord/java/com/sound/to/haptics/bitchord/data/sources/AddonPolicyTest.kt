package com.sound.to.haptics.bitchord.data.sources

import com.sound.to.haptics.bitchord.data.sources.addon.AddonManifest
import com.sound.to.haptics.bitchord.data.sources.addon.AddonQualityOption
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddonPolicyTest {
    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private fun manifest(extra: String) =
        json.decodeFromString(AddonManifest.serializer(), """{"id":"x","name":"X","resources":["search","stream"]$extra}""")

    @Test
    fun `missing keys default to downloads allowed and no output check`() {
        val m = manifest("")
        assertTrue(m.downloadsAllowed)
        assertFalse(m.requiresLosslessOutput)
    }

    @Test
    fun `numbers booleans and strings are all read`() {
        for (off in listOf("0", "false", "\"0\"", "\"false\"")) {
            assertFalse(off, manifest(""","allowDownloads":$off""").downloadsAllowed)
        }
        for (on in listOf("1", "true", "\"1\"", "\"true\"")) {
            assertTrue(on, manifest(""","checkValidLossless":$on""").requiresLosslessOutput)
        }
    }

    @Test
    fun `an unreadable value falls back to the default rather than flipping`() {
        val m = manifest(""","allowDownloads":"sometimes","checkValidLossless":null""")
        assertTrue(m.downloadsAllowed)
        assertFalse(m.requiresLosslessOutput)
    }

    @Test
    fun `quality options carry their labels and fall back to the value`() {
        val m = manifest(
            ""","settings":[{"key":"atmos","options":[{"value":"stereo"},{"value":"auto"}]},
                {"key":"quality","options":[{"value":"max","label":"MAX"},{"value":"hires"},{"value":320,"label":{"odd":1}}]}]""",
        )
        assertEquals(
            listOf(AddonQualityOption("max", "MAX"), AddonQualityOption("hires", "hires"), AddonQualityOption("320", "320")),
            m.qualityOptions,
        )
    }

    @Test
    fun `a quality setting with nothing to choose between offers no options`() {
        assertEquals(emptyList<AddonQualityOption>(), manifest("").qualityOptions)
        assertEquals(
            emptyList<AddonQualityOption>(),
            manifest(""","settings":[{"key":"quality","options":[{"value":"max"},{"value":"max"},{"label":"no value"}]}]""").qualityOptions,
        )
    }

    @Test
    fun `a source stored before quality options existed still reads`() {
        val stored = json.decodeFromString(SourceConfig.serializer(), """{"id":"a","kind":"ADDON","baseUrl":"https://x"}""")
        assertEquals(emptyList<AddonQualityOption>(), stored.qualityOptions)
        assertNull(stored.pickedQuality)
    }

    @Test
    fun `an addon that needs the official app or a lossless output is unusable here`() {
        assertTrue(SourceConfig(kind = SourceKind.ADDON, baseUrl = "https://x").usable)
        assertFalse(SourceConfig(kind = SourceKind.ADDON, baseUrl = "https://x", bitchordAuth = true).usable)
        assertFalse(SourceConfig(kind = SourceKind.ADDON, baseUrl = "https://x", checkValidLossless = true).usable)
        assertTrue(manifest(""","bitchordAuth":true""").requiresBitChordAuth)
    }
}
