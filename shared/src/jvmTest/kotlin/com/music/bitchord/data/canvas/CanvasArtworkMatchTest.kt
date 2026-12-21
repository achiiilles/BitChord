package com.music.bitchord.data.canvas

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CanvasArtworkMatchTest {
    private fun canvas(title: String?, artist: String?, album: String? = null) =
        CanvasArtwork(url = "https://example.test/c.mp4", title = title, artist = artist, album = album)

    @Test
    fun parentalAdvisorySuffixStillMatches() {
        // YouTube: "Erotica PA"; Apple: "Erótica". O "PA" é o selo de conteúdo.
        assertTrue(canvas("Erótica", "Madonna", "Erótica").matches("Erotica PA", "Madonna", "Erotica PA"))
    }

    @Test
    fun epAndSingleSuffixesStillMatch() {
        assertTrue(canvas("Get Up - EP", "NewJeans").matches("Get Up", "NewJeans", "Get Up"))
        assertTrue(canvas("X - Single", "A").matches("X", "A", "X"))
        assertTrue(canvas("X", "A").matches("X EP", "A", "X EP"))
    }

    @Test
    fun aDifferentArtistIsStillRejected() {
        // O afrouxamento é só do sufixo: o artista continua obrigatório.
        assertFalse(canvas("Erótica", "Outra Pessoa").matches("Erotica PA", "Madonna", "Erotica PA"))
    }

    @Test
    fun aSongNamedLikeAMarkerKeepsItsName() {
        // "Clean" (Taylor Swift) não vira vazio e não casa com qualquer coisa.
        assertTrue(canvas("Clean", "Taylor Swift").matches("Clean", "Taylor Swift", null))
        assertFalse(canvas("Clean", "Taylor Swift").matches("Clean (Taylor's Version)", "Taylor Swift", null))
    }

    @Test
    fun liveIsNotAnEditionMarker() {
        // Álbum ao vivo é outro álbum: não pega a capa do de estúdio.
        assertFalse(canvas("Album", "A").matches("Album (Live)", "A", "Album (Live)"))
    }

    @Test
    fun releaseTitleKeyOnlyStripsTrailingMarkers() {
        assertEquals("erotica", "Erotica PA".releaseTitleKey())
        assertEquals("get up", "Get Up - EP".releaseTitleKey())
        assertEquals("single ladies", "Single Ladies".releaseTitleKey())
        assertEquals("clean", "Clean".releaseTitleKey())
        assertEquals("album live", "Album Live".releaseTitleKey())
    }
}
