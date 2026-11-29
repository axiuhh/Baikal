package tachiyomi.presentation.core.components.material

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * Ice, drawn: snowflake dendrites, fern-like frost creeping in from an edge, and jagged rims of
 * icicles. Plain paths, generated from a fixed seed - the same frost every time, rebuilt only
 * when the size it's drawn at changes (see drawWithCache at the call sites).
 */

/** Where frost grows in from. */
enum class FrostSide { Top, Bottom, Start, End }

/**
 * A six-armed dendrite - a snowflake, grown at [center] with arms [radius] long - with side
 * branches at 60 degrees, as ice actually branches.
 */
fun Path.addDendrite(center: Offset, radius: Float, random: Random, rotation: Float = random.nextFloat() * 60f) {
    for (arm in 0 until 6) {
        val angle = (rotation + arm * 60f) * PI.toFloat() / 180f
        addBranch(center, angle, radius, depth = 2, random = random)
    }
}

/**
 * Frost creeping in from [side] of [size]: fern-like fronds every so often along the edge, each
 * [reach] deep at most, branching as they go - denser and longer near the corners.
 */
fun Path.addEdgeFrost(size: Size, side: FrostSide, reach: Float, spacing: Float, random: Random) {
    val length = if (side == FrostSide.Top || side == FrostSide.Bottom) size.width else size.height
    var along = random.nextFloat() * spacing
    while (along < length) {
        // Corners gather the most frost: fronds there are longer.
        val fromCorner = minOf(along, length - along) / length
        val depth = reach * (0.35f + 0.65f * random.nextFloat()) * (1.6f - fromCorner * 1.4f).coerceAtLeast(0.4f)
        val start: Offset
        val inward: Float
        when (side) {
            FrostSide.Top -> {
                start = Offset(along, 0f)
                inward = PI.toFloat() / 2f
            }
            FrostSide.Bottom -> {
                start = Offset(along, size.height)
                inward = -PI.toFloat() / 2f
            }
            FrostSide.Start -> {
                start = Offset(0f, along)
                inward = 0f
            }
            FrostSide.End -> {
                start = Offset(size.width, along)
                inward = PI.toFloat()
            }
        }
        // Fronds lean: frost rarely grows straight in.
        val lean = (random.nextFloat() - 0.5f) * 1.1f
        addBranch(start, inward + lean, depth, depth = 2, random = random)
        along += spacing * (0.5f + random.nextFloat())
    }
}

/**
 * A jagged rim of ice along [side] of [size], hanging [maxLength] at most into it - a closed
 * shape, for filling: icicles off a bar's edge, rime along a sheet's.
 */
fun Path.addIceRim(size: Size, side: FrostSide, baseThickness: Float, maxLength: Float, random: Random) {
    val horizontal = side == FrostSide.Top || side == FrostSide.Bottom
    val length = if (horizontal) size.width else size.height
    fun point(along: Float, depth: Float): Offset = when (side) {
        FrostSide.Top -> Offset(along, depth)
        FrostSide.Bottom -> Offset(along, size.height - depth)
        FrostSide.Start -> Offset(depth, along)
        FrostSide.End -> Offset(size.width - depth, along)
    }
    val origin = point(0f, 0f)
    moveTo(origin.x, origin.y)
    var along = 0f
    while (along < length) {
        val step = 3f + random.nextFloat() * 9f
        // Mostly a ragged band; now and then an icicle.
        val depth = if (random.nextFloat() < 0.16f) {
            baseThickness + maxLength * (0.4f + 0.6f * random.nextFloat())
        } else {
            baseThickness * (0.5f + random.nextFloat())
        }
        val tip = point((along + step / 2f).coerceAtMost(length), depth)
        lineTo(tip.x, tip.y)
        along += step
        val back = point(along.coerceAtMost(length), baseThickness * (0.3f + 0.5f * random.nextFloat()))
        lineTo(back.x, back.y)
    }
    val end = point(length, 0f)
    lineTo(end.x, end.y)
    close()
}

private fun Path.addBranch(start: Offset, angle: Float, length: Float, depth: Int, random: Random) {
    if (length < 2f) return
    // Real ice is never quite straight: the branch kinks a little as it grows.
    val kink = (random.nextFloat() - 0.5f) * 0.18f
    val end = start + Offset(cos(angle + kink), sin(angle + kink)) * length
    moveTo(start.x, start.y)
    lineTo(end.x, end.y)
    if (depth == 0) return
    val children = 2 + random.nextInt(3)
    for (i in 1..children) {
        val at = 0.2f + 0.7f * i / (children + 1)
        val from = start + (end - start) * at
        val childLength = length * (0.25f + 0.25f * random.nextFloat()) * (1f - at * 0.5f)
        val spread = 60f * PI.toFloat() / 180f
        addBranch(from, angle + spread, childLength, depth - 1, random)
        addBranch(from, angle - spread, childLength, depth - 1, random)
    }
}
