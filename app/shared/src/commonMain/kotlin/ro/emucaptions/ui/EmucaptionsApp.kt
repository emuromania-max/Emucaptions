package ro.emucaptions.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ro.emucaptions.engine.AssExporter
import ro.emucaptions.engine.CaptionChunker
import ro.emucaptions.engine.ChunkSettings
import ro.emucaptions.engine.SubtitleCodec
import ro.emucaptions.model.Caption
import ro.emucaptions.model.CaptionPosition
import ro.emucaptions.model.CaptionWeight
import ro.emucaptions.model.CaptionStyle
import ro.emucaptions.model.CaptionTemplate
import ro.emucaptions.model.TemplateCatalog
import ro.emucaptions.model.VideoAspectRatio
import ro.emucaptions.model.Word
import ro.emucaptions.platform.AppActions
import ro.emucaptions.platform.ExportRequest
import ro.emucaptions.platform.PickedVideo
import ro.emucaptions.platform.SubtitleDocument

private val appBackground = Color(0xFF0C0E13)
private val panelColor = Color(0xFF151922)
private val panelRaised = Color(0xFF1C2230)
private val accent = Color(0xFF9A7BFF)
private val mint = Color(0xFF70E1C1)

@Composable
fun EmucaptionsApp(actions: AppActions) {
    var video by remember { mutableStateOf<PickedVideo?>(null) }
    var captions by remember { mutableStateOf(emptyList<Caption>()) }
    var selectedTemplate by remember { mutableStateOf(TemplateCatalog.default) }
    var style by remember { mutableStateOf(TemplateCatalog.default.style) }
    var aspect by remember { mutableStateOf(VideoAspectRatio.VERTICAL) }
    var cutoutEnabled by remember { mutableStateOf(false) }
    var manualText by remember { mutableStateOf("") }
    var selectedCaption by remember { mutableStateOf(0) }
    var status by remember { mutableStateOf("Importă un clip sau un fișier SRT/VTT ca să începi.") }
    val startTranscription: () -> Unit = {
        val source = video
        if (source == null) {
            status = "Importă mai întâi un clip video."
        } else {
            status = "Se pornește transcrierea Whisper…"
            actions.transcribeVideo(source) { result ->
                if (result.operation.success && result.captions.isNotEmpty()) {
                    captions = result.captions
                    selectedCaption = 0
                }
                status = result.operation.message
            }
        }
    }

    val theme = darkColorScheme(
        primary = accent,
        secondary = mint,
        background = appBackground,
        surface = panelColor,
        onPrimary = Color.White,
        onBackground = Color(0xFFF3F4F7),
        onSurface = Color(0xFFF3F4F7),
    )

    MaterialTheme(colorScheme = theme) {
        Scaffold(containerColor = appBackground) { insets ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Header(
                    videoName = video?.name,
                    onPickVideo = {
                        actions.pickVideo { picked ->
                            if (picked != null) {
                                video = picked
                                status = "Clip încărcat: ${picked.name}. Importă subtitrări sau adaugă text manual."
                            }
                        }
                    },
                    onPickSubtitles = {
                        actions.pickSubtitles { document ->
                            if (document != null) {
                                runCatching { SubtitleCodec.parse(document.contents) }
                                    .onSuccess { parsed ->
                                        captions = parsed
                                        selectedCaption = 0
                                        status = "Importate ${parsed.size} subtitrări din ${document.name}."
                                    }
                                    .onFailure { error -> status = "Nu am putut citi subtitrările: ${error.message ?: "format invalid"}" }
                            }
                        }
                    },
                    onTranscribe = startTranscription,
                )

                Text(
                    text = "Subtitrări kinetice, făcute de tine.",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = "Importă un clip, ajustează fiecare cuvânt și exportă în formatul potrivit pentru Reels, TikTok sau Shorts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFA6ADBB),
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 940.dp
                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            Column(
                                modifier = Modifier.weight(0.88f),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                PreviewCard(video?.name, captions.getOrNull(selectedCaption), style, cutoutEnabled)
                                TemplatePicker(selectedTemplate, onSelect = { template ->
                                    selectedTemplate = template
                                    style = template.style
                                })
                                StyleControls(style, onChange = { style = it })
                            }
                            Column(
                                modifier = Modifier.weight(1.12f),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                CaptionEditor(
                                    captions = captions,
                                    selectedIndex = selectedCaption,
                                    manualText = manualText,
                                    onManualTextChange = { manualText = it },
                                    onAddManual = {
                                        val words = manualText.trim().split(Regex("\\s+")).filter(String::isNotBlank)
                                        if (words.isNotEmpty()) {
                                            val start = captions.lastOrNull()?.endMs ?: 0L
                                            val duration = maxOf(1_800L, words.size * 360L)
                                            val timedWords = words.mapIndexed { index, word ->
                                                val wordStart = start + duration * index / words.size
                                                val wordEnd = start + duration * (index + 1) / words.size
                                                Word(word, wordStart, maxOf(wordStart + 1, wordEnd))
                                            }
                                            val generated = CaptionChunker.chunk(
                                                timedWords,
                                                ChunkSettings(
                                                    maxCharsPerLine = style.maxCharsPerLine,
                                                    maxLines = style.maxLines,
                                                    maxWords = style.maxWordsPerCaption,
                                                ),
                                            )
                                            captions = captions + generated
                                            selectedCaption = captions.lastIndex
                                            manualText = ""
                                            status = "Adăugate ${generated.size} subtitrări."
                                        }
                                    },
                                    onCaptionsChange = { captions = it },
                                    onSelect = { selectedCaption = it },
                                    onStatus = { status = it },
                                )
                                ExportPanel(
                                    enabled = captions.isNotEmpty(),
                                    canExportVideo = captions.isNotEmpty() && video != null,
                                    aspect = aspect,
                                    cutoutEnabled = cutoutEnabled,
                                    status = status,
                                    onAspectChange = { aspect = it },
                                    onCutoutChange = { cutoutEnabled = it },
                                    onExportSrt = { exportText(actions, captions, "captions.srt", SubtitleCodec.toSrt(captions), onStatus = { status = it }) },
                                    onExportVtt = { exportText(actions, captions, "captions.vtt", SubtitleCodec.toVtt(captions), onStatus = { status = it }) },
                                    onExportAss = { exportText(actions, captions, "captions.ass", AssExporter.export(captions, style), onStatus = { status = it }) },
                                    onExportVideo = {
                                        val source = video
                                        if (source != null) {
                                            status = "Se pregătește exportul video…"
                                            actions.exportVideo(
                                                ExportRequest(
                                                    videoUri = source.uri,
                                                    outputName = "${source.name.substringBeforeLast('.', source.name)}_captions.mp4",
                                                    captions = captions,
                                                    style = style,
                                                    aspectRatio = aspect,
                                                    cutoutEnabled = cutoutEnabled,
                                                ),
                                            ) { result -> status = result.message }
                                        }
                                    },
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            PreviewCard(video?.name, captions.getOrNull(selectedCaption), style, cutoutEnabled)
                            TemplatePicker(selectedTemplate, onSelect = { template ->
                                selectedTemplate = template
                                style = template.style
                            })
                            StyleControls(style, onChange = { style = it })
                            CaptionEditor(
                                captions = captions,
                                selectedIndex = selectedCaption,
                                manualText = manualText,
                                onManualTextChange = { manualText = it },
                                onAddManual = {
                                    val words = manualText.trim().split(Regex("\\s+")).filter(String::isNotBlank)
                                    if (words.isNotEmpty()) {
                                        val start = captions.lastOrNull()?.endMs ?: 0L
                                        val duration = maxOf(1_800L, words.size * 360L)
                                        val timedWords = words.mapIndexed { index, word ->
                                            val wordStart = start + duration * index / words.size
                                            val wordEnd = start + duration * (index + 1) / words.size
                                            Word(word, wordStart, maxOf(wordStart + 1, wordEnd))
                                        }
                                        val generated = CaptionChunker.chunk(
                                            timedWords,
                                            ChunkSettings(
                                                maxCharsPerLine = style.maxCharsPerLine,
                                                maxLines = style.maxLines,
                                                maxWords = style.maxWordsPerCaption,
                                            ),
                                        )
                                        captions = captions + generated
                                        selectedCaption = captions.lastIndex
                                        manualText = ""
                                        status = "Adăugate ${generated.size} subtitrări."
                                    }
                                },
                                onCaptionsChange = { captions = it },
                                onSelect = { selectedCaption = it },
                                onStatus = { status = it },
                            )
                            ExportPanel(
                                enabled = captions.isNotEmpty(),
                                canExportVideo = captions.isNotEmpty() && video != null,
                                aspect = aspect,
                                cutoutEnabled = cutoutEnabled,
                                status = status,
                                onAspectChange = { aspect = it },
                                onCutoutChange = { cutoutEnabled = it },
                                onExportSrt = { exportText(actions, captions, "captions.srt", SubtitleCodec.toSrt(captions), onStatus = { status = it }) },
                                onExportVtt = { exportText(actions, captions, "captions.vtt", SubtitleCodec.toVtt(captions), onStatus = { status = it }) },
                                onExportAss = { exportText(actions, captions, "captions.ass", AssExporter.export(captions, style), onStatus = { status = it }) },
                                onExportVideo = {
                                    val source = video
                                    if (source != null) {
                                        status = "Se pregătește exportul video…"
                                        actions.exportVideo(
                                            ExportRequest(
                                                videoUri = source.uri,
                                                outputName = "${source.name.substringBeforeLast('.', source.name)}_captions.mp4",
                                                captions = captions,
                                                style = style,
                                                aspectRatio = aspect,
                                                cutoutEnabled = cutoutEnabled,
                                            ),
                                        ) { result -> status = result.message }
                                    }
                                },
                            )
                        }
                    }
                }
                Text(
                    text = "Emucaptions · proiect open-source, independent și fără asset-uri Sacaptions.",
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    color = Color(0xFF70798A),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Header(
    videoName: String?,
    onPickVideo: () -> Unit,
    onPickSubtitles: () -> Unit,
    onTranscribe: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(accent, Color(0xFF5A9BFF)))),
                contentAlignment = Alignment.Center,
            ) {
                Text("E", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
            }
            Column {
                Text("EMUCAPTIONS", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp, color = Color.White)
                Text("VIDEO CAPTION STUDIO", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8D96A7), letterSpacing = 1.sp)
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedButton(onClick = onPickSubtitles, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                Text("SRT / VTT")
            }
            OutlinedButton(onClick = onTranscribe, enabled = videoName != null, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                Text("Whisper")
            }
            Button(onClick = onPickVideo, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                Text("＋ Clip")
            }
        }
    }
    if (videoName != null) {
        AssistChip(onClick = {}, label = { Text("Clip: $videoName", maxLines = 1) })
    }
}

@Composable
private fun PreviewCard(videoName: String?, caption: Caption?, style: CaptionStyle, cutout: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = panelColor),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("LIVE PREVIEW", fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, color = Color.White)
                    Text("Previzualizare stil · nu redă încă video-ul", style = MaterialTheme.typography.labelSmall, color = Color(0xFF929BAC))
                }
                Surface(color = if (cutout) Color(0xFF24453D) else panelRaised, shape = CircleShape) {
                    Text(
                        if (cutout) "CUTOUT ON" else "9:16",
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cutout) mint else Color(0xFFD8DCE4),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val previewHeight = (maxWidth / 0.82f).coerceIn(270.dp, 430.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF222D3B), Color(0xFF181426), Color(0xFF34213A))),
                        ),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(Color.White.copy(alpha = 0.035f), radius = size.minDimension * 0.52f, center = center.copy(x = size.width * 0.8f, y = size.height * 0.2f))
                        drawCircle(Color(0xFF997BFF).copy(alpha = 0.08f), radius = size.minDimension * 0.34f, center = center.copy(x = size.width * 0.15f, y = size.height * 0.8f))
                    }
                    Column(
                        modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("PREVIEW STAGE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), letterSpacing = 1.sp)
                        Text(videoName ?: "Importă un clip pentru proiect", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f), maxLines = 1)
                    }
                    val transition = rememberInfiniteTransition(label = "captionPreview")
                    val pulse by transition.animateFloat(
                        initialValue = 0.97f,
                        targetValue = if (style.animation.name.contains("BOUNCY") || style.animation.name.contains("POP")) 1.04f else 1.0f,
                        animationSpec = infiniteRepeatable(tween(850), repeatMode = RepeatMode.Reverse),
                        label = "captionPulse",
                    )
                    val displayText = caption?.text?.takeIf(String::isNotBlank) ?: "CUVINTELE TALE\nÎN MIȘCARE"
                    val fontSize = (style.fontSize / 2.2f).coerceIn(18f, 38f)
                    val textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 1.08f).sp,
                        fontWeight = style.weight.toComposeWeight(),
                        letterSpacing = style.characterSpacing.sp,
                        textAlign = TextAlign.Center,
                        shadow = if (style.shadowRadius > 0) Shadow(Color.Black.copy(alpha = 0.75f), blurRadius = style.shadowRadius.coerceAtMost(12f)) else null,
                    )
                    val previewText = buildPreviewText(displayText, style)
                    val alignment = style.position.toAlignment()
                    Box(modifier = Modifier.fillMaxSize().padding(18.dp), contentAlignment = alignment) {
                        Surface(
                            color = style.backgroundHex?.let { hexColor(it).copy(alpha = 0.86f) } ?: Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                            border = if (style.backgroundHex != null) BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)) else null,
                        ) {
                            Text(
                                text = previewText,
                                modifier = Modifier
                                    .padding(horizontal = if (style.backgroundHex != null) 12.dp else 2.dp, vertical = if (style.backgroundHex != null) 7.dp else 2.dp)
                                    .graphicsLayer { scaleX = pulse; scaleY = pulse },
                                style = textStyle,
                                color = hexColor(style.foregroundHex),
                            )
                        }
                    }
                    if (cutout) {
                        Surface(
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                            color = Color(0xDD161B24),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                "Efectul necesită o mască de subiect segmentată",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE3D9FF),
                            )
                        }
                    }
                }
            }
            if (style.animation.name.contains("BOUNCY") || style.animation.name.contains("POP")) {
                Text("Animație: preview-ul pulsează (exportul folosește tag-urile ASS disponibile).", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9099A9))
            }
        }
    }
}

@Composable
private fun TemplatePicker(selected: CaptionTemplate, onSelect: (CaptionTemplate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("Template-uri", "${TemplateCatalog.all.size} stiluri editabile")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            TemplateCatalog.all.forEach { template ->
                val active = selected.id == template.id
                Surface(
                    modifier = Modifier.width(148.dp).clickable { onSelect(template) },
                    color = if (active) Color(0xFF2A2441) else panelColor,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (active) accent else Color(0xFF252B37)),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = hexColor(template.style.highlightHex), shape = CircleShape, modifier = Modifier.size(10.dp)) {}
                            Text(template.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color(0xFF9DA6B6), letterSpacing = 0.7.sp)
                        }
                        Text(template.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(template.description, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9DA6B6), maxLines = 2, minLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleControls(style: CaptionStyle, onChange: (CaptionStyle) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(22.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            SectionHeading("Stil & poziție", "Personalizează presetul")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Mărime text", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD8DCE4))
                Text("${style.fontSize.toInt()} px", style = MaterialTheme.typography.labelMedium, color = mint)
            }
            Slider(
                value = style.fontSize.coerceIn(36f, 100f),
                onValueChange = { onChange(style.copy(fontSize = it)) },
                valueRange = 36f..100f,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Greutate", modifier = Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAB1BE))
                listOf("Bold" to ro.emucaptions.model.CaptionWeight.BOLD, "Extra" to ro.emucaptions.model.CaptionWeight.EXTRA_BOLD).forEach { (label, weight) ->
                    FilterChip(selected = style.weight == weight, onClick = { onChange(style.copy(weight = weight)) }, label = { Text(label) })
                }
            }
            Text("Poziție pe ecran", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAB1BE))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CaptionPosition.values().toList().chunked(3).forEach { rowPositions ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowPositions.forEach { position ->
                            val active = style.position == position
                            Surface(
                                modifier = Modifier.weight(1f).height(35.dp).clickable { onChange(style.copy(position = position)) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (active) Color(0xFF302849) else panelRaised,
                                border = BorderStroke(1.dp, if (active) accent else Color.Transparent),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(position.glyph(), color = if (active) Color.White else Color(0xFF9BA4B2), fontSize = 16.sp)
                                }
                            }
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Contur", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAB1BE))
                Slider(
                    modifier = Modifier.weight(1f),
                    value = style.outlineWidth.coerceIn(0f, 8f),
                    onValueChange = { onChange(style.copy(outlineWidth = it)) },
                    valueRange = 0f..8f,
                )
                Text("${style.outlineWidth.toInt()}", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
    }
}

@Composable
private fun CaptionEditor(
    captions: List<Caption>,
    selectedIndex: Int,
    manualText: String,
    onManualTextChange: (String) -> Unit,
    onAddManual: () -> Unit,
    onCaptionsChange: (List<Caption>) -> Unit,
    onSelect: (Int) -> Unit,
    onStatus: (String) -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(22.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeading("Editor subtitrări", "${captions.size} carduri")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = manualText,
                    onValueChange = onManualTextChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Scrie o replică…") },
                    minLines = 1,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                )
                Button(onClick = onAddManual, enabled = manualText.isNotBlank(), shape = RoundedCornerShape(12.dp)) {
                    Text("Adaugă")
                }
            }
            if (captions.isEmpty()) {
                Text(
                    "Încarcă un SRT/VTT sau adaugă text manual. Pe Windows, Whisper funcționează prin whisper-cli și un model configurat; pe Android runtime-ul nu este inclus încă.",
                    color = Color(0xFF929BAC),
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                captions.forEachIndexed { index, caption ->
                    CaptionEditorRow(
                        caption = caption,
                        index = index,
                        selected = selectedIndex == index,
                        onSelect = { onSelect(index) },
                        onChange = { updated -> onCaptionsChange(captions.toMutableList().also { it[index] = updated }) },
                        onShift = { amount ->
                            val updatedStart = (caption.startMs + amount).coerceAtLeast(0)
                            val updated = caption.copy(
                                startMs = updatedStart,
                                endMs = (caption.endMs + amount).coerceAtLeast(updatedStart + 1),
                            )
                            onCaptionsChange(captions.toMutableList().also { it[index] = updated })
                        },
                        onSplit = {
                            val pair = CaptionChunker.splitCaption(caption)
                            if (pair == null) onStatus("Pentru Split sunt necesare cel puțin două cuvinte.")
                            else {
                                val updated = captions.toMutableList().also { it.removeAt(index); it.addAll(index, listOf(pair.first, pair.second)) }
                                onCaptionsChange(updated)
                                onSelect(index)
                            }
                        },
                        onMerge = {
                            if (index >= captions.lastIndex) onStatus("Alege o subtitrare care are un card următor.")
                            else {
                                val updated = captions.toMutableList()
                                updated[index] = CaptionChunker.merge(updated[index], updated[index + 1])
                                updated.removeAt(index + 1)
                                onCaptionsChange(updated)
                                onSelect(index)
                            }
                        },
                        onDelete = {
                            onCaptionsChange(captions.toMutableList().also { it.removeAt(index) })
                            onSelect((index - 1).coerceAtLeast(0))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CaptionEditorRow(
    caption: Caption,
    index: Int,
    selected: Boolean,
    onSelect: () -> Unit,
    onChange: (Caption) -> Unit,
    onShift: (Long) -> Unit,
    onSplit: () -> Unit,
    onMerge: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect),
        color = if (selected) Color(0xFF211E31) else panelRaised,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.7f) else Color.Transparent),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${(index + 1).toString().padStart(2, '0')} · ${timeLabel(caption.startMs)} – ${timeLabel(caption.endMs)}", style = MaterialTheme.typography.labelSmall, color = mint)
                Text("${caption.text.length} chars", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9099A9))
            }
            OutlinedTextField(
                value = caption.text,
                onValueChange = { onChange(caption.copy(text = it)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 1,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButtonLike("−0.1s", onClick = { onShift(-100) })
                TextButtonLike("+0.1s", onClick = { onShift(100) })
                Spacer(Modifier.weight(1f))
                TextButtonLike("Split", onClick = onSplit)
                TextButtonLike("Merge ↓", onClick = onMerge)
                TextButtonLike("Șterge", onClick = onDelete, danger = true)
            }
        }
    }
}

@Composable
private fun ExportPanel(
    enabled: Boolean,
    canExportVideo: Boolean,
    aspect: VideoAspectRatio,
    cutoutEnabled: Boolean,
    status: String,
    onAspectChange: (VideoAspectRatio) -> Unit,
    onCutoutChange: (Boolean) -> Unit,
    onExportSrt: () -> Unit,
    onExportVtt: () -> Unit,
    onExportAss: () -> Unit,
    onExportVideo: () -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(22.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeading("Export", "MP4 · SRT · VTT · ASS")
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                VideoAspectRatio.values().forEach { ratio ->
                    FilterChip(selected = aspect == ratio, onClick = { onAspectChange(ratio) }, label = { Text(ratio.label) })
                }
            }
            Surface(color = panelRaised, shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Cutout / subiect în fața textului", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Necesită o mască segmentată; integrarea ML este în lucru.", style = MaterialTheme.typography.labelSmall, color = Color(0xFF949DAE))
                    }
                    Switch(checked = cutoutEnabled, onCheckedChange = onCutoutChange)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportSrt, enabled = enabled, modifier = Modifier.weight(1f)) { Text("SRT") }
                OutlinedButton(onClick = onExportVtt, enabled = enabled, modifier = Modifier.weight(1f)) { Text("VTT") }
                OutlinedButton(onClick = onExportAss, enabled = enabled, modifier = Modifier.weight(1f)) { Text("ASS") }
            }
            Button(
                onClick = onExportVideo,
                enabled = canExportVideo,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
            ) {
                Text("Exportă video MP4", fontWeight = FontWeight.Bold)
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = Color(0xFFAEB6C5))
            HorizontalDivider(color = Color(0xFF29303D))
            Text(
                "Cutout, transcriere Whisper și efecte de preview pentru video necesită integrarea runtime-urilor native; importul/ editarea subtitrărilor și exportul desktop cu FFmpeg sunt disponibile în MVP.",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF737D8E),
            )
        }
    }
}

@Composable
private fun TextButtonLike(label: String, onClick: () -> Unit, danger: Boolean = false) {
    Surface(
        modifier = Modifier.defaultMinSize(minHeight = 30.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
        color = if (danger) Color(0xFF3A2227) else Color(0xFF252C38),
        shape = RoundedCornerShape(8.dp),
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (danger) Color(0xFFFFB4B4) else Color(0xFFDDE1E9))
        }
    }
}

@Composable
private fun SectionHeading(title: String, hint: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Text(hint, style = MaterialTheme.typography.labelSmall, color = Color(0xFF8D96A7))
    }
}

private fun buildPreviewText(text: String, style: CaptionStyle) = buildAnnotatedString {
    val parts = Regex("\\S+|\\s+").findAll(text).map { it.value }.toList()
    val highlightedIndex = if (style.animation.name.contains("KARAOKE") || style.animation.name.contains("POP")) 1 else -1
    var wordIndex = 0
    parts.forEach { part ->
        if (part.isBlank()) {
            append(part)
        } else {
            if (wordIndex == highlightedIndex) {
                withStyle(SpanStyle(color = hexColor(style.highlightHex), fontWeight = FontWeight.Black)) { append(part) }
            } else {
                withStyle(SpanStyle(color = hexColor(style.foregroundHex))) { append(part) }
            }
            wordIndex++
        }
    }
}

private fun CaptionWeight.toComposeWeight(): FontWeight = when (this) {
    ro.emucaptions.model.CaptionWeight.REGULAR -> FontWeight.Normal
    ro.emucaptions.model.CaptionWeight.SEMIBOLD -> FontWeight.SemiBold
    ro.emucaptions.model.CaptionWeight.BOLD -> FontWeight.Bold
    ro.emucaptions.model.CaptionWeight.EXTRA_BOLD -> FontWeight.Black
}

private fun CaptionPosition.toAlignment(): Alignment = when (this) {
    CaptionPosition.TOP_LEFT -> Alignment.TopStart
    CaptionPosition.TOP_CENTER -> Alignment.TopCenter
    CaptionPosition.TOP_RIGHT -> Alignment.TopEnd
    CaptionPosition.MIDDLE_LEFT -> Alignment.CenterStart
    CaptionPosition.MIDDLE_CENTER -> Alignment.Center
    CaptionPosition.MIDDLE_RIGHT -> Alignment.CenterEnd
    CaptionPosition.BOTTOM_LEFT -> Alignment.BottomStart
    CaptionPosition.BOTTOM_CENTER -> Alignment.BottomCenter
    CaptionPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
}

private fun CaptionPosition.glyph(): String = when (this) {
    CaptionPosition.TOP_LEFT -> "↖"
    CaptionPosition.TOP_CENTER -> "↑"
    CaptionPosition.TOP_RIGHT -> "↗"
    CaptionPosition.MIDDLE_LEFT -> "←"
    CaptionPosition.MIDDLE_CENTER -> "●"
    CaptionPosition.MIDDLE_RIGHT -> "→"
    CaptionPosition.BOTTOM_LEFT -> "↙"
    CaptionPosition.BOTTOM_CENTER -> "↓"
    CaptionPosition.BOTTOM_RIGHT -> "↘"
}

private fun hexColor(value: String): Color {
    val hex = value.trim().removePrefix("#").takeLast(6).padStart(6, '0')
    val rgb = hex.toLongOrNull(16) ?: 0xFFFFFFL
    val red = ((rgb shr 16) and 0xFF).toFloat() / 255f
    val green = ((rgb shr 8) and 0xFF).toFloat() / 255f
    val blue = (rgb and 0xFF).toFloat() / 255f
    return Color(red, green, blue)
}

private fun timeLabel(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1_000
    val tenths = (ms.coerceAtLeast(0) % 1_000) / 100
    return "${(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}.$tenths"
}

private fun exportText(
    actions: AppActions,
    captions: List<Caption>,
    name: String,
    contents: String,
    onStatus: (String) -> Unit,
) {
    if (captions.isEmpty()) return
    onStatus("Se salvează $name…")
    actions.saveText(name, contents) { result -> onStatus(result.message) }
}
