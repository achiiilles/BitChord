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
        AlbumDiscs.SourceTrack(title, disc, track, ms)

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

    private fun mb(
        id: String,
        title: String,
        artist: String,
        formats: List<String>,
        counts: List<Int>,
        official: Boolean = true,
        primaryType: String = "Album",
        secondaryTypes: List<String> = emptyList(),
    ) = AlbumDiscs.MbReleaseCandidate(
        id, title, artist, official, primaryType, secondaryTypes, formats, counts,
    )

    @Test
    fun musicBrainz_anthologyPicksTheCdEdition() {
        // A Anthology é um medium digital de 31 no MusicBrainz; quem separa
        // é a edição em CD (16 + 19, com quatro acústicas de bônus). Vinil
        // e bootleg não contam.
        val title = "THE TORTURED POETS DEPARTMENT: THE ANTHOLOGY"
        val candidates = listOf(
            mb("digital", title, "Taylor Swift", listOf("Digital Media"), listOf(31)),
            mb("bootleg", title, "Taylor Swift", listOf("Cassette"), listOf(15), official = false),
            mb(
                "vinyl", title, "Taylor Swift",
                listOf("12\" Vinyl", "12\" Vinyl", "12\" Vinyl", "12\" Vinyl"),
                listOf(8, 9, 10, 8),
            ),
            mb("cd", title, "Taylor Swift", listOf("CD", "CD"), listOf(16, 19)),
        )
        assertEquals(
            "cd",
            AlbumDiscs.pickMusicBrainzRelease(title, "Taylor Swift", 31, candidates),
        )
    }

    @Test
    fun musicBrainz_vinylSplitAloneNeverGroups() {
        // Divisão de vinil é do lado físico: álbum de um disco no digital
        // não ganha "Disco 1/2" por causa da edição em vinil.
        val candidates = listOf(
            mb("digital", "Some Album", "Some Artist", listOf("Digital Media"), listOf(12)),
            mb(
                "vinyl", "Some Album", "Some Artist",
                listOf("12\" Vinyl", "12\" Vinyl"), listOf(6, 6),
            ),
        )
        assertNull(
            AlbumDiscs.pickMusicBrainzRelease("Some Album", "Some Artist", 12, candidates),
        )
    }

    @Test
    fun musicBrainz_boxSetAndWrongArtistDoNotServe() {
        val candidates = listOf(
            // Caixa comemorativa: total longe demais do da página.
            mb(
                "box", "The Beatles", "The Beatles",
                List(16) { "CD" }, List(16) { 15 },
            ),
            mb("other", "The Beatles", "Someone Else", listOf("CD", "CD"), listOf(17, 13)),
            mb(
                "digital", "The Beatles", "The Beatles",
                listOf("Digital Media", "Digital Media"), listOf(17, 13),
            ),
        )
        assertEquals(
            "digital",
            AlbumDiscs.pickMusicBrainzRelease("The Beatles", "The Beatles", 30, candidates),
        )
    }

    @Test
    fun musicBrainz_digitalBeatsCdOnTie() {
        // Fancy Some More? tem a mesma divisão no digital e no CD.
        val candidates = listOf(
            mb("cd", "Fancy Some More?", "PinkPantheress", listOf("CD", "CD", "CD"), listOf(12, 10, 9)),
            mb(
                "digital", "Fancy Some More?", "PinkPantheress",
                listOf("Digital Media", "Digital Media", "Digital Media"), listOf(12, 10, 9),
            ),
        )
        assertEquals(
            "digital",
            AlbumDiscs.pickMusicBrainzRelease("Fancy Some More?", "PinkPantheress", 31, candidates),
        )
    }

    @Test
    fun musicBrainzRows_matchPageWithBonusTracksLeftOver() {
        // Página sem as acústicas de bônus da edição em CD; o feat da página
        // ("(part. Post Malone)") casa com o título limpo pela duração.
        val songs = listOf(
            song("a", "Fortnight (part. Post Malone)", "3:49"),
            song("b", "Clara Bow", "3:37"),
            song("c", "The Black Dog", "3:59"),
            song("d", "The Manuscript", "3:45"),
        )
        val rows = listOf(
            row("Fortnight", 1, 1, 229_000),
            row("Clara Bow", 1, 16, 217_000),
            row("The Black Dog", 2, 1, 239_000),
            row("The Manuscript", 2, 15, 225_000),
            row("Fortnight (acoustic version)", 2, 16, 229_000),
        )
        val places = AlbumDiscs.matchPlaces(songs, rows)
        assertEquals(1, places["a"]?.disc)
        assertEquals(16, places["b"]?.track)
        assertEquals(2, places["c"]?.disc)
        assertEquals(15, places["d"]?.track)
    }

    @Test
    fun musicBrainz_liveEditionDoesNotInventSections() {
        // Ao vivo/coletânea com o mesmo título é outra edição; Remix fica
        // (o Fancy Some More? é Remix e separa de verdade).
        val live = listOf(
            mb(
                "live", "Some Album", "Some Artist",
                listOf("CD", "CD"), listOf(6, 6),
                secondaryTypes = listOf("live"),
            ),
        )
        assertNull(
            AlbumDiscs.pickMusicBrainzRelease("Some Album", "Some Artist", 12, live),
        )
        val remix = listOf(
            mb(
                "remix", "Fancy Some More?", "PinkPantheress",
                listOf("Digital Media", "Digital Media", "Digital Media"),
                listOf(12, 10, 9),
                secondaryTypes = listOf("remix"),
            ),
        )
        assertEquals(
            "remix",
            AlbumDiscs.pickMusicBrainzRelease("Fancy Some More?", "PinkPantheress", 31, remix),
        )
    }

    @Test
    fun baseTitle_stripsEditionWordsOnly() {
        assertEquals("fancy that", AlbumDiscs.baseTitle("Fancy That (Deluxe Edition)"))
        assertEquals("fancy that", AlbumDiscs.baseTitle("Fancy That - Remastered"))
        assertEquals("", AlbumDiscs.baseTitle("War (Deluxe)"))
    }
}
