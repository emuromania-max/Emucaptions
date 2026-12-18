package ro.emucaptions.engine

import ro.emucaptions.model.Caption
import ro.emucaptions.model.CaptionAnimation
import ro.emucaptions.model.CaptionStyle
import ro.emucaptions.model.Word

/** Produces an editable Advanced SubStation Alpha file for FFmpeg/libass. */
object AssExporter {
    fun export(
        captions: List<Caption>,
        style: CaptionStyle,
        title: String = "Emucaptions export",
        playResX: Int = 1080,
        playResY: Int = 1920,
    ): String {
        val fontName = style.fontFamily.replace(',', ' ').ifBlank { "Arial" }
        val primary = assColor(style.foregroundHex)
        val secondary = assColor(style.highlightHex)
        val outline = assColor(style.outlineHex)
        val back = style.backgroundHex?.let(::assBackColor) ?: "&H80000000"
        val borderStyle = if (style.backgroundHex != null || style.animation == CaptionAnimation.BOXED) 3 else 1
        val bold = if (style.weight.numericValue >= 600) -1 else 0
        val titleLine = title.replace('\n', ' ').replace(',', ' ')

        return buildString {
            appendLine("[Script Info]")
            appendLine("Title: $titleLine")
            appendLine("ScriptType: v4.00+")
            appendLine("WrapStyle: 2")
            appendLine("ScaledBorderAndShadow: yes")
            appendLine("PlayResX: $playResX")
            appendLine("PlayResY: $playResY")
            appendLine()
            appendLine("[V4+ Styles]")
            appendLine("Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding")
            appendLine(
                "Style: Emu,$fontName,${style.fontSize},$primary,$secondary,$outline,$back," +
                    "$bold,0,0,0,100,100,${style.characterSpacing},0,$borderStyle," +
                    "${style.outlineWidth},${style.shadowRadius},${style.position.assAlignment},72,72,120,1",
            )
            appendLine()
            appendLine("[Events]")
            appendLine("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text")

            captions.sortedBy { it.startMs }.forEach { caption ->
                val duration = (caption.endMs - caption.startMs).coerceAtLeast(10)
                val text = buildDialogueText(caption, style, playResX, playResY)
                append("Dialogue: 0,")
                append(formatAssTime(caption.startMs))
                append(',')
                append(formatAssTime(caption.startMs + duration))
                append(",Emu,,0,0,0,,")
                appendLine(text)
            }
        }
    }

    fun formatAssTime(milliseconds: Long): String {
        val totalCentiseconds = milliseconds.coerceAtLeast(0) / 10
        val hours = totalCentiseconds / 360_000
        val minutes = (totalCentiseconds / 6_000) % 60
        val seconds = (totalCentiseconds / 100) % 60
        val centiseconds = totalCentiseconds % 100
        return "${hours}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}.${centiseconds.toString().padStart(2, '0')}"
    }

    fun assColor(hex: String): String {
        val cleaned = hex.trim().removePrefix("#").uppercase()
        val rgb = cleaned.takeLast(6).padStart(6, '0')
        val red = rgb.substring(0, 2)
        val green = rgb.substring(2, 4)
        val blue = rgb.substring(4, 6)
        return "&H00$blue$green$red"
    }

    private fun assBackColor(hex: String): String {
        val cleaned = hex.trim().removePrefix("#").uppercase()
        val alpha = if (cleaned.length >= 8) cleaned.take(2).toIntOrNull(16) ?: 0 else 0
        val opacity = (255 - alpha).coerceIn(0, 255).toString(16).uppercase().padStart(2, '0')
        val rgb = cleaned.takeLast(6).padStart(6, '0')
        val red = rgb.substring(0, 2)
        val green = rgb.substring(2, 4)
        val blue = rgb.substring(4, 6)
        return "&H$opacity$blue$green$red"
    }

    private fun buildDialogueText(
        caption: Caption,
        style: CaptionStyle,
        playResX: Int,
        playResY: Int,
    ): String {
        val text = when (style.animation) {
            CaptionAnimation.KARAOKE -> karaokeText(caption, style)
            CaptionAnimation.TYPEWRITER -> typewriterText(caption, style)
            CaptionAnimation.WORD_POP -> wordPopText(caption)
            CaptionAnimation.GRADIENT -> gradientText(caption, style)
            else -> escapeText(caption.text)
        }
        val tags = buildString {
            when (style.animation) {
                CaptionAnimation.BOUNCY -> append("\\fscx88\\fscy88\\t(0,100,\\fscx112\\fscy112)\\t(100,190,\\fscx100\\fscy100)")
                CaptionAnimation.SLIDE_LEFT -> {
                    val (x, y) = anchor(style.position, playResX, playResY)
                    append("\\move(${x - playResX / 8},$y,$x,$y,0,${style.animationDurationMs})")
                }
                CaptionAnimation.SLIDE_RIGHT -> {
                    val (x, y) = anchor(style.position, playResX, playResY)
                    append("\\move(${x + playResX / 8},$y,$x,$y,0,${style.animationDurationMs})")
                }
                CaptionAnimation.GLOW -> append("\\blur3\\t(0,${style.animationDurationMs},\\blur0.6)")
                CaptionAnimation.FLICKER -> append("\\fad(25,70)\\t(25,60,\\alpha&H80&)\\t(60,100,\\alpha&H00&)")
                CaptionAnimation.TRANSPARENT -> append("\\alpha&H35&")
                CaptionAnimation.STACK -> append("\\fscx100\\fscy100\\t(0,140,\\fscx108\\fscy108)\\t(140,230,\\fscx100\\fscy100)")
                else -> Unit
            }
        }
        return if (tags.isEmpty()) text else "{$tags}$text"
    }

    private fun karaokeText(caption: Caption, style: CaptionStyle): String {
        val words = alignedWords(caption)
        val base = assColor(style.foregroundHex)
        val active = assColor(style.highlightHex)
        return words.mapIndexed { index, word ->
            val start = (word.startMs - caption.startMs).coerceAtLeast(0)
            val end = (word.endMs - caption.startMs).coerceAtLeast(start + 1)
            val resetAt = end + 1
            val colorTags = "{\\1c${base}&\\t($start,$end,\\1c${active}&)\\t($end,$resetAt,\\1c${base}&)}"
            (if (index == 0) "" else " ") + colorTags + escapeText(word.text)
        }.joinToString("")
    }

    private fun typewriterText(caption: Caption, style: CaptionStyle): String {
        val clean = caption.text.replace('\n', ' ')
        if (clean.isEmpty()) return ""
        val totalCs = ((caption.endMs - caption.startMs).coerceAtLeast(1) / 10).coerceAtLeast(clean.length.toLong())
        val perChar = (totalCs / clean.length).coerceAtLeast(1).toInt()
        return buildString {
            append("{\\1c${assColor(style.foregroundHex)}&}")
            clean.forEach { char ->
                append("{\\k$perChar}")
                append(escapeText(char.toString()))
            }
        }
    }

    private fun wordPopText(caption: Caption): String = alignedWords(caption).mapIndexed { index, word ->
        val start = (word.startMs - caption.startMs).coerceAtLeast(0)
        val end = (start + 100).coerceAtMost((caption.endMs - caption.startMs).coerceAtLeast(100))
        val tags = "{\\fscx70\\fscy70\\t($start,$end,\\fscx112\\fscy112)\\t($end,${end + 90},\\fscx100\\fscy100)}"
        (if (index == 0) "" else " ") + tags + escapeText(word.text)
    }.joinToString("")

    private fun gradientText(caption: Caption, style: CaptionStyle): String {
        val palette = listOf(style.foregroundHex, style.highlightHex, "B68CFF", "67D9FF")
        var colorIndex = 0
        return Regex("\\S+|\\s+").findAll(caption.text).joinToString("") { match ->
            val part = match.value
            if (part.isBlank()) escapeText(part)
            else "{\\1c${assColor(palette[colorIndex++ % palette.size])}&}${escapeText(part)}"
        }
    }

    private fun alignedWords(caption: Caption): List<Word> {
        val fromTranscription = caption.words.filter { it.text.isNotBlank() }
        val tokens = caption.text.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        if (fromTranscription.size == tokens.size && fromTranscription.isNotEmpty()) return fromTranscription
        if (tokens.isEmpty()) return emptyList()
        val duration = (caption.endMs - caption.startMs).coerceAtLeast(tokens.size.toLong())
        return tokens.mapIndexed { index, token ->
            val start = caption.startMs + duration * index / tokens.size
            val end = if (index == tokens.lastIndex) caption.endMs else caption.startMs + duration * (index + 1) / tokens.size
            Word(token, start, maxOf(start + 1, end))
        }
    }

    private fun anchor(position: ro.emucaptions.model.CaptionPosition, width: Int, height: Int): Pair<Int, Int> {
        val column = when (position.assAlignment % 3) {
            1 -> 0
            2 -> 1
            else -> 2
        }
        val row = when (position.assAlignment) {
            in 7..9 -> 0
            in 4..6 -> 1
            else -> 2
        }
        val x = when (column) {
            0 -> 90
            1 -> width / 2
            else -> width - 90
        }
        val y = when (row) {
            0 -> 160
            1 -> height / 2
            else -> height - 170
        }
        return x to y
    }

    private fun escapeText(value: String): String = value
        .replace("\\", "\\\\")
        .replace("{", "\\{")
        .replace("}", "\\}")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .replace("\n", "\\N")
}
