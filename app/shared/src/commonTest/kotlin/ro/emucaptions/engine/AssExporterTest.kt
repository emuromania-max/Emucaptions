package ro.emucaptions.engine

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import ro.emucaptions.model.Caption
import ro.emucaptions.model.CaptionStyle
import ro.emucaptions.model.Word

class AssExporterTest {
    @Test
    fun emitsValidHeaderAndKaraokeWordTiming() {
        val caption = Caption(
            id = "one",
            text = "Salut lume",
            startMs = 1_000,
            endMs = 2_000,
            words = listOf(Word("Salut", 1_000, 1_400), Word("lume", 1_500, 2_000)),
        )
        val ass = AssExporter.export(listOf(caption), CaptionStyle())
        assertContains(ass, "[V4+ Styles]")
        assertContains(ass, "Dialogue: 0,0:00:01.00,0:00:02.00")
        assertContains(ass, "\\t(0,400")
        assertEquals("&H00FF0000", AssExporter.assColor("0000FF"))
    }
}
