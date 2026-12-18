package ro.emucaptions.engine

import ro.emucaptions.model.VideoAspectRatio

/** Builds argument vectors (not shell scripts) so callers can safely use ProcessBuilder. */
object FfmpegCommandBuilder {
    fun build(
        inputPath: String,
        assPath: String,
        outputPath: String,
        aspectRatio: VideoAspectRatio = VideoAspectRatio.VERTICAL,
        subjectLayerPath: String? = null,
        fps: Double? = null,
    ): List<String> {
        require(inputPath.isNotBlank()) { "Lipsea calea clipului sursă." }
        require(assPath.isNotBlank()) { "Lipsea calea fișierului ASS." }
        require(outputPath.isNotBlank()) { "Lipsea calea exportului." }

        val width = aspectRatio.width
        val height = aspectRatio.height
        val scaleCrop = "scale=$width:$height:force_original_aspect_ratio=increase,crop=$width:$height,setsar=1"
        val subtitles = "subtitles='${escapeFilterPath(assPath)}'"
        val args = mutableListOf("-hide_banner", "-y", "-i", inputPath)
        val hasSubjectLayer = !subjectLayerPath.isNullOrBlank()
        if (hasSubjectLayer) args += listOf("-i", subjectLayerPath!!)

        if (hasSubjectLayer) {
            val graph = "[0:v]$scaleCrop,$subtitles[captioned];" +
                "[1:v]scale=$width:$height:force_original_aspect_ratio=decrease,format=rgba[subject];" +
                "[captioned][subject]overlay=(W-w)/2:(H-h)/2:shortest=1[v]"
            args += listOf("-filter_complex", graph, "-map", "[v]")
        } else {
            args += listOf("-vf", "$scaleCrop,$subtitles", "-map", "0:v:0")
        }
        args += listOf("-map", "0:a?")
        if (fps != null && fps > 0.0) args += listOf("-r", fps.toString())
        args += listOf(
            "-c:v", "libx264",
            "-preset", "medium",
            "-crf", "20",
            "-pix_fmt", "yuv420p",
            "-c:a", "aac",
            "-b:a", "192k",
            "-movflags", "+faststart",
            outputPath,
        )
        return args
    }

    /** FFmpeg's filter-option parser has its own escaping rules (separate from shell quoting). */
    fun escapeFilterPath(path: String): String = path
        .replace("\\", "/")
        .replace(":", "\\:")
        .replace("'", "\\'")
        .replace(",", "\\,")
        .replace("[", "\\[")
        .replace("]", "\\]")

    fun quoteCommandArgument(argument: String): String =
        "'${argument.replace("'", "'\\''")}'"
}
