package com.nuvio.app.features.livetv.sports

import com.nuvio.app.features.livetv.data.EpgStore
import com.nuvio.app.features.livetv.data.LiveTvDirs
import com.nuvio.app.features.livetv.data.LiveTvFiles
import com.nuvio.app.features.livetv.model.EpgProgram
import com.nuvio.app.features.livetv.model.LiveChannel
import kotlinx.serialization.Serializable
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** Query results are independent of the score feed. A guide write changes the durable revision. */
@Serializable
internal data class CachedSportsGuideRow(val channel: String, val program: EpgProgram)

@Serializable
private data class SportsGuideReadEntry<T>(val stamp: Long, val revision: String, val payload: T)

internal class SportsGuideReadCache private constructor(val revision: String, val channelStamp: Long) {
    companion object {
        private const val DIR = LiveTvDirs.SPORTS
        private const val PREFIX = "guide-query-v1-"
        private const val MAX_ENTRY = 1536 * 1024
        private const val MAX_FILES = 256
        private const val MAX_TOTAL = 24L * 1024 * 1024
        fun open(channels: Collection<LiveChannel>): SportsGuideReadCache? {
            val revision = runCatching { EpgStore.sportsRevision() }.getOrNull() ?: return null
            val stamp = SportsMatchDigest()
            channels.sortedBy { it.key }.forEach { stamp.add(it.key).add(it.name).add(it.group).add(it.groupId).add(it.tvgName) }
            return runCatching { SportsGuideReadCache(revision, stamp.value()) }.getOrNull()
        }
    }

    private val entries = LinkedHashMap<String, Long>()
    private var total = 0L
    var slotHits = 0
        private set
    var slotMisses = 0
        private set
    var candidateHits = 0
        private set
    var candidateMisses = 0
        private set

    init {
        LiveTvFiles.list(DIR).filter { it.startsWith(PREFIX) }
            .sortedBy { LiveTvFiles.lastModified(DIR, it) }.forEach {
                val size = LiveTvFiles.size(DIR, it)
                entries[it] = size
                total += size
            }
        trim(0)
    }

    fun current(): Boolean = runCatching { EpgStore.sportsRevision() == revision }.getOrDefault(false)

    /** Untimed score/state changes cannot invalidate the same exact guide windows and words. */
    fun slotKey(from: Long, to: Long, minStop: Long, words: Collection<String>): Long =
        sportsGuideSlotStamp(channelStamp, from, to, minStop, words)

    fun candidateKey(from: Long, to: Long, shift: Long, leagues: List<League>, words: List<String>): Long =
        SportsMatchDigest().add("candidate").add(channelStamp).add(from).add(to).add(shift)
            .also { d ->
                leagues.forEach { l -> d.add(l.id); l.guideWords.forEach { d.add(it) } }
                words.forEach { d.add(it) }
            }.value()

    private fun name(stamp: Long): String = PREFIX + SportsMatchDigest().add(revision).add(stamp).value().toULong().toString(16) + ".json"

    private fun trim(extra: Long) {
        while ((total + extra > MAX_TOTAL || entries.size >= MAX_FILES) && entries.isNotEmpty()) {
            val (name, size) = entries.entries.first()
            LiveTvFiles.delete(DIR, name)
            entries.remove(name)
            total -= size
        }
    }

    private fun <T> read(stamp: Long, serializer: KSerializer<T>): T? = runCatching {
        val name = name(stamp)
        val size = entries[name] ?: return@runCatching null
        if (size !in 1L..MAX_ENTRY.toLong()) return@runCatching null
        val raw = LiveTvFiles.readSmall(DIR, name) ?: return@runCatching null
        val entry = Json.decodeFromString(SportsGuideReadEntry.serializer(serializer), raw)
        if (entry.stamp != stamp || entry.revision != revision) return@runCatching null
        // Keep reads near the end of the local LRU for the rest of this round.
        entries.remove(name)
        entries[name] = size
        entry.payload
    }.getOrNull()

    private fun <T> write(stamp: Long, serializer: KSerializer<T>, payload: T) {
        runCatching {
            val text = Json.encodeToString(SportsGuideReadEntry.serializer(serializer), SportsGuideReadEntry(stamp, revision, payload))
            if (text.length > MAX_ENTRY) return@runCatching
            val size = text.encodeToByteArray().size.toLong()
            if (size > MAX_ENTRY) return@runCatching
            val name = name(stamp)
            total -= entries.remove(name) ?: 0L
            trim(size)
            LiveTvFiles.writeSmall(DIR, name, text)
            val stored = LiveTvFiles.size(DIR, name)
            if (stored > 0) {
                entries[name] = stored
                total += stored
            }
        }
    }

    fun readSlot(stamp: Long): List<Pair<String, EpgProgram>>? {
        val rows = read(stamp, kotlinx.serialization.builtins.ListSerializer(CachedSportsGuideRow.serializer()))
        if (rows == null) slotMisses++ else slotHits++
        return rows?.map { it.channel to it.program }
    }

    fun writeSlot(stamp: Long, rows: List<Pair<String, EpgProgram>>) {
        // Oversized, very generic slots are still matched normally, just not persisted.
        if (rows.size > 6_000) return
        write(stamp, kotlinx.serialization.builtins.ListSerializer(CachedSportsGuideRow.serializer()), rows.map { CachedSportsGuideRow(it.first, it.second) })
    }

    fun readCandidates(stamp: Long): List<SportsMatcher.GuideCandidate>? {
        val rows = read(stamp, kotlinx.serialization.builtins.ListSerializer(CachedGuideCandidate.serializer()))
        if (rows == null) candidateMisses++ else candidateHits++
        return rows?.map { it.restore() }
    }

    fun writeCandidates(stamp: Long, rows: List<SportsMatcher.GuideCandidate>) {
        if (rows.size > 6_000) return
        write(stamp, kotlinx.serialization.builtins.ListSerializer(CachedGuideCandidate.serializer()),
            rows.map { CachedGuideCandidate(it.group, it.channel, it.program, it.league?.id, it.word) })
    }
}

/** The exact SQL time window and normalized word set; no score or feed timestamp. */
internal fun sportsGuideSlotStamp(channelStamp: Long, from: Long, to: Long, minStop: Long, words: Collection<String>): Long =
    SportsMatchDigest().add("slot").add(channelStamp).add(from).add(to).add(minStop)
        .also { d -> words.distinct().sorted().forEach { d.add(it) } }.value()
