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
}
