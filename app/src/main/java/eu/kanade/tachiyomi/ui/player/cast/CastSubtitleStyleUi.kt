package eu.kanade.tachiyomi.ui.player.cast

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.roundToInt

/**
 * The subtitles on the TV, styled: size, font, bold and italic, colour, how see-through the text
 * is, its edge, and the box behind it - each change on the TV straight away, and shown here on a
 * stand-in scene first.
 */
@Composable
fun CastSubtitleStyleDialog(
    style: CastSubtitleStyle,
    onChange: (CastSubtitleStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(AYMR.strings.cast_subtitle_style)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                CastSubtitlePreview(style)

                Heading(AYMR.strings.cast_subtitle_size)
                Choices(
                    CastSubtitleStyle.Sizes.zip(SizeNames),
                    selected = { (size, _) -> size == style.size },
                    label = { (_, name) -> stringResource(name) },
                    onPick = { (size, _) -> onChange(style.copy(size = size)) },
                )

                Heading(AYMR.strings.cast_subtitle_font)
                Choices(
                    CastSubtitleStyle.Font.entries,
                    selected = { it == style.font },
                    label = { stringResource(it.title) },
                    onPick = { onChange(style.copy(font = it)) },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = style.bold,
                        onClick = { onChange(style.copy(bold = !style.bold)) },
                        label = { Text(stringResource(AYMR.strings.cast_subtitle_bold), fontWeight = FontWeight.Bold) },
                    )
                    FilterChip(
                        selected = style.italic,
                        onClick = { onChange(style.copy(italic = !style.italic)) },
                        label = {
                            Text(stringResource(AYMR.strings.cast_subtitle_italic), fontStyle = FontStyle.Italic)
                        },
                    )
                }

                Heading(AYMR.strings.cast_subtitle_color)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CastSubtitleStyle.TextColor.entries.forEach { color ->
                        val selected = color == style.textColor
                        val name = stringResource(color.title)
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF000000 or color.rgb.toLong()))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = CircleShape,
                                )
                                .clickable { onChange(style.copy(textColor = color)) }
                                .semantics {
                                    contentDescription = name
                                    this.selected = selected
                                },
                        )
                    }
                }

                Heading(AYMR.strings.cast_subtitle_text_opacity, "${style.textOpacity}%")
                Slider(
                    value = style.textOpacity.toFloat(),
                    onValueChange = { onChange(style.copy(textOpacity = (it / 5).roundToInt() * 5)) },
                    valueRange = 25f..100f,
                    modifier = Modifier.testTag("cast_text_opacity"),
                )

                Heading(AYMR.strings.cast_subtitle_edge)
                Choices(
                    CastSubtitleStyle.Edge.entries,
                    selected = { it == style.edge },
                    label = { stringResource(it.title) },
                    onPick = { onChange(style.copy(edge = it)) },
                )

                Heading(
                    AYMR.strings.cast_subtitle_background,
                    if (style.backgroundOpacity == 0) {
                        stringResource(AYMR.strings.cast_subtitle_background_none)
                    } else {
                        "${style.backgroundOpacity}%"
                    },
                )
                Slider(
                    value = style.backgroundOpacity.toFloat(),
                    onValueChange = { onChange(style.copy(backgroundOpacity = (it / 5).roundToInt() * 5)) },
                    valueRange = 0f..100f,
                    modifier = Modifier.testTag("cast_background_opacity"),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_ok)) }
        },
        dismissButton = {
            TextButton(onClick = { onChange(CastSubtitleStyle()) }) {
                Text(stringResource(MR.strings.action_reset))
            }
        },
    )
}

/** A line of subtitles in [style] over a stand-in for a scene - near enough what the TV shows. */
@Composable
fun CastSubtitlePreview(style: CastSubtitleStyle, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(
                Brush.linearGradient(listOf(Color(0xFF3E6A8A), Color(0xFFD9A066), Color(0xFF2E4A3A))),
            )
            .padding(bottom = 10.dp)
            .testTag("cast_subtitle_preview"),
    ) {
        val text = stringResource(AYMR.strings.cast_subtitle_sample)
        val base = TextStyle(
            fontSize = (16 * style.size).sp,
            fontFamily = when (style.font) {
                CastSubtitleStyle.Font.SERIF -> FontFamily.Serif
                CastSubtitleStyle.Font.MONO -> FontFamily.Monospace
                CastSubtitleStyle.Font.CURSIVE, CastSubtitleStyle.Font.CASUAL -> FontFamily.Cursive
                else -> FontFamily.SansSerif
            },
            fontFeatureSettings = "smcp".takeIf { style.font == CastSubtitleStyle.Font.SMALL_CAPS },
            fontWeight = if (style.bold) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (style.italic) FontStyle.Italic else FontStyle.Normal,
            textAlign = TextAlign.Center,
        )
        Box(
            Modifier
                .background(Color(style.backgroundArgb))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            if (style.edge == CastSubtitleStyle.Edge.OUTLINE) {
                Text(text, style = base.copy(color = Color.Black, drawStyle = Stroke(width = 5f)))
            }
            Text(
                text,
                style = base.copy(
                    color = Color(style.textArgb),
                    shadow = when (style.edge) {
                        CastSubtitleStyle.Edge.SHADOW -> Shadow(Color.Black, Offset(3f, 3f), 4f)
                        CastSubtitleStyle.Edge.RAISED -> Shadow(Color.Black, Offset(-2f, -2f), 1f)
                        CastSubtitleStyle.Edge.DEPRESSED -> Shadow(Color.Black, Offset(2f, 2f), 1f)
                        else -> null
                    },
                ),
            )
        }
    }
}

@Composable
private fun Heading(title: StringResource, value: String? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(title), style = MaterialTheme.typography.labelLarge)
        value?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun <T> Choices(
    options: List<T>,
    selected: (T) -> Boolean,
    label: @Composable (T) -> String,
    onPick: (T) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected = selected(option), onClick = { onPick(option) }, label = { Text(label(option)) })
        }
    }
}

private val SizeNames = listOf(
    AYMR.strings.cast_size_small,
    AYMR.strings.cast_size_normal,
    AYMR.strings.cast_size_large,
    AYMR.strings.cast_size_huge,
)

private val CastSubtitleStyle.Font.title: StringResource
    get() = when (this) {
        CastSubtitleStyle.Font.SANS -> AYMR.strings.cast_font_sans
        CastSubtitleStyle.Font.SERIF -> AYMR.strings.cast_font_serif
        CastSubtitleStyle.Font.MONO -> AYMR.strings.cast_font_mono
        CastSubtitleStyle.Font.CASUAL -> AYMR.strings.cast_font_casual
        CastSubtitleStyle.Font.CURSIVE -> AYMR.strings.cast_font_cursive
        CastSubtitleStyle.Font.SMALL_CAPS -> AYMR.strings.cast_font_small_caps
    }

private val CastSubtitleStyle.TextColor.title: StringResource
    get() = when (this) {
        CastSubtitleStyle.TextColor.WHITE -> AYMR.strings.cast_color_white
        CastSubtitleStyle.TextColor.YELLOW -> AYMR.strings.cast_color_yellow
        CastSubtitleStyle.TextColor.CYAN -> AYMR.strings.cast_color_cyan
        CastSubtitleStyle.TextColor.GREEN -> AYMR.strings.cast_color_green
        CastSubtitleStyle.TextColor.PINK -> AYMR.strings.cast_color_pink
    }

private val CastSubtitleStyle.Edge.title: StringResource
    get() = when (this) {
        CastSubtitleStyle.Edge.NONE -> AYMR.strings.cast_edge_none
        CastSubtitleStyle.Edge.OUTLINE -> AYMR.strings.cast_edge_outline
        CastSubtitleStyle.Edge.SHADOW -> AYMR.strings.cast_edge_shadow
        CastSubtitleStyle.Edge.RAISED -> AYMR.strings.cast_edge_raised
        CastSubtitleStyle.Edge.DEPRESSED -> AYMR.strings.cast_edge_depressed
    }
