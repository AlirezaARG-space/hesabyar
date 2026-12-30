package ir.hesabyar.app.data.voice

import com.google.gson.JsonArray
import com.google.gson.JsonParser

/**
 * Pure-JVM accumulator for streaming JSON events emitted by `tinyasr_session_push` /
 * `tinyasr_session_finish`. Uses Gson (already bundled) so it is 100% JVM unit-testable.
 */
class TinyAsrTranscriptAccumulator {
    private val committed = mutableListOf<WordToken>()
    private var partial: List<WordToken> = emptyList()

    private data class WordToken(val text: String, val join: Boolean)

    /** Applies a JSON event array returned by TinyASR and returns the merged display text. */
    fun applyEventsJson(json: String?): String {
        if (json.isNullOrBlank()) return currentText()
        val array = runCatching { JsonParser.parseString(json).asJsonArray }.getOrNull()
            ?: return currentText()
        for (element in array) {
            if (!element.isJsonObject) continue
            val obj = element.asJsonObject
            when (obj.get("type")?.takeIf { it.isJsonPrimitive }?.asString) {
                "commit" -> {
                    val words = obj.getAsJsonArray("words")?.toTokens().orEmpty()
                    committed.addAll(words)
                    partial = emptyList()
                }
                "replace" -> {
                    val words = obj.getAsJsonArray("words")?.toTokens().orEmpty()
                    committed.clear()
                    committed.addAll(words)
                    partial = emptyList()
                }
                "partial" -> {
                    val open = obj.getAsJsonArray("open")?.toTokens().orEmpty()
                    val tail = obj.getAsJsonArray("tail")?.toTokens().orEmpty()
                    partial = open + tail
                }
            }
        }
        return currentText()
    }

    fun currentText(): String {
        val all = committed + partial
        if (all.isEmpty()) return ""
        val sb = StringBuilder()
        for (token in all) {
            val word = token.text.trim()
            if (word.isEmpty()) continue
            if (sb.isNotEmpty() && !token.join && !isTightPunctuation(word)) {
                sb.append(' ')
            }
            sb.append(word)
        }
        return sb.toString()
            .replace(MULTI_SPACE, " ")
            .trim()
    }

    fun reset() {
        committed.clear()
        partial = emptyList()
    }

    private fun JsonArray.toTokens(): List<WordToken> = buildList {
        for (item in this@toTokens) {
            if (!item.isJsonObject) continue
            val obj = item.asJsonObject
            val text = obj.get("text")?.takeIf { it.isJsonPrimitive }?.asString ?: continue
            val join = obj.get("join")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
            add(WordToken(text = text, join = join))
        }
    }

    private fun isTightPunctuation(word: String): Boolean =
        word == "." || word == "," || word == "،" || word == "؛" ||
            word == ":" || word == "!" || word == "؟" || word == "?" || word == "..."

    private companion object {
        val MULTI_SPACE = Regex("\\s+")
    }
}
