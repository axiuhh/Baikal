package eu.kanade.presentation.more.settings.screen.controller

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.domain.controller.ControllerAction
import eu.kanade.domain.controller.ControllerPreferences
import eu.kanade.domain.controller.ControllerSection
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.more.settings.widget.SwitchPreferenceWidget
import eu.kanade.presentation.util.Screen
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/** Settings > Controller: what each of a controller's buttons does, and changing it. */
object SettingsControllerScreen : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val preferences = remember { Injekt.get<ControllerPreferences>() }
        ControllerBindingsEditor(
            preferences = preferences,
            sections = ControllerSection.entries,
            navigateUp = navigator::pop,
        )
    }
}

/** The bindings of [sections], to view and change; [navigateUp] where there's somewhere to go back to. */
@Composable
fun ControllerBindingsEditor(
    preferences: ControllerPreferences,
    sections: List<ControllerSection>,
    navigateUp: (() -> Unit)?,
) {
    var editing by remember { mutableStateOf<ControllerAction?>(null) }
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(AYMR.strings.pref_category_controller),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        LazyColumn(contentPadding = contentPadding, modifier = Modifier.testTag("controller_bindings")) {
            controllerIntro()
            if (ControllerSection.LIBRARY in sections) {
                item(key = "confirm_exit") {
                    val confirmExit by preferences.confirmExit().collectAsState()
                    SwitchPreferenceWidget(
                        title = stringResource(AYMR.strings.controller_confirm_exit),
                        subtitle = stringResource(AYMR.strings.controller_confirm_exit_summary),
                        checked = confirmExit,
                        onCheckedChanged = { preferences.confirmExit().set(it) },
                        modifier = Modifier.testTag("controller_confirm_exit"),
                    )
                }
            }
            controllerBindings(preferences, sections, onEdit = { editing = it })
            item(key = "reset") {
                ListItem(
                    headlineContent = { Text(stringResource(AYMR.strings.controller_reset)) },
                    leadingContent = { Icon(Icons.Outlined.RestartAlt, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { preferences.resetAll() },
                )
            }
        }
    }
    editing?.let { action ->
        ControllerKeyCaptureDialog(action = action, preferences = preferences, onDismissRequest = { editing = null })
    }
}

private fun LazyListScope.controllerIntro() {
    item(key = "intro") {
        Text(
            text = stringResource(AYMR.strings.controller_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
