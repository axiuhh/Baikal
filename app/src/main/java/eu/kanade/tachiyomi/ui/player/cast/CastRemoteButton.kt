package eu.kanade.tachiyomi.ui.player.cast

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.ExtendedFloatingActionButton
import tachiyomi.presentation.core.i18n.stringResource

/**
 * While the TV plays and the app's looked around - the episodes, the library, anything - a little
 * remote in the bottom right corner, back to the casting controls for what's on.
 */
@Composable
fun CastRemoteButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val state by PlayerCast.state.collectAsState()
    val now by PlayerCast.nowCasting.collectAsState()
    val showing = state is CastState.Casting && now != null
    AnimatedVisibility(
        visible = showing,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            // Clear of the bottom bar, and of a screen's own button in the corner.
            .padding(end = 16.dp, bottom = 96.dp),
    ) {
        // The same frosted glass as a series' Start and Resume button, folded to its icon.
        ExtendedFloatingActionButton(
            text = { Text(stringResource(AYMR.strings.cast_open_remote)) },
            icon = {
                Icon(Icons.Filled.SettingsRemote, contentDescription = stringResource(AYMR.strings.cast_open_remote))
            },
            onClick = {
                val casting = now ?: return@ExtendedFloatingActionButton
                context.startActivity(PlayerActivity.newIntent(context, casting.animeId, casting.episodeId))
            },
            expanded = false,
            modifier = Modifier.testTag("cast_remote_button"),
        )
    }
}
