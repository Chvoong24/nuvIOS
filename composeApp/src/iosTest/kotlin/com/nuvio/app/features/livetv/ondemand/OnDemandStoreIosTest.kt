package com.nuvio.app.features.livetv.ondemand

import platform.Foundation.NSUUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
}
