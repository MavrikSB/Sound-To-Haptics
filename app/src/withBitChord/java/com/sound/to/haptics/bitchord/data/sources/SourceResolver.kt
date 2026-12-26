package com.sound.to.haptics.bitchord.data.sources

import com.sound.to.haptics.bitchord.data.TrackLog
import com.sound.to.haptics.bitchord.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull

object SourceResolver {
    private const val TAG = "BitChord"

    fun requestFor(ceilingKbps: Int): StreamRequest =
        if (ceilingKbps == Int.MAX_VALUE) StreamRequest.Lossless else StreamRequest.Capped(ceilingKbps)

    suspend fun forDownload(
        target: TrackMatcher.Target,
        request: StreamRequest,
        sources: List<MusicSource>,
        driftSec: Int = UPGRADE_DRIFT_SEC,
        keep: suspend (SourceStream) -> SourceStream? = { it },
        budgetMs: Long? = null,
    ): SourceStream? = coroutineScope {
        if (target.title.isBlank() || target.durationSec == null || target.isVideo) return@coroutineScope null
        if (request !is StreamRequest.Lossless) return@coroutineScope null
        val until = budgetMs?.let { System.nanoTime() + it * 1_000_000 }
        val ranked = sources.filter { it.kind != SourceKind.YOUTUBE }
        if (ranked.isEmpty()) return@coroutineScope null
        val sharedArtist = target.artist.isNotBlank()

        val bitExact = ranked.filter { it.kind.canServeLossless }
        val elsewhere = ranked - bitExact.toSet()

        val elsewhereBest = async {
            bestAcross(
                elsewhere,
                target,
                StreamRequest.Best,
                waitForAll = true,
                strictLength = true,
                requireSharedArtist = sharedArtist,
                driftSec = driftSec,
                checkFileLength = true,
                looseLength = true,
                refine = { _, stream -> keep(stream) },
                timeoutMs = budgetMs,
            )
        }

        val bitExactRuns = bitExact.map { source ->
            source to async {
                matchAndStream(
                    source,
                    target,
                    request,
                    waitForAll = true,
                    strictLength = true,
                    requireSharedArtist = sharedArtist,
                    driftSec = driftSec,
                    checkFileLength = true,
                    looseLength = true,
                )?.let { keep(it) }
            }
        }

        var best: Pair<MusicSource, SourceStream>? = null
        try {
            for ((source, run) in bitExactRuns) {
                val stream = when {
                    run.isCompleted || until == null -> run.await()
                    else -> withTimeoutOrNull(remainingMs(until)) { run.await() }.also {
                        if (it == null && !run.isCompleted) {
                            TrackLog.w(TAG, "${source.displayName} ran out of lookup time")
                        }
                    }
                } ?: continue
                if (stream.format.isLossless == true) {
                    TrackLog.d(TAG, "source: '${target.title}' from ${source.displayName} at ${stream.format.summary}")
                    elsewhereBest.cancel()
                    return@coroutineScope stream
                }
                TrackLog.d(TAG, "${source.displayName} offered ${stream.format.summary}; not lossless")
                if (isBetter(stream.format, best?.second?.format)) best = source to stream
            }
        } finally {
            bitExactRuns.forEach { (_, run) -> run.cancel() }
        }

        elsewhereBest.await()?.let { (source, stream) ->
            if (isBetter(stream.format, best?.second?.format)) best = source to stream
        }
        val (winner, chosen) = best?.takeIf { beatsYouTubeAac(it.second.format) } ?: run {
            best?.let { (source, stream) ->
                TrackLog.d(
                    TAG,
                    "best offered for '${target.title}' is ${source.displayName}'s ${stream.format.summary}; " +
                        "taking YouTube over that",
                )
            }
            return@coroutineScope null
        }
        TrackLog.d(TAG, "source: '${target.title}' from ${winner.displayName} at ${chosen.format.summary}, over YouTube")
        chosen
    }

    internal fun beatsYouTubeAac(candidate: StreamFormat): Boolean =
        (candidate.kbps ?: 0) > YOUTUBE_BEST_AAC_KBPS

    internal suspend fun bestAcross(
        sources: List<MusicSource>,
        target: TrackMatcher.Target,
        request: StreamRequest,
        waitForAll: Boolean = false,
        strictLength: Boolean = false,
        requireSharedArtist: Boolean = false,
        driftSec: Int = UPGRADE_DRIFT_SEC,
        checkFileLength: Boolean = false,
        looseLength: Boolean = false,
        refine: suspend (MusicSource, SourceStream) -> SourceStream? = { _, stream -> stream },
        timeoutMs: Long? = null,
        accept: (MusicSource, SourceStream) -> Boolean = { _, _ -> true },
    ): Pair<MusicSource, SourceStream>? = coroutineScope {
        val until = timeoutMs?.let { System.nanoTime() + it * 1_000_000 }
        val rank = sources.withIndex().associate { (index, source) -> source to index }
        val running: MutableList<Deferred<Pair<MusicSource, SourceStream?>>> = sources
            .map { source ->
                async {
                    source to matchAndStream(
                        source,
                        target,
                        request,
                        waitForAll,
                        strictLength,
                        requireSharedArtist,
                        driftSec,
                        checkFileLength,
                        looseLength,
                    )?.let { refine(source, it) }
                }
            }
            .toMutableList()
        var best: Pair<MusicSource, SourceStream>? = null
        try {
            while (running.isNotEmpty()) {
                val awaiting = suspend {
                    select {
                        running.forEach { candidate -> candidate.onAwait { candidate } }
                    }
                }
                val first = if (until == null) {
                    awaiting()
                } else {
                    withTimeoutOrNull(remainingMs(until)) { awaiting() } ?: break
                }
                val ready = listOf(first) + running.filter { it !== first && it.isCompleted }
                running -= ready.toSet()
                for (done in ready) {
                    val (source, stream) = done.await()
                    if (stream == null) continue
                    if (!accept(source, stream)) continue
                    val held = best
                    val wins = held == null || isBetter(stream.format, held.second.format) ||
                        (!isBetter(held.second.format, stream.format) && rank.getValue(source) < rank.getValue(held.first))
                    if (wins) best = source to stream
                }
                if (best != null && !waitForAll) break
            }
        } finally {
            running.forEach { it.cancel() }
        }
        best
    }

    private suspend fun matchAndStream(
        source: MusicSource,
        target: TrackMatcher.Target,
        request: StreamRequest,
        waitForAll: Boolean = false,
        strictLength: Boolean = false,
        requireSharedArtist: Boolean = false,
        driftSec: Int = UPGRADE_DRIFT_SEC,
        checkFileLength: Boolean = false,
        looseLength: Boolean = false,
    ): SourceStream? {
        val strict = strictLength && target.durationSec != null
        suspend fun open(matches: List<Song>, lengthSec: Int) = streamBest(
            source,
            matches,
            target,
            request,
            sameLengthSec = if (strict) maxOf(SAME_RECORDING_SEC, lengthSec) else SAME_RECORDING_SEC,
            compareRows = waitForAll,
            checkFileLength = checkFileLength,
            slackSec = lengthSec,
        )
        var offLength = emptyList<Song>()
        for (query in TrackMatcher.queries(target)) {
            val candidates = attempt(source) {
                source.search(query, limit = MATCH_CANDIDATES, waitForAll = waitForAll, request = request)
            } ?: return null
            var matches = TrackMatcher.ranked(candidates, target)
            if (requireSharedArtist) {
                matches = matches.filter { TrackMatcher.sharesArtist(target.artist, it.artist) }
            }
            val sameLength = if (strict) matches.filter { TrackMatcher.withinSeconds(it, target, driftSec) } else emptyList()
            if (sameLength.isNotEmpty()) return open(sameLength, driftSec)
            if (source.kind == SourceKind.JIOSAAVN && TrackMatcher.hasConflictingAlbums(matches, target)) {
                val canonical = TrackMatcher.uniquelyMostCreditedCloseMatch(matches, target)
                if (canonical == null) {
                    TrackLog.w(TAG, "${source.displayName} returned conflicting albums for '${target.title}'; refusing to guess")
                    continue
                }
                matches = listOf(canonical)
            }
            if (strict) {
                TrackLog.d(TAG, "${source.displayName}: ${matches.size} match(es) for '${target.title}' outside ±${driftSec}s of ${target.durationSec}s")
                if (looseLength && offLength.isEmpty()) {
                    offLength = matches
                        .filter { TrackMatcher.sameTitle(it, target) && TrackMatcher.withinSeconds(it, target, TrackMatcher.DURATION_LIMIT_SEC) }
                        .sortedBy { TrackMatcher.secondsApart(it, target) }
                }
                continue
            }
            if (matches.isEmpty()) continue
            return open(matches, driftSec)
        }
        return if (offLength.isEmpty()) null else open(offLength, TrackMatcher.DURATION_LIMIT_SEC)
    }

    internal fun preferred(
        matches: List<Song>,
        target: TrackMatcher.Target,
        wantsLossless: Boolean,
        sameLengthSec: Int = SAME_RECORDING_SEC,
    ): List<Song> {
        val sameLength = matches.filter { TrackMatcher.withinSeconds(it, target, sameLengthSec) }
        val eligible = sameLength.ifEmpty { matches }
        if (!wantsLossless) return eligible
        return eligible.sortedByDescending {
            when {
                it.sourceQuality != ModuleSource.LOSSLESS -> 0
                it.sourceHiRes -> 2
                else -> 1
            }
        }
    }

    private suspend fun streamBest(
        source: MusicSource,
        matches: List<Song>,
        target: TrackMatcher.Target,
        request: StreamRequest,
        sameLengthSec: Int,
        compareRows: Boolean,
        checkFileLength: Boolean,
        slackSec: Int,
    ): SourceStream? {
        val wantsLossless = request is StreamRequest.Lossless
        val ordered = preferred(matches, target, wantsLossless, sameLengthSec)
        var settleFor: SourceStream? = null
        var best: SourceStream? = null
        for (match in ordered.take(STREAM_ATTEMPTS)) {
            if (best != null && match.sourceQuality != ModuleSource.LOSSLESS) break
            val trackId = SourceRegistry.parseTrackKey(match.videoId)?.second ?: match.videoId
            val opened = attempt(source) { source.stream(trackId, request) } ?: continue
            val stream = opened.copy(
                durationSec = TrackMatcher.secondsOf(match.durationText),
                sourceConfigId = source.configId,
            )
            if (checkFileLength && cutShort(source, match, stream, target, slackSec)) continue
            val served = stream.format
            if (!wantsLossless || served.isLossless == true || served.statesNothingLossy) {
                TrackLog.d(
                    TAG,
                    "${source.displayName} matched '${match.title}' by '${match.artist}' " +
                        "album='${match.albumName ?: "?"}' duration=${match.durationText ?: "?"} → ${served.summary}",
                )
                if (!compareRows) return stream
                if (best == null || isBetter(stream.format, best.format)) best = stream
                continue
            }
            settleFor = betterOf(settleFor, stream.copy(belowRequest = true))
        }
        return best ?: settleFor
    }

    private suspend fun cutShort(
        source: MusicSource,
        match: Song,
        stream: SourceStream,
        target: TrackMatcher.Target,
        slackSec: Int,
    ): Boolean {
        val expectedSec = target.durationSec ?: TrackMatcher.secondsOf(match.durationText) ?: return false
        if (StreamContainer.isManifest(stream.url)) return false
        val bytes = StreamLengthProbe.bytesOf(stream) ?: return false
        if (!StreamLengthProbe.tooShort(bytes, stream.format, expectedSec, slackSec)) return false
        TrackLog.w(
            TAG,
            "${source.displayName} served ${bytes / 1024}kB of ${stream.format.summary} for " +
                "'${match.title}', too little to hold ${expectedSec}s; looking further",
        )
        return true
    }

    internal fun isBetter(candidate: StreamFormat, current: StreamFormat?): Boolean {
        if (current == null) return true
        if (candidate.isDolbyAtmos != current.isDolbyAtmos) return candidate.isDolbyAtmos
        if (candidate.isLossless != current.isLossless) return candidate.isLossless == true
        if (candidate.isLossless == true) {
            val depth = (candidate.bitDepth ?: 0).compareTo(current.bitDepth ?: 0)
            if (depth != 0) return depth > 0
            val rate = (candidate.sampleRateHz ?: 0).compareTo(current.sampleRateHz ?: 0)
            if (rate != 0) return rate > 0
        }
        return (candidate.kbps ?: 0) > (current.kbps ?: 0)
    }

    private fun betterOf(current: SourceStream?, candidate: SourceStream): SourceStream =
        if (current == null || isBetter(candidate.format, current.format)) candidate else current

    private val StreamFormat.statesNothingLossy: Boolean
        get() = isLossless == null && kbps == null

    private fun remainingMs(until: Long): Long =
        ((until - System.nanoTime()) / 1_000_000).coerceAtLeast(0)

    private suspend fun <T> attempt(source: MusicSource, block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        TrackLog.w(TAG, "${source.displayName} failed: ${e.javaClass.simpleName}: ${e.message}")
        null
    }

    private const val MATCH_CANDIDATES = 15

    private const val STREAM_ATTEMPTS = 3

    private const val UPGRADE_DRIFT_SEC = 2

    private const val SAME_RECORDING_SEC = 3

    private const val YOUTUBE_BEST_AAC_KBPS = 256
}
