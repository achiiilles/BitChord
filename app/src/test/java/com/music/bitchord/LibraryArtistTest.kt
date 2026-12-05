package com.music.bitchord

import com.music.bitchord.data.innertube.InnertubeParser
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.likedOnly
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryArtistTest {

    private fun song(id: String) = Song(videoId = id, title = id, artist = "Marina Sena", thumbnailUrl = null)

    @Test
    fun `liked filter keeps only the liked tracks`() {
        val songs = listOf(song("a"), song("b"), song("c"), song("d"))
        val statuses = mapOf(
            "a" to LikeStatus.LIKE,
            "b" to LikeStatus.INDIFFERENT,
            "c" to LikeStatus.DISLIKE,
        )

        assertEquals(listOf("a"), songs.likedOnly(statuses).map { it.videoId })
    }

    @Test
    fun `header artist id comes from the linked run, not the words`() {
        val json = """
        {"header":{"musicResponsiveHeaderRenderer":{
          "title":{"runs":[{"text":"AFIM"}]},
          "straplineTextOne":{"runs":[
            {"text":"Zé Ibarra","navigationEndpoint":{"browseEndpoint":{
              "browseId":"UC_ze",
              "browseEndpointContextSupportedConfigs":{
                "browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_ARTIST"}
              }
            }}}
          ]},
          "subtitle":{"runs":[{"text":"Álbum"},{"text":" • "},{"text":"2025"}]}
        }}}
        """.trimIndent()

        val header = InnertubeParser.parseBrowseHeader(Json.parseToJsonElement(json))

        assertEquals("UC_ze", header?.artistId)
    }

    @Test
    fun `a header with no artist link has no profile id`() {
        val json = """
        {"header":{"musicResponsiveHeaderRenderer":{
          "title":{"runs":[{"text":"Some Playlist"}]},
          "subtitle":{"runs":[{"text":"Playlist"},{"text":" • "},{"text":"Owner"}]}
        }}}
        """.trimIndent()

        assertNull(InnertubeParser.parseBrowseHeader(Json.parseToJsonElement(json))?.artistId)
    }
}
