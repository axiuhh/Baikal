package eu.kanade.presentation.components

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider

/*
 * A dialog of frosted glass: what's behind it shows through, blurred, and a rim of ice catches the
 * light. A dialog is a window of its own, so the blur is the system's, behind the window - where
 * it's on (Android 12 and up, and not turned off, as battery saver can); elsewhere it's near-solid.
 */

/** How far the screen behind blurs. */
private val BlurBehind = 28.dp

private val Ice = Color(0xFFBFEFFF)

/** Whether the system can blur behind a window just now. */
fun Context.canBlurBehindWindows(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
    getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true

/** The glass's colour: see-through where there's blur behind it, near-solid where not. */
@Composable
fun frostedDialogColor(blurred: Boolean): Color {
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    val glass = lerp(surface, Ice, 0.12f)
    return glass.copy(alpha = if (blurred) 0.55f else 0.94f)
}

/** Blurs the screen behind the dialog this is in, and dims it less: the frost does the work. */
@Composable
private fun BlurBehindDialog(blurred: Boolean) {
    val view = LocalView.current
    val radius = with(LocalDensity.current) { BlurBehind.roundToPx() }
    DisposableEffect(view, blurred) {
        val window = ((view as? DialogWindowProvider) ?: (view.parent as? DialogWindowProvider))?.window
        if (window != null && blurred && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = radius }
            window.setDimAmount(0.25f)
        }
        onDispose {}
    }
}

/** An alert dialog of frosted glass. */
@Composable
fun FrostedAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val blurred = remember { context.canBlurBehindWindows() }
    val shape = AlertDialogDefaults.shape
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            BlurBehindDialog(blurred)
            Text(text = title)
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismissRequest) { Text(dismissText) } },
        containerColor = frostedDialogColor(blurred),
        tonalElevation = 0.dp,
        modifier = modifier
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(Ice.copy(alpha = 0.7f), Ice.copy(alpha = 0.15f), Ice.copy(alpha = 0.5f)),
                    ),
                ),
                shape,
            )
            .testTag("frosted_dialog"),
    )
}
