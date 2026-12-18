package ro.emucaptions.engine

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ro.emucaptions.model.VideoAspectRatio

class FfmpegCommandBuilderTest {
    @Test
    fun buildsSubtitleExportWithoutForcingSourceFps() {
        val args = FfmpegCommandBuilder.build(
            inputPath = "input.mp4",
            assPath = "captions.ass",
            outputPath = "output.mp4",
            aspectRatio = VideoAspectRatio.VERTICAL,
        )
        val command = args.joinToString(" ")
        assertContains(args, "-vf")
        assertContains(command, "scale=1080:1920")
        assertContains(command, "subtitles='captions.ass'")
        assertFalse(args.contains("-r"))
    }

    @Test
    fun putsSubjectLayerOverCaptionedVideoWhenProvided() {
        val args = FfmpegCommandBuilder.build(
            inputPath = "input.mp4",
            assPath = "captions.ass",
            outputPath = "output.mp4",
            subjectLayerPath = "subject-alpha.mov",
        )
        val command = args.joinToString(" ")
        assertTrue(args.contains("-filter_complex"))
        assertContains(command, "overlay=(W-w)/2:(H-h)/2")
        assertContains(args, "subject-alpha.mov")
    }
}
