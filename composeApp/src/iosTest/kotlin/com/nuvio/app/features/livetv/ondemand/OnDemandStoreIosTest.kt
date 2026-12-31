package com.nuvio.app.features.livetv.ondemand

import platform.Foundation.NSUUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OnDemandStoreIosTest {
    @Test
    fun savedCategoriesRetainProviderOrderAndTitlePresenceIsScopedToPlaylistAndKind() {
        val playlistId = "fixture-${NSUUID().UUIDString}"
        val otherId = "fixture-${NSUUID().UUIDString}"
        val categories = listOf("20" to "Second alphabetically", "1" to "First alphabetically")
        val item = VodItem(
            playlistId, VodKind.MOVIE, "movie", "Fixture movie", null, "20",
            "mp4", null, 2026, null, 1L,
        )
        try {
            assertFalse(OnDemandStore.hasTitles(playlistId, VodKind.MOVIE))
            OnDemandStore.replace(playlistId, VodKind.MOVIE, categories, sequenceOf(item))
            assertEquals(categories, OnDemandStore.savedCategories(playlistId, VodKind.MOVIE))
            assertTrue(OnDemandStore.hasTitles(playlistId, VodKind.MOVIE))
            assertFalse(OnDemandStore.hasTitles(playlistId, VodKind.SERIES))
            assertFalse(OnDemandStore.hasTitles(otherId, VodKind.MOVIE))
            assertEquals(emptyList(), OnDemandStore.savedCategories(otherId, VodKind.MOVIE))
            OnDemandStore.replace(playlistId, VodKind.MOVIE, emptyList(), emptySequence())
            assertFalse(OnDemandStore.hasTitles(playlistId, VodKind.MOVIE))
        } finally {
            OnDemandStore.replace(playlistId, VodKind.MOVIE, emptyList(), emptySequence())
        }
    }
    @Test
    fun partialImportKeepsUnlistedTitlesUntilCompleteCatalogArrives() {
        val playlistId = "fixture-${NSUUID().UUIDString}"
        val categories = listOf("5" to "Films", "6" to "More")
        val first = VodItem(playlistId, VodKind.MOVIE, "old", "Fixture old", null, "5", "mp4", null, 2026, null, 1L)
        val second = first.copy(id = "new", name = "Fixture new", categoryId = "6")
        try {
            OnDemandStore.replace(playlistId, VodKind.MOVIE, categories, sequenceOf(first))
            OnDemandStore.replace(playlistId, VodKind.MOVIE, categories, sequenceOf(second), keepUnlisted = true)
            assertNotNull(OnDemandStore.item(playlistId, VodKind.MOVIE, first.id))
            assertNotNull(OnDemandStore.item(playlistId, VodKind.MOVIE, second.id))
            OnDemandStore.replace(playlistId, VodKind.MOVIE, categories, sequenceOf(second))
            assertNull(OnDemandStore.item(playlistId, VodKind.MOVIE, first.id))
            assertNotNull(OnDemandStore.item(playlistId, VodKind.MOVIE, second.id))
        } finally {
            OnDemandStore.replace(playlistId, VodKind.MOVIE, emptyList(), emptySequence())
        }
    }

    @Test
    fun tidySavedPageRestoresOnlyVisibleTitlesFromTheSelectedPlaylist() {
        val playlist = "fixture-${NSUUID().UUIDString}"
        val other = "fixture-${NSUUID().UUIDString}"
        val first = VodItem(playlist, VodKind.MOVIE, "one", "Fixture one", null, "5", "mp4", null, 2026, null, 1L)
        val second = first.copy(id = "two", name = "Fixture two", categoryId = "6")
        val unrelated = first.copy(playlistId = other, name = "Other source")
        try {
            OnDemandStore.replace(playlist, VodKind.MOVIE, listOf("5" to "Films", "6" to "More films"), sequenceOf(first, second))
            OnDemandStore.replace(other, VodKind.MOVIE, listOf("5" to "Films"), sequenceOf(unrelated))
            val restored = OnDemandStore.tidyByUid(VodKind.MOVIE, listOf(first.uid, second.uid, unrelated.uid, first.uid),
                setOf(playlist), setOf("movie:$playlist:6"))
            assertEquals(listOf(first.uid), restored.map { it.uid })
        } finally {
            OnDemandStore.replace(playlist, VodKind.MOVIE, emptyList(), emptySequence())
            OnDemandStore.replace(other, VodKind.MOVIE, emptyList(), emptySequence())
        }
    }

}
