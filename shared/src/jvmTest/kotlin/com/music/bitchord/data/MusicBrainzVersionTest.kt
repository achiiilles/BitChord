package com.music.bitchord.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MusicBrainzVersionTest {
    @Test
    fun takeOnPianoIsItsOwnVersion() {
        assertEquals(
            setOf("take2", "piano"),
            versionMarkers("stupid song (take 2 on piano)"),
        )
    }

    @Test
    fun standardRecordingDoesNotMatchVariantTrack() {
        val ours = versionMarkers("stupid song (take 2 on piano)")
        assertFalse(versionCompatible(ours, versionMarkers("stupid song")))
        assertFalse(versionCompatible(ours, versionMarkers("stupid song", "take 1 on piano")))
        assertFalse(versionCompatible(ours, versionMarkers("stupid song (live)")))
    }

    @Test
    fun sameOrLooserVariantMatches() {
        val ours = versionMarkers("stupid song (take 2 on piano)")
        assertTrue(versionCompatible(ours, versionMarkers("stupid song (take 2 on piano)")))
        assertTrue(versionCompatible(ours, versionMarkers("stupid song", "piano version")))
        assertTrue(versionCompatible(ours, versionMarkers("stupid song", "take 2")))
    }

    @Test
    fun plainTrackKeepsMatchingAsBefore() {
        val ours = versionMarkers("stupid song")
        assertTrue(ours.isEmpty())
        assertTrue(versionCompatible(ours, versionMarkers("stupid song")))
        assertTrue(versionCompatible(ours, versionMarkers("stupid song (live)")))
    }

    @Test
    fun sameRecordingTagsAreNotVersions() {
        assertTrue(versionMarkers("drop dead (Official Video)").isEmpty())
        assertTrue(versionMarkers("song (Remastered 2011)").isEmpty())
        assertTrue(versionMarkers("song (Explicit)").isEmpty())
        assertTrue(versionMarkers("Illegal (with Anitta)").isEmpty())
        assertTrue(versionMarkers("Illegal (part. Anitta)").isEmpty())
        assertTrue(versionMarkers("Fortnight (feat. Post Malone)").isEmpty())
        assertTrue(versionMarkers("song (Radio Edit)").isEmpty())
        assertTrue(versionMarkers("song (Stereo)").isEmpty())
        assertTrue(versionMarkers("song (Dolby Atmos)").isEmpty())
        assertTrue(versionMarkers("song (Cover)").isEmpty())
    }

    @Test
    fun partTwoIsAnotherTrack() {
        val ours = versionMarkers("song (Part 2)")
        assertEquals(setOf("part2"), ours)
        assertFalse(versionCompatible(ours, versionMarkers("song")))
        assertFalse(versionCompatible(ours, versionMarkers("song (Part 1)")))
        assertTrue(versionCompatible(ours, versionMarkers("song (Pt. 2)")))
    }

    @Test
    fun baseTitleWordsAreNotVersions() {
        assertTrue(versionMarkers("Live Forever").isEmpty())
        assertTrue(versionMarkers("Piano Man").isEmpty())
    }

    @Test
    fun dashSuffixAndPortugueseVersions() {
        assertEquals(setOf("acoustic"), versionMarkers("song - Acoustic"))
        assertEquals(setOf("live"), versionMarkers("música (ao vivo)"))
        assertEquals(setOf("acoustic"), versionMarkers("música (versão acústica)"))
        assertEquals(setOf("spedup"), versionMarkers("song (sped up)"))
        assertEquals(setOf("slowed", "reverb"), versionMarkers("song (slowed + reverb)"))
        assertEquals(setOf("remix"), versionMarkers("song (Remix)"))
        assertEquals(setOf("rerecorded"), versionMarkers("Love Story (Taylor's Version)"))
    }
}
