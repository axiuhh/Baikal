package eu.kanade.tachiyomi.ui.player.cast

import android.view.ContextThemeWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.CastButtonFactory
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import android.graphics.Color as AndroidColor

/** The cast button, as YouTube has it: shows when there's a TV to cast to, and picks one. */
@Composable
fun CastButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val available = remember { PlayerCast.isAvailable(context) }
    if (!available) return
    AndroidView(
        factory = { ctx ->
            MediaRouteButton(ContextThemeWrapper(ctx, androidx.mediarouter.R.style.Theme_MediaRouter)).apply {
                CastButtonFactory.setUpMediaRouteButton(ctx.applicationContext, this)
                // White, over the video, like the player's other buttons.
                setRemoteIndicatorDrawable(
                    androidx.core.content.ContextCompat.getDrawable(
                        ctx,
                        androidx.mediarouter.R.drawable.mr_button_dark,
                    ),
                )
                contentDescription = context.getString(androidx.mediarouter.R.string.mr_button_content_description)
                setBackgroundColor(AndroidColor.TRANSPARENT)
            }
        },
        modifier = modifier.size(48.dp).testTag("cast_button"),
    )
}

/** Milliseconds as m:ss, or h:mm:ss. */
fun castTime(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    val h = seconds / 3600
    val m = seconds / 60 % 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** A video the source offers - a quality, from one of its hosters - for the casting screen. */
@androidx.compose.runtime.Immutable
data class CastQuality(val hoster: Int, val video: Int, val label: String, val selected: Boolean)

/** What else the casting screen can do, from the player: other videos, other episodes. */
@androidx.compose.runtime.Immutable
data class CastExtras(
    val qualities: List<CastQuality> = emptyList(),
    val onQuality: (CastQuality) -> Unit = {},
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onSubtitleStyle: (CastSubtitleStyle) -> Unit = PlayerCast::setSubtitleStyle,
    /** Whether the remote's held in portrait, rather than turning with the phone. */
    val portraitLocked: Boolean = false,
    val onPortraitLock: ((Boolean) -> Unit)? = null,
    /** The series' cover: what the remote's lights take their colors from. */
    val cover: Any? = null,
    val seriesTitle: String? = null,
    /** Out to the series' episodes, the TV still playing. */
    val onBack: (() -> Unit)? = null,
    /** Getting around the remote's buttons with a controller. */
    val navigating: Boolean = false,
    /** A controller's connected: the remote says what it's doing - the TV, or the buttons. */
    val controllerConnected: Boolean = false,
)

internal enum class CastPick { SUBTITLES, AUDIO, QUALITY, STYLE }

/** A list of [options] - each its label and whether it's the one on - to pick one from. */
@Composable
internal fun CastPicker(
    title: String,
    options: List<Pair<String, Boolean>>,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
    note: String? = null,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                note?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                options.forEachIndexed { index, (label, selected) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onPick(index)
                                onDismiss()
                            }
                            .padding(vertical = 4.dp),
                    ) {
                        androidx.compose.material3.RadioButton(selected = selected, onClick = null)
                        Text(label, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(stringResource(MR.strings.action_cancel))
            }
        },
    )
}
