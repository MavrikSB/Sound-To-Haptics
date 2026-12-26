package com.sound.to.haptics.bitchord.data.sources

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull

object SourceRace {
    class Pace(
        val spareAfterMs: Long = 3_000L,
        val spareAfterFoundMs: Long = 10_000L,
        val lookupMs: Long = 8_000L,
        val foundMs: Long = 20_000L,
    )

    class Result<T>(val value: T, val gaveUpOnBetter: Boolean)

    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun <T : Any> run(
        scope: CoroutineScope,
        better: suspend (onFound: () -> Unit) -> T?,
        spare: suspend () -> T,
        discard: (T) -> Unit = {},
        pace: Pace = Pace(),
    ): Result<T> {
        val begun = System.nanoTime()
        val found = java.util.concurrent.atomic.AtomicBoolean(false)
        val first = scope.async { better { found.set(true) } }
        var second: Deferred<T>? = null
        var kept: Deferred<T?>? = null

        suspend fun waitForFirst(untilMs: Long): T? {
            val left = untilMs - (System.nanoTime() - begun) / 1_000_000
            return if (left > 0) withTimeoutOrNull(left) { first.await() } else null
        }

        suspend fun waitForFirst(searchingMs: Long, loadingMs: Long): T? =
            waitForFirst(searchingMs) ?: if (!first.isCompleted && found.get()) waitForFirst(loadingMs) else null

        fun keep(value: T, from: Deferred<T?>, gaveUp: Boolean = false): Result<T> {
            kept = from
            return Result(value, gaveUp)
        }

        try {
            waitForFirst(pace.spareAfterMs, pace.spareAfterFoundMs)?.let { return keep(it, first) }
            val fallback = scope.async { spare() }
            second = fallback
            if (!first.isCompleted) select { first.onJoin {}; fallback.onJoin {} }
            if (first.isCompleted) first.await()?.let { return keep(it, first) }
            val plain = runCatching { fallback.await() }.getOrElse { failure ->
                kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.let { if (it.isCancelled) throw failure }
                return keep(first.await() ?: throw failure, first)
            }
            waitForFirst(pace.lookupMs, pace.foundMs)?.let { return keep(it, first) }
            return keep(plain, fallback, gaveUp = !first.isCompleted)
        } finally {
            for (run in listOfNotNull(first, second)) {
                run.cancel()
                run.invokeOnCompletion { failure -> if (failure == null && run !== kept) run.getCompleted()?.let(discard) }
            }
        }
    }
}
