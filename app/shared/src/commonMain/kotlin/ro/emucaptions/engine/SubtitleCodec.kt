package ro.emucaptions.engine

import ro.emucaptions.model.Caption

/** Small dependency-free reader/writer for SubRip (.srt) and WebVTT (.vtt). */
object SubtitleCodec {
    fun parse(text: String): List<Caption> {
        val normalized = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        require(normalized.isNotBlank()) { "Fișierul de subtitrări este gol." }
        val blocks = normalized.trim().split(Regex("\\n[ \\t]*\\n+"))
        val captions = blocks.mapNotNullIndexed { blockIndex, block ->
            val lines = block.lines().map(String::trimEnd).filter(String::isNotBlank)
            if (lines.isEmpty() || lines.first().startsWith("WEBVTT", ignoreCase = true)) return@mapNotNullIndexed null
            if (lines.first().startsWith("NOTE") || lines.first().startsWith("STYLE") || lines.first().startsWith("REGION")) {
                return@mapNotNullIndexed null
            }
            val timingIndex = lines.indexOfFirst { "-->" in it }
            if (timingIndex < 0) return@mapNotNullIndexed null
            val timing = lines[timingIndex].split("-->", limit = 2)
            if (timing.size != 2) return@mapNotNullIndexed null
            val start = parseTimestamp(timing[0].trim().split(Regex("\\s+")).first())
            val end = parseTimestamp(timing[1].trim().split(Regex("\\s+")).first())
            val body = lines.drop(timingIndex + 1).joinToString("\n").trim()
            if (body.isEmpty()) return@mapNotNullIndexed null
            Caption(
                id = "import-${blockIndex + 1}",
                text = body,
                startMs = start,
                endMs = maxOf(end, start),
            )
        }.sortedWith(compareBy<Caption> { it.startMs }.thenBy { it.endMs })
        require(captions.isNotEmpty()) { "Nu am găsit subtitrări cu timestamp-uri valide." }
        return captions
    }

    fun toSrt(captions: List<Caption>): String = buildString {
        captions.sortedBy { it.startMs }.forEachIndexed { index, caption ->
            append(index + 1)
            append('\n')
            append(formatTimestamp(caption.startMs, ','))
            append(" --> ")
            append(formatTimestamp(caption.endMs, ','))
            append('\n')
            append(caption.text.trim())
            append("\n\n")
        }
    }

    fun toVtt(captions: List<Caption>): String = buildString {
        append("WEBVTT\n\n")
        captions.sortedBy { it.startMs }.forEach { caption ->
            append(formatTimestamp(caption.startMs, '.'))
            append(" --> ")
            append(formatTimestamp(caption.endMs, '.'))
            append('\n')
            append(caption.text.trim())
            append("\n\n")
        }
    }

    fun parseTimestamp(value: String): Long {
        val normalized = value.trim().replace(',', '.')
        val pieces = normalized.split(':')
        require(pieces.size in 2..3) { "Timestamp invalid: $value" }
        val secondsPart = pieces.last().split('.', limit = 2)
        val seconds = secondsPart[0].toLongOrNull() ?: error("Timestamp invalid: $value")
        val millis = secondsPart.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLongOrNull() ?: 0L
        val minutes = pieces[pieces.size - 2].toLongOrNull() ?: error("Timestamp invalid: $value")
        val hours = if (pieces.size == 3) pieces[0].toLongOrNull() ?: error("Timestamp invalid: $value") else 0L
        require(seconds in 0..59 && minutes in 0..59) { "Timestamp invalid: $value" }
        return hours * 3_600_000 + minutes * 60_000 + seconds * 1_000 + millis
    }

    fun formatTimestamp(milliseconds: Long, decimalSeparator: Char = ','): String {
        val time = milliseconds.coerceAtLeast(0)
        val hours = time / 3_600_000
        val minutes = (time / 60_000) % 60
        val seconds = (time / 1_000) % 60
        val millis = time % 1_000
        return "${hours.pad2()}:${minutes.pad2()}:${seconds.pad2()}$decimalSeparator${millis.toString().padStart(3, '0')}"
    }

    private fun Long.pad2(): String = toString().padStart(2, '0')

    private inline fun <T, R : Any> List<T>.mapNotNullIndexed(transform: (Int, T) -> R?): List<R> {
        val result = ArrayList<R>(size)
        forEachIndexed { index, item -> transform(index, item)?.let(result::add) }
        return result
    }
}
