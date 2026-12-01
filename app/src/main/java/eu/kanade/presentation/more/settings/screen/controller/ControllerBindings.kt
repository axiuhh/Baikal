package eu.kanade.presentation.more.settings.screen.controller

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.domain.controller.ControllerAction
import eu.kanade.domain.controller.ControllerPreferences
import eu.kanade.domain.controller.ControllerSection
import eu.kanade.domain.controller.controllerKeyName
import eu.kanade.domain.controller.isBindableKey
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/**
 * The bindings of [sections], an action to a row - pick one, then press the button for it. For
 * Settings > Controller, and the player's own controller button.
 */
fun LazyListScope.controllerBindings(
    preferences: ControllerPreferences,
    sections: List<ControllerSection>,
    onEdit: (ControllerAction) -> Unit,
) {
    sections.forEach { section ->
        item(key = "section-${section.name}") {
            Text(
                text = stringResource(section.titleRes),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
            )
        }
        ControllerAction.entries.filter { it.section == section }.forEach { action ->
            item(key = action.name) {
                ControllerBindingRow(preferences, action, onClick = { onEdit(action) })
            }
        }
    }
}

@Composable
private fun ControllerBindingRow(preferences: ControllerPreferences, action: ControllerAction, onClick: () -> Unit) {
    val keyCode by preferences.binding(action).collectAsState()
    ListItem(
        headlineContent = { Text(stringResource(action.titleRes)) },
        trailingContent = {
            Text(
                text = controllerKeyName(keyCode),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("binding-${action.name}"),
            )
        },
        // See-through, as the other settings' rows are: no box over the frost behind them.
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("action-${action.name}"),
    )
}

/**
 * Waits for the button to bind [action] to, and binds it. The d-pad still gets around the dialog -
 * to Unbind or Cancel - and isn't bindable.
 */
@Composable
fun ControllerKeyCaptureDialog(
    action: ControllerAction,
    preferences: ControllerPreferences,
    onDismissRequest: () -> Unit,
) {
    val capture = remember { FocusRequester() }
    var listening by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { capture.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(action.titleRes)) },
        text = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .border(
                        width = if (listening) 2.dp else 1.dp,
                        color = if (listening) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = RoundedCornerShape(12.dp),
                    )
                    .focusRequester(capture)
                    .onFocusChanged { listening = it.isFocused }
                    .onPreviewKeyEvent { event ->
                        val keyCode = event.key.nativeKeyCode
                        if (event.type != KeyEventType.KeyDown || !isBindableKey(keyCode)) {
                            return@onPreviewKeyEvent false
                        }
                        preferences.bind(action, keyCode)
                        onDismissRequest()
                        true
                    }
                    .focusable()
                    .testTag("key_capture"),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(AYMR.strings.controller_press_button),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(
                            AYMR.strings.controller_bound_to,
                            controllerKeyName(preferences.keyFor(action)),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(MR.strings.action_cancel)) }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    preferences.unbind(action)
                    onDismissRequest()
                },
            ) { Text(stringResource(AYMR.strings.controller_unbind)) }
        },
    )
}
