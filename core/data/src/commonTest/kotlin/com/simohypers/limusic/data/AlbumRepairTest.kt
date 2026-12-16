package com.simohypers.limusic.data

import com.simohypers.limusic.data.parser.isDurationText
import isRepairableAlbumName
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AlbumRepairTest {
    @Test
    fun durationPlaceholdersAreNotUsableAlbumNames() {
        val durations =
            listOf(
                "3:49",
                "03:49",
                "1:23:45",
                "12:34:56",
                "3.49",
                "03.49",
                "1.23.45",
                "12.34.56",
            )
        durations.forEach { duration ->
            assertTrue(isDurationText(duration), duration)
            assertFalse(isRepairableAlbumName(duration), duration)
        }
        assertFalse(isRepairableAlbumName(""))
        assertFalse(isRepairableAlbumName("   "))
        assertFalse(isRepairableAlbumName("Album"))
    }

    @Test
    fun realAlbumNamesRemainRepairable() {
        listOf(
            "All Our Gods Have Abandoned Us",
            "Album 2",
            "2024",
            "1.2",
            "1.2M views",
            "3:4",
        ).forEach { album ->
            assertFalse(isDurationText(album), album)
            assertTrue(isRepairableAlbumName(album), album)
        }
    }
}
