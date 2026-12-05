package com.music.bitchord.data.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MusicTypesTest {

    @Test
    fun `Portuguese labels fold onto the English ones`() {
        assertEquals("song", musicTypeWord("Música"))
        assertEquals("album", musicTypeWord("Álbum"))
        assertEquals("video", musicTypeWord("Vídeo"))
        assertEquals("artist", musicTypeWord("Artista"))
        assertEquals("episode", musicTypeWord("Episódio"))
        assertEquals("playlist", musicTypeWord("Playlist"))
    }

    @Test
    fun `English labels keep working`() {
        assertEquals("song", musicTypeWord("Song"))
        assertEquals("album", musicTypeWord("Album"))
        assertEquals("video", musicTypeWord("Video"))
        assertEquals("single", musicTypeWord("Single"))
        assertEquals("ep", musicTypeWord("EP"))
        assertTrue(isMusicTypeWord("Episode"))
    }

    @Test
    fun `accented and plain spellings agree`() {
        assertEquals(musicTypeWord("Album"), musicTypeWord("Álbum"))
        assertEquals(musicTypeWord("Video"), musicTypeWord("Vídeo"))
    }

    @Test
    fun `names are not type words`() {
        assertNull(musicTypeWord("Presley Regier"))
        assertNull(musicTypeWord("21 Savage"))
        assertFalse(isMusicTypeWord("Mirror Mirror"))
    }

    @Test
    fun `release words cover the Portuguese album label`() {
        assertTrue(isReleaseTypeWord("Album"))
        assertTrue(isReleaseTypeWord("Álbum"))
        assertTrue(isReleaseTypeWord("Single"))
        assertFalse(isReleaseTypeWord("Playlist"))
        assertFalse(isReleaseTypeWord("Música"))
    }
}
