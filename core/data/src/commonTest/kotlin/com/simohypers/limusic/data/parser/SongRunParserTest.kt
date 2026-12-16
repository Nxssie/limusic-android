package com.simohypers.limusic.data.parser

import com.simohypers.limusic.kotlinytmusicscraper.models.MusicShelfRenderer
import com.simohypers.limusic.kotlinytmusicscraper.models.response.BrowseResponse
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SongRunParserTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    @Test
    fun parseDurationSecondsAcceptsColonOrDotTime() {
        assertEquals(245, parseDurationSeconds("4:05"))
        assertEquals(245, parseDurationSeconds(" 4:05 "))
        assertEquals(5025, parseDurationSeconds("1:23:45"))
        assertEquals(229, parseDurationSeconds("3.49"))
        assertEquals(3723, parseDurationSeconds("1.02.03"))

        assertEquals(0, parseDurationSeconds(null))
        assertEquals(0, parseDurationSeconds(""))
        assertEquals(0, parseDurationSeconds("2024"))
        assertEquals(0, parseDurationSeconds("1.2"))
        assertEquals(0, parseDurationSeconds("1.2M views"))
        assertEquals(0, parseDurationSeconds("4:05.5"))
    }

    @Test
    fun playlistRowReadsAlbumAndDurationByStructure() {
        val header =
            json.decodeFromString<BrowseResponse.Header.MusicDetailHeaderRenderer>(
                """{
                "title":{"runs":[{"text":"Playlist"}]},
                "subtitle":{"runs":[{"text":"Playlist"},{"text":" • "},{"text":"Author","navigationEndpoint":{"browseEndpoint":{"browseId":"UCauthor"}}},{"text":" • "},{"text":"2026"}]},
                "secondSubtitle":{"runs":[{"text":"3 songs"},{"text":" • "},{"text":"10 minutes"}]},
                "thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"u","width":1,"height":1}]}}},
                "menu":{"menuRenderer":{"items":[]}}
                }""",
            )
        val rows =
            json.decodeFromString<List<MusicShelfRenderer.Content>>(
                """[{
                "musicResponsiveListItemRenderer":{
                  "playlistItemData":{"videoId":"vid1","playlistSetVideoId":"set1"},
                  "flexColumns":[
                    {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Track","navigationEndpoint":{"watchEndpoint":{"videoId":"vid1"}}}]}}},
                    {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[
                      {"text":"Architects","navigationEndpoint":{"browseEndpoint":{"browseId":"UCarch","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_ARTIST"}}}}},
                      {"text":" • "},
                      {"text":"All Our Gods Have Abandoned Us","navigationEndpoint":{"browseEndpoint":{"browseId":"MPREb_album"}}},
                      {"text":" • "},
                      {"text":"3:49"}
                    ]}}}
                  ],
                  "thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"u","width":1,"height":1}]}}},
                  "menu":{"menuRenderer":{"items":[]}}
                }
                }]""",
            )

        val playlist = parsePlaylistData(header, rows, "PL123", "")
        val track = playlist?.tracks?.single()

        assertEquals("All Our Gods Have Abandoned Us", track?.album?.name)
        assertEquals("MPREb_album", track?.album?.id)
        assertEquals("3:49", track?.duration)
        assertEquals(229, track?.durationSeconds)
        assertEquals(listOf("Architects"), track?.artists?.map { it.name })
    }

    @Test
    fun playlistRowDoesNotUseDurationAsAlbum() {
        val header =
            json.decodeFromString<BrowseResponse.Header.MusicDetailHeaderRenderer>(
                """{
                "title":{"runs":[{"text":"Playlist"}]},
                "subtitle":{"runs":[{"text":"Playlist"},{"text":" • "},{"text":"Author","navigationEndpoint":{"browseEndpoint":{"browseId":"UCauthor"}}}]},
                "secondSubtitle":{"runs":[{"text":"3 songs"},{"text":" • "},{"text":"10 minutes"}]},
                "thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"u","width":1,"height":1}]}}},
                "menu":{"menuRenderer":{"items":[]}}
                }""",
            )
        val rows =
            json.decodeFromString<List<MusicShelfRenderer.Content>>(
                """[{
                "musicResponsiveListItemRenderer":{
                  "playlistItemData":{"videoId":"vid1","playlistSetVideoId":"set1"},
                  "flexColumns":[
                    {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Track","navigationEndpoint":{"watchEndpoint":{"videoId":"vid1"}}}]}}},
                    {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"3:49"}]}}}
                  ],
                  "thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"u","width":1,"height":1}]}}},
                  "menu":{"menuRenderer":{"items":[]}}
                }
                }]""",
            )

        val track = parsePlaylistData(header, rows, "PL123", "")?.tracks?.single()

        assertNull(track?.album)
        assertEquals("3:49", track?.duration)
        assertEquals(229, track?.durationSeconds)
    }
}
