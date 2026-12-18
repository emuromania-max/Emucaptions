package ro.emucaptions.android

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ro.emucaptions.engine.AssExporter
import ro.emucaptions.engine.FfmpegCommandBuilder
import ro.emucaptions.platform.AppActions
import ro.emucaptions.platform.ExportRequest
import ro.emucaptions.platform.OperationResult
import ro.emucaptions.platform.PickedVideo
import ro.emucaptions.platform.SubtitleDocument
import ro.emucaptions.platform.TranscriptionResult
import ro.emucaptions.ui.EmucaptionsApp
import java.io.File
import java.io.IOException

private data class PendingTextSave(
    val name: String,
    val contents: String,
    val onResult: (OperationResult) -> Unit,
)

private data class PendingVideoExport(
    val request: ExportRequest,
    val onResult: (OperationResult) -> Unit,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AndroidEmucaptions()
        }
    }

    @Composable
    private fun AndroidEmucaptions() {
        var videoCallback by remember { mutableStateOf<((PickedVideo?) -> Unit)?>(null) }
        var subtitlesCallback by remember { mutableStateOf<((SubtitleDocument?) -> Unit)?>(null) }
        var pendingTextSave by remember { mutableStateOf<PendingTextSave?>(null) }
        var pendingVideoExport by remember { mutableStateOf<PendingVideoExport?>(null) }

        val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            videoCallback?.invoke(uri?.let { PickedVideo(displayName(it), it.toString()) })
            videoCallback = null
        }
        val subtitlesPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val callback = subtitlesCallback
            subtitlesCallback = null
            if (uri == null) {
                callback?.invoke(null)
            } else {
                runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                        SubtitleDocument(displayName(uri), reader.readText())
                    } ?: error("Nu s-a putut deschide fișierul selectat.")
                }.onSuccess { callback?.invoke(it) }
                    .onFailure { callback?.invoke(null) }
            }
        }
        val textSavePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            val pending = pendingTextSave
            pendingTextSave = null
            if (pending == null) return@rememberLauncherForActivityResult
            if (uri == null) {
                pending.onResult(OperationResult(false, "Salvarea a fost anulată."))
            } else {
                runCatching {
                    contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(pending.contents) }
                        ?: error("Nu s-a putut crea fișierul.")
                }.onSuccess { pending.onResult(OperationResult(true, "Fișier salvat: ${displayName(uri)}")) }
                    .onFailure { pending.onResult(OperationResult(false, "Eroare la salvare: ${it.message}")) }
            }
        }
        val videoSavePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { uri ->
            val pending = pendingVideoExport
            pendingVideoExport = null
            if (pending == null) return@rememberLauncherForActivityResult
            if (uri == null) {
                pending.onResult(OperationResult(false, "Exportul a fost anulat."))
            } else {
                exportWithOptionalFfmpegKit(pending.request, uri, pending.onResult)
            }
        }

        val actions = AppActions(
            pickVideo = { callback ->
                videoCallback = callback
                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            pickSubtitles = { callback ->
                subtitlesCallback = callback
                subtitlesPicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/plain", "application/octet-stream"))
            },
            transcribeVideo = { _, callback ->
                callback(
                    TranscriptionResult(
                        OperationResult(false, "Whisper pentru Android nu este inclus încă. Folosește SRT/VTT sau configurează runtime-ul whisper.cpp din ghid."),
                    ),
                )
            },
            saveText = { name, contents, callback ->
                pendingTextSave = PendingTextSave(name, contents, callback)
                textSavePicker.launch(name)
            },
            exportVideo = { request, callback ->
                pendingVideoExport = PendingVideoExport(request, callback)
                videoSavePicker.launch(request.outputName.substringAfterLast('/'))
            },
        )
        EmucaptionsApp(actions)
    }

    private fun displayName(uri: Uri): String {
        var result: String? = null
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor: Cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) result = cursor.getString(index)
        }
        return result ?: uri.lastPathSegment?.substringAfterLast('/') ?: "fișier"
    }
}

private fun Context.exportWithOptionalFfmpegKit(
    request: ExportRequest,
    destination: Uri,
    onResult: (OperationResult) -> Unit,
) {
    Thread {
        val temporaryFiles = mutableListOf<File>()
        val result = runCatching {
            val ffmpeg = Class.forName("com.arthenica.ffmpegkit.FFmpegKit")
            val input = File.createTempFile("emu-input-", ".video", cacheDir).also { temporaryFiles.add(it) }
            contentResolver.openInputStream(Uri.parse(request.videoUri))?.use { source ->
                input.outputStream().use { target -> source.copyTo(target) }
            } ?: throw IOException("Nu s-a putut citi clipul selectat.")

            val assFile = File.createTempFile("emu-captions-", ".ass", cacheDir).also { temporaryFiles.add(it) }
            assFile.writeText(AssExporter.export(request.captions, request.style), Charsets.UTF_8)
            val output = File.createTempFile("emu-output-", ".mp4", cacheDir).also {
                temporaryFiles.add(it)
                it.delete()
            }
            val args = FfmpegCommandBuilder.build(
                inputPath = input.absolutePath,
                assPath = assFile.absolutePath,
                outputPath = output.absolutePath,
                aspectRatio = request.aspectRatio,
                subjectLayerPath = request.subjectLayerPath.takeIf { request.cutoutEnabled },
            )
            val command = args.joinToString(" ") { FfmpegCommandBuilder.quoteCommandArgument(it) }
            val session = ffmpeg.getMethod("execute", String::class.java).invoke(null, command)
            val returnCode = session.javaClass.getMethod("getReturnCode").invoke(session)
            val numericCode = runCatching { returnCode.javaClass.getMethod("getValue").invoke(returnCode).toString() }
                .getOrElse { returnCode.toString() }
            if (numericCode != "0") throw IOException("FFmpeg nu a terminat cu succes (cod $numericCode).")
            if (!output.exists() || output.length() == 0L) throw IOException("FFmpeg nu a creat fișierul MP4.")
            contentResolver.openOutputStream(destination)?.use { target -> output.inputStream().use { it.copyTo(target) } }
                ?: throw IOException("Nu s-a putut scrie fișierul de export.")
            if (request.cutoutEnabled && request.subjectLayerPath.isNullOrBlank()) {
                "Video exportat. Notă: Cutout este activat, dar nu există încă o mască de subiect segmentată."
            } else {
                "Video exportat cu succes."
            }
        }.fold(
            onSuccess = { OperationResult(true, it) },
            onFailure = {
                val reason = if (it is ClassNotFoundException) {
                    "FFmpegKit nu este inclus în build. Alege un fork compatibil, apoi compilează cu -PwithFfmpegKit=true."
                } else {
                    "Export eșuat: ${it.message ?: it::class.simpleName}"
                }
                OperationResult(false, reason)
            },
        )
        temporaryFiles.forEach { it.delete() }
        (this as? ComponentActivity)?.runOnUiThread { onResult(result) } ?: onResult(result)
    }.start()
}
