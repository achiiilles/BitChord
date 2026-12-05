package com.music.bitchord.data.model

/**
 * The kind a subtitle segment names, folded to one key across locales.
 *
 * YouTube bills rows and cards with a label before the credit ("Song •
 * Chelsea Wolfe", "Música • Presley Regier"), and the parser has to tell that
 * label apart from a name. Matching the English words alone made the label an
 * artist on a Portuguese account: "Música" was not in the set, so it became
 * [com.music.bitchord.data.model.Song.artist] and the player printed it where
 * the artist belongs.
 *
 * Comparisons go through [normalizedArtistName], so "Álbum" matches "album",
 * "Vídeo" matches "video" and every accented spelling of a word already in the
 * set is covered. Adding a locale means adding its words here once, not
 * teaching each call site a new spelling.
 *
 * Returns null for a segment that is a name rather than a label.
 */
fun musicTypeWord(raw: String): String? {
    val folded = normalizedArtistName(raw)
    return when {
        folded in SONG_WORDS -> "song"
        folded in VIDEO_WORDS -> "video"
        folded in ALBUM_WORDS -> "album"
        folded == "single" -> "single"
        folded == "ep" -> "ep"
        folded in ARTIST_WORDS -> "artist"
        folded == "playlist" -> "playlist"
        folded == "podcast" -> "podcast"
        folded in EPISODE_WORDS -> "episode"
        else -> null
    }
}

/** Whether [raw] is a label for what a row or card is, not a name it is billed to. */
fun isMusicTypeWord(raw: String): Boolean = musicTypeWord(raw) != null

/** Whether [raw] says a page is a release, whose rows share its header credit. */
fun isReleaseTypeWord(raw: String): Boolean = normalizedArtistName(raw) in RELEASE_WORDS

private val SONG_WORDS = foldedSetOf("song", "música")

private val VIDEO_WORDS = foldedSetOf("video", "vídeo")

private val ALBUM_WORDS = foldedSetOf("album", "álbum")

private val ARTIST_WORDS = foldedSetOf("artist", "artista")

private val EPISODE_WORDS = foldedSetOf("episode", "episódio")

private val RELEASE_WORDS = foldedSetOf("album", "single", "ep")

private fun foldedSetOf(vararg words: String): Set<String> =
    words.mapTo(LinkedHashSet(), ::normalizedArtistName)
