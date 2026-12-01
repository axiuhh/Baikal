package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

/** Colours to start from: Baikal's own blues first, then round the wheel. */
private val Swatches = listOf(
    0xFF0B4F6C, 0xFF3FA7D6, 0xFF8FD3F0, 0xFF1B998B, 0xFF2E7D32, 0xFF9CCC65,
    0xFFF9A825, 0xFFEF6C00, 0xFFD84315, 0xFFC62828, 0xFFAD1457, 0xFF8E24AA,
    0xFF5E35B1, 0xFF3949AB, 0xFF546E7A, 0xFF795548,
).map { Color(it) }

/**
 * Picks a colour: by hue, saturation and brightness - sliders that work by touch and by a
 * controller's d-pad alike - from a row of swatches, or as a hex code.
 */
@Composable
fun ColorPickerDialog(
    title: String,
    initial: Color,
    onDismissRequest: () -> Unit,
    onPick: (Color) -> Unit,
) {
    val start = remember { initial.toHsv() }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var value by remember { mutableFloatStateOf(start[2]) }
    val color = Color.hsv(hue, saturation, value)
    var hex by remember { mutableStateOf(color.toHex()) }

    fun setColor(new: Color, updateHex: Boolean = true) {
        val hsv = new.toHsv()
        hue = hsv[0]
        saturation = hsv[1]
        value = hsv[2]
        if (updateHex) hex = new.toHex()
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(color)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .testTag("color_preview"),
                )
                GradientSlider(
                    value = hue / 360f,
                    onValueChange = {
                        hue = it * 360f
                        hex = Color.hsv(hue, saturation, value).toHex()
                    },
                    brush = Brush.horizontalGradient(
                        (0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) },
                    ),
                    modifier = Modifier.testTag("hue_slider"),
                )
                GradientSlider(
                    value = saturation,
                    onValueChange = {
                        saturation = it
                        hex = Color.hsv(hue, saturation, value).toHex()
                    },
                    brush = Brush.horizontalGradient(
                        listOf(Color.hsv(hue, 0f, value), Color.hsv(hue, 1f, value)),
                    ),
                )
                GradientSlider(
                    value = value,
                    onValueChange = {
                        value = it
                        hex = Color.hsv(hue, saturation, value).toHex()
                    },
                    brush = Brush.horizontalGradient(
                        listOf(Color.Black, Color.hsv(hue, saturation, 1f)),
                    ),
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Swatches.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .clickable { setColor(swatch) },
                        )
                    }
                }
                OutlinedTextField(
                    value = hex,
                    onValueChange = { text ->
                        hex = text.uppercase().filter { it == '#' || it.isDigit() || it in 'A'..'F' }.take(7)
                        parseHex(hex)?.let { setColor(it, updateHex = false) }
                    },
                    label = { Text(stringResource(AYMR.strings.color_hex)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hex_field"),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(color) }) { Text(stringResource(MR.strings.action_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(MR.strings.action_cancel)) }
        },
    )
}

/**
 * A slider over a [brush]: drag or tap it, or focus it and nudge it with left and right (a d-pad or
 * a keyboard's arrows), 2% at a time.
 */
@Composable
private fun GradientSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    brush: Brush,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val thumb = 22.dp
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(thumb)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        onValueChange((value - 0.02f).coerceIn(0f, 1f))
                        true
                    }
                    Key.DirectionRight -> {
                        onValueChange((value + 0.02f).coerceIn(0f, 1f))
                        true
                    }
                    else -> false
                }
            }
            .onFocusChanged { focused = it.isFocused }
            .focusable(),
    ) {
        val width = constraints.maxWidth.toFloat()
        fun set(x: Float) = onValueChange((x / width).coerceIn(0f, 1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(thumb)
                .clip(RoundedCornerShape(thumb / 2))
                .background(brush)
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = RoundedCornerShape(thumb / 2),
                )
                .pointerInput(width) { detectTapGestures { set(it.x) } }
                .pointerInput(width) { detectDragGestures { change, _ -> set(change.position.x) } },
        )
        val offset = with(LocalDensity.current) { (value * width).toDp() } - thumb / 2
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = offset.coerceIn(0.dp, maxWidth - thumb))
                .size(thumb)
                .border(3.dp, Color.White, CircleShape)
                .border(4.dp, Color.Black.copy(alpha = 0.25f), CircleShape),
        )
    }
}

private fun Color.toHsv(): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv
}

/** As "#RRGGBB". */
fun Color.toHex(): String = "#%06X".format(toArgb() and 0xFFFFFF)

/** "#RRGGBB" or "RRGGBB" as a colour, or null. */
fun parseHex(text: String): Color? {
    val digits = text.removePrefix("#")
    if (digits.length != 6) return null
    return digits.toLongOrNull(16)?.let { Color(0xFF000000 or it) }
}
