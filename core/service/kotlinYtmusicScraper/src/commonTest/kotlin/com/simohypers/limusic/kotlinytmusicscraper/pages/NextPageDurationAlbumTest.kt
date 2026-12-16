package com.simohypers.limusic.kotlinytmusicscraper.pages

import com.simohypers.limusic.kotlinytmusicscraper.models.MusicResponsiveListItemRenderer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Issue #146: a duration in column 2 must not become the album, and durations may use dots. */
class NextPageDurationAlbumTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    private val title =
        """{"text":"Title","navigationEndpoint":{"watchEndpoint":{"videoId":"vid1"}}}"""

    private val artist =
        """{"text":"Architect","navigationEndpoint":{"browseEndpoint":{"browseId":"UC123"}}}"""

    private fun column(vararg runs: String) =
        """{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[${runs.joinToString(",")}]}}}"""

    private fun fixed(text: String) =
        """{"musicResponsiveListItemFixedColumnRenderer":{"text":{"runs":[{"text":"$text"}]}}}"""

    private fun row(
        flexColumns: List<String>,
        fixedColumns: List<String> = emptyList(),
    ): MusicResponsiveListItemRenderer =
        json.decodeFromString(
            """{
            "playlistItemData":{"videoId":"vid1","playlistSetVideoId":"set1"},
            "flexColumns":[${flexColumns.joinToString(",")}],
            "fixedColumns":[${fixedColumns.joinToString(",")}],
            "thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"u","width":1,"height":1}]}}},
            "menu":{"menuRenderer":{"items":[]}}
            }""",
        )

    @Test
    fun durationInColumnTwoIsNotReadAsAlbum() {
        val item =
            NextPage.fromMusicResponsiveListItemRenderer(
                row(listOf(column(title), column(artist), column("""{"text":"3:49"}"""))),
            )

        assertNotNull(item)
        assertNull(item.album)
        assertEquals(229, item.duration)
    }

    @Test
    fun mpreAlbumLinkIsReadAsAlbumAndFixedDurationIsKept() {
        val album = """{"text":"All Our Gods","navigationEndpoint":{"browseEndpoint":{"browseId":"MPREb_album"}}}"""
        val item =
            NextPage.fromMusicResponsiveListItemRenderer(
                row(
                    flexColumns = listOf(column(title), column(artist), column(album)),
                    fixedColumns = listOf(fixed("4:01")),
                ),
            )

        assertNotNull(item)
        assertEquals("All Our Gods", item.album?.name)
        assertEquals("MPREb_album", item.album?.id)
        assertEquals(241, item.duration)
    }

    @Test
    fun mixedFlexColumnFindsAlbumAndFlexDuration() {
        val album = """{"text":"All Our Gods","navigationEndpoint":{"browseEndpoint":{"browseId":"MPREb_album"}}}"""
        val byline =
            column(
                artist,
                """{"text":" • "}""",
                album,
                """{"text":" • "}""",
                """{"text":"3:49"}""",
            )
        val item = NextPage.fromMusicResponsiveListItemRenderer(row(listOf(column(title), byline)))

        assertNotNull(item)
        assertEquals("All Our Gods", item.album?.name)
        assertEquals(229, item.duration)
    }

    @Test
    fun dotSeparatedDurationIsReadAsDuration() {
        val item =
            NextPage.fromMusicResponsiveListItemRenderer(
                row(listOf(column(title), column(artist), column("""{"text":"3.49"}"""))),
            )

        assertNotNull(item)
        assertNull(item.album)
        assertEquals(229, item.duration)
    }
}
