package ro.emucaptions.model

import kotlinx.serialization.Serializable

@Serializable
data class Word(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val confidence: Float? = null,
) {
    init {
        require(startMs >= 0) { "Word start time must be non-negative." }
        require(endMs >= startMs) { "Word end time must not be before its start." }
    }
}

@Serializable
data class Caption(
    val id: String,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val words: List<Word> = emptyList(),
) {
    init {
        require(startMs >= 0) { "Caption start time must be non-negative." }
        require(endMs >= startMs) { "Caption end time must not be before its start." }
    }
}

@Serializable
enum class CaptionAnimation {
    KARAOKE,
    BOUNCY,
    SLIDE_LEFT,
    SLIDE_RIGHT,
    GLOW,
    FLICKER,
    TRANSPARENT,
    GRADIENT,
    BOXED,
    TYPEWRITER,
    WORD_POP,
    STACK,
    NONE,
}

@Serializable
enum class CaptionWeight(val numericValue: Int) {
    REGULAR(400),
    SEMIBOLD(600),
    BOLD(700),
    EXTRA_BOLD(800),
}

@Serializable
enum class CaptionPosition(val assAlignment: Int) {
    TOP_LEFT(7),
    TOP_CENTER(8),
    TOP_RIGHT(9),
    MIDDLE_LEFT(4),
    MIDDLE_CENTER(5),
    MIDDLE_RIGHT(6),
    BOTTOM_LEFT(1),
    BOTTOM_CENTER(2),
    BOTTOM_RIGHT(3),
}

@Serializable
data class CaptionStyle(
    val fontFamily: String = "Arial",
    val fontSize: Float = 68f,
    val weight: CaptionWeight = CaptionWeight.EXTRA_BOLD,
    val foregroundHex: String = "FFFFFF",
    val highlightHex: String = "FFE14D",
    val backgroundHex: String? = null,
    val outlineHex: String = "101014",
    val outlineWidth: Float = 3f,
    val shadowRadius: Float = 2f,
    val characterSpacing: Float = 0f,
    val lineSpacing: Float = 1.0f,
    val maxLines: Int = 2,
    val maxCharsPerLine: Int = 22,
    val maxWordsPerCaption: Int = 6,
    val position: CaptionPosition = CaptionPosition.BOTTOM_CENTER,
    val animation: CaptionAnimation = CaptionAnimation.KARAOKE,
    val animationDurationMs: Int = 180,
) {
    init {
        require(fontSize in 8f..300f)
        require(outlineWidth >= 0f)
        require(shadowRadius >= 0f)
        require(maxLines in 1..6)
        require(maxCharsPerLine in 4..100)
        require(maxWordsPerCaption in 1..30)
    }
}

@Serializable
data class CaptionTemplate(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val style: CaptionStyle,
)

@Serializable
enum class VideoAspectRatio(val label: String, val width: Int, val height: Int) {
    VERTICAL("9:16", 1080, 1920),
    SQUARE("1:1", 1080, 1080),
    PORTRAIT("4:5", 1080, 1350),
    LANDSCAPE("16:9", 1920, 1080),
}

@Serializable
data class VideoProject(
    val name: String = "Proiect nou",
    val sourceUri: String? = null,
    val captions: List<Caption> = emptyList(),
    val aspectRatio: VideoAspectRatio = VideoAspectRatio.VERTICAL,
    val templateId: String = "karaoke-neon",
    val cutoutEnabled: Boolean = false,
)
