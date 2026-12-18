package ro.emucaptions.desktop

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.unit.dp
import ro.emucaptions.engine.AssExporter
import ro.emucaptions.engine.FfmpegCommandBuilder
import ro.emucaptions.engine.SubtitleCodec
import ro.emucaptions.platform.AppActions
import ro.emucaptions.platform.ExportRequest
import ro.emucaptions.platform.OperationResult
import ro.emucaptions.platform.PickedVideo
import ro.emucaptions.platform.SubtitleDocument
import ro.emucaptions.platform.TranscriptionResult
import ro.emucaptions.ui.EmucaptionsApp
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Emucaptions Studio",
        state = rememberWindowState(width = 1360.dp, height = 940.dp),
    ) {
        EmucaptionsApp(createDesktopActions())
    }
}

private fun createDesktopActions(): AppActions = AppActions(
    pickVideo = { onResult ->
        val chooser = JFileChooser().apply {
            dialogTitle = "Alege un clip video"
            isAcceptAllFileFilterUsed = false
            fileFilter = FileNameExtensionFilter("Video (*.mp4, *.mov, *.mkv, *.webm)", "mp4", "mov", "mkv", "webm", "avi")
        }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val file = chooser.selectedFile
            onResult(PickedVideo(file.name, file.absolutePath))
        } else onResult(null)
    },
    pickSubtitles = { onResult ->
        val chooser = JFileChooser().apply {
            dialogTitle = "Importă subtitrări SRT sau VTT"
            isAcceptAllFileFilterUsed = false
            fileFilter = FileNameExtensionFilter("Subtitrări (*.srt, *.vtt)", "srt", "vtt")
        }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val file = chooser.selectedFile
            runCatching { SubtitleDocument(file.name, file.readText(Charsets.UTF_8)) }
                .onSuccess(onResult)
                .onFailure { onResult(null) }
        } else onResult(null)
    },
    transcribeVideo = { video, onResult ->
        Thread {
            val result = runCatching { transcribeWithWhisperCli(video) }
                .getOrElse { TranscriptionResult(OperationResult(false, "Whisper a eșuat: ${it.message ?: it::class.simpleName}")) }
            SwingUtilities.invokeLater { onResult(result) }
        }.start()
    },
    saveText = { suggestedName, contents, onResult ->
        val chooser = JFileChooser().apply {
            dialogTitle = "Salvează subtitrări"
            selectedFile = File(suggestedName)
            isAcceptAllFileFilterUsed = true
        }
        if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            runCatching { chooser.selectedFile.writeText(contents, Charsets.UTF_8) }
                .onSuccess { onResult(OperationResult(true, "Fișier salvat: ${chooser.selectedFile.name}")) }
                .onFailure { onResult(OperationResult(false, "Eroare la salvare: ${it.message}")) }
        } else onResult(OperationResult(false, "Salvarea a fost anulată."))
    },
    exportVideo = { request, onResult ->
        val output = chooseExportDestination(request.outputName)
        if (output == null) {
            onResult(OperationResult(false, "Exportul a fost anulat."))
        } else {
            Thread {
                val result = runCatching { runFfmpegExport(request, output) }
                    .fold(
                        onSuccess = { message -> OperationResult(true, message) },
                        onFailure = { error -> OperationResult(false, "Export eșuat: ${error.message ?: error::class.simpleName}") },
                    )
                SwingUtilities.invokeLater { onResult(result) }
            }.start()
        }
    },
)

private fun chooseExportDestination(suggestedName: String): File? {
    val chooser = JFileChooser().apply {
        dialogTitle = "Exportă videoclipul"
        selectedFile = File(suggestedName)
        isAcceptAllFileFilterUsed = false
        fileFilter = FileNameExtensionFilter("Video MP4 (*.mp4)", "mp4")
    }
    return if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
        val chosen = chooser.selectedFile
        if (chosen.extension.equals("mp4", ignoreCase = true)) chosen else File(chosen.parentFile, "${chosen.name}.mp4")
    } else null
}

private fun transcribeWithWhisperCli(video: PickedVideo): TranscriptionResult {
    val input = File(video.uri)
    if (!input.exists()) throw IllegalArgumentException("Clipul nu mai există: ${input.absolutePath}")
    val modelPath = System.getenv("EMUCAPTIONS_WHISPER_MODEL")?.takeIf(String::isNotBlank)
        ?: return TranscriptionResult(
            OperationResult(false, "Setează EMUCAPTIONS_WHISPER_MODEL către un model ggml (de ex. ggml-base.bin)."),
        )
    if (!File(modelPath).exists()) throw IllegalArgumentException("Modelul Whisper nu există: $modelPath")
    val cli = System.getenv("EMUCAPTIONS_WHISPER_CLI")?.takeIf(String::isNotBlank) ?: "whisper-cli"
    val outputBase = File.createTempFile("emucaptions-whisper-", "", File(System.getProperty("java.io.tmpdir"))).apply { delete() }
    val outputSrt = File(outputBase.absolutePath + ".srt")
    try {
        val process = ProcessBuilder(
            cli,
            "-m", modelPath,
            "-f", input.absolutePath,
            "-osrt",
            "-of", outputBase.absolutePath,
        ).redirectErrorStream(true).start()
        val log = process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val exitCode = process.waitFor()
        if (exitCode != 0) throw IllegalStateException("whisper-cli a ieșit cu codul $exitCode. ${log.takeLast(500)}")
        if (!outputSrt.exists()) throw IllegalStateException("Whisper nu a generat fișierul SRT. ${log.takeLast(500)}")
        val captions = SubtitleCodec.parse(outputSrt.readText(Charsets.UTF_8))
        return TranscriptionResult(
            OperationResult(true, "Whisper a generat ${captions.size} segmente. Timestamp-urile sunt la nivel de segment; poți ajusta textul în editor."),
            captions,
        )
    } finally {
        outputSrt.delete()
        outputBase.delete()
    }
}

private fun runFfmpegExport(request: ExportRequest, output: File): String {
    val input = File(request.videoUri)
    if (!input.exists()) throw IllegalArgumentException("Clipul nu mai există: ${input.absolutePath}")
    val ffmpeg = System.getenv("EMUCAPTIONS_FFMPEG")?.takeIf(String::isNotBlank) ?: "ffmpeg"
    val assFile = File.createTempFile("emucaptions-", ".ass", output.absoluteFile.parentFile).apply {
        writeText(AssExporter.export(request.captions, request.style), Charsets.UTF_8)
    }
    try {
        val args = FfmpegCommandBuilder.build(
            inputPath = input.absolutePath,
            assPath = assFile.absolutePath,
            outputPath = output.absolutePath,
            aspectRatio = request.aspectRatio,
            subjectLayerPath = request.subjectLayerPath.takeIf { request.cutoutEnabled },
        )
        val process = ProcessBuilder(listOf(ffmpeg) + args).redirectErrorStream(true).start()
        val outputLog = process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            val excerpt = outputLog.takeLast(800).trim()
            throw IllegalStateException("ffmpeg a ieșit cu codul $exitCode. ${excerpt.ifBlank { "Verifică instalarea FFmpeg și calea către fișier." }}")
        }
        return if (request.cutoutEnabled && request.subjectLayerPath.isNullOrBlank()) {
            "Video exportat în ${output.absolutePath}. Cutout este activat, dar nu există o mască segmentată."
        } else {
            "Video exportat în ${output.absolutePath}"
        }
    } finally {
        assFile.delete()
    }
}
