package com.nuvio.app.features.livetv

import com.nuvio.app.features.livetv.sports.GameState
import com.nuvio.app.features.livetv.sports.ScoreDayReply
import com.nuvio.app.features.livetv.sports.SportsEvent
import com.nuvio.app.features.livetv.sports.mergeScoreDays
import com.nuvio.app.features.livetv.sports.prioritiseScoreDays
import kotlin.test.Test
import kotlin.test.assertEquals

class SportsScoreDaysTest {
    private fun game(id: String, day: Long, state: GameState = GameState.POST) =
        SportsEvent(id, "nba", day, true, state, id, null, null, null, null)
    private val days = listOf("1", "2", "3")
    private val dayOf = { ms: Long -> ms.toString() }
    private val saved = listOf(game("old-yesterday", 1), game("old-today", 2), game("old-tomorrow", 3))
    private fun reply(day: String?, vararg games: SportsEvent) = ScoreDayReply(day, "", games.toList())

    @Test
    fun todayIsFetchedFirst() {
        assertEquals(listOf("2", "1", "3"), prioritiseScoreDays(days, saved, 2L, dayOf))
    }

    @Test
    fun overnightLiveGameTakesPriority() {
        assertEquals(listOf("1", "2", "3"), prioritiseScoreDays(days, listOf(game("live", 1, GameState.LIVE)), 2L, dayOf))
    }

    @Test
    fun todaysScoreCanPublishWhileOtherDaysAreWaiting() {
        val today = reply("2", game("new-today", 2, GameState.LIVE))
        assertEquals(listOf("old-yesterday", "new-today", "old-tomorrow"),
            mergeScoreDays(listOf(today), days, saved, dayOf).map { it.id })
        assertEquals(listOf("new-today", "old-tomorrow"),
            mergeScoreDays(listOf(today, reply("1")), days, saved, dayOf).map { it.id })
    }

    @Test
    fun defaultReplyKeepsMissingDatesAndDeduplicatesGames() {
        assertEquals(listOf("old-yesterday", "new-today", "old-tomorrow"),
            mergeScoreDays(listOf(reply(null, game("new-today", 2), game("new-today", 2))),
                days, saved, dayOf).map { it.id })
    }
}
