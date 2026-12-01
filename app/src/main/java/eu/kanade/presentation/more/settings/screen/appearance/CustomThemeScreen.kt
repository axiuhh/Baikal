package eu.kanade.presentation.more.settings.screen.appearance

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.CustomTheme
import eu.kanade.domain.ui.model.CustomThemeStyle
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.more.settings.widget.AppThemePreviewItem
import eu.kanade.presentation.more.settings.widget.ColorPickerDialog
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.presentation.util.Screen
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/** Make a theme, or change one made before ([themeId]): colours, a style, a name. */
class CustomThemeScreen(private val themeId: Long? = null) : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val uiPreferences = remember { Injekt.get<UiPreferences>() }
        val existing = remember { uiPreferences.customThemes().get().firstOrNull { it.id == themeId } }
        val defaultName = stringResource(AYMR.strings.custom_theme_default_name)

        CustomThemeEditor(
            initial = existing ?: CustomTheme(
                id = System.currentTimeMillis(),
                name = defaultName,
                primary = 0xFF0B4F6C.toInt(),
            ),
            isNew = existing == null,
            navigateUp = navigator::pop,
            onSave = { theme ->
                val themes = uiPreferences.customThemes().get()
                uiPreferences.customThemes().set(
                    if (themes.any { it.id == theme.id }) {
                        themes.map { if (it.id == theme.id) theme else it }
                    } else {
                        themes + theme
                    },
                )
                uiPreferences.customThemeId().set(theme.id)
                uiPreferences.appTheme().set(AppTheme.CUSTOM)
                navigator.pop()
                (context as? Activity)?.let { ActivityCompat.recreate(it) }
            },
            onDelete = { theme ->
                uiPreferences.customThemes().set(uiPreferences.customThemes().get().filterNot { it.id == theme.id })
                val wasInUse = uiPreferences.appTheme().get() == AppTheme.CUSTOM &&
                    uiPreferences.customThemeId().get() == theme.id
                navigator.pop()
                if (wasInUse) {
                    uiPreferences.appTheme().set(AppTheme.ICE)
                    (context as? Activity)?.let { ActivityCompat.recreate(it) }
                }
            },
        )
    }
}

/** The editor itself, apart from where themes are kept: for the screen, and to test. */
@Composable
fun CustomThemeEditor(
    initial: CustomTheme,
    isNew: Boolean,
    navigateUp: () -> Unit,
    onSave: (CustomTheme) -> Unit,
    onDelete: (CustomTheme) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var primary by rememberSaveable { mutableStateOf(initial.primary) }
    var secondary by rememberSaveable { mutableStateOf(initial.secondary) }
    var tertiary by rememberSaveable { mutableStateOf(initial.tertiary) }
    var neutral by rememberSaveable { mutableStateOf(initial.neutral) }
    var style by rememberSaveable { mutableStateOf(initial.style) }
    val theme =
        CustomTheme(initial.id, name.trim().ifBlank { initial.name }, primary, secondary, tertiary, neutral, style)

    // Which colour is being picked, and what to do with it.
    var picking by remember { mutableStateOf<Pair<StringResource, (Int) -> Unit>?>(null) }
    var pickingFrom by remember { mutableStateOf(Color.Unspecified) }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(if (isNew) AYMR.strings.custom_theme_new else AYMR.strings.custom_theme_edit),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        LazyColumn(contentPadding = contentPadding, modifier = Modifier.testTag("theme_editor")) {
            item {
                // How it looks, light and dark, as it's changed.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                ) {
                    ThemePreview(theme, dark = false, label = stringResource(AYMR.strings.custom_theme_light))
                    ThemePreview(theme, dark = true, label = stringResource(AYMR.strings.custom_theme_dark))
                }
            }
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(AYMR.strings.custom_theme_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("theme_name"),
                )
            }
            item {
                ColorRow(AYMR.strings.custom_theme_primary, primary, automatic = false, onClick = {
                    pickingFrom = Color(primary)
                    picking = AYMR.strings.custom_theme_primary to { primary = it }
                }, onClear = null)
            }
            item {
                ColorRow(AYMR.strings.custom_theme_secondary, secondary, automatic = secondary == null, onClick = {
                    pickingFrom = Color(secondary ?: primary)
                    picking = AYMR.strings.custom_theme_secondary to { secondary = it }
                }, onClear = { secondary = null })
            }
            item {
                ColorRow(AYMR.strings.custom_theme_tertiary, tertiary, automatic = tertiary == null, onClick = {
                    pickingFrom = Color(tertiary ?: primary)
                    picking = AYMR.strings.custom_theme_tertiary to { tertiary = it }
                }, onClear = { tertiary = null })
            }
            item {
                ColorRow(AYMR.strings.custom_theme_neutral, neutral, automatic = neutral == null, onClick = {
                    pickingFrom = Color(neutral ?: primary)
                    picking = AYMR.strings.custom_theme_neutral to { neutral = it }
                }, onClear = { neutral = null })
            }
            item {
                Text(
                    text = stringResource(AYMR.strings.custom_theme_style),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                )
            }
            CustomThemeStyle.entries.forEach { option ->
                item(key = option.name) {
                    ListItem(
                        headlineContent = { Text(stringResource(option.titleRes)) },
                        leadingContent = { RadioButton(selected = style == option, onClick = null) },
                        modifier = Modifier.selectable(selected = style == option, onClick = { style = option }),
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                ) {
                    if (!isNew) {
                        OutlinedButton(onClick = { onDelete(theme) }) {
                            Text(stringResource(AYMR.strings.custom_theme_delete))
                        }
                    }
                    Button(onClick = { onSave(theme) }, modifier = Modifier.testTag("theme_save")) {
                        Text(stringResource(AYMR.strings.custom_theme_save))
                    }
                }
            }
        }
    }

    picking?.let { (title, set) ->
        ColorPickerDialog(
            title = stringResource(title),
            initial = pickingFrom,
            onDismissRequest = { picking = null },
            onPick = {
                set(it.toArgb())
                picking = null
            },
        )
    }
}

@Composable
private fun ThemePreview(theme: CustomTheme, dark: Boolean, label: String) {
    Column(modifier = Modifier.width(110.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        TachiyomiTheme(appTheme = AppTheme.CUSTOM, customTheme = theme, darkPreview = dark) {
            AppThemePreviewItem(selected = false, onClick = {})
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ColorRow(
    title: StringResource,
    color: Int?,
    automatic: Boolean,
    onClick: () -> Unit,
    onClear: (() -> Unit)?,
) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = if (automatic) {
            { Text(stringResource(AYMR.strings.custom_theme_automatic)) }
        } else {
            null
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .padding(3.dp)
                    .background(
                        if (color == null || automatic) MaterialTheme.colorScheme.surfaceVariant else Color(color),
                        CircleShape,
                    ),
            )
        },
        trailingContent = if (onClear != null && !automatic) {
            {
                IconButton(onClick = onClear) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(AYMR.strings.custom_theme_automatic))
                }
            }
        } else {
            null
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
