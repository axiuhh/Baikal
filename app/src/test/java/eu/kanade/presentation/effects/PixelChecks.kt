package eu.kanade.presentation.effects

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import org.robolectric.Shadows.shadowOf
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/** Pixel arithmetic for the visual-effects tests: what was actually drawn, not what was composed. */
internal object PixelChecks {

    /**
     * What's drawn where the node tagged [tag] is, as a phone draws it: the window rendered on the
     * GPU path (Robolectric's hardware PixelCopy), cut to the node's bounds. Hardware rendering
     * matters - it's what shaders and blur need, and what every phone uses.
     */
    fun AndroidComposeTestRule<*, out ComponentActivity>.drawn(tag: String, saveAs: String? = null): PixelMap {
        waitForIdle()
        val bounds = onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
        val window = activity.window
        val decor = window.decorView
        val screen = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        var result = -1
        runOnUiThread {
            PixelCopy.request(window, screen, { result = it }, Handler(Looper.getMainLooper()))
        }
        shadowOf(Looper.getMainLooper()).idle()
        check(result == PixelCopy.SUCCESS) { "PixelCopy failed: $result" }
        val left = bounds.left.roundToInt().coerceIn(0, screen.width - 1)
        val top = bounds.top.roundToInt().coerceIn(0, screen.height - 1)
        val width = bounds.width.roundToInt().coerceIn(1, screen.width - left)
        val height = bounds.height.roundToInt().coerceIn(1, screen.height - top)
        val node = Bitmap.createBitmap(screen, left, top, width, height)
        // Kept for looking at: app/build/visual-effects/
        if (saveAs != null) {
            val file = File("build/visual-effects/$saveAs.png").apply { parentFile?.mkdirs() }
            file.outputStream().use { node.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        return node.asImageBitmap().toPixelMap()
    }

    /** How bright [color] is, 0 to 1 - the plain average of its channels. */
    fun brightness(color: Color): Float = (color.red + color.green + color.blue) / 3f

    /** The average brightness of [map] over the given rectangle (pixels, end exclusive). */
    fun PixelMap.meanBrightness(left: Int = 0, top: Int = 0, right: Int = width, bottom: Int = height): Float {
        var sum = 0f
        var count = 0
        for (y in top until bottom) {
            for (x in left until right) {
                sum += brightness(this[x, y])
                count++
            }
        }
        return if (count == 0) 0f else sum / count
    }

    /** The share of pixels that differ between two same-sized captures by more than [tolerance]. */
    fun changedFraction(a: PixelMap, b: PixelMap, tolerance: Float = 0.04f): Float {
        require(a.width == b.width && a.height == b.height) { "Captures differ in size" }
        var changed = 0
        for (y in 0 until a.height) {
            for (x in 0 until a.width) {
                val p = a[x, y]
                val q = b[x, y]
                if (abs(p.red - q.red) > tolerance ||
                    abs(p.green - q.green) > tolerance ||
                    abs(p.blue - q.blue) > tolerance
                ) {
                    changed++
                }
            }
        }
        return changed.toFloat() / (a.width * a.height)
    }
}
