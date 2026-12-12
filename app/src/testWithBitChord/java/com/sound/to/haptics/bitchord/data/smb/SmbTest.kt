package com.sound.to.haptics.bitchord.data.smb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmbTest {
    @Test
    fun normalizesHost() {
        assertEquals("nas.local", SmbConfig.normalizeHost("nas.local"))
        assertEquals("nas.local", SmbConfig.normalizeHost("smb://nas.local/Music"))
        assertEquals("nas", SmbConfig.normalizeHost("\\\\NAS\\Music"))
        assertEquals("192.168.1.10", SmbConfig.normalizeHost("192.168.1.10:445"))
        assertEquals("", SmbConfig.normalizeHost("  "))
    }

    @Test
    fun splitsHostPort() {
        assertEquals("nas.local" to 445, SmbConfig.splitHostPort("nas.local"))
        assertEquals("nas.local" to 4445, SmbConfig.splitHostPort("nas.local:4445"))
        assertEquals("h" to 1445, SmbConfig.splitHostPort("smb://h:1445/x"))
        assertEquals("::1" to 1445, SmbConfig.splitHostPort("[::1]:1445"))
        assertEquals("::1" to 445, SmbConfig.splitHostPort("[::1]"))
        assertEquals("nas" to 445, SmbConfig.splitHostPort("nas:99999"))
        assertEquals("nas" to 445, SmbConfig.splitHostPort("nas:abc"))
    }

    @Test
    fun detectsConfiguration() {
        assertTrue(SmbConfig.isConfigured("nas.local", "Music"))
        assertFalse(SmbConfig.isConfigured("", "Music"))
        assertFalse(SmbConfig.isConfigured("nas.local", ""))
        assertFalse(SmbConfig.isConfigured("  ", "  "))
    }

    @Test
    fun detectsMediaFiles() {
        assertTrue(SmbConfig.isAudioFile("song.flac"))
        assertTrue(SmbConfig.isAudioFile("Song.MP3"))
        assertFalse(SmbConfig.isAudioFile("cover.jpg"))
    }

    @Test
    fun buildsStableIdsAndUrls() {
        val song = SmbConfig.songFor("NAS.local", "Music", "Artist/Album/Artist - Title.flac", "Album")
        assertEquals("smb:nas.local/Music/Artist/Album/Artist - Title.flac", song.videoId)
        assertEquals("smb://nas.local/Music/Artist/Album/Artist - Title.flac", song.localUri)
        assertEquals("Title", song.title)
        assertEquals("Artist", song.artist)
        assertEquals("Album", song.albumName)
        assertTrue(SmbConfig.isSmbId(song.videoId))
        assertFalse(SmbConfig.isSmbId("abc123"))
    }

    @Test
    fun blankCredentialsLogInAsGuestNotAnonymous() {
        val guest = SmbClient.authFor("", "")
        assertTrue(guest.isGuest)
        assertFalse(guest.isAnonymous)
        assertTrue(SmbClient.authFor("  ", "").isGuest)
    }

    @Test
    fun credentialsLogInAsThemselves() {
        val user = SmbClient.authFor("rairulyle", "secret")
        assertEquals("rairulyle", user.username)
        assertEquals("secret", String(user.password))
        assertEquals("", user.domain)
        assertFalse(user.isGuest)
        assertFalse(user.isAnonymous)
    }

    @Test
    fun relativePath_stripsHostAndShare() {
        assertEquals(
            "Album/song.mp3",
            SmbConfig.relativePath("smb://nas/Music/Album/song.mp3", "Music"),
        )
        assertNull(SmbConfig.relativePath("smb://nas/Other/song.mp3", "Music"))
        assertNull(SmbConfig.relativePath("smb://nas/Music", "Music"))
        assertNull(SmbConfig.relativePath("not a url", "Music"))
    }

    @Test
    fun idsLeadBackToThePathInsideTheShare() {
        val song = SmbConfig.songFor("nas.local", "Music", "Album/Artist - Title.flac")
        assertEquals("Album/Artist - Title.flac", SmbConfig.pathOf(song.videoId, "Music"))
        assertNull(SmbConfig.pathOf(song.videoId, "Other"))
        assertNull(SmbConfig.pathOf("dQw4w9WgXcQ", "Music"))
    }

    @Test
    fun aShareKeepsItsFolderInSmbForm() {
        val share = SmbShare(host = "nas", share = "Music", basePath = "\\media\\music\\")
        assertEquals("media/music", share.folder)
        assertEquals("media\\music", SmbClient.smbPath(share.folder))
        assertTrue(share.configured)
        assertFalse(SmbShare(host = "nas").configured)
    }
}
