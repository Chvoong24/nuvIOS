package com.nuvio.app.features.livetv.sports

import com.nuvio.app.features.livetv.data.LiveTvKeys
import com.nuvio.app.features.livetv.data.LiveTvPreferencesStore
import com.nuvio.app.features.livetv.data.PrefValue
import com.nuvio.app.features.sharing.SharingCatalog
import com.nuvio.app.features.sharing.SharingPolicy
import com.nuvio.app.features.sharing.SharingRules
import com.nuvio.app.features.sharing.SharingScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SportsRegionSharingTest {
    private class TestStore(initial: Map<String, PrefValue>) : LiveTvPreferencesStore() {
        init { installPersistence(load = { initial }, save = {}) }
    }

    private val field get() = SharingCatalog.fields.single {
        it.owner == "live" && it.key == LiveTvKeys.sports && it.path == listOf("channelRegion")
    }

    private fun TestStore.region() = SportsSettings.fromJson(sportsSettingsNow()).channelRegion
    private fun TestStore.flowRegion() = runBlocking { SportsSettings.fromJson(sportsSettingsJson.first()).channelRegion }
    private fun TestStore.pick(region: String) =
        editSportsSettings { raw -> editSportsSettingsJson(raw) { it.copy(channelRegion = region) } }

    @Test fun regionChoiceUsesSharedSlotAndIsVisibleOnBothProfiles() {
        try {
            SharingPolicy.install(SharingRules().withScope(field, 1, SharingScope.ALL_PROFILES).encode()) { true }
            val store = TestStore(mapOf(
                LiveTvKeys.sports to PrefValue.Str("""{"channelRegion":"","hideScores":true}"""),
                "${LiveTvKeys.sports}_all" to PrefValue.Str("""{"channelRegion":""}"""),
            ))
            store.pick("EN")
            assertEquals("EN", store.region())
            assertEquals("EN", store.flowRegion())
            assertTrue(SportsSettings.fromJson(store.sportsSettingsNow()).hideScores)
            store.onProfileChanged(2)
            assertEquals("EN", store.region())
            assertEquals("EN", store.flowRegion())
            store.pick("")
            store.onProfileChanged(1)
            assertEquals("", store.region())
        } finally { SharingPolicy.install(null) { true } }
    }

    @Test fun individualRegionSelectionDoesNotChangeOtherProfile() {
        try {
            SharingPolicy.install(SharingRules().withScope(field, 1, SharingScope.THIS_PROFILE)
                .withScope(field, 2, SharingScope.THIS_PROFILE).encode()) { true }
            val store = TestStore(mapOf(
                LiveTvKeys.sports to PrefValue.Str("""{"channelRegion":""}"""),
                "${LiveTvKeys.sports}_p1" to PrefValue.Str("""{"channelRegion":""}"""),
                "${LiveTvKeys.sports}_p2" to PrefValue.Str("""{"channelRegion":"US"}"""),
            ))
            store.pick("EN")
            assertEquals("EN", store.region())
            assertEquals("EN", store.flowRegion())
            store.onProfileChanged(2)
            assertEquals("US", store.region())
            store.pick("UK")
            assertEquals("UK", store.flowRegion())
            store.onProfileChanged(1)
            assertEquals("EN", store.region())
        } finally { SharingPolicy.install(null) { true } }
    }

    @Test fun legacyRegionSelectionStillWorksWithoutExplicitSharing() {
        try {
            SharingPolicy.install(null) { true }
            val store = TestStore(mapOf(LiveTvKeys.sports to PrefValue.Str("""{"channelRegion":""}""")))
            store.pick("EN")
            assertEquals("EN", store.region())
            assertEquals("EN", store.flowRegion())
        } finally { SharingPolicy.install(null) { true } }
    }
}
