package com.sound.to.haptics.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    @Test
    fun releaseTagsCompareByNumber() {
        assertTrue(AppUpdater.isNewer("Stable-V3.1", "3.0"))
        assertTrue(AppUpdater.isNewer("Stable-V3.10", "3.9"))
        assertFalse(AppUpdater.isNewer("Stable-V3", "3.0"))
        assertFalse(AppUpdater.isNewer("Stable-V2.1", "3.0"))
    }

    @Test
    fun releaseNotesBecomeShortBullets() {
        assertEquals("• New: glass tint\n• Fixed bug crash",AppUpdater.releaseNotes("## New: glass tint\r\n\r\n- Fixed **`bug`** crash"))
        assertEquals("• a\n• b\n…", AppUpdater.releaseNotes("a\nb\nc", maxLines = 2))
        assertEquals("", AppUpdater.releaseNotes("  \n"))
    }

    @Test
    fun prefersTheApkForThisFlavor() {
        assertEquals("app-withBitChord-release.apk", AppUpdater.pickApk(listOf("notes.txt", "app-offlineOnly-release.apk", "app-withBitChord-release.apk"), "withBitChord"))
        assertEquals("app-release.apk", AppUpdater.pickApk(listOf("app-release.apk"), "withBitChord"))
        assertEquals(null, AppUpdater.pickApk(listOf("notes.txt"), "withBitChord"))
    }
}
