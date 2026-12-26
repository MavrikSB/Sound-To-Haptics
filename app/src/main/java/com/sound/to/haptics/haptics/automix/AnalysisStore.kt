package com.sound.to.haptics.haptics.automix

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

object AnalysisStore {
    private const val MAGIC = 0x41584D31
    private const val VERSION = 1

    fun sidecarFor(track: File): File = File(track.parentFile, "${track.name}.automix")

    fun save(track: File, analysis: TrackAnalysis) {
        val target = sidecarFor(track)
        val temp = File(target.parentFile, "${target.name}.tmp")
        runCatching {
            temp.writeBytes(encode(analysis, track.length(), track.lastModified()))
            if (!temp.renameTo(target)) {
                target.delete()
                temp.renameTo(target)
            }
        }.onFailure {
            temp.delete()
            AnalysisLog.warn("Could not store analysis for ${track.name}", it)
        }
    }

    fun load(track: File): TrackAnalysis? {
        val file = sidecarFor(track)
        if (!file.exists()) return null
        return runCatching { decode(file.readBytes(), track.length(), track.lastModified()) }.getOrNull()
    }

    fun delete(track: File) {
        sidecarFor(track).delete()
    }

    fun encode(analysis: TrackAnalysis, length: Long, modified: Long): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(MAGIC)
            out.writeInt(VERSION)
            out.writeLong(length)
            out.writeLong(modified)
            with(analysis) {
                out.writeUTF(status)
                out.writeUTF(trackId)
                out.writeDouble(duration)
                out.writeDouble(bpm)
                out.writeDouble(beatInterval)
                out.writeDouble(beatConfidence)
                out.doubles(downbeats)
                out.doubles(phraseBoundaries)
                out.writeDouble(firstBeat)
                out.writeUTF(key)
                out.writeDouble(keyConfidence)
                out.nullable(audibleStartTime)
                out.nullable(pickupTime)
                out.writeDouble(introEndTime)
                out.writeDouble(contentEndTime)
                out.writeDouble(outroStartTime)
                out.writeDouble(mixInTime)
                out.writeDouble(mixOutTime)
                out.candidates(mixInCandidates)
                out.candidates(mixOutCandidates)
                out.energy(energyCurve)
                out.energy(lowEnergyCurve)
                out.doubles(vocalActivityMask)
                out.writeDouble(vocalProbability)
                out.side(headBeats)
                out.side(tailBeats)
                out.windows(vocalWindows)
                out.windows(levelWindows)
            }
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray, length: Long, modified: Long): TrackAnalysis? {
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            if (input.readInt() != MAGIC || input.readInt() != VERSION) return null
            if (input.readLong() != length || input.readLong() != modified) return null
            return TrackAnalysis(
                status = input.readUTF(),
                trackId = input.readUTF(),
                duration = input.readDouble(),
                bpm = input.readDouble(),
                beatInterval = input.readDouble(),
                beatConfidence = input.readDouble(),
                downbeats = input.doubles(),
                phraseBoundaries = input.doubles(),
                firstBeat = input.readDouble(),
                key = input.readUTF(),
                keyConfidence = input.readDouble(),
                audibleStartTime = input.nullable(),
                pickupTime = input.nullable(),
                introEndTime = input.readDouble(),
                contentEndTime = input.readDouble(),
                outroStartTime = input.readDouble(),
                mixInTime = input.readDouble(),
                mixOutTime = input.readDouble(),
                mixInCandidates = input.candidates(),
                mixOutCandidates = input.candidates(),
                energyCurve = input.energy(),
                lowEnergyCurve = input.energy(),
                vocalActivityMask = input.doubles(),
                vocalProbability = input.readDouble(),
                headBeats = input.side(),
                tailBeats = input.side(),
                vocalWindows = input.windows(),
                levelWindows = input.windows(),
            )
        }
    }

    private fun DataOutputStream.doubles(values: List<Double>) {
        writeInt(values.size)
        values.forEach(::writeDouble)
    }

    private fun DataInputStream.doubles(): List<Double> = List(readInt()) { readDouble() }

    private fun DataOutputStream.nullable(value: Double?) {
        writeBoolean(value != null)
        if (value != null) writeDouble(value)
    }

    private fun DataInputStream.nullable(): Double? = if (readBoolean()) readDouble() else null

    private fun DataOutputStream.candidates(values: List<MixCandidate>) {
        writeInt(values.size)
        values.forEach {
            writeDouble(it.time)
            writeDouble(it.score)
            writeUTF(it.type)
        }
    }

    private fun DataInputStream.candidates(): List<MixCandidate> = List(readInt()) { MixCandidate(readDouble(), readDouble(), readUTF()) }

    private fun DataOutputStream.energy(values: List<EnergySample>) {
        writeInt(values.size)
        values.forEach {
            writeDouble(it.time)
            writeDouble(it.energy)
        }
    }

    private fun DataInputStream.energy(): List<EnergySample> = List(readInt()) { EnergySample(readDouble(), readDouble()) }

    private fun DataOutputStream.side(side: BeatSide?) {
        writeBoolean(side != null)
        if (side == null) return
        doubles(side.beats)
        doubles(side.downbeats)
        writeDouble(side.bpm)
        writeDouble(side.confidence)
    }

    private fun DataInputStream.side(): BeatSide? =
        if (readBoolean()) BeatSide(doubles(), doubles(), readDouble(), readDouble()) else null

    private fun DataOutputStream.windows(values: List<CurveWindow>) {
        writeInt(values.size)
        values.forEach { window ->
            writeDouble(window.startTime)
            writeDouble(window.frameRate)
            writeInt(window.values.size)
            window.values.forEach(::writeFloat)
        }
    }

    private fun DataInputStream.windows(): List<CurveWindow> = List(readInt()) {
        val start = readDouble()
        val rate = readDouble()
        CurveWindow(start, rate, FloatArray(readInt()) { readFloat() })
    }
}
