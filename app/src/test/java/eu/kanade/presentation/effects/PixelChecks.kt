package eu.kanade.presentation.effects

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import kotlin.math.abs

/** Pixel arithmetic for the visual-effects tests: what was actually drawn, not what was composed. */
internal object PixelChecks {

    fun ImageBitmap.pixels(): PixelMap = toPixelMap()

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
                if (abs(p.red - q.red) > tolerance || abs(p.green - q.green) > tolerance ||
                    abs(p.blue - q.blue) > tolerance
                ) {
                    changed++
                }
            }
        }
        return changed.toFloat() / (a.width * a.height)
    }
}
