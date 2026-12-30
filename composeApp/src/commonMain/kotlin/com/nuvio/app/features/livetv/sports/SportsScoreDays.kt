package com.nuvio.app.features.livetv.sports

/** A successfully parsed day; null means the feed selected the dates itself. */
internal data class ScoreDayReply(val day: String?, val raw: String, val games: List<SportsEvent>)

/** Live dates first (including games crossing midnight), today's date next. */
internal fun prioritiseScoreDays(
    days: List<String>, known: List<SportsEvent>, now: Long, dayOf: (Long) -> String,
): List<String> {
    val activeDays = known.filter {
        it.state == GameState.LIVE ||
            (it.state == GameState.PRE && it.startMs in (now - 15 * 60_000L)..(now + 10 * 60_000L))
    }.mapTo(HashSet()) { dayOf(it.startMs) }
    val today = dayOf(now)
    return days.sortedBy { day ->
        when {
            day in activeDays -> 0
            day == today -> 1
            else -> 2
        }
    }
}

/**
 * A reply for a day replaces that day, including a genuinely empty answer.
 * Unanswered dates in the requested window remain visible until their own answer arrives.
 * Adapted from upstream Mobile partial-feed retention (d757b8929).
 */
internal fun mergeScoreDays(
    replies: List<ScoreDayReply>, wanted: List<String>, before: List<SportsEvent>,
    dayOf: (Long) -> String,
): List<SportsEvent> {
    val fresh = replies.flatMap { it.games }.distinctBy { it.id }
    val covered = replies.flatMapTo(HashSet()) { reply ->
        if (reply.day != null) listOf(reply.day) else reply.games.map { dayOf(it.startMs) }
    }
    val missing = wanted.filterNot { it in covered }.toSet()
    val ids = fresh.mapTo(HashSet()) { it.id }
    return (fresh + before.filter { it.id !in ids && dayOf(it.startMs) in missing })
        .sortedBy { it.startMs }
}
