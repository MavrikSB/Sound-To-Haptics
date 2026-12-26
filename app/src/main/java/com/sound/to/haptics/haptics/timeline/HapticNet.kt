package com.sound.to.haptics.haptics.timeline

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import kotlinx.coroutines.ensureActive
import java.nio.FloatBuffer
import kotlin.coroutines.coroutineContext

object HapticNet {
    const val OUTPUTS = 19
    private const val ASSET = "haptic_net.onnx"
    private const val HOP = 220
    private const val WINDOW = 6000
    private const val BORDER = 600
    private const val THREADS = 4

    internal class Piece(val from: Int, val to: Int, val keepFrom: Int, val keepTo: Int)

    internal fun pieces(frames: Int): List<Piece> {
        if (frames <= WINDOW) return listOf(Piece(0, frames, 0, frames))
        val out = ArrayList<Piece>()
        var keep = 0
        while (keep < frames) {
            val from = (keep - BORDER).coerceAtMost(frames - WINDOW).coerceAtLeast(0)
            val to = from + WINDOW
            val end = if (to == frames) frames else to - BORDER
            out += Piece(from, to, keep, end)
            keep = end
        }
        return out
    }

    suspend fun listen(context: Context, samples: FloatArray, onProgress: (Float) -> Unit): FloatArray? {
        val frames = samples.size / HOP + 1
        val features = NativeTransient.features(samples) ?: return null
        val width = features.size / frames
        val heard = FloatArray(frames * OUTPUTS)
        val environment = OrtEnvironment.getEnvironment()
        val options = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(THREADS)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            setCPUArenaAllocator(false)
        }
        environment.createSession(context.assets.open(ASSET).use { it.readBytes() }, options).use { session ->
            val input = session.inputNames.first()
            for (piece in pieces(frames)) {
                coroutineContext.ensureActive()
                val n = piece.to - piece.from
                val view = FloatBuffer.wrap(features, piece.from * width, n * width)
                OnnxTensor.createTensor(environment, view, longArrayOf(1, n.toLong(), width.toLong())).use { tensor ->
                    session.run(mapOf(input to tensor)).use { result ->
                        val out = (result.get(0) as OnnxTensor).floatBuffer
                        out.position((piece.keepFrom - piece.from) * OUTPUTS)
                        out.get(heard, piece.keepFrom * OUTPUTS, (piece.keepTo - piece.keepFrom) * OUTPUTS)
                    }
                }
                onProgress(piece.keepTo.toFloat() / frames)
            }
        }
        return heard
    }
}
