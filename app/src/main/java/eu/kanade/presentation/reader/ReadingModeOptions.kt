package eu.kanade.presentation.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The reading modes as full-width rows - icon, whole name, radio button - so a name like
 * "Paged (right to left)" is never cut short, whatever the screen's width.
 */
@Composable
fun ReadingModeOptions(
    options: List<ReadingMode>,
    selected: ReadingMode,
    onSelect: (ReadingMode) -> Unit,
    modifier: Modifier = Modifier,
    labelFor: @Composable (ReadingMode) -> String = { stringResource(it.stringRes) },
) {
    Column(modifier = modifier.selectableGroup()) {
        options.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = mode == selected,
                        onClick = { onSelect(mode) },
                        role = Role.RadioButton,
                    )
                    .padding(vertical = MaterialTheme.padding.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = mode == selected, onClick = null)
                Icon(
                    imageVector = ImageVector.vectorResource(mode.iconRes),
                    contentDescription = null,
                    modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
                )
                Text(
                    text = labelFor(mode),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
