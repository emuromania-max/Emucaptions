package ro.emucaptions.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ro.emucaptions.model.Caption

class SubtitleCodecTest {
    @Test
    fun parsesSubRipAndSerializesRoundTrip() {
        val source = """1
00:00:01,200 --> 00:00:02,450
Primul rând
al doilea

2
00:00:03,000 --> 00:00:04,000
Final.
"""
        val parsed = SubtitleCodec.parse(source)
        assertEquals(2, parsed.size)
        assertEquals(1_200L, parsed[0].startMs)
        assertEquals("Primul rând\nal doilea", parsed[0].text)
        val roundTrip = SubtitleCodec.parse(SubtitleCodec.toSrt(parsed))
        assertEquals(parsed.map { it.text }, roundTrip.map { it.text })
        assertEquals(parsed.map { it.startMs }, roundTrip.map { it.startMs })
    }

    @Test
    fun parsesWebVttWithoutHours() {
        val parsed = SubtitleCodec.parse("""WEBVTT

intro
00:01.250 --> 00:02.000 align:center
Salut!
""")
        assertEquals(1, parsed.size)
        assertEquals(1_250L, parsed.single().startMs)
        assertTrue(SubtitleCodec.toVtt(parsed).startsWith("WEBVTT"))
    }
}
