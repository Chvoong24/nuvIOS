package com.nuvio.app.features.livetv.sports

import com.nuvio.app.features.livetv.model.EpgProgram
import kotlinx.serialization.Serializable

/** A short-lived, local-only cache. Old installations without metadata still restore their matches. */
@Serializable
internal data class SportsMatchSnapshot(
    val stamp: Long,
    val madeAt: Long,
    val days: List<CachedGuideDay>,
    val matchesDigest: Long = 0L,
    val version: Int = 1,
) {
    fun reusable(stamp: Long, now: Long, digest: Long): Boolean =
        version == 1 && this.stamp == stamp && matchesDigest == digest &&
            madeAt > 0 && now - madeAt in 0..SPORTS_MATCH_CACHE_MS
}

internal const val SPORTS_MATCH_CACHE_MS = 15 * 60_000L

@Serializable
internal data class CachedGuideDay(val start: Long, val candidates: List<CachedGuideCandidate>)

@Serializable
internal data class CachedGuideCandidate(
    val group: String, val channel: String, val program: EpgProgram, val leagueId: String?, val word: String?,
) {
    fun restore(): SportsMatcher.GuideCandidate =
        SportsMatcher.GuideCandidate(group, channel, program, leagueId?.let(SportsCatalog::league), word)

    companion object {
        fun from(c: SportsMatcher.GuideCandidate) =
            CachedGuideCandidate(c.group, c.channel,
                c.program.copy(description = c.program.description?.take(512), people = emptyList()), c.league?.id, c.word)
    }
}

/** Use stable text rather than process-local object identities; nothing sensitive is written as a key. */
internal class SportsMatchDigest {
    private var hash = 1469598103934665603L
    fun add(value: Any?): SportsMatchDigest {
        val text = value?.toString()
        hash = (hash xor (text?.length?.toLong() ?: -1L)) * 1099511628211L
        text?.forEach { hash = (hash xor it.code.toLong()) * 1099511628211L }
        return this
    }
    fun value(): Long = hash
}

/** Score and clock updates don't change the channel search; schedule and team/broadcast changes do. */
internal fun SportsMatchDigest.event(ev: SportsEvent): SportsMatchDigest {
    add(ev.id).add(ev.leagueId).add(ev.startMs).add(ev.endMs).add(ev.hasTime).add(ev.state.name)
        .add(ev.title).add(ev.subtitle).add(ev.source.name).add(ev.broadcasts).add(ev.word)
    for (side in ev.sides) {
        val t = side.team
        add(t.id).add(t.name).add(t.fullName).add(t.abbr).add(t.location)
    }
    return this
}
