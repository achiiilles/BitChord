package com.music.bitchord

import com.music.bitchord.data.metadata.AlbumDiscs
import com.music.bitchord.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumDiscsTest {

    private fun song(id: String, title: String, duration: String? = null) = Song(
        videoId = id,
        title = title,
        artist = "PinkPantheress",
        thumbnailUrl = null,
        durationText = duration,
    )

    private fun row(title: String, disc: Int, track: Int, ms: Long? = null) =
        AlbumDiscs.ItunesTrack(title, disc, track, ms)

    @Test
    fun twoDiscs_matchByFullTitleKeepingFeatsApart() {
        val songs = listOf(
            song("a", "Illegal (with Anitta)"),
            song("b", "Illegal (with SEVENTEEN)"),
            song("c", "Girl Like Me (with Oklou)"),
            song("d", "Illegal (Nia Archives Remix)"),
            song("e", "Tonight (Basement Jaxx Remix)"),
        )
        val rows = listOf(
            row("Illegal (feat. Anitta)", 1, 1),
            row("Illegal (feat. SEVENTEEN)", 1, 2),
            row("Girl Like Me (feat. Oklou)", 1, 3),
            row("Illegal (Nia Archives Remix)", 2, 1),
            row("Tonight (Basement Jaxx Remix)", 2, 2),
        )
        val places = AlbumDiscs.matchPlaces(songs, rows)
        assertEquals(1, places["a"]?.disc)
        assertEquals(2, places["b"]?.track)
        assertEquals(2, places["d"]?.disc)
        assertEquals(1, places["d"]?.track)
        assertEquals(2, places["e"]?.track)
    }

    @Test
    fun plusGuestTitles_matchItunesWithTitles() {
        // YouTube Music escreve o convidado duas vezes ("Illegal + Anitta
        // (part. Anitta)"); o iTunes, uma ("Illegal (with Anitta)").
        val songs = listOf(
            song("a", "Illegal + Anitta (part. Anitta)"),
            song("b", "Illegal + SEVENTEEN (part. SEVENTEEN)"),
            song("c", "Girl Like Me + Oklou (part. Oklou)"),
            song("d", "Illegal (Nia Archives Remix)"),
            song("e", "Illegal"),
        )
        val rows = listOf(
            row("Illegal (with Anitta)", 1, 1),
            row("Illegal (with SEVENTEEN)", 1, 2),
            row("Girl Like Me (with Oklou)", 1, 3),
            row("Illegal (Nia Archives Remix)", 2, 1),
            row("Illegal", 3, 1),
        )
        val places = AlbumDiscs.matchPlaces(songs, rows)
        assertEquals(1, places["a"]?.disc)
        assertEquals(2, places["b"]?.track)
        assertEquals(2, places["d"]?.disc)
        assertEquals(3, places["e"]?.disc)
    }

    @Test
    fun plusInTitle_isNotAGuest() {
        // O "+" do título fica; só o convidado repetido sai.
        assertEquals("me you x", AlbumDiscs.titleKey("Me + You (feat. X)"))
        assertEquals(
            "illegal anitta seventeen",
            AlbumDiscs.titleKey("Illegal + Anitta (part. SEVENTEEN)"),
        )
    }

    @Test
    fun singleDisc_neverGroups() {
        val songs = listOf(song("a", "One"), song("b", "Two"))
        val rows = listOf(row("One", 1, 1), row("Two", 1, 2))
        assertTrue(AlbumDiscs.matchPlaces(songs, rows).isEmpty())
    }

    @Test
    fun weakCoverage_doesNotInventSections() {
        val songs = (1..10).map { song("s$it", "Track $it") }
        val rows = listOf(
            row("Track 1", 1, 1),
            row("Track 2", 1, 2),
            row("Track 9", 2, 1),
            row("Track 10", 2, 2),
        )
        assertTrue(AlbumDiscs.matchPlaces(songs, rows).isEmpty())
    }

    @Test
    fun descendingDiscs_meanTheMatchIsWrong() {
        val songs = listOf(
            song("a", "Alpha Song"),
            song("b", "Beta Song"),
            song("c", "Gamma Song"),
            song("d", "Delta Song"),
        )
        val rows = listOf(
            row("Alpha Song", 2, 1),
            row("Beta Song", 2, 2),
            row("Gamma Song", 1, 1),
            row("Delta Song", 1, 2),
        )
        assertTrue(AlbumDiscs.matchPlaces(songs, rows).isEmpty())
    }

    @Test
    fun bracketDifference_needsDurationToConfirm() {
        val songs = listOf(
            song("a", "Opening Theme", "3:00"),
            song("b", "Middle Song", "3:10"),
            song("c", "Closing Theme", "3:20"),
            song("d", "Encore Song", "3:30"),
        )
        val rows = listOf(
            row("Opening Theme (Remastered)", 1, 1, 181_000),
            row("Middle Song", 1, 2, 190_000),
            row("Closing Theme (Remastered)", 2, 1, 260_000),
            row("Encore Song", 2, 2, 210_000),
        )
        val places = AlbumDiscs.matchPlaces(songs, rows)
        // "Closing Theme" is 60s off: no match, but 3 of 4 still cover.
        assertEquals(1, places["a"]?.disc)
        assertNull(places["c"])
        assertEquals(2, places["d"]?.disc)
    }

    @Test
    fun pickCollection_exactBeatsEditionAndArtistMustMatch() {
        val candidates = listOf(
            AlbumDiscs.CollectionCandidate(11, "Fancy That (Deluxe)", "PinkPantheress"),
            AlbumDiscs.CollectionCandidate(22, "Fancy That", "Someone Else"),
            AlbumDiscs.CollectionCandidate(33, "Fancy That", "PinkPantheress"),
        )
        assertEquals(33L, AlbumDiscs.pickCollection("Fancy That", "PinkPantheress", candidates))
        // The deluxe relaunch is where the second disc lives: it matches by base.
        assertEquals(11L, AlbumDiscs.pickCollection("Fancy That Deluxe", "PinkPantheress", candidates))
        assertNull(AlbumDiscs.pickCollection("Other Album", "PinkPantheress", candidates))
    }

    @Test
    fun baseTitle_stripsEditionWordsOnly() {
        assertEquals("fancy that", AlbumDiscs.baseTitle("Fancy That (Deluxe Edition)"))
        assertEquals("fancy that", AlbumDiscs.baseTitle("Fancy That - Remastered"))
        assertEquals("", AlbumDiscs.baseTitle("War (Deluxe)"))
    }
}
