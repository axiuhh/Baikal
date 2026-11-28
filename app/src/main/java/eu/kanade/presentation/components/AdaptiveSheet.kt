package eu.kanade.presentation.components

import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import cafe.adriel.voyager.core.annotation.InternalVoyagerApi
import cafe.adriel.voyager.core.lifecycle.DisposableEffectIgnoringConfiguration
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.Navigator
import eu.kanade.presentation.util.ScreenTransition
import eu.kanade.presentation.util.isTabletUi
import tachiyomi.presentation.core.components.material.LocalFrostedIce
import tachiyomi.presentation.core.components.material.LocalFrostedSheetBlur
import java.util.function.Consumer
import tachiyomi.presentation.core.components.AdaptiveSheet as AdaptiveSheetImpl

@OptIn(InternalVoyagerApi::class)
@Composable
fun NavigatorAdaptiveSheet(
    screen: Screen,
    enableSwipeDismiss: (Navigator) -> Boolean = { true },
    onDismissRequest: () -> Unit,
) {
    Navigator(
        screen = screen,
        content = { sheetNavigator ->
            AdaptiveSheet(
                enableSwipeDismiss = enableSwipeDismiss(sheetNavigator),
                onDismissRequest = onDismissRequest,
            ) {
                ScreenTransition(
                    navigator = sheetNavigator,
                    transition = {
                        fadeIn(animationSpec = tween(220, delayMillis = 90)) togetherWith
                            fadeOut(animationSpec = tween(90))
                    },
                )

                BackHandler(
                    enabled = sheetNavigator.size > 1,
                    onBack = sheetNavigator::pop,
                )
            }

            // Make sure screens are disposed no matter what
            if (sheetNavigator.parent?.disposeBehavior?.disposeNestedNavigators == false) {
                DisposableEffectIgnoringConfiguration {
                    onDispose {
                        sheetNavigator.items
                            .asReversed()
                            .forEach(sheetNavigator::dispose)
                    }
                }
            }
        },
    )
}

/**
 * Sheet with adaptive position aligned to bottom on small screen, otherwise aligned to center
 * and will not be able to dismissed with swipe gesture.
 *
 * Max width of the content is set to 460 dp.
 */
@Composable
fun AdaptiveSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    enableSwipeDismiss: Boolean = true,
    content: @Composable () -> Unit,
) {
    val isTabletUi = isTabletUi()

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = dialogProperties,
    ) {
        // Frosted Ice: the app behind the sheet blurred, where the device allows it.
        val blurBehind = rememberWindowBlurBehind(enabled = LocalFrostedIce.current)
        CompositionLocalProvider(LocalFrostedSheetBlur provides blurBehind) {
            AdaptiveSheetImpl(
                modifier = modifier,
                isTabletUi = isTabletUi,
                enableSwipeDismiss = enableSwipeDismiss,
                onDismissRequest = onDismissRequest,
            ) {
                content()
            }
        }
    }
}

/**
 * Blurs what's behind the dialog this is called in - Android 12 and newer, and only while the
 * device allows cross-window blur (battery saver, for one, turns it off). Returns whether it does.
 */
@Composable
private fun rememberWindowBlurBehind(enabled: Boolean): Boolean {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return false
    val windowManager = window.windowManager
    var supported by remember { mutableStateOf(windowManager.isCrossWindowBlurEnabled) }
    val radius = with(LocalDensity.current) { 28.dp.roundToPx() }
    DisposableEffect(window) {
        val listener = Consumer<Boolean> { supported = it }
        windowManager.addCrossWindowBlurEnabledListener(listener)
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.apply { blurBehindRadius = radius }
        onDispose { windowManager.removeCrossWindowBlurEnabledListener(listener) }
    }
    // With the blur, a lighter dim: the frost does the work of setting the sheet apart.
    SideEffect { window.setDimAmount(if (supported) 0.2f else 0.6f) }
    return supported
}

private val dialogProperties = DialogProperties(
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = true,
)
