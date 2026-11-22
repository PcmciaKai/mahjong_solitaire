package com.vortessence.mahjong.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.hypot
import kotlin.math.max

/**
 * Where the lamp hangs, as a fraction of the board's width and height: just up and to the left
 * of the center, which matches the direction the tile shadows fall in. On the board it hangs over
 * the table, above the full, unzoomed board: when the camera or the player zooms in, it moves
 * along with the board, so its light, the tiles' reflection and their shadows keep their place.
 */
object Lamp {
    const val X = 0.46f
    const val Y = 0.42f

    fun center(size: Size): Offset = Offset(size.width * X, size.height * Y)

    /** Distance from the lamp to the farthest corner. */
    fun reach(size: Size): Float {
        val c = center(size)
        return hypot(max(c.x, size.width - c.x), max(c.y, size.height - c.y))
    }

    /** The lamp over a canvas of [size], as the tiles see it. */
    fun spot(size: Size): LampSpot = LampSpot(center(size), reach(size))
}

/**
 * The lamp as seen on a canvas, in its pixels: the light and the tiles' reflection spread out
 * from [center], and fade and lengthen the shadows toward [reach].
 */
data class LampSpot(val center: Offset, val reach: Float)

/**
 * The lamp's light, multiplied over the finished board in a single pass.
 *
 * Like a real lamp, its light has one colour everywhere and only its brightness falls off with
 * distance: a soft, barely warm white (white tiles stay white, just a touch cosy), full strength
 * under the lamp and fading gently toward the edges. Multiplying never brightens, so the tiles'
 * edges and shadows keep their contrast in the middle of the board.
 *
 * Create one per canvas size: the brush then reuses its shader on every frame where the lamp
 * stays put, and is only made again while it moves.
 */
internal class BoardLighting(width: Float, height: Float) {

    private var lamp = Lamp.spot(Size(width, height))
    private var falloff = falloffBrush(lamp)

    /** Draws the light of [lamp], by default the lamp over the canvas. */
    fun drawFalloff(scope: DrawScope, lamp: LampSpot = Lamp.spot(scope.size)) {
        if (lamp != this.lamp) {
            this.lamp = lamp
            falloff = falloffBrush(lamp)
        }
        scope.drawRect(brush = falloff, blendMode = BlendMode.Multiply)
    }

    private fun falloffBrush(lamp: LampSpot): Brush = Brush.radialGradient(
        // Brightness at each distance, roughly as light spreads from a lamp hanging above
        0f to LampLight,
        0.3f to LampLight.dimmed(0.98f),
        0.55f to LampLight.dimmed(0.7f),
        0.8f to LampLight.dimmed(0.6f),
        1f to LampLight.dimmed(0.4f),
        center = lamp.center,
        radius = lamp.reach,
    )

    private companion object {
        /** A warm white, around 4000 K: warmer than daylight, far from the orange of a candle. */
        val LampLight = Color(0xFFFFF6EA)

        fun Color.dimmed(brightness: Float) = Color(red * brightness, green * brightness, blue * brightness)
    }
}
