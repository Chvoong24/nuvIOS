package com.nuvio.app.features.livetv.sports

/**
 * The input is already ordered by match priority. A Home row may need a score
 * now, but should not start a whole catalogue refresh just to display it.
 */
internal fun List<League>.backgroundScoreBatch(
    priorityIds: Set<String>,
    homeSources: Set<String>,
    startup: Boolean,
): List<League> {
    val (priority, others) = partition { it.id in priorityIds || "league:${it.id}" in homeSources }
    val (forRows, background) = others.partition { "" in homeSources || "sport:${it.sport.name}" in homeSources }
    val remaining = if (startup) forRows else forRows + background
    return priority + remaining.take(BackgroundLeagueBatchSize)
}

private const val BackgroundLeagueBatchSize = 8

/** One due league, classified from the latest scoreboard rather than from its catalogue position. */
internal data class SportsScoreWork(
    val league: League,
    val urgent: Boolean,
    val force: Boolean,
    val priority: Int,
    val lastFetchedAt: Long,
)

/**
 * Reserve one slot for live/requested scores; allow two live jobs whenever capacity permits.
 * Backfill up to three catalogue leagues without exceeding four requests in flight.
 * The caller owns each running job until it completes, including if its priority has changed.
 * No league may be dispatched twice. The input has already been sorted by priority and age.
 */
internal fun sportsScoreSlots(
    due: List<SportsScoreWork>,
    running: Map<String, Boolean>,
    backgroundBudget: Int = Int.MAX_VALUE,
): List<SportsScoreWork> {
    val available = due.filter { it.league.id !in running }.distinctBy { it.league.id }
    val capacity = (4 - running.size).coerceAtLeast(0)
    val liveSlots = (2 - running.values.count { it }).coerceIn(0, capacity)
    val live = available.filter { it.urgent }.take(liveSlots)
    val catalogueSlots = (3 - running.values.count { !it }).coerceIn(0, capacity - live.size)
    var quietBudget = backgroundBudget
    val catalogue = available.filterNot { it.urgent }.filter {
        it.force || it.priority >= 4 || (quietBudget > 0).also { allowed -> if (allowed) quietBudget-- }
    }
    return live + catalogue.take(catalogueSlots)
}
