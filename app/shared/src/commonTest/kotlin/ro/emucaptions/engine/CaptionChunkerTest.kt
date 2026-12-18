package ro.emucaptions.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ro.emucaptions.model.Word

class CaptionChunkerTest {
    @Test
    fun splitsAtSentenceAndKeepsWordTimes() {
        val words = listOf(
            Word("Bună", 0, 250),
            Word("lumea.", 260, 620),
            Word("Ce", 1_200, 1_360),
            Word("mai", 1_370, 1_520),
            Word("faci?", 1_530, 1_800),
        )
        val result = CaptionChunker.chunk(words)
        assertEquals(2, result.size)
        assertEquals("Bună lumea.", result[0].text)
        assertEquals(0L, result[0].startMs)
        assertEquals("Ce mai faci?", result[1].text)
        assertEquals(3, result[1].words.size)
    }

    @Test
    fun respectsMaximumLineCount() {
        val words = listOf("un", "doi", "trei", "patru", "cinci").mapIndexed { index, text ->
            Word(text, index * 100L, index * 100L + 80)
        }
        val result = CaptionChunker.chunk(
            words,
            ChunkSettings(maxCharsPerLine = 7, maxLines = 1, maxWords = 10, minDurationMs = 0),
        )
        assertTrue(result.size > 1)
        assertTrue(result.all { it.text.length <= 7 })
    }
}
