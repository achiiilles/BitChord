package com.music.bitchord

import com.music.bitchord.data.settings.AlbumArtworkScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumArtworkSchemeTest {

    @Test
    fun `auto follows the theme`() {
        assertTrue(AlbumArtworkScheme.AUTO.isDark(themeDark = true))
        assertFalse(AlbumArtworkScheme.AUTO.isDark(themeDark = false))
    }

    @Test
    fun `pinned schemes ignore the theme`() {
        assertFalse(AlbumArtworkScheme.LIGHT.isDark(themeDark = true))
        assertTrue(AlbumArtworkScheme.DARK.isDark(themeDark = false))
    }

    @Test
    fun `first tap leaves auto for the other face`() {
        assertEquals(AlbumArtworkScheme.LIGHT, AlbumArtworkScheme.AUTO.next(themeDark = true))
        assertEquals(AlbumArtworkScheme.DARK, AlbumArtworkScheme.AUTO.next(themeDark = false))
    }

    @Test
    fun `later taps flip between light and dark`() {
        assertEquals(AlbumArtworkScheme.DARK, AlbumArtworkScheme.LIGHT.next(themeDark = true))
        assertEquals(AlbumArtworkScheme.LIGHT, AlbumArtworkScheme.DARK.next(themeDark = false))
    }
}
