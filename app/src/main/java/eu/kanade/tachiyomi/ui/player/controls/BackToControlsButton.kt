package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.ExtendedFloatingActionButton
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The library open below the player, the show playing on above it: a little remote in the bottom
 * right corner - as while casting - back to tabletop mode's controls.
 */
@Composable
fun BackToControlsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    // The same frosted glass as the casting remote's button, folded to its icon.
    ExtendedFloatingActionButton(
        text = { Text(stringResource(AYMR.strings.tabletop_back_to_controls)) },
        icon = {
            Icon(
                Icons.Filled.SettingsRemote,
                contentDescription = stringResource(AYMR.strings.tabletop_back_to_controls),
            )
        },
        onClick = onClick,
        expanded = false,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            // Clear of the bottom bar, and of a screen's own button in the corner.
            .padding(end = 16.dp, bottom = 96.dp)
            .testTag("back_to_controls"),
    )
}
