package eu.kanade.tachiyomi.ui.player.cast

import androidx.compose.runtime.Immutable
import com.google.android.gms.cast.TextTrackStyle
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * How subtitles look on the TV while casting: size, font, colour, how see-through they are, their
 * edge, and what - if anything - is behind them. By default plain white, outlined, on nothing: the
 * TV's own default puts them on a black box.
 */
@Immutable
@Serializable
data class CastSubtitleStyle(
    val size: Float = 1f,
    val font: Font = Font.SANS,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val textColor: TextColor = TextColor.WHITE,
    /** How solid the text is, in percent. */
    val textOpacity: Int = 100,
    val edge: Edge = Edge.OUTLINE,
    /** How solid the box behind the text is, in percent: 0, no box at all. */
    val backgroundOpacity: Int = 0,
) {
    enum class Font(val castFamily: Int) {
        SANS(TextTrackStyle.FONT_FAMILY_SANS_SERIF),
        SERIF(TextTrackStyle.FONT_FAMILY_SERIF),
        MONO(TextTrackStyle.FONT_FAMILY_MONOSPACED_SANS_SERIF),
        CASUAL(TextTrackStyle.FONT_FAMILY_CASUAL),
        CURSIVE(TextTrackStyle.FONT_FAMILY_CURSIVE),
        SMALL_CAPS(TextTrackStyle.FONT_FAMILY_SMALL_CAPITALS),
    }

    enum class TextColor(val rgb: Int) {
        WHITE(0xFFFFFF),
        YELLOW(0xFFEB3B),
        CYAN(0x4DD0E1),
        GREEN(0x81C784),
        PINK(0xF48FB1),
    }

    enum class Edge(val castEdge: Int) {
        NONE(TextTrackStyle.EDGE_TYPE_NONE),
        OUTLINE(TextTrackStyle.EDGE_TYPE_OUTLINE),
        SHADOW(TextTrackStyle.EDGE_TYPE_DROP_SHADOW),
        RAISED(TextTrackStyle.EDGE_TYPE_RAISED),
        DEPRESSED(TextTrackStyle.EDGE_TYPE_DEPRESSED),
    }

    /** The text's colour with its opacity, as ARGB. */
    val textArgb: Int get() = argb(textColor.rgb, textOpacity)

    /** The box behind the text, black at its opacity - see-through altogether at 0. */
    val backgroundArgb: Int get() = argb(0x000000, backgroundOpacity)

    /** The style as the Cast receiver takes it. */
    fun toTextTrackStyle(): TextTrackStyle = TextTrackStyle().apply {
        fontScale = size
        fontGenericFamily = font.castFamily
        fontStyle = when {
            bold && italic -> TextTrackStyle.FONT_STYLE_BOLD_ITALIC
            bold -> TextTrackStyle.FONT_STYLE_BOLD
            italic -> TextTrackStyle.FONT_STYLE_ITALIC
            else -> TextTrackStyle.FONT_STYLE_NORMAL
        }
        foregroundColor = textArgb
        edgeType = edge.castEdge
        edgeColor = argb(0x000000, 100)
        backgroundColor = backgroundArgb
        // No window around the cues either: only the box behind the text, if any.
        windowType = TextTrackStyle.WINDOW_TYPE_NONE
        windowColor = argb(0x000000, 0)
    }

    fun encode(): String = json.encodeToString(this)

    companion object {
        val Sizes = listOf(0.8f, 1f, 1.3f, 1.6f)

        private val json = Json { ignoreUnknownKeys = true }

        /** A saved style, or the default for one that can't be read. */
        fun decode(saved: String): CastSubtitleStyle =
            runCatching { json.decodeFromString<CastSubtitleStyle>(saved) }.getOrDefault(CastSubtitleStyle())

        /**
         * [rgb] at [percent] opacity, as ARGB. Never 0, though: the Cast SDK takes a colour of 0 for
         * none set and leaves it out, and the TV then uses its own - a black box. Fully see-through
         * black is sent as fully see-through white instead, which looks the same: like nothing.
         */
        fun argb(rgb: Int, percent: Int): Int {
            val alpha = (percent.coerceIn(0, 100) * 255 + 50) / 100
            val color = (alpha shl 24) or (rgb and 0xFFFFFF)
            return if (color == 0) TRANSPARENT else color
        }

        /** See-through, and not 0. */
        const val TRANSPARENT = 0x00FFFFFF
    }
}
