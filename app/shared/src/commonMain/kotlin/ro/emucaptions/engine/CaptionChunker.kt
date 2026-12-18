package ro.emucaptions.engine

import ro.emucaptions.model.Caption
import ro.emucaptions.model.Word

/** Rules for turning word-level transcription into readable caption cards. */
data class ChunkSettings(
    val maxCharsPerLine: Int = 22,
    val maxLines: Int = 2,
    val maxWords: Int = 6,
    val maxDurationMs: Long = 2_800,
    val minDurationMs: Long = 650,
    val pauseSplitMs: Long = 420,
) {
    init {
        require(maxCharsPerLine > 0)
        require(maxLines > 0)
        require(maxWords > 0)
        require(maxDurationMs > 0)
        require(minDurationMs >= 0)
        require(pauseSplitMs >= 0)
    }
}

object CaptionChunker {
    fun chunk(words: List<Word>, settings: ChunkSettings = ChunkSettings()): List<Caption> {
        val ordered = words
            .filter { it.text.isNotBlank() && it.endMs >= it.startMs }
            .sortedWith(compareBy<Word> { it.startMs }.thenBy { it.endMs })
        if (ordered.isEmpty()) return emptyList()

        val result = mutableListOf<Caption>()
        var current = mutableListOf<Word>()

        fun flush() {
            if (current.isEmpty()) return
            val start = current.first().startMs
            val naturalEnd = current.maxOf { it.endMs }
            val end = maxOf(naturalEnd, start + settings.minDurationMs)
            val index = result.size + 1
            result += Caption(
                id = "caption-${start}-$index",
                text = current.joinToString(" ") { it.text.trim() },
                startMs = start,
                endMs = end,
                words = current.toList(),
            )
            current = mutableListOf()
        }

        for (word in ordered) {
            if (current.isNotEmpty()) {
                val previous = current.last()
                val candidate = current + word
                val elapsed = word.endMs - current.first().startMs
                val splitForPause = word.startMs - previous.endMs > settings.pauseSplitMs
                val splitForPunctuation = endsSentence(previous.text)
                val splitForLength = wrap(candidate.map { it.text }, settings.maxCharsPerLine).size > settings.maxLines
                val splitForCount = candidate.size > settings.maxWords
                val splitForDuration = elapsed > settings.maxDurationMs

                if (splitForPause || splitForPunctuation || splitForLength || splitForCount || splitForDuration) {
                    flush()
                }
            }
            current += word
        }
        flush()
        return result
    }

    fun splitCaption(caption: Caption): Pair<Caption, Caption>? {
        val tokens = caption.text.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        if (tokens.size < 2) return null
        val middle = tokens.size / 2
        val firstText = tokens.take(middle).joinToString(" ")
        val secondText = tokens.drop(middle).joinToString(" ")
        val splitAt = ((caption.startMs + caption.endMs) / 2).coerceIn(caption.startMs, caption.endMs)
        val firstWords = caption.words.take(middle)
        val secondWords = caption.words.drop(middle)
        return caption.copy(
            id = "${caption.id}-a",
            text = firstText,
            endMs = splitAt,
            words = firstWords,
        ) to caption.copy(
            id = "${caption.id}-b",
            text = secondText,
            startMs = splitAt,
            words = secondWords,
        )
    }

    fun merge(first: Caption, second: Caption): Caption = Caption(
        id = first.id,
        text = listOf(first.text.trim(), second.text.trim()).filter(String::isNotEmpty).joinToString(" "),
        startMs = minOf(first.startMs, second.startMs),
        endMs = maxOf(first.endMs, second.endMs),
        words = (first.words + second.words).sortedBy { it.startMs },
    )

    private fun endsSentence(text: String): Boolean {
        val last = text.trimEnd().lastOrNull()
        return last == '.' || last == '!' || last == '?' || last == '…'
    }

    private fun wrap(words: List<String>, maxChars: Int): List<String> {
        val lines = mutableListOf<String>()
        var line = ""
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (line.isNotEmpty() && candidate.length > maxChars) {
                lines += line
                line = word
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty()) lines += line
        return lines
    }
}
