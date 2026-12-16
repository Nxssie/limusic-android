package com.simohypers.limusic.kotlinytmusicscraper.utils

import com.simohypers.limusic.kotlinytmusicscraper.models.MusicResponsiveListItemRenderer
import com.simohypers.limusic.kotlinytmusicscraper.models.Run
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UtilsTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    private fun run(text: String, endpoint: String? = null): Run =
        json.decodeFromString(
            if (endpoint == null) {
                """{"text":"$text"}"""
            } else {
                """{"text":"$text","navigationEndpoint":$endpoint}"""
            },
        )

    private fun browseEndpoint(browseId: String, pageType: String? = null): String =
        if (pageType == null) {
            """{"browseEndpoint":{"browseId":"$browseId"}}"""
        } else {
            """{"browseEndpoint":{"browseId":"$browseId","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"$pageType"}}}}"""
        }

    @Test
    fun parseTimeAcceptsDotOrColonDurationsOnly() {
        assertEquals(225, "3:45".parseTime())
        assertEquals(225, " 3:45 ".parseTime())
        assertEquals(229, "3.49".parseTime())
        assertEquals(5025, "1:23:45".parseTime())
        assertEquals(3723, "1.02.03".parseTime())
        assertEquals(62, "1:02".parseTime())

        assertNull("1.2".parseTime())
        assertNull("2026".parseTime())
        assertNull("1.2M".parseTime())
        assertNull("3:45.5".parseTime())
        assertNull("".parseTime())
        assertNull("abc".parseTime())
        assertNull("3:45:".parseTime())
        assertNull("1:2:3:4".parseTime())
    }

    @Test
    fun albumRunsAreIdentifiedByBrowseIdOrPageType() {
        assertTrue(run("Album", browseEndpoint("MPREb_123")).isAlbumRun())
        assertTrue(run("Album", browseEndpoint("release_detail")).isAlbumRun())
        assertTrue(run("Album", browseEndpoint("MPREb_123", "MUSIC_PAGE_TYPE_ALBUM")).isAlbumRun())
        assertTrue(run("Audiobook", browseEndpoint("MPREb_123", "MUSIC_PAGE_TYPE_AUDIOBOOK")).isAlbumRun())

        assertFalse(run("Artist", browseEndpoint("UC123", "MUSIC_PAGE_TYPE_ARTIST")).isAlbumRun())
        assertFalse(run("Playlist", browseEndpoint("VLPL123", "MUSIC_PAGE_TYPE_PLAYLIST")).isAlbumRun())
        assertFalse(run("3:49").isAlbumRun())
    }

    @Test
    fun durationRunsAreUnlinkedColonOrDotTimes() {
        assertTrue(run("3:49").isDurationRun())
        assertTrue(run("3.49").isDurationRun())
        assertTrue(run("1:23:45").isDurationRun())
        assertTrue(run("1.02.03").isDurationRun())
        assertFalse(run("2024").isDurationRun())
        assertFalse(run("1.2").isDurationRun())
        assertFalse(run("3:49", browseEndpoint("MPREb_123")).isDurationRun())
    }

    @Test
    fun rowHelpersPreferFixedDurationAndFindAlbumAnywhere() {
        val renderer =
            json.decodeFromString<MusicResponsiveListItemRenderer>(
                """{
                "flexColumns":[
                  {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Title","navigationEndpoint":{"watchEndpoint":{"videoId":"v1"}}}]}}},
                  {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[
                    {"text":"Artist","navigationEndpoint":{"browseEndpoint":{"browseId":"UC123"}}},
                    {"text":" • "},
                    {"text":"Album","navigationEndpoint":{"browseEndpoint":{"browseId":"MPREb_123"}}},
                    {"text":" • "},
                    {"text":"3:49"}
                  ]}}}
                ],
                "fixedColumns":[
                  {"musicResponsiveListItemFixedColumnRenderer":{"text":{"runs":[{"text":"4:01"}]}}}
                ]
                }""",
            )

        assertNotNull(renderer.firstAlbumRun())
        assertEquals("Album", renderer.firstAlbumRun()?.text)
        assertEquals("4:01", renderer.firstDurationRun()?.text)
    }
}
