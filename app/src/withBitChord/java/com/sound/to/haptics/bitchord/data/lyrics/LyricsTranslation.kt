package com.sound.to.haptics.bitchord.data.lyrics

import com.sound.to.haptics.bitchord.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.FormBody
import okhttp3.Request

object LyricsTranslation {
    sealed interface Result {
        data class Ready(val lines: List<String>, val sourceLanguage: String) : Result
        data object SameLanguage : Result
        data object Unavailable : Result
    }

    enum class Mode { TRANSLATE, ROMANIZE }

    private const val ENDPOINT = "https://translate.googleapis.com/translate_a/single"
    private const val MAX_BATCH_CHARS = 3_500
    private const val MAX_PARALLEL_REQUESTS = 2
    private val markerRegex = Regex("\\uE000[^\\uE001]*\\uE001")
    private val json = Json { ignoreUnknownKeys = true }
    private val memory = HashMap<String, Result>()

    private class Batch(val slots: List<Int>, val payload: String)
    private class Answer(val texts: List<String>, val source: String)

    suspend fun run(trackKey: String, lines: List<String>, mode: Mode, target: String): Result {
        val key = "$trackKey|$mode|$target|${lines.hashCode()}"
        synchronized(memory) { memory[key] }?.let { return it }
        val slots = lines.indices.filter { lines[it].isNotBlank() }
        if (slots.isEmpty()) return Result.Unavailable
        val batches = batches(slots, lines)
        val answers = coroutineScope {
            batches.chunked(MAX_PARALLEL_REQUESTS).flatMap { group ->
                group.map { b -> async { request(b, mode, target) } }.awaitAll()
            }
        }
        if (answers.any { it == null }) return Result.Unavailable
        val complete = answers.filterNotNull()
        val texts = complete.flatMap { it.texts }
        if (texts.size != slots.size) return Result.Unavailable
        val source = complete.groupBy { it.source }.maxByOrNull { it.value.size }?.key.orEmpty()
        val unchanged = slots.indices.count { texts[it].equals(lines[slots[it]].trim(), ignoreCase = true) }
        val result = when {
            mode == Mode.TRANSLATE && source.substringBefore('-') == target.substringBefore('-') -> Result.SameLanguage
            unchanged * 2 >= slots.size -> Result.SameLanguage
            else -> {
                val out = MutableList(lines.size) { "" }
                slots.forEachIndexed { i, line -> out[line] = texts[i] }
                Result.Ready(out, source)
            }
        }
        synchronized(memory) { memory[key] = result }
        return result
    }

    private fun batches(slots: List<Int>, lines: List<String>): List<Batch> {
        val out = mutableListOf<Batch>()
        var current = mutableListOf<Int>()
        var length = 0
        fun flush() {
            if (current.isEmpty()) return
            out += Batch(current.toList(), payload(current, lines))
            current = mutableListOf()
            length = 0
        }
        slots.forEach { slot ->
            val added = lines[slot].length + if (current.isEmpty()) 0 else 8
            if (current.isNotEmpty() && length + added > MAX_BATCH_CHARS) flush()
            current += slot
            length += added
        }
        flush()
        return out
    }

    private fun payload(slots: List<Int>, lines: List<String>) = buildString {
        slots.forEachIndexed { i, slot ->
            if (i > 0) append('\n').append("${i.toString().padStart(4, '0')}").append('\n')
            append(lines[slot])
        }
    }

    private suspend fun request(batch: Batch, mode: Mode, target: String): Answer? = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("client", "dict-chrome-ex")
            .add("sl", "auto")
            .add("tl", target)
            .add("dt", if (mode == Mode.TRANSLATE) "t" else "rm")
            .add("q", batch.payload)
            .build()
        val request = Request.Builder().url(ENDPOINT).header("Accept", "application/json").post(body).build()
        runCatching {
            val text = Http.client.newCall(request).execute().use { it.body.string() }
            val root = json.parseToJsonElement(text).jsonArray
            val field = if (mode == Mode.TRANSLATE) 0 else 3
            val joined = root[0].jsonArray.joinToString("") { seg -> seg.jsonArray.getOrNull(field)?.jsonPrimitive?.contentOrNull.orEmpty() }
            val source = root.getOrNull(2)?.jsonPrimitive?.contentOrNull.orEmpty()
            val parts = joined.split(markerRegex).map(String::trim)
            if (parts.size != batch.slots.size || parts.any { it.isBlank() }) null else Answer(parts, source)
        }.getOrNull()
    }
}
