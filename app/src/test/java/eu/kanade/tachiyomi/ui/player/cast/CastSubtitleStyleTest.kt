package eu.kanade.tachiyomi.ui.player.cast

import android.app.Application
import com.google.android.gms.cast.TextTrackStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/** Subtitles on the TV look as they were set to - and by default, with no black box behind them. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class CastSubtitleStyleTest {

    @Test
    fun `by default, white and outlined on nothing`() {
        val style = CastSubtitleStyle().toTextTrackStyle()
        assertEquals(0, style.backgroundColor ushr 24)
        // Not 0: the Cast SDK leaves a color of 0 out as unset, and the TV's own default is a black box.
        assertTrue(style.backgroundColor != 0)
        assertEquals(0xFFFFFFFF.toInt(), style.foregroundColor)
        assertEquals(TextTrackStyle.EDGE_TYPE_OUTLINE, style.edgeType)
        assertEquals(TextTrackStyle.WINDOW_TYPE_NONE, style.windowType)
    }

    @Test
    fun `font, weight, colour, opacity, edge and box, as set`() {
        val style = CastSubtitleStyle(
            size = 1.3f,
            font = CastSubtitleStyle.Font.SERIF,
            bold = true,
            italic = true,
            textColor = CastSubtitleStyle.TextColor.YELLOW,
            textOpacity = 50,
            edge = CastSubtitleStyle.Edge.SHADOW,
            backgroundOpacity = 25,
        ).toTextTrackStyle()
        assertEquals(1.3f, style.fontScale)
        assertEquals(TextTrackStyle.FONT_FAMILY_SERIF, style.fontGenericFamily)
        assertEquals(TextTrackStyle.FONT_STYLE_BOLD_ITALIC, style.fontStyle)
        assertEquals(0x80FFEB3B.toInt(), style.foregroundColor)
        assertEquals(TextTrackStyle.EDGE_TYPE_DROP_SHADOW, style.edgeType)
        assertEquals(0x40000000, style.backgroundColor)
    }

    @Test
    fun `kept as set, and a saved style that can't be read is the default`() {
        val style = CastSubtitleStyle(font = CastSubtitleStyle.Font.MONO, backgroundOpacity = 60)
        assertEquals(style, CastSubtitleStyle.decode(style.encode()))
        assertEquals(CastSubtitleStyle(), CastSubtitleStyle.decode(""))
        assertEquals(CastSubtitleStyle(), CastSubtitleStyle.decode("{not json"))
    }
}
