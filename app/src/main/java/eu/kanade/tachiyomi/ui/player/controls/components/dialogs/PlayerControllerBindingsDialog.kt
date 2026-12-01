package eu.kanade.tachiyomi.ui.player.controls.components.dialogs

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.getSystemService
import eu.kanade.domain.controller.ControllerAction
import eu.kanade.domain.controller.ControllerPreferences
import eu.kanade.domain.controller.ControllerSection
import eu.kanade.presentation.more.settings.screen.controller.ControllerKeyCaptureDialog
import eu.kanade.presentation.more.settings.screen.controller.controllerBindings
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/** The player's controller bindings, from the player itself: view them and change them. */
@Composable
fun PlayerControllerBindingsDialog(onDismissRequest: () -> Unit) {
    val preferences = remember { Injekt.get<ControllerPreferences>() }
    var editing by remember { mutableStateOf<ControllerAction?>(null) }
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.testTag("player_bindings_dialog"),
        ) {
            LazyColumn(modifier = Modifier.heightIn(max = 520.dp)) {
                controllerBindings(preferences, listOf(ControllerSection.PLAYER), onEdit = { editing = it })
                item {
                    Text(
                        text = stringResource(AYMR.strings.controller_more_in_settings),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                item {
                    TextButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                    ) { Text(stringResource(MR.strings.action_ok)) }
                }
            }
        }
    }
    editing?.let { action ->
        ControllerKeyCaptureDialog(action = action, preferences = preferences, onDismissRequest = { editing = null })
    }
}

/** Whether a gamepad or joystick is connected. */
fun Context.hasGameController(): Boolean {
    val inputManager = getSystemService<InputManager>() ?: return false
    return inputManager.inputDeviceIds.any { id ->
        val sources = inputManager.getInputDevice(id)?.sources ?: return@any false
        sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD ||
            sources and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK
    }
}
