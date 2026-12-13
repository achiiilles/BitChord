package com.music.bitchord.data

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ManualVideoChoicesTest {

    private fun clip(videoId: String) = Song(
        videoId = videoId,
        title = "Clip $videoId",
        artist = "Artist",
        thumbnailUrl = null,
        isVideo = true,
    )

    @Test fun seedBumpsGenerationSoShelvesBuiltBeforeRestoreAreRebuilt() {
        val before = ManualVideoChoices.generation()
        ManualVideoChoices.seed(mapOf("seed-test-audio" to clip("seed-test-clip")))
        assertTrue(
            ManualVideoChoices.generation() > before,
            "a shelf built before the restore lands must not be treated as fresh afterwards",
        )
        assertEquals("seed-test-clip", ManualVideoChoices.choiceFor("seed-test-audio")?.videoId)
    }

    @Test fun seedOfEmptyRestoreLeavesGenerationAlone() {
        val before = ManualVideoChoices.generation()
        ManualVideoChoices.seed(emptyMap())
        assertEquals(before, ManualVideoChoices.generation())
    }
}
