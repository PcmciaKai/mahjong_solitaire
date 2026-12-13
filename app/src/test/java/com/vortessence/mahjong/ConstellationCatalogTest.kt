package com.vortessence.mahjong

import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.TilePosition
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.ui.components.computeThumbnailLayout
import com.vortessence.mahjong.ui.screens.filterConstellations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ConstellationCatalogTest {

    @Test
    fun thumbnailLayout_emptyPositions_returnsEmptySafely() {
        val layout = computeThumbnailLayout(emptyList())
        assertTrue(layout.tiles.isEmpty())
        assertEquals(0, layout.maxZ)
    }

    @Test
    fun thumbnailLayout_singleTile_isFiniteAndCenteredInUnitSquare() {
        val layout = computeThumbnailLayout(listOf(TilePosition(0f, 0f, 0)))
        assertEquals(1, layout.tiles.size)
        assertEquals(0, layout.maxZ)

        val tile = layout.tiles.single()
        assertTrue(tile.left.isFinite() && tile.top.isFinite())
        assertTrue(tile.width > 0f && tile.height > 0f)
        // Tile height > width (4:3), so it spans the full height [0, 1] and is centered horizontally
        assertEquals(0f, tile.top, 1e-4f)
        assertEquals(1f, tile.top + tile.height + tile.depthY, 1e-4f)
        val rightMargin = 1f - (tile.left + tile.width + tile.depthX)
        assertEquals(tile.left, rightMargin, 1e-4f)
    }

    @Test
    fun thumbnailLayout_negativeCoordinates_fitInsideUnitSquare() {
        val pagoda = ConstellationRepository.getById("pagoda")
        assertTrue(
            "Expected pagoda to contain negative coordinates to exercise shifting",
            pagoda.positions.any { it.x < 0f || it.y < 0f },
        )

        val layout = computeThumbnailLayout(pagoda.positions)
        assertEquals(pagoda.positions.size, layout.tiles.size)
        for (tile in layout.tiles) {
            assertTrue("left=${tile.left} out of bounds", tile.left >= -1e-4f)
            assertTrue("top=${tile.top} out of bounds", tile.top >= -1e-4f)
            assertTrue("right out of bounds", tile.left + tile.width + tile.depthX <= 1f + 1e-4f)
            assertTrue("bottom out of bounds", tile.top + tile.height + tile.depthY <= 1f + 1e-4f)
        }
    }

    @Test
    fun thumbnailLayout_allCatalogConstellations_areBoundedSortedAndCentered() {
        for (constellation in ConstellationRepository.constellations) {
            val layout = computeThumbnailLayout(constellation.positions)
            assertEquals(
                "Tile count mismatch for ${constellation.id}",
                constellation.positions.size,
                layout.tiles.size,
            )
            val expectedMaxZ = constellation.positions.maxOf { it.z }
            assertEquals("maxZ mismatch for ${constellation.id}", expectedMaxZ, layout.maxZ)

            var minLeft = Float.POSITIVE_INFINITY
            var maxRight = Float.NEGATIVE_INFINITY
            var minTop = Float.POSITIVE_INFINITY
            var maxBottom = Float.NEGATIVE_INFINITY

            for (i in layout.tiles.indices) {
                val t = layout.tiles[i]
                assertTrue("${constellation.id} produced non-finite value", t.left.isFinite() && t.top.isFinite() && t.width.isFinite() && t.height.isFinite())
                assertTrue("${constellation.id} width must be > 0", t.width > 0f)
                assertTrue("${constellation.id} height must be > 0", t.height > 0f)
                assertTrue("${constellation.id} left=${t.left} < 0", t.left >= -1e-4f)
                assertTrue("${constellation.id} top=${t.top} < 0", t.top >= -1e-4f)
                assertTrue("${constellation.id} right > 1", t.left + t.width + t.depthX <= 1f + 1e-4f)
                assertTrue("${constellation.id} bottom > 1", t.top + t.height + t.depthY <= 1f + 1e-4f)

                if (i > 0) {
                    val prev = layout.tiles[i - 1]
                    assertTrue(
                        "${constellation.id} tiles must be sorted by z ascending",
                        prev.z <= t.z,
                    )
                }

                if (t.left < minLeft) minLeft = t.left
                if (t.left + t.width + t.depthX > maxRight) maxRight = t.left + t.width + t.depthX
                if (t.top < minTop) minTop = t.top
                if (t.top + t.height + t.depthY > maxBottom) maxBottom = t.top + t.height + t.depthY
            }

            // Symmetric centering on both axes
            assertEquals("${constellation.id} horizontal centering", minLeft, 1f - maxRight, 1e-3f)
            assertEquals("${constellation.id} vertical centering", minTop, 1f - maxBottom, 1e-3f)
            // At least one axis fills [0, 1]
            val fillsWidth = abs(minLeft) < 1e-3f && abs(1f - maxRight) < 1e-3f
            val fillsHeight = abs(minTop) < 1e-3f && abs(1f - maxBottom) < 1e-3f
            assertTrue("${constellation.id} should touch at least one pair of edges", fillsWidth || fillsHeight)
        }
    }

    @Test
    fun filterConstellations_defaultReturnsAllGroupedByDifficulty() {
        val groups = filterConstellations(
            constellations = ConstellationRepository.constellations,
            difficultyFilter = null,
            layoutFilter = null,
            onlyUncompleted = false,
            completedIds = emptySet(),
        )
        assertEquals(Difficulty.entries.size, groups.size)
        assertEquals(Difficulty.entries, groups.map { it.first().difficulty })
        assertEquals(ConstellationRepository.constellations.size, groups.sumOf { it.size })
    }

    @Test
    fun filterConstellations_onlyUncompleted_excludesCompletedIncludingTutorial() {
        val completed = setOf(ConstellationRepository.TUTORIAL_ID, "jade_pillar", "classic_turtle")
        val groups = filterConstellations(
            constellations = ConstellationRepository.constellations,
            difficultyFilter = null,
            layoutFilter = null,
            onlyUncompleted = true,
            completedIds = completed,
        )
        val remainingIds = groups.flatten().map { it.id }.toSet()
        assertFalse(ConstellationRepository.TUTORIAL_ID in remainingIds)
        assertFalse("jade_pillar" in remainingIds)
        assertFalse("classic_turtle" in remainingIds)
        assertEquals(ConstellationRepository.constellations.size - completed.size, remainingIds.size)
    }

    @Test
    fun filterConstellations_combinedFilters_narrowProperly() {
        val completed = setOf("jade_pillar", "temple_bell")
        val groups = filterConstellations(
            constellations = ConstellationRepository.constellations,
            difficultyFilter = Difficulty.EASY,
            layoutFilter = true,
            onlyUncompleted = true,
            completedIds = completed,
        )
        assertEquals(1, groups.size)
        val easyPhone = groups.single()
        assertTrue(easyPhone.all { it.difficulty == Difficulty.EASY })
        assertTrue(easyPhone.all { it.id == ConstellationRepository.TUTORIAL_ID || it.isPortraitOptimized })
        assertTrue(easyPhone.none { it.id in completed })
        // Tutorial is uncompleted and EASY, so it stays visible
        assertTrue(easyPhone.any { it.id == ConstellationRepository.TUTORIAL_ID })
    }

    @Test
    fun filterConstellations_allCompletedWithUncompletedFilter_returnsEmpty() {
        val allIds = ConstellationRepository.constellations.map { it.id }.toSet()
        val groups = filterConstellations(
            constellations = ConstellationRepository.constellations,
            difficultyFilter = null,
            layoutFilter = null,
            onlyUncompleted = true,
            completedIds = allIds,
        )
        assertTrue(groups.isEmpty())
    }
}
