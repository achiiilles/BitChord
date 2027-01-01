package com.music.bitchord.data.metadata

import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class MetadataOverridesTest {

    @AfterTest
    fun clear() {
        MetadataOverrides.publish(MetadataSnapshot())
    }

    private fun song(id: String = "v1", title: String = "Título", artist: String = "A & B") = Song(
        videoId = id,
        title = title,
        artist = artist,
        thumbnailUrl = null,
        artistId = "chan-a",
        albumId = "MPREb_1",
        albumName = "Álbum",
        trackNumber = 7,
    )

    @Test
    fun withoutEditsNothingChanges() {
        val s = song()
        assertSame(s, MetadataOverrides.song(s))
        val list = listOf(s)
        assertSame(list, MetadataOverrides.songs(list))
    }

    @Test
    fun trackEditReplacesTitleArtistAndNumber() {
        MetadataOverrides.publish(
            MetadataSnapshot(
                tracks = mapOf(
                    "v1" to TrackEdit(
                        title = "Novo",
                        artists = listOf(EditArtist("C"), EditArtist("D")),
                        number = 3,
                        originalTitle = "Título",
                        originalArtist = "A & B",
                        originalNumber = 7,
                    ),
                ),
            ),
        )
        val edited = MetadataOverrides.song(song())
        assertEquals("Novo", edited.title)
        assertEquals("C, D", edited.artist)
        assertEquals(listOf("C", "D"), edited.artists.map { it.name })
        assertNull(edited.artistId)
        assertEquals(3, edited.trackNumber)
    }

    @Test
    fun trackEditReplacesDiscAndDiscForReadsIt() {
        MetadataOverrides.publish(
            MetadataSnapshot(
                tracks = mapOf(
                    "v1" to TrackEdit(disc = 2, originalNumber = 7),
                ),
            ),
        )
        assertEquals(2, MetadataOverrides.song(song()).discNumber)
        assertEquals(2, MetadataOverrides.discFor("v1"))
        assertNull(MetadataOverrides.discFor("v2"))
        assertNull(MetadataOverrides.discFor(null))
    }

    @Test
    fun restoringBringsTheOriginalBack() {
        MetadataOverrides.publish(
            MetadataSnapshot(
                tracks = mapOf(
                    "v1" to TrackEdit(title = "Novo", originalTitle = "Título", originalNumber = 7),
                ),
            ),
        )
        assertEquals("Novo", MetadataOverrides.song(song()).title)
        // Apagar a sobrescrita é o "restaurar": o snapshot vazio devolve o cru.
        MetadataOverrides.publish(MetadataSnapshot())
        val restored = MetadataOverrides.song(song())
        assertEquals("Título", restored.title)
        assertEquals(7, restored.trackNumber)
    }

    @Test
    fun listKeepsOrderAndEditsOnlySongs() {
        MetadataOverrides.publish(
            MetadataSnapshot(tracks = mapOf("v2" to TrackEdit(title = "Dois"))),
        )
        val out = MetadataOverrides.apply(listOf(song("v1"), song("v2", "Dois")))
        assertEquals(listOf("v1", "v2"), out.map { it.videoId })
        assertEquals("Título", out[0].title)
        assertEquals("Dois", out[1].title)
    }

    @Test
    fun playlistShelfItemIsLeftAlone() {
        MetadataOverrides.publish(
            MetadataSnapshot(albums = mapOf("MPREb_1" to AlbumEdit(title = "Álbum novo"))),
        )
        val playlist = ShelfItem(
            title = "Playlist",
            subtitle = "Alguém",
            thumbnailUrl = null,
            videoId = null,
            browseId = "VLPL123",
        )
        val out = MetadataOverrides.apply(playlist)
        assertSame(playlist, out)
    }

    @Test
    fun albumEditRenamesTheCardAndItsCredit() {
        MetadataOverrides.publish(
            MetadataSnapshot(
                albums = mapOf(
                    "MPREb_1" to AlbumEdit(
                        title = "Álbum novo",
                        artist = "Artista novo",
                        originalArtist = "A & B",
                    ),
                ),
            ),
        )
        val card = ShelfItem(
            title = "Álbum",
            subtitle = "A & B · 2024",
            thumbnailUrl = null,
            videoId = null,
            browseId = "MPREb_1",
        )
        val out = MetadataOverrides.apply(card)
        assertEquals("Álbum novo", out.title)
        assertEquals("Artista novo · 2024", out.subtitle)
    }
}
