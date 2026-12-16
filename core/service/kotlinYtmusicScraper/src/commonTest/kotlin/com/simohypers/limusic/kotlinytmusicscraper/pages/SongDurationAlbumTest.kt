package com.simohypers.limusic.kotlinytmusicscraper.pages

import com.simohypers.limusic.kotlinytmusicscraper.models.AlbumItem
import com.simohypers.limusic.kotlinytmusicscraper.models.MusicResponsiveListItemRenderer
import com.simohypers.limusic.kotlinytmusicscraper.models.SectionListRenderer
import com.simohypers.limusic.kotlinytmusicscraper.models.SongItem
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Song rows where the duration must not be read as the album (issue #146). */
class SongDurationAlbumTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    private val titleColumn =
        """{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"A Match Made in Heaven","navigationEndpoint":{"watchEndpoint":{"videoId":"vid1","watchEndpointMusicSupportedConfigs":{"watchEndpointMusicConfig":{"musicVideoType":"MUSIC_VIDEO_TYPE_ATV"}}}}}]}}}"""

    private val artistColumn =
        """{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Architects","navigationEndpoint":{"browseEndpoint":{"browseId":"UCarch","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_ARTIST"}}}}}]}}}"""

    private val albumRun =
        """{"text":"All Our Gods Have Abandoned Us","navigationEndpoint":{"browseEndpoint":{"browseId":"MPREb_album","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_ALBUM"}}}}}"""

    private val durationColumn =
        """{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"3:49"}]}}}"""

    private fun rowJson(
        flexColumns: String,
        fixedColumns: String? = null,
    ): String =
        """{
            "playlistItemData":{"videoId":"vid1","playlistSetVideoId":"set1"},
            "flexColumns":[$flexColumns],
            ${fixedColumns?.let { """"fixedColumns":[$it],""" } ?: ""}
            "thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"u","width":1,"height":1}]}}},
            "menu":{"menuRenderer":{"items":[]}}
            }"""

    private fun row(
        flexColumns: String,
        fixedColumns: String? = null,
    ): MusicResponsiveListItemRenderer = json.decodeFromString(rowJson(flexColumns, fixedColumns))

    @Test
    fun nextPageDoesNotReadDurationColumnAsAlbum() {
        val item = NextPage.fromMusicResponsiveListItemRenderer(row("$titleColumn,$artistColumn,$durationColumn"))

        assertNotNull(item)
        assertNull(item.album)
        assertEquals(229, item.duration)
        assertEquals(listOf("Architects"), item.artists.map { it.name })
    }

    @Test
    fun nextPageReadsDotSeparatedDuration() {
        val dotDuration = """{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"3.49"}]}}}"""
        val item = NextPage.fromMusicResponsiveListItemRenderer(row("$titleColumn,$artistColumn,$dotDuration"))

        assertNotNull(item)
        assertNull(item.album)
        assertEquals(229, item.duration)
    }

    @Test
    fun nextPageFindsAlbumAndDurationWithoutFixedColumns() {
        val mixed =
            """{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[
            {"text":"Architects","navigationEndpoint":{"browseEndpoint":{"browseId":"UCarch","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_ARTIST"}}}}},
            {"text":" • "},$albumRun,{"text":" • "},{"text":"3:49"}]}}}"""

        val item = NextPage.fromMusicResponsiveListItemRenderer(row("$titleColumn,$mixed"))

        assertNotNull(item)
        assertEquals("All Our Gods Have Abandoned Us", item.album?.name)
        assertEquals("MPREb_album", item.album?.id)
        assertEquals(229, item.duration)
    }

    @Test
    fun rowParsersKeepSongWhenColumnTwoIsTheDuration() {
        val renderer = row("$titleColumn,$artistColumn,$durationColumn")

        val playlistItem = PlaylistPage.fromMusicResponsiveListItemRenderer(renderer)
        assertNotNull(playlistItem)
        assertNull(playlistItem.album)
        assertEquals(229, playlistItem.duration)

        val artistItem = ArtistItemsPage.fromMusicResponsiveListItemRenderer(renderer)
        assertNotNull(artistItem)
        assertNull(artistItem.album)
        assertEquals(229, artistItem.duration)

        val artistContinuationItem = ArtistItemsContinuationPage.fromMusicResponsiveListItemRenderer(renderer)
        assertNotNull(artistContinuationItem)
        assertNull(artistContinuationItem.album)
        assertEquals(229, artistContinuationItem.duration)

        val relatedItem = RelatedPage.fromMusicResponsiveListItemRenderer(renderer)
        assertNotNull(relatedItem)
        assertNull(relatedItem.album)
        assertEquals(229, relatedItem.duration)

        val searchItem = SearchPage.toYTItem(renderer) as? SongItem
        assertNotNull(searchItem)
        assertNull(searchItem.album)
        assertEquals(229, searchItem.duration)
    }

    @Test
    fun albumPageReadsDurationWithoutRequiringItAsAlbum() {
        val album =
            AlbumItem(
                browseId = "MPREb_album",
                playlistId = "OLAK5uy_album",
                title = "All Our Gods Have Abandoned Us",
                artists = null,
                thumbnail = "u",
            )

        val item = AlbumPage.fromMusicResponsiveListItemRenderer(row("$titleColumn,$artistColumn,$durationColumn"), album)

        assertNotNull(item)
        assertEquals(229, item.duration)
    }

    @Test
    fun artistPageDoesNotCrashWhenTheLastColumnIsTheDuration() {
        val content =
            json.decodeFromString<SectionListRenderer.Content>(
                """{"musicShelfRenderer":{"title":{"runs":[{"text":"Top songs"}]},"contents":[
                {"musicResponsiveListItemRenderer":${rowJson("$titleColumn,$artistColumn,$durationColumn")}}
                ]}}""",
            )

        val section = ArtistPage.fromSectionListRendererContent(content)
        val item = section?.items?.singleOrNull() as? SongItem

        assertNotNull(item)
        assertNull(item.album)
        assertEquals(229, item.duration)
    }

    @Test
    fun searchSummaryRowKeepsDurationOutOfAlbum() {
        val subtitle =
            """{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[
            {"text":"Song"},{"text":" • "},{"text":"Architects","navigationEndpoint":{"browseEndpoint":{"browseId":"UCarch","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_ARTIST"}}}}}
            ]}}}"""
        val renderer = row("$titleColumn,$subtitle,$durationColumn")

        val item = SearchSummaryPage.fromMusicResponsiveListItemRenderer(renderer) as? SongItem

        assertNotNull(item)
        assertNull(item.album)
        assertEquals(229, item.duration)
    }
}
