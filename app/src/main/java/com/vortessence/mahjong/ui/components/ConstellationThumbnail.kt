package com.vortessence.mahjong.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.TilePosition

/**
 * Normalized tile rectangle in `[0f, 1f] x [0f, 1f]` thumbnail space, pre-sorted in painter's
 * order (bottom-to-top layers, back-to-front rows) so [Canvas] drawing performs zero allocations.
 */
internal data class ThumbnailTile(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val depthX: Float,
    val depthY: Float,
    val z: Int,
)

/** Precomputed silhouette layout for a set of tile positions. */
internal data class ThumbnailLayout(
    val tiles: List<ThumbnailTile>,
    val maxZ: Int,
)

// Tile aspect ratio matches BoardTransform.ASPECT_RATIO; layer lift is slightly stronger than the
// live board so stacked tiers remain distinguishable at thumbnail scale (~54dp).
private const val TILE_UNIT_WIDTH = 2f
private const val TILE_UNIT_HEIGHT = TILE_UNIT_WIDTH * BoardTransform.ASPECT_RATIO
private const val THUMBNAIL_LAYER_SHIFT_FACTOR = 0.11f
private const val LAYER_SHIFT_X = TILE_UNIT_WIDTH * THUMBNAIL_LAYER_SHIFT_FACTOR
private const val LAYER_SHIFT_Y = TILE_UNIT_HEIGHT * THUMBNAIL_LAYER_SHIFT_FACTOR
private const val DEPTH_RIM_X = LAYER_SHIFT_X * 0.85f
private const val DEPTH_RIM_Y = LAYER_SHIFT_Y * 0.85f

/**
 * Projects [positions] into centered, aspect-preserving `[0f, 1f] x [0f, 1f]` rectangles ready for
 * direct rendering. Handles empty lists, negative coordinates, and single-tile layouts safely.
 */
internal fun computeThumbnailLayout(positions: List<TilePosition>): ThumbnailLayout {
    if (positions.isEmpty()) return ThumbnailLayout(emptyList(), 0)

    var minX = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var maxZ = 0

    for (pos in positions) {
        val z = pos.z.coerceAtLeast(0)
        val left = pos.x - (z * LAYER_SHIFT_X)
        val right = left + TILE_UNIT_WIDTH + DEPTH_RIM_X
        val top = (pos.y * BoardTransform.ASPECT_RATIO) - (z * LAYER_SHIFT_Y)
        val bottom = top + TILE_UNIT_HEIGHT + DEPTH_RIM_Y

        if (left < minX) minX = left
        if (right > maxX) maxX = right
        if (top < minY) minY = top
        if (bottom > maxY) maxY = bottom
        if (z > maxZ) maxZ = z
    }

    val spanX = (maxX - minX).coerceAtLeast(1e-3f)
    val spanY = (maxY - minY).coerceAtLeast(1e-3f)
    val scale = 1f / maxOf(spanX, spanY)
    val offsetX = (1f - spanX * scale) * 0.5f
    val offsetY = (1f - spanY * scale) * 0.5f

    val normTileW = TILE_UNIT_WIDTH * scale
    val normTileH = TILE_UNIT_HEIGHT * scale
    val normDepthX = DEPTH_RIM_X * scale
    val normDepthY = DEPTH_RIM_Y * scale

    val sorted = positions.sortedWith(compareBy({ it.z }, { it.y }, { it.x }))
    val tiles = sorted.map { pos ->
        val z = pos.z.coerceAtLeast(0)
        val rawLeft = pos.x - (z * LAYER_SHIFT_X)
        val rawTop = (pos.y * BoardTransform.ASPECT_RATIO) - (z * LAYER_SHIFT_Y)
        ThumbnailTile(
            left = offsetX + (rawLeft - minX) * scale,
            top = offsetY + (rawTop - minY) * scale,
            width = normTileW,
            height = normTileH,
            depthX = normDepthX,
            depthY = normDepthY,
            z = z,
        )
    }
    return ThumbnailLayout(tiles = tiles, maxZ = maxZ)
}

/**
 * Miniature procedural silhouette of a [Constellation]'s tile layout, shaded by stack height so
 * multi-tier shapes read clearly in both light and dark themes.
 */
@Composable
fun ConstellationThumbnail(
    constellation: Constellation,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false,
    size: Dp = 56.dp,
) {
    BoardSilhouetteThumbnail(
        positions = constellation.positions,
        cacheKey = constellation.id,
        modifier = modifier,
        isCompleted = isCompleted,
        size = size,
    )
}

private class ThumbnailPalette(
    val fills: Array<Color>,
    val rims: Array<Color>,
)

/**
 * Reusable thumbnail card for any list of [TilePosition]s (catalog constellations or procedurally
 * generated daily boards).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BoardSilhouetteThumbnail(
    positions: List<TilePosition>,
    cacheKey: Any,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false,
    size: Dp = 56.dp,
) {
    val colors = MaterialTheme.colorScheme
    val isLight = colors.background.luminance() > 0.5f
    val trayShape = RoundedCornerShape(14.dp)
    val trayColor = colors.background
    val trayBorderColor = colors.outlineVariant.copy(alpha = if (isLight) 0.55f else 0.45f)
    val cardColor = groupItemContainerColor()

    val layout = remember(cacheKey, positions) { computeThumbnailLayout(positions) }

    // Precompute per-layer fill & depth colours outside the draw loop to keep scrolling allocation-free.
    val palette = remember(layout.maxZ, isLight, colors.primary, colors.outline, colors.surfaceContainerHigh) {
        val layerCount = (layout.maxZ + 1).coerceAtLeast(1)
        val baseFill = if (isLight) {
            lerp(colors.outline, colors.primary, 0.28f)
        } else {
            lerp(colors.surfaceContainerHigh, colors.primary, 0.34f)
        }
        val topFill = if (isLight) {
            colors.primary
        } else {
            lerp(colors.primary, Color(0xFFFFD8CF), 0.24f)
        }
        val shadowTarget = if (isLight) Color(0xFF3A1D19) else Color(0xFF100C0A)

        val fills = Array(layerCount) { z ->
            val fraction = if (layout.maxZ == 0) 0.85f else z.toFloat() / layout.maxZ.toFloat()
            lerp(baseFill, topFill, fraction)
        }
        val rims = Array(layerCount) { z ->
            lerp(fills[z], shadowTarget, if (isLight) 0.34f else 0.55f)
        }
        ThumbnailPalette(fills = fills, rims = rims)
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .background(color = trayColor, shape = trayShape)
                .border(width = 1.dp, color = trayBorderColor, shape = trayShape)
                .padding(5.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val fills = palette.fills
                val rims = palette.rims

                for (tile in layout.tiles) {
                    val leftPx = tile.left * w
                    val topPx = tile.top * h
                    val tileW = tile.width * w
                    val tileH = tile.height * h
                    val depthX = tile.depthX * w
                    val depthY = tile.depthY * h
                    // Subtle gap scales with tile size so both 8-tile and 144-tile boards stay crisp.
                    val gap = (tileW * 0.08f).coerceIn(0.45f, 1.35f)
                    val faceW = (tileW - gap).coerceAtLeast(1f)
                    val faceH = (tileH - gap).coerceAtLeast(1f)
                    val radius = (faceW * 0.18f).coerceIn(0.6f, 2.5f)
                    val corner = CornerRadius(radius, radius)

                    val zIdx = tile.z.coerceIn(0, fills.lastIndex)

                    // 3D base/depth rim
                    drawRoundRect(
                        color = rims[zIdx],
                        topLeft = Offset(leftPx + depthX, topPx + depthY),
                        size = Size(faceW, faceH),
                        cornerRadius = corner,
                    )
                    // Tile top face
                    drawRoundRect(
                        color = fills[zIdx],
                        topLeft = Offset(leftPx, topPx),
                        size = Size(faceW, faceH),
                        cornerRadius = corner,
                    )
                }
            }
        }

        if (isCompleted) {
            val badgeShape = MaterialShapes.Cookie9Sided.toShape()
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .background(color = cardColor, shape = badgeShape)
                    .padding(1.5.dp)
                    .background(color = colors.primary, shape = badgeShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.completed),
                    tint = colors.onPrimary,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}
