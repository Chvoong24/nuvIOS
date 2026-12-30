package com.nuvio.app.features.livetv

import com.nuvio.app.features.livetv.model.EpgProgram
import com.nuvio.app.features.livetv.sports.CachedGuideCandidate
import com.nuvio.app.features.livetv.sports.CachedGuideDay
import com.nuvio.app.features.livetv.sports.GameState
import com.nuvio.app.features.livetv.sports.SPORTS_MATCH_CACHE_MS
import com.nuvio.app.features.livetv.sports.Side
import com.nuvio.app.features.livetv.sports.SportsEvent
import com.nuvio.app.features.livetv.sports.SportsMatchDigest
import com.nuvio.app.features.livetv.sports.SportsMatchSnapshot
import com.nuvio.app.features.livetv.sports.TeamInfo
import com.nuvio.app.features.livetv.sports.event
import com.nuvio.app.features.livetv.sports.sportsGuideSlotStamp
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SportsMatchCacheTest {
    private val now = 1_800_000_000_000L

    @Test fun onlyMatchingFreshSnapshotIsReusable() {
        val snapshot = SportsMatchSnapshot(12, now, emptyList(), matchesDigest = 34)
        assertTrue(snapshot.reusable(12, now + 1, 34))
        assertFalse(snapshot.reusable(13, now + 1, 34))
        assertFalse(snapshot.reusable(12, now + 1, 35))
        assertFalse(snapshot.reusable(12, now + SPORTS_MATCH_CACHE_MS + 1, 34))
        assertFalse(snapshot.reusable(12, now - 1, 34))
        assertFalse(snapshot.copy(version = 0).reusable(12, now, 34))
    }

    @Test fun scoresDoNotInvalidateButNetworkOrScheduleChangesDo() {
        val team = TeamInfo("soccer/eng.1", "1", "Ipswich", "Ipswich Town", "IPS", null, null, null, null)
        val side = Side(team, "1", null, false, true)
        val event = SportsEvent("match", "soccer/eng.1", now, true, GameState.LIVE,
            "Ipswich vs Chelsea", null, "HT", null, side, broadcasts = listOf("Sky Sports"))
        fun digest(e: SportsEvent) = SportsMatchDigest().event(e).value()
        assertEquals(digest(event), digest(event.copy(home = side.copy(score = "2"), status = "70'")))
        assertNotEquals(digest(event), digest(event.copy(broadcasts = listOf("TNT Sports"))))
        assertNotEquals(digest(event), digest(event.copy(startMs = now + 1000)))
    }

    @Test fun guideSlotCacheDependsOnWindowWordsAndChannelsNotOrder() {
        val key = sportsGuideSlotStamp(10, now, now + 3_600_000, now, listOf("darts", "ipswich"))
        assertEquals(key, sportsGuideSlotStamp(10, now, now + 3_600_000, now, listOf("ipswich", "darts", "darts")))
        assertNotEquals(key, sportsGuideSlotStamp(11, now, now + 3_600_000, now, listOf("darts", "ipswich")))
        assertNotEquals(key, sportsGuideSlotStamp(10, now, now + 3_600_001, now, listOf("darts", "ipswich")))
        assertNotEquals(key, sportsGuideSlotStamp(10, now, now + 3_600_000, now, listOf("darts")))
    }

    @Test fun guideOnlyEventsRetainTheirProgrammeEvidenceAcrossRestart() {
        val programme = EpgProgram(now, now + 300_000, "Live Darts", "Final", stalkerProgramId = "42", stalkerArchiveAvailable = true)
        val snapshot = SportsMatchSnapshot(12, now, listOf(CachedGuideDay(now,
            listOf(CachedGuideCandidate("group", "channel", programme, "guide/darts", null)))), matchesDigest = 34)
        val raw = Json.encodeToString(SportsMatchSnapshot.serializer(), snapshot)
        val restored = Json.decodeFromString(SportsMatchSnapshot.serializer(), raw)
        assertEquals(snapshot, restored)
        assertEquals(programme, restored.days.single().candidates.single().restore().program)
    }
}
