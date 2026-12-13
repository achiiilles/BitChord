package com.music.bitchord.data

import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.Song
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * The listener's own answer to "which video is this track's clip?", keyed by
 * the audio track's video id. YouTube's catalogue — old releases above all —
 * is full of audio uploads and fan re-uploads that present as clips, and no
 * automatic rule separates those from the real thing reliably; the person
 * who can tell at a glance is the listener, once. So the choice is asked
 * for once (the track's menu) and then honoured everywhere a video version
 * is resolved: the album's clip shelf and the player's version switch.
 *
 * Three states per track: absent (nobody chose — the automatic pairing
 * stands), a [Song] (this video, even when YouTube never stamped it), and
 * present-but-null (the listener said this track has no clip).
 *
 * In memory here; the caller persists [snapshot] and hands it back through
 * [seed] on the next launch, the same way the artist-photo cache travels.
 */
object ManualVideoChoices {

    private val lock = Any()
    private val choices = HashMap<String, Song?>()

    /** Bump on every change; a shelf built at an older generation is stale. */
    private var generation = 0L

    fun generation(): Long = synchronized(lock) { generation }

    fun seed(restored: Map<String, Song?>) {
        synchronized(lock) {
            // Merge, never clear: the restore reads the file on a background
            // thread at launch, and a choice made before it landed must not
            // be wiped by the older snapshot arriving afterwards.
            choices.putAll(restored)
            // A shelf built before this restore landed (the file reads on a
            // background thread at launch, while an album page can already
            // be up) recorded the pre-restore generation as fresh and would
            // keep hiding the restored choices for the rest of the session.
            // A non-empty restore is a change like any other: bump.
            if (restored.isNotEmpty()) generation++
        }
    }

    /** Whether the listener has decided anything at all about this track. */
    fun hasChoice(audioVideoId: String): Boolean = synchronized(lock) {
        choices.containsKey(audioVideoId)
    }

    /** The chosen video, or null when the choice was "no clip" (see [hasChoice]). */
    fun choiceFor(audioVideoId: String): Song? = synchronized(lock) {
        choices[audioVideoId]
    }

    /** The listener decided this track has no clip. */
    fun isNone(audioVideoId: String): Boolean = synchronized(lock) {
        choices.containsKey(audioVideoId) && choices[audioVideoId] == null
    }

    /** This video is the track's clip, stamped or not. */
    fun choose(audioVideoId: String, video: Song) {
        synchronized(lock) {
            choices[audioVideoId] = video
            generation++
        }
    }

    /** This track has no clip, even if an automatic pairing exists. */
    fun chooseNone(audioVideoId: String) {
        synchronized(lock) {
            choices[audioVideoId] = null
            generation++
        }
    }

    /** Back to the automatic pairing. */
    fun clear(audioVideoId: String) {
        synchronized(lock) {
            choices.remove(audioVideoId)
            generation++
        }
    }

    fun snapshot(): Map<String, Song?> = synchronized(lock) {
        HashMap(choices)
    }

    /**
     * The whole store as one small JSON document: audio video id → chosen
     * video's shelf/player essentials, or null for "no clip". Only the
     * fields those surfaces read are kept, so a restored choice renders the
     * clip shelf and switches the player without asking the network first.
     */
    fun encode(): String {
        val root = buildJsonObject {
            for ((audioId, video) in snapshot()) {
                if (video == null) {
                    put(audioId, JsonPrimitive(null as String?))
                } else {
                    put(audioId, buildJsonObject {
                        put("videoId", video.videoId)
                        put("title", video.title)
                        put("artist", video.artist)
                        put("thumbnailUrl", video.thumbnailUrl ?: "")
                        put("durationText", video.durationText ?: "")
                        put(
                            "artists",
                            kotlinx.serialization.json.JsonArray(
                                video.artists.map { ref ->
                                    buildJsonObject {
                                        put("name", ref.name)
                                        put("browseId", ref.browseId ?: "")
                                    }
                                },
                            ),
                        )
                    })
                }
            }
        }
        return root.toString()
    }

    fun decode(text: String): Map<String, Song?> {
        val root = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return emptyMap()
        val restored = HashMap<String, Song?>()
        for ((audioId, element) in root) {
            val obj = element as? JsonObject
            if (obj == null) {
                restored[audioId] = null
                continue
            }
            fun field(name: String): String =
                obj[name]?.jsonPrimitive?.content.orEmpty()
            val videoId = field("videoId")
            if (videoId.isBlank()) continue
            val artists = runCatching {
                obj["artists"]?.jsonArray.orEmpty().mapNotNull { entry ->
                    val ref = entry as? JsonObject ?: return@mapNotNull null
                    val name = ref["name"]?.jsonPrimitive?.content.orEmpty()
                    if (name.isBlank()) {
                        null
                    } else {
                        ArtistRef(
                            name = name,
                            browseId = ref["browseId"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() },
                        )
                    }
                }
            }.getOrDefault(emptyList())
            restored[audioId] = Song(
                videoId = videoId,
                title = field("title"),
                artist = field("artist"),
                thumbnailUrl = field("thumbnailUrl").takeIf { it.isNotBlank() },
                durationText = field("durationText").takeIf { it.isNotBlank() },
                artists = artists,
                isVideo = true,
            )
        }
        return restored
    }
}
