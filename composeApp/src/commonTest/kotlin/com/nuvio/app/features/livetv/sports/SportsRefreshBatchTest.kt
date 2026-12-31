package com.nuvio.app.features.livetv.sports

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SportsRefreshBatchTest {
    private val leagues = (1..200).map { index ->
        League("league-$index", if (index % 2 == 0) Sport.HOCKEY else Sport.FOOTBALL, "League", "L")
    }

    @Test
    fun noStartupSweepWithoutRowsAndPriorityLeaguesAlwaysWin() {
        assertTrue(leagues.backgroundScoreBatch(emptySet(), emptySet(), startup = true).isEmpty())
        val selected = leagues.backgroundScoreBatch(setOf("league-99"), setOf("league:league-150"), startup = true)
        assertEquals(listOf(leagues[98], leagues[149]), selected)
    }

    @Test
    fun broadHomeRowsOnlyFetchOneBatchAndKeepMatchPriority() {
        val selected = leagues.backgroundScoreBatch(setOf("league-200"), setOf("sport:HOCKEY"), startup = true)
        assertEquals(listOf(leagues.last()) + leagues.filter { it.sport == Sport.HOCKEY }.take(8), selected)
        assertEquals(leagues.take(8), leagues.backgroundScoreBatch(emptySet(), setOf(""), startup = true))
    }

    @Test
    fun laterRoundsBackfillOtherDueLeaguesWithoutRepeatingTheSameLeague() {
        val selected = leagues.backgroundScoreBatch(setOf("league-2"), setOf("league:league-2"), startup = false)
        assertEquals(listOf(leagues[1], leagues[0]) + leagues.drop(2).take(7), selected)
        val pending = leagues - selected.toSet()
        assertEquals(leagues.drop(9).take(8), pending.backgroundScoreBatch(emptySet(), emptySet(), startup = false))
    }
}

class SportsScoreSlotsTest {
    private fun work(id: Int, urgent: Boolean = false, force: Boolean = false) = SportsScoreWork(
        League("league-$id", Sport.FOOTBALL, "League $id", "L"), urgent, force, 0, 0L,
    )

    @Test
    fun catalogueSweepCannotOccupyLiveSlots() {
        val cold = (1..218).map { work(it) }
        val initial = sportsScoreSlots(cold, emptyMap())
        assertEquals(cold.take(3), initial)

        val live = work(220, urgent = true)
        val running = initial.associate { it.league.id to it.urgent }
        assertEquals(listOf(live), sportsScoreSlots(cold + live, running))
    }

    @Test
    fun completionOfOneLiveRequestDoesNotWaitForAnotherOrForCatalogue() {
        val live = (221..224).map { work(it, urgent = true) }
        val cold = (1..218).map { work(it) }
        val initial = sportsScoreSlots(live + cold, emptyMap())
        assertEquals(live.take(2) + cold.take(2), initial)
        // One live call finishes; the other and both catalogue calls are still waiting.
        val running = initial.drop(1).associate { it.league.id to it.urgent }
        assertEquals(listOf(live[2]), sportsScoreSlots(live.drop(1) + cold, running))
    }

    @Test
    fun backgroundBudgetNeverDefersLiveManualOrFollowedLeagues() {
        val cold = work(1)
        val manual = work(2, force = true)
        val followed = work(3).copy(priority = 4)
        val live = work(4, urgent = true)
        assertEquals(listOf(live, manual, followed), sportsScoreSlots(listOf(cold, manual, followed, live), emptyMap(), 0))
    }

    @Test
    fun reprioritisedRunningLeagueAndManualRefreshDoNotDuplicateARequest() {
        val cold = work(1)
        val nowLive = cold.copy(urgent = true, force = true)
        val other = work(2, urgent = true, force = true)
        val running = mapOf(cold.league.id to false)
        assertEquals(listOf(other), sportsScoreSlots(listOf(nowLive, other, other), running))
    }
}
