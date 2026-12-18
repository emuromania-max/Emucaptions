package ro.emucaptions.model

/** Original, editable caption presets. No fonts or artwork are bundled from other apps. */
object TemplateCatalog {
    val all: List<CaptionTemplate> = listOf(
        CaptionTemplate(
            id = "karaoke-neon",
            name = "Karaoke Neon",
            category = "Trending",
            description = "Highlight pe cuvântul rostit",
            style = CaptionStyle(
                foregroundHex = "FFFFFF",
                highlightHex = "FFE14D",
                outlineHex = "15151B",
                outlineWidth = 3.5f,
                animation = CaptionAnimation.KARAOKE,
            ),
        ),
        CaptionTemplate(
            id = "bouncy-pop",
            name = "Bouncy Pop",
            category = "Trending",
            description = "Text elastic, cu apariție dinamică",
            style = CaptionStyle(
                foregroundHex = "FFFFFF",
                highlightHex = "FF72C6",
                outlineHex = "46203D",
                animation = CaptionAnimation.BOUNCY,
            ),
        ),
        CaptionTemplate(
            id = "slide-left",
            name = "Slide Left",
            category = "Motion",
            description = "Textul intră din stânga",
            style = CaptionStyle(
                foregroundHex = "FFFFFF",
                highlightHex = "78E7FF",
                animation = CaptionAnimation.SLIDE_LEFT,
            ),
        ),
        CaptionTemplate(
            id = "slide-right",
            name = "Slide Right",
            category = "Motion",
            description = "Textul intră din dreapta",
            style = CaptionStyle(
                foregroundHex = "FFFFFF",
                highlightHex = "A8FF78",
                animation = CaptionAnimation.SLIDE_RIGHT,
            ),
        ),
        CaptionTemplate(
            id = "glow-wave",
            name = "Glow Wave",
            category = "Motion",
            description = "Halo colorat care pulsează",
            style = CaptionStyle(
                foregroundHex = "F7F3FF",
                highlightHex = "B68CFF",
                outlineHex = "50337A",
                outlineWidth = 1.5f,
                shadowRadius = 8f,
                animation = CaptionAnimation.GLOW,
            ),
        ),
        CaptionTemplate(
            id = "flicker",
            name = "Flicker",
            category = "Motion",
            description = "Intrare scurtă cu pâlpâire",
            style = CaptionStyle(
                foregroundHex = "FFF5CE",
                highlightHex = "FFBA52",
                animation = CaptionAnimation.FLICKER,
            ),
        ),
        CaptionTemplate(
            id = "glass",
            name = "Glass",
            category = "Clean",
            description = "Text cu transparență și contur",
            style = CaptionStyle(
                foregroundHex = "E9F3FF",
                highlightHex = "7EC8FF",
                outlineHex = "243247",
                outlineWidth = 2f,
                animation = CaptionAnimation.TRANSPARENT,
            ),
        ),
        CaptionTemplate(
            id = "prism-gradient",
            name = "Prism Gradient",
            category = "Color",
            description = "Accente cromatice alternante",
            style = CaptionStyle(
                foregroundHex = "FFFFFF",
                highlightHex = "64E6D2",
                outlineHex = "202747",
                animation = CaptionAnimation.GRADIENT,
            ),
        ),
        CaptionTemplate(
            id = "boxed",
            name = "Boxed",
            category = "Clean",
            description = "Text pe fundal contrastant",
            style = CaptionStyle(
                foregroundHex = "FFFFFF",
                highlightHex = "FFDF5D",
                backgroundHex = "CC15171E",
                outlineWidth = 0f,
                shadowRadius = 0f,
                animation = CaptionAnimation.BOXED,
            ),
        ),
        CaptionTemplate(
            id = "typewriter",
            name = "Typewriter",
            category = "Motion",
            description = "Revelare progresivă a textului",
            style = CaptionStyle(
                fontFamily = "Monospace",
                foregroundHex = "D6FFB7",
                highlightHex = "FFFFFF",
                outlineHex = "16301D",
                animation = CaptionAnimation.TYPEWRITER,
            ),
        ),
        CaptionTemplate(
            id = "word-pop",
            name = "Word Pop",
            category = "Trending",
            description = "Cuvintele apar pe rând cu accent",
            style = CaptionStyle(
                foregroundHex = "FFFFFF",
                highlightHex = "FF8A54",
                outlineHex = "3A2019",
                animation = CaptionAnimation.WORD_POP,
            ),
        ),
        CaptionTemplate(
            id = "center-stack",
            name = "Center Stack",
            category = "Trending",
            description = "Compoziție compactă, centrată",
            style = CaptionStyle(
                foregroundHex = "FFFFFF",
                highlightHex = "FFD166",
                backgroundHex = "9912141A",
                position = CaptionPosition.MIDDLE_CENTER,
                maxLines = 3,
                animation = CaptionAnimation.STACK,
            ),
        ),
        CaptionTemplate(
            id = "minimal-clean",
            name = "Minimal Clean",
            category = "Clean",
            description = "Subtitrare simplă, lizibilă și stabilă",
            style = CaptionStyle(
                fontSize = 58f,
                weight = CaptionWeight.BOLD,
                foregroundHex = "FFFFFF",
                highlightHex = "FFFFFF",
                outlineHex = "000000",
                outlineWidth = 2f,
                shadowRadius = 1f,
                animation = CaptionAnimation.NONE,
            ),
        ),
    )

    val default: CaptionTemplate get() = all.first()

    fun find(id: String): CaptionTemplate = all.firstOrNull { it.id == id } ?: default
}
