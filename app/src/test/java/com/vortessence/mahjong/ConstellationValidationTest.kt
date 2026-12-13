package com.vortessence.mahjong

import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.TilePosition
import com.vortessence.mahjong.data.repository.ConstellationBuilder
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.data.repository.constellation
import com.vortessence.mahjong.engine.BoardSolvabilityGenerator
import com.vortessence.mahjong.engine.MahjongGameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Automated geometry, playability, and authoring-DSL validation for all constellations.
 *
 * Designed to act as a safety net when adding new layouts and chapters.
 */
class ConstellationValidationTest {

    // =========================================================================
    // Catalog Metadata & Regression Snapshots
    // =========================================================================

    @Test
    fun allConstellationMetadataIsValidAndIdsAreSerializationSafe() {
        val seenIds = HashSet<String>()
        val forbiddenIdChars = setOf(':', ',', '|', ' ', '\t', '\n', '\r')

        for (c in ConstellationRepository.constellations) {
            assertTrue("Constellation id must not be blank", c.id.isNotBlank())
            assertTrue("Constellation name must not be blank for ${c.id}", c.name.isNotBlank())
            assertTrue("Constellation description must not be blank for ${c.id}", c.description.isNotBlank())
            assertTrue("Duplicate constellation id '${c.id}'", seenIds.add(c.id))
            assertFalse(
                "Constellation id '${c.id}' must not contain persistence delimiter characters",
                c.id.any { it in forbiddenIdChars },
            )
            c.fixedTiles?.let { fixed ->
                assertEquals(
                    "Fixed tiles length must match positions count for ${c.id}",
                    c.tileCount,
                    fixed.size,
                )
            }
        }
    }

    @Test
    fun phoneAndTabletLevelSetsAreDisjoint() {
        val phoneIds = ConstellationRepository.levelConstellations.map { it.id }.toSet()
        val tabletIds = ConstellationRepository.tabletLevelConstellations.map { it.id }.toSet()
        val overlap = phoneIds.intersect(tabletIds)
        assertTrue("Phone and tablet level sets must not share ids: $overlap", overlap.isEmpty())
    }

    @Test
    fun existingChapter1IdsAndTileCountsRemainUnchanged() {
        val expectedPhone = listOf(
            "jade_pillar" to 36,
            "bamboo_spire" to 48,
            "dragon_saber" to 56,
            "celestial_lantern" to 64,
            "torii_arch" to 72,
            "celadon_hourglass" to 80,
            "cascading_falls" to 96,
            "phoenix_tower" to 108,
            "imperial_monolith" to 120,
            "ruyi_scepter" to 132,
            "pillar_of_heaven" to 140,
            "pagoda_spire" to 144,
        )
        val expectedTablet = listOf(
            "mini_turtle" to 36,
            "cross" to 48,
            "diamond" to 58,
            "pyramid" to 64,
            "heart" to 72,
            "crab" to 84,
            "butterfly" to 94,
            "classic_turtle" to 144,
            "fortress" to 108,
            "castle" to 128,
            "dragon" to 144,
            "pagoda" to 144,
        )

        assertEquals(
            expectedPhone,
            ConstellationRepository.levelConstellations.take(12).map { it.id to it.tileCount },
        )
        assertEquals(
            expectedTablet,
            ConstellationRepository.tabletLevelConstellations.take(12).map { it.id to it.tileCount },
        )
        assertEquals(14, ConstellationRepository.tutorialConstellation.tileCount)
    }

    @Test
    fun chaptersAreStructuredConsistentlyAcrossPhoneAndTablet() {
        val phoneChapters = ConstellationRepository.getChapters(isTablet = false)
        val tabletChapters = ConstellationRepository.getChapters(isTablet = true)

        assertEquals(2, phoneChapters.size)
        assertEquals(2, tabletChapters.size)

        assertEquals(listOf(1, 2), phoneChapters.map { it.number })
        assertEquals(listOf(1, 2), tabletChapters.map { it.number })

        for (chapter in phoneChapters) {
            assertEquals("Phone chapter ${chapter.number} should have 12 levels", 12, chapter.constellations.size)
            assertTrue(
                "Phone chapter ${chapter.number} difficulties should be non-decreasing",
                chapter.constellations.zipWithNext().all { (a, b) -> a.difficulty.ordinal <= b.difficulty.ordinal },
            )
        }
        for (chapter in tabletChapters) {
            assertEquals("Tablet chapter ${chapter.number} should have 12 levels", 12, chapter.constellations.size)
            assertTrue(
                "Tablet chapter ${chapter.number} difficulties should be non-decreasing",
                chapter.constellations.zipWithNext().all { (a, b) -> a.difficulty.ordinal <= b.difficulty.ordinal },
            )
        }

        // Flattened chapter lists must match getLevelConstellations exactly
        assertEquals(phoneChapters.flatMap { it.constellations }, ConstellationRepository.getLevelConstellations(isTablet = false))
        assertEquals(tabletChapters.flatMap { it.constellations }, ConstellationRepository.getLevelConstellations(isTablet = true))

        // Level 13 is the first level of Chapter 2 for each device class
        assertEquals("temple_bell", ConstellationRepository.getLevel(13, isTablet = false).id)
        assertEquals("moon_bridge", ConstellationRepository.getLevel(13, isTablet = true).id)
        assertEquals("emperor_citadel", ConstellationRepository.getLevel(24, isTablet = false).id)
        assertEquals("grand_sanctuary", ConstellationRepository.getLevel(24, isTablet = true).id)
    }

    // =========================================================================
    // Geometry, Layering & Aspect Ratio Invariants
    // =========================================================================

    @Test
    fun allConstellationsHaveContiguousLayersNoDuplicatesAndValidTileCounts() {
        for (c in ConstellationRepository.constellations) {
            assertTrue("${c.id}: tile count must be even, was ${c.tileCount}", c.tileCount % 2 == 0)
            assertTrue("${c.id}: tile count must be in 10..144, was ${c.tileCount}", c.tileCount in 10..144)

            val uniquePositions = c.positions.toSet()
            assertEquals("${c.id}: duplicate tile positions detected", c.positions.size, uniquePositions.size)

            val layers = c.positions.map { it.z }.toSet()
            val maxLayer = layers.max()
            assertEquals(
                "${c.id}: layers must be contiguous from 0..$maxLayer, found $layers",
                (0..maxLayer).toSet(),
                layers,
            )
        }
    }

    @Test
    fun allConstellationsHaveHealthyInitialFreedom() {
        for (c in ConstellationRepository.constellations) {
            val freeCount = c.positions.count { BoardSolvabilityGenerator.isTileFree(it, c.positions) }
            val minFree = if (c.id == ConstellationRepository.TUTORIAL_ID) 4 else 8
            assertTrue(
                "${c.id}: expected at least $minFree initially free tiles, found $freeCount",
                freeCount >= minFree,
            )
        }
    }

    @Test
    fun tabletConstellationsMeetHorizontalOrBalancedAspectBounds() {
        for (c in ConstellationRepository.tabletLevelConstellations) {
            assertFalse("${c.id}: tablet constellation must have isPortraitOptimized = false", c.isPortraitOptimized)
            val width = (c.positions.maxOf { it.x } - c.positions.minOf { it.x }) + 2f
            val height = ((c.positions.maxOf { it.y } - c.positions.minOf { it.y }) + 2f) * 1.333f
            val aspectRatio = width / height

            assertTrue("${c.id}: tablet width ($width) should be >= 12", width >= 12f)
            assertTrue(
                "${c.id}: tablet normalized aspect ratio ($aspectRatio) should be >= 0.70",
                aspectRatio >= 0.70f,
            )
        }
    }

    // =========================================================================
    // Guaranteed Solvability (No Silent Fallback)
    // =========================================================================

    @Test
    fun allConstellationsReliablyGenerateSolvableDealsWithoutFallback() {
        val seeds = listOf(1, 7, 42, 101, 2026)

        for (c in ConstellationRepository.constellations) {
            if (c.fixedTiles != null) continue
            val pairCount = c.tileCount / 2

            for (seed in seeds) {
                val rng = Random(seed)
                val pairs = BoardSolvabilityGenerator.generateTilePairs(pairCount, rng)
                val flatTiles = pairs.flatMap { listOf(it.first, it.second) }

                // reassignSolvable returns null instead of falling back to an unverified shuffle
                val assigned = BoardSolvabilityGenerator.reassignSolvable(c.positions, flatTiles, rng)
                assertNotNull(
                    "${c.id} failed reverse-simulation solvability on seed $seed (would hit fallback)",
                    assigned,
                )
            }

            // Also verify a freshly started game is playable immediately
            val state = MahjongGameEngine.startNewGame(c)
            assertFalse("${c.id}: fresh game must not start in stalemate", state.isStalemate)
            assertTrue(
                "${c.id}: fresh game must have at least 1 removable pair, had ${state.availablePairsCount}",
                state.availablePairsCount >= 1,
            )
        }
    }

    // =========================================================================
    // ConstellationBuilder DSL Unit Tests
    // =========================================================================

    @Test
    fun builderParsesAsciiLayersWithHalfTileOffsetsAndOrigins() {
        val built = constellation(
            id = "test_ascii",
            name = "Test ASCII",
            difficulty = Difficulty.EASY,
            description = "Test",
        ) {
            layer(
                z = 0,
                originX = -2,
                originY = 4,
                map = """
                    #.#
                    ...
                    #.#
                """,
            )
            layer(
                z = 1,
                originX = -2,
                originY = 4,
                map = """
                    ...
                    .#.
                    ...
                """,
            )
        }

        val expected = setOf(
            TilePosition(-2f, 4f, 0),
            TilePosition(0f, 4f, 0),
            TilePosition(-2f, 6f, 0),
            TilePosition(0f, 6f, 0),
            TilePosition(-1f, 5f, 1),
        )
        assertEquals(expected, built.positions.toSet())
    }

    @Test
    fun builderPreservesInternalBlankLinesAndRowColHelpers() {
        val fromAscii = ConstellationBuilder().apply {
            layer(
                z = 0,
                map = "\n#\n\n#\n",
            )
        }.build()
        assertEquals(
            listOf(TilePosition(0f, 0f, 0), TilePosition(0f, 2f, 0)),
            fromAscii,
        )

        val fromHelpers = ConstellationBuilder().apply {
            row(y = 0, z = 0, 0, 2)
            row(y = 2, z = 0, listOf(0, 2))
            col(x = 4, z = 0, 0, 2)
            col(x = 6, z = 0, listOf(0, 2))
        }.build()
        assertEquals(8, fromHelpers.size)
        assertEquals(fromHelpers.size, fromHelpers.toSet().size)
    }

    @Test
    fun builderRejectsInvalidCharactersNegativeLayerDuplicatesAndOverlaps() {
        assertThrows(IllegalArgumentException::class.java) {
            ConstellationBuilder().layer(0, "#.X.#")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ConstellationBuilder().tile(0, 0, -1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ConstellationBuilder().apply {
                tile(2, 4, 0)
                tile(2, 4, 0)
            }
        }
        // Adjacent '#' in ASCII places tiles 1 unit apart (half-tile overlap on same layer)
        assertThrows(IllegalArgumentException::class.java) {
            ConstellationBuilder().apply {
                layer(0, "##")
            }.build()
        }
        // Mirroring a tile that straddles the mirror axis asymmetrically would overlap
        assertThrows(IllegalArgumentException::class.java) {
            ConstellationBuilder().apply {
                tile(3.5f, 0f, 0)
                mirrorX(axisX = 4f)
            }.build()
        }
    }

    @Test
    fun builderMirrorHelpersRespectTileFootprintWidthAndAvoidCenterDuplicates() {
        val builder = ConstellationBuilder().apply {
            // Left tile at x=0 spans [0, 2]; center tile at x=3 spans [3, 5] (center at axisX=4)
            tile(0, 0, 0)
            tile(3, 0, 0)
            mirrorX(axisX = 4f)
            // Mirror vertically across axisY = 3 (row y=0 spans [0, 2] -> mirrored y=4 spans [4, 6])
            mirrorY(axisY = 3f)
        }

        val expected = setOf(
            TilePosition(0f, 0f, 0),
            TilePosition(3f, 0f, 0),
            TilePosition(6f, 0f, 0),
            TilePosition(0f, 4f, 0),
            TilePosition(3f, 4f, 0),
            TilePosition(6f, 4f, 0),
        )
        assertEquals(expected, builder.build().toSet())

        // Verify mirroring across axisX = 1 produces +0.0f (never -0.0f)
        val zeroMirrored = ConstellationBuilder().apply {
            tile(0, 0, 0)
            mirrorX(axisX = 1f)
        }.build()
        assertEquals(listOf(TilePosition(0f, 0f, 0)), zeroMirrored)
        assertEquals(java.lang.Float.floatToRawIntBits(0f), java.lang.Float.floatToRawIntBits(zeroMirrored.first().x))
    }

    @Test
    fun builderCanRepresentExistingConstellationsWithExactParity() {
        // Recreate Mini Turtle via ASCII layer maps and verify exact position set equality
        val dslMiniTurtle = constellation(
            id = "mini_turtle_dsl",
            name = "Mini Turtle DSL",
            difficulty = Difficulty.EASY,
            description = "Parity test",
            isPortraitOptimized = false,
        ) {
            layer(
                z = 0,
                originX = 0,
                originY = 2,
                map = """
                    ..#.#.#.#.#.#..
                    ...............
                    ..#.#.#.#.#.#..
                    #.............#
                    ..#.#.#.#.#.#..
                    ...............
                    ..#.#.#.#.#.#..
                """,
            )
            layer(
                z = 1,
                originX = 4,
                originY = 4,
                map = """
                    #.#.#.#
                    .......
                    #.#.#.#
                """,
            )
            layer(
                z = 2,
                originX = 6,
                originY = 5,
                map = "#.#",
            )
        }

        val productionMiniTurtle = ConstellationRepository.getById("mini_turtle")
        assertEquals(productionMiniTurtle.positions.toSet(), dslMiniTurtle.positions.toSet())
    }
}
