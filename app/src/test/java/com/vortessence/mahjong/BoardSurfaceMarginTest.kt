package com.vortessence.mahjong

import com.vortessence.mahjong.data.model.BoardTile
import com.vortessence.mahjong.data.model.TableSurface
import com.vortessence.mahjong.data.model.Tile
import com.vortessence.mahjong.data.model.TileSuit
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.ui.components.BoardPadding
import com.vortessence.mahjong.ui.components.TableSurfaceRenderer
import com.vortessence.mahjong.ui.components.computeBoardTransform
import com.vortessence.mahjong.ui.components.effectiveBoardPadding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class BoardSurfaceMarginTest {

    private val windowSizes = listOf(
        1080f to 2400f, // Phone portrait
        2400f to 1080f, // Phone landscape
        1800f to 2200f, // Unfolded foldable
        1600f to 2560f, // Tablet portrait
        2560f to 1600f, // Tablet landscape
        800f to 1000f,  // Split-screen window
    )

    @Test
    fun playableInsetAlwaysLeavesPositiveMarginInsideBorder() {
        for ((w, h) in windowSizes) {
            for (surface in TableSurface.entries) {
                val border = TableSurfaceRenderer.borderInset(surface, w, h)
                val playable = TableSurfaceRenderer.playableInset(surface, w, h)
                assertTrue("Border inset should be positive for $surface on ${w}x$h", border > 0f)
                assertTrue(
                    "Playable inset ($playable) should exceed border inset ($border) for $surface on ${w}x$h",
                    playable > border,
                )
            }
            val feltBorder = TableSurfaceRenderer.borderInset(TableSurface.GREEN_MAT, w, h)
            val cardBorder = TableSurfaceRenderer.borderInset(TableSurface.CARD_TABLE, w, h)
            assertTrue("Card table should have a wider border than felt mat", cardBorder > feltBorder)
        }
    }

    @Test
    fun nonPositiveDimensionsProduceZeroInset() {
        for (surface in TableSurface.entries) {
            assertEquals(0f, TableSurfaceRenderer.borderInset(surface, 0f, 1000f), 0f)
            assertEquals(0f, TableSurfaceRenderer.playableInset(surface, 1000f, -50f), 0f)
        }
    }

    @Test
    fun effectiveBoardPaddingEnforcesSurfaceClearanceWhileKeepingLargerCallerPadding() {
        val w = 1600f
        val h = 2560f
        val surfaceInset = TableSurfaceRenderer.playableInset(TableSurface.CARD_TABLE, w, h)
        val caller = BoardPadding(left = 20f, top = 12f, right = 20f, bottom = 240f)

        val effective = effectiveBoardPadding(caller, TableSurface.CARD_TABLE, w, h)

        assertEquals(surfaceInset, effective.left, 0.01f)
        assertEquals(surfaceInset, effective.top, 0.01f)
        assertEquals(surfaceInset, effective.right, 0.01f)
        assertEquals(240f, effective.bottom, 0.01f)
    }

    @Test
    fun allConstellationsStayClearOfMatBordersAcrossSurfacesAndWindowSizes() {
        val dummyTile = Tile(TileSuit.CHARACTER, 1)
        val zeroPadding = BoardPadding(0f, 0f, 0f, 0f)
        val eps = 0.01f

        for (constellation in ConstellationRepository.constellations) {
            val boardTiles = constellation.positions.mapIndexed { index, pos ->
                BoardTile(id = index, tile = dummyTile, position = pos)
            }
            for ((w, h) in windowSizes) {
                for (surface in TableSurface.entries) {
                    val border = TableSurfaceRenderer.borderInset(surface, w, h)
                    val playable = TableSurfaceRenderer.playableInset(surface, w, h)
                    val padding = effectiveBoardPadding(zeroPadding, surface, w, h)
                    val transform = computeBoardTransform(
                        tiles = boardTiles,
                        availableWidth = w,
                        availableHeight = h,
                        paddingPx = padding,
                    )

                    for (tile in boardTiles) {
                        val left = transform.tilePixelX(tile.x, tile.z)
                        val top = transform.tilePixelY(tile.y, tile.z)
                        val right = left + transform.tileWidth + transform.depthX
                        val bottom = top + transform.tileHeight + transform.depthY

                        assertTrue(
                            "${constellation.id} on $surface (${w}x$h): left $left < playable $playable (border $border)",
                            left >= playable - eps,
                        )
                        assertTrue(
                            "${constellation.id} on $surface (${w}x$h): top $top < playable $playable (border $border)",
                            top >= playable - eps,
                        )
                        assertTrue(
                            "${constellation.id} on $surface (${w}x$h): right $right > ${w - playable} (border $border)",
                            right <= (w - playable) + eps,
                        )
                        assertTrue(
                            "${constellation.id} on $surface (${w}x$h): bottom $bottom > ${h - playable} (border $border)",
                            bottom <= (h - playable) + eps,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun autoZoomWithClampedTableSurfaceKeepsRemainingEdgeTilesClearOfBorder() {
        val dummyTile = Tile(TileSuit.BAMBOO, 1)
        val constellation = ConstellationRepository.getById("classic_turtle")
        val allTiles = constellation.positions.mapIndexed { index, pos ->
            BoardTile(id = index, tile = dummyTile, position = pos)
        }
        val midX = (allTiles.minOf { it.x } + allTiles.maxOf { it.x }) / 2f
        val midY = (allTiles.minOf { it.y } + allTiles.maxOf { it.y }) / 2f
        val subsets = listOf(
            allTiles.filter { it.x <= midX },
            allTiles.filter { it.x >= midX },
            allTiles.filter { it.y <= midY },
            allTiles.filter { it.y >= midY },
        )
        val eps = 0.05f

        for ((w, h) in windowSizes) {
            val surface = TableSurface.CARD_TABLE
            val border = TableSurfaceRenderer.borderInset(surface, w, h)
            val playable = TableSurfaceRenderer.playableInset(surface, w, h)
            val margin = playable - border
            val padding = effectiveBoardPadding(BoardPadding(0f, 0f, 0f, 0f), surface, w, h)
            val base = computeBoardTransform(allTiles, w, h, padding)

            for (active in subsets) {
                val zoomed = computeBoardTransform(
                    tiles = active,
                    availableWidth = w,
                    availableHeight = h,
                    paddingPx = padding,
                    maxZoomFactor = 1.5f,
                    baseUnitX = base.unitX,
                    maxUnitX = max(base.unitX, min(w, h) / 16f),
                )
                // Replicate the table canvas's clamped graphicsLayer transform from MahjongBoard
                val scale = zoomed.scaleFrom(base).coerceAtLeast(1f)
                val rawOffsetX = zoomed.startX - (base.startX * scale)
                val rawOffsetY = zoomed.startY - (base.startY * scale)
                val tableTx = rawOffsetX.coerceIn(w * (1f - scale), 0f)
                val tableTy = rawOffsetY.coerceIn(h * (1f - scale), 0f)

                val visibleLeftBorder = tableTx + (border * scale)
                val visibleTopBorder = tableTy + (border * scale)
                val visibleRightBorder = tableTx + ((w - border) * scale)
                val visibleBottomBorder = tableTy + ((h - border) * scale)

                for (tile in active) {
                    val left = zoomed.tilePixelX(tile.x, tile.z)
                    val top = zoomed.tilePixelY(tile.y, tile.z)
                    val right = left + zoomed.tileWidth + zoomed.depthX
                    val bottom = top + zoomed.tileHeight + zoomed.depthY

                    assertTrue(left >= visibleLeftBorder + margin - eps)
                    assertTrue(top >= visibleTopBorder + margin - eps)
                    assertTrue(right <= visibleRightBorder - margin + eps)
                    assertTrue(bottom <= visibleBottomBorder - margin + eps)
                }
            }
        }
    }
}
