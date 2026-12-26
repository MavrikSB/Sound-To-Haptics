package com.sound.to.haptics.haptics.automix

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin

class MixRender(
    val style: TransitionStyle = TransitionStyle.EQUAL_POWER,
    val bassSwap: Boolean = false,
    bassSwapFraction: Double = 0.7,
    val filterSweep: Double = 0.0,
    val filterVariant: FilterTransitionVariant = FilterTransitionVariant.SWEEP,
    val vocalOverlap: Double = 0.0,
    val advanced: Boolean = false,
    beats: Double = 0.0,
) {
    data class Tone(val lowPassHz: Float = OPEN_HZ, val highPassHz: Float = OFF_HZ) {
        val open: Boolean get() = lowPassHz >= OPEN_HZ && highPassHz <= OFF_HZ
    }

    data class Filters(val incoming: Tone = Tone(), val outgoing: Tone = Tone())

    private val grid = if (advanced && beats >= 2.0) beats else 0.0
    val clash = vocalOverlap.coerceIn(0.0, 1.0)
    val swapAt = onBeat(bassSwapFraction.coerceIn(0.05, 0.95))
    val swapWidth = if (grid > 0) SWAP_BEATS / grid else 2 * BASS_SWAP_WIDTH
    val swapFrom = if (grid > 0) swapAt - swapWidth else swapAt - BASS_SWAP_WIDTH
    val entryOpenBy = onBar(
        when (filterVariant) {
            FilterTransitionVariant.SWEEP -> ENTRY_OPEN_BY
            FilterTransitionVariant.BASS_HANDOFF -> 0.38
            FilterTransitionVariant.ECHO_RIDE -> 0.52
        },
    )
    val vocalEntryOpenBy = onBar(entryOpenBy + (VOCAL_SAFE_ENTRY_OPEN_BY - entryOpenBy) * clash)
    val blendEntryOpenBy = onBar(BLEND_ENTRY_OPEN_BY + (BLEND_ENTRY_CLASH_OPEN_BY - BLEND_ENTRY_OPEN_BY) * clash)
    val blendExitFrom = onBar(BLEND_EXIT_FROM + (BLEND_EXIT_CLASH_FROM - BLEND_EXIT_FROM) * clash)
    val filterSwapAt = onBar(
        when (filterVariant) {
            FilterTransitionVariant.SWEEP -> FILTER_BASS_SWAP_AT
            FilterTransitionVariant.BASS_HANDOFF -> 0.43
            FilterTransitionVariant.ECHO_RIDE -> 0.58
        },
    )
    val holdFaders = (1.0 - clash).toFloat()
    private val swapAtF = swapAt.toFloat()
    val fallFrom = minOf(swapAtF, 0.5f, if (grid > 0) (1.0 - 4.0 / grid).toFloat() else 0.5f).coerceAtLeast(0f)

    private fun onBeat(fraction: Double): Double =
        if (grid > 0) (round(fraction * grid) / grid).coerceIn(1.0 / grid, 1.0 - 1.0 / grid) else fraction

    private fun onBar(fraction: Double): Double =
        if (grid >= 8.0) {
            (round(fraction * grid / 4.0) * 4.0 / grid).coerceIn(4.0 / grid, 1.0 - 4.0 / grid)
        } else {
            onBeat(fraction)
        }

    val usesFilters: Boolean
        get() = when (style) {
            TransitionStyle.DJ_FILTER -> filterSweep > 0.0 || filterVariant == FilterTransitionVariant.BASS_HANDOFF
            TransitionStyle.DJ_BLEND -> true
            TransitionStyle.GAPLESS -> false
            TransitionStyle.EQUAL_POWER -> clash > 0.0
        }

    fun rise(progress: Float): Float {
        if (!advanced) return riseGain(progress)
        val styled = when (style) {
            TransitionStyle.DJ_BLEND ->
                if (bassSwap) held(riseGain(progress), riseGain(progress / swapAtF)) else riseGain(progress)
            TransitionStyle.DJ_FILTER -> riseGain(progress.pow(FILTER_RISE_SHAPE))
            else -> riseGain(progress)
        }
        val vocalSafe = riseGain(progress.pow(VOCAL_SAFE_RISE_SHAPE))
        return styled + (vocalSafe - styled) * clash.toFloat()
    }

    fun fall(progress: Float): Float {
        if (!advanced) return fallGain(progress)
        val styled = when (style) {
            TransitionStyle.DJ_BLEND -> if (!bassSwap) {
                fallGain(progress)
            } else {
                held(fallGain(progress), if (progress <= fallFrom) 1f else fallGain((progress - fallFrom) / (1f - fallFrom)))
            }
            TransitionStyle.DJ_FILTER -> fallGain(progress.pow(FILTER_FALL_SHAPE))
            else -> fallGain(progress)
        }
        val vocalSafe = fallGain(progress.pow(VOCAL_SAFE_FALL_SHAPE))
        return styled + (vocalSafe - styled) * clash.toFloat()
    }

    private fun held(plain: Float, dj: Float): Float = plain + (dj - plain) * holdFaders

    fun filters(incomingAt: Float, outgoingAt: Float): Filters =
        Filters(incoming = style(incomingAt).incoming, outgoing = style(outgoingAt).outgoing)

    fun style(progress: Float): Filters = when (style) {
        TransitionStyle.DJ_FILTER -> when (filterVariant) {
            FilterTransitionVariant.BASS_HANDOFF -> fallbackBassHandoff(progress)
            FilterTransitionVariant.SWEEP, FilterTransitionVariant.ECHO_RIDE -> filterSweep(progress)
        }
        TransitionStyle.DJ_BLEND -> if (bassSwap) bassSwapFilters(progress) else vocalSeparation(progress)
        TransitionStyle.GAPLESS -> Filters()
        TransitionStyle.EQUAL_POWER -> vocalSeparation(progress)
    }

    private fun vocalSeparation(progress: Float): Filters {
        val amount = vocalOverlap.coerceIn(0.0, 1.0)
        if (amount <= 0.0) return Filters()
        val open = OPEN_HZ.toDouble()
        val floor = glide(open, VOCAL_SEPARATION_FLOOR_HZ, amount)
        return Filters(
            incoming = Tone(OPEN_HZ, entryHighPass(progress, amount, VOCAL_SEPARATION_HIGH_PASS_HZ, ENTRY_OPEN_BY)),
            outgoing = Tone(glide(open, floor, progress.toDouble().pow(FILTER_SWEEP_SHAPE)).toFloat(), OFF_HZ),
        )
    }

    private fun filterSweep(progress: Float): Filters {
        val sweep = filterSweep.coerceIn(0.0, 1.0)
        if (sweep <= 0.0) return Filters()
        val open = OPEN_HZ.toDouble()
        val entry = glide(open, FILTER_ENTRY_HZ, sweep)
        val floor = glide(open, FILTER_FLOOR_HZ, sweep)
        val cutoff = glide(entry, floor, progress.toDouble().pow(FILTER_SWEEP_SHAPE))
        val entryCorner = entryHighPass(progress, sweep, glide(ENTRY_HIGH_PASS_HZ, VOCAL_SAFE_ENTRY_HIGH_PASS_HZ, clash), vocalEntryOpenBy)
        val handover = ((progress - (filterSwapAt - swapWidth)) / swapWidth).coerceIn(0.0, 1.0)
        return Filters(
            incoming = Tone(OPEN_HZ, maxOf(entryCorner, bassCutoff(1.0 - handover))),
            outgoing = Tone(cutoff.toFloat(), bassCutoff(handover)),
        )
    }

    private fun fallbackBassHandoff(progress: Float): Filters {
        val p = progress.toDouble()
        val handover = ((p - (filterSwapAt - swapWidth)) / swapWidth).coerceIn(0.0, 1.0)
        val exitAmount = ((p - filterSwapAt) / (1.0 - filterSwapAt)).coerceIn(0.0, 1.0)
        val handoffTone = glide(OPEN_HZ.toDouble(), FALLBACK_HANDOFF_FLOOR_HZ, exitAmount.pow(FALLBACK_HANDOFF_SHAPE))
        val vocalTone = glide(OPEN_HZ.toDouble(), VOCAL_SEPARATION_FLOOR_HZ, clash * p.pow(VOCAL_SAFE_EXIT_SHAPE))
        val incomingEntry = entryHighPass(progress, 1.0, glide(FALLBACK_HANDOFF_ENTRY_HZ, VOCAL_SAFE_ENTRY_HIGH_PASS_HZ, clash), vocalEntryOpenBy)
        return Filters(
            incoming = Tone(OPEN_HZ, maxOf(incomingEntry, bassCutoff(1.0 - handover))),
            outgoing = Tone(minOf(handoffTone, vocalTone).toFloat(), bassCutoff(handover)),
        )
    }

    private fun bassSwapFilters(progress: Float): Filters {
        val handover = ((progress - swapFrom) / swapWidth).coerceIn(0.0, 1.0)
        val entry = maxOf(
            bassCutoff(1.0 - handover),
            entryHighPass(progress, 1.0, glide(BLEND_ENTRY_HIGH_PASS_HZ, BLEND_ENTRY_CLASH_HIGH_PASS_HZ, clash), blendEntryOpenBy),
        )
        return Filters(
            incoming = Tone(OPEN_HZ, entry),
            outgoing = Tone(blendExitLowPass(progress), bassCutoff(handover)),
        )
    }

    private fun blendExitLowPass(progress: Float): Float {
        val amount = ((progress - blendExitFrom) / (1.0 - blendExitFrom)).coerceIn(0.0, 1.0)
        val floor = glide(BLEND_EXIT_LOW_PASS_HZ, BLEND_EXIT_CLASH_LOW_PASS_HZ, clash)
        return glide(OPEN_HZ.toDouble(), floor, amount).toFloat()
    }

    private fun entryHighPass(progress: Float, amount: Double, topHz: Double, openBy: Double): Float {
        val remaining = (1.0 - progress / openBy).coerceIn(0.0, 1.0)
        return glide(OFF_HZ.toDouble(), topHz, amount * remaining.pow(ENTRY_SHAPE)).toFloat()
    }

    private fun bassCutoff(amount: Double): Float = glide(OFF_HZ.toDouble(), BASS_SWAP_HZ, amount).toFloat()

    companion object {
        const val OPEN_HZ = 20_000f
        const val OFF_HZ = 20f
        const val FILTER_ENTRY_HZ = 7_000.0
        const val FILTER_FLOOR_HZ = 300.0
        const val BASS_SWAP_HZ = 200.0
        const val BASS_SWAP_WIDTH = 0.10
        const val SWAP_BEATS = 0.5
        const val FILTER_BASS_SWAP_AT = 0.5
        const val FILTER_FALL_SHAPE = 1.6f
        const val FILTER_RISE_SHAPE = 0.8f
        const val FALLBACK_HANDOFF_ENTRY_HZ = 900.0
        const val FALLBACK_HANDOFF_FLOOR_HZ = 1_600.0
        const val FALLBACK_HANDOFF_SHAPE = 0.8
        const val VOCAL_SAFE_ENTRY_HIGH_PASS_HZ = 2_400.0
        const val VOCAL_SAFE_ENTRY_OPEN_BY = 0.78
        const val VOCAL_SAFE_EXIT_SHAPE = 0.55
        const val VOCAL_SAFE_RISE_SHAPE = 1.65f
        const val VOCAL_SAFE_FALL_SHAPE = 0.65f
        const val FILTER_SWEEP_SHAPE = 0.75
        const val ENTRY_HIGH_PASS_HZ = 1_200.0
        const val ENTRY_OPEN_BY = 0.6
        const val ENTRY_SHAPE = 0.35
        const val VOCAL_SEPARATION_FLOOR_HZ = 1_600.0
        const val VOCAL_SEPARATION_HIGH_PASS_HZ = 700.0
        const val BLEND_ENTRY_HIGH_PASS_HZ = 520.0
        const val BLEND_ENTRY_OPEN_BY = 0.45
        const val BLEND_ENTRY_CLASH_HIGH_PASS_HZ = 950.0
        const val BLEND_ENTRY_CLASH_OPEN_BY = 0.7
        const val BLEND_EXIT_CLASH_FROM = 0.12
        const val BLEND_EXIT_CLASH_LOW_PASS_HZ = 1_100.0
        const val BLEND_EXIT_FROM = 0.3
        const val BLEND_EXIT_LOW_PASS_HZ = 2_200.0
        const val TEMPO_STEP_PER_BEAT = 0.0075
        const val EASE_DONE = 1e-4

        fun riseGain(progress: Float): Float = sin(progress.coerceIn(0f, 1f) * PI.toFloat() / 2f)

        fun fallGain(progress: Float): Float = cos(progress.coerceIn(0f, 1f) * PI.toFloat() / 2f)

        fun headroom(incomingGain: Float, outgoingGain: Float): Float {
            val sum = incomingGain.coerceAtLeast(0f) + outgoingGain.coerceAtLeast(0f)
            return if (sum <= 1f) 1f else 1f / sum
        }

        fun glide(from: Double, to: Double, amount: Double): Double = from * (to / from).pow(amount.coerceIn(0.0, 1.0))

        fun rampSteps(rate: Double): Int {
            val stretch = abs(rate - 1.0)
            return if (stretch < EASE_DONE) 0 else ceil(stretch / TEMPO_STEP_PER_BEAT).toInt()
        }

        fun of(plan: TransitionPlan, advanced: Boolean = true) = MixRender(
            style = plan.transitionStyle,
            bassSwap = plan.bassSwap,
            bassSwapFraction = plan.bassSwapFraction,
            filterSweep = plan.filterSweep,
            filterVariant = plan.filterVariant,
            vocalOverlap = plan.vocalOverlap,
            advanced = advanced,
            beats = if (plan.beatSeconds > 0) plan.fadeSeconds / plan.beatSeconds else 0.0,
        )

        fun bandGainMb(centerHz: Double, tone: Tone, minMb: Int, maxMb: Int): Int {
            if (centerHz <= 0) return 0
            var power = 1.0
            if (tone.lowPassHz < OPEN_HZ) power *= 1.0 / (1.0 + (centerHz / tone.lowPassHz).pow(8))
            if (tone.highPassHz > OFF_HZ) power *= 1.0 / (1.0 + (tone.highPassHz / centerHz).pow(8))
            val mb = 1000.0 * log10(power.coerceAtLeast(1e-12))
            return mb.toInt().coerceIn(minMb, maxMb.coerceAtMost(0))
        }
    }
}
