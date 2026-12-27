package com.vortessence.mahjong

import com.vortessence.mahjong.data.model.BoardTile
import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.DarkMode
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.GameSettings
import com.vortessence.mahjong.data.model.GameState
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.data.model.Move
import com.vortessence.mahjong.data.model.SavedGameState
import com.vortessence.mahjong.data.model.TableSurface
import com.vortessence.mahjong.data.model.Tile
import com.vortessence.mahjong.data.model.TilePosition
import com.vortessence.mahjong.data.model.TileSuit
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.engine.BoardSolvabilityGenerator
import com.vortessence.mahjong.engine.MahjongGameEngine
import com.vortessence.mahjong.engine.TileTapResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MahjongEngineTest {

    @Test
    fun testTileMatchingRules() {
        // Standard suits match identical suit and value
        val char1A = Tile(TileSuit.CHARACTER, 1)
        val char1B = Tile(TileSuit.CHARACTER, 1)
        val char2 = Tile(TileSuit.CHARACTER, 2)
        val bam1 = Tile(TileSuit.BAMBOO, 1)

        assertTrue("Identical characters should match", char1A.matches(char1B))
        assertFalse("Different character values should not match", char1A.matches(char2))
        assertFalse("Different suits should not match", char1A.matches(bam1))

        // Special rule: Any Season matches any Season
        val spring = Tile(TileSuit.SEASON, Tile.SEASON_SPRING)
        val winter = Tile(TileSuit.SEASON, Tile.SEASON_WINTER)
        assertTrue("Any Season matches any other Season", spring.matches(winter))

        // Special rule: Any Flower matches any Flower
        val plum = Tile(TileSuit.FLOWER, Tile.FLOWER_PLUM)
        val bamboo = Tile(TileSuit.FLOWER, Tile.FLOWER_BAMBOO)
        assertTrue("Any Flower matches any other Flower", plum.matches(bamboo))

        // Season cannot match Flower
        assertFalse("Season should not match Flower", spring.matches(plum))
    }

    @Test
    fun testStandard144SetComposition() {
        val standardSet = Tile.createStandard144Set()
        assertEquals("Standard set must contain 144 tiles", 144, standardSet.size)

        // 36 characters (4 of each 1-9)
        val chars = standardSet.filter { it.suit == TileSuit.CHARACTER }
        assertEquals(36, chars.size)

        // 36 bamboos
        val bams = standardSet.filter { it.suit == TileSuit.BAMBOO }
        assertEquals(36, bams.size)

        // 36 circles
        val circles = standardSet.filter { it.suit == TileSuit.CIRCLE }
        assertEquals(36, circles.size)

        // 16 winds (4 of each E, S, W, N)
        val winds = standardSet.filter { it.suit == TileSuit.WIND }
        assertEquals(16, winds.size)

        // 12 dragons (4 of each Red, Green, White)
        val dragons = standardSet.filter { it.suit == TileSuit.DRAGON }
        assertEquals(12, dragons.size)

        // 4 seasons
        val seasons = standardSet.filter { it.suit == TileSuit.SEASON }
        assertEquals(4, seasons.size)

        // 4 flowers
        val flowers = standardSet.filter { it.suit == TileSuit.FLOWER }
        assertEquals(4, flowers.size)
    }

    @Test
    fun testTileFreedomRules() {
        // Tile size is 2x2.
        // Place 3 tiles in a horizontal row:
        // Tile L at (0, 0, 0), Tile C at (2, 0, 0), Tile R at (4, 0, 0)
        val posL = TilePosition(0f, 0f, 0)
        val posC = TilePosition(2f, 0f, 0)
        val posR = TilePosition(4f, 0f, 0)

        val positions = listOf(posL, posC, posR)

        // posC is blocked on both left (posL) and right (posR)
        assertTrue("C is blocked on left", BoardSolvabilityGenerator.isBlockedLeft(posC, positions))
        assertTrue("C is blocked on right", BoardSolvabilityGenerator.isBlockedRight(posC, positions))
        assertFalse("C should NOT be free", BoardSolvabilityGenerator.isTileFree(posC, positions))

        // posL is only blocked on right, left is open -> FREE
        assertFalse("L is not blocked on left", BoardSolvabilityGenerator.isBlockedLeft(posL, positions))
        assertTrue("L is blocked on right", BoardSolvabilityGenerator.isBlockedRight(posL, positions))
        assertTrue("L should BE free", BoardSolvabilityGenerator.isTileFree(posL, positions))

        // posR is only blocked on left, right is open -> FREE
        assertTrue("R is blocked on left", BoardSolvabilityGenerator.isBlockedLeft(posR, positions))
        assertFalse("R is not blocked on right", BoardSolvabilityGenerator.isBlockedRight(posR, positions))
        assertTrue("R should BE free", BoardSolvabilityGenerator.isTileFree(posR, positions))

        // Now place a tile T on layer 1 covering posL: (0, 0, 1)
        val posT = TilePosition(0f, 0f, 1)
        val coveredPositions = listOf(posL, posC, posR, posT)

        assertTrue("posL is covered by posT", BoardSolvabilityGenerator.isCovered(posL, coveredPositions))
        assertFalse("posL is no longer free because it is covered", BoardSolvabilityGenerator.isTileFree(posL, coveredPositions))
        assertTrue("posT is on top and free", BoardSolvabilityGenerator.isTileFree(posT, coveredPositions))
    }

    @Test
    fun testAllConstellationsHaveEvenTileCounts() {
        for (constellation in ConstellationRepository.constellations) {
            assertTrue(
                "Constellation ${constellation.name} must have an even number of tiles, had ${constellation.tileCount}",
                constellation.tileCount % 2 == 0
            )
            assertTrue(
                "Constellation ${constellation.name} must have at least 10 tiles",
                constellation.tileCount >= 10
            )
        }
    }

    @Test
    fun testSolvableBoardGenerationForAllConstellations() {
        for (constellation in ConstellationRepository.constellations) {
            val board = BoardSolvabilityGenerator.generateSolvableBoard(constellation)
            assertEquals("Board size must match constellation tile count for ${constellation.name}", constellation.tileCount, board.size)

            val tiles = board.map { it.tile }.toMutableList()
            var matchedPairs = 0
            while (tiles.isNotEmpty()) {
                val t1 = tiles.removeAt(0)
                val matchIdx = tiles.indexOfFirst { t1.matches(it) }
                assertTrue("Every tile in ${constellation.name} must have a matching partner", matchIdx != -1)
                tiles.removeAt(matchIdx)
                matchedPairs++
            }
            assertEquals(constellation.tileCount / 2, matchedPairs)
        }
    }

    @Test
    fun testGameEngineTapAndMatchFlow() {
        val miniTurtle = ConstellationRepository.getById("mini_turtle")
        val initialState = MahjongGameEngine.startNewGame(miniTurtle)

        assertTrue("Initial state must have active tiles", initialState.tiles.isNotEmpty())
        assertTrue("Must have at least one available pair to start", initialState.availablePairsCount > 0)

        // Find a matching pair among free tiles
        val availablePair = MahjongGameEngine.findAvailablePairs(initialState.tiles).firstOrNull()
        assertNotNull("Available pair should exist", availablePair)

        val id1 = availablePair!!.first
        val id2 = availablePair.second

        // Tap first tile -> selected
        val (stateAfter1, result1) = MahjongGameEngine.handleTileTap(initialState, id1)
        assertTrue(result1 is TileTapResult.Selected)
        assertEquals(id1, stateAfter1.selectedTileId)

        // Tap second matching tile -> match & removal
        val (stateAfter2, result2) = MahjongGameEngine.handleTileTap(stateAfter1, id2)
        assertTrue(result2 is TileTapResult.Matched)
        assertEquals(null, stateAfter2.selectedTileId)
        assertEquals(1, stateAfter2.movesCount)
        assertEquals(1, stateAfter2.moveHistory.size)

        val tile1 = stateAfter2.tiles.first { it.id == id1 }
        val tile2 = stateAfter2.tiles.first { it.id == id2 }
        assertTrue("Tile 1 should be removed", tile1.isRemoved)
        assertTrue("Tile 2 should be removed", tile2.isRemoved)

        // Test Undo
        val stateAfterUndo = MahjongGameEngine.undo(stateAfter2)
        assertEquals(0, stateAfterUndo.movesCount)
        assertEquals(0, stateAfterUndo.moveHistory.size)

        val tile1Restored = stateAfterUndo.tiles.first { it.id == id1 }
        val tile2Restored = stateAfterUndo.tiles.first { it.id == id2 }
        assertFalse("Tile 1 should be restored", tile1Restored.isRemoved)
        assertFalse("Tile 2 should be restored", tile2Restored.isRemoved)
    }

    @Test
    fun testBlockedTileCannotBeSelected() {
        // Build a state with a blocked tile
        val tileL = BoardTile(id = 1, tile = Tile(TileSuit.BAMBOO, 1), position = TilePosition(0f, 0f, 0))
        val tileC = BoardTile(id = 2, tile = Tile(TileSuit.BAMBOO, 2), position = TilePosition(2f, 0f, 0))
        val tileR = BoardTile(id = 3, tile = Tile(TileSuit.BAMBOO, 3), position = TilePosition(4f, 0f, 0))

        val tilesWithFreedom = MahjongGameEngine.recalculateFreedom(listOf(tileL, tileC, tileR))
        val cTile = tilesWithFreedom.first { it.id == 2 }
        assertFalse("Center tile must be blocked", cTile.isFree)

        val dummyConstellation = ConstellationRepository.constellations.first()
        val state = com.vortessence.mahjong.data.model.GameState(
            constellation = dummyConstellation,
            tiles = tilesWithFreedom
        )

        val (newState, result) = MahjongGameEngine.handleTileTap(state, 2)
        assertTrue("Tapping blocked tile must yield Blocked result", result is TileTapResult.Blocked)
        assertEquals(null, newState.selectedTileId)
        assertEquals(2, newState.blockedTileId)
    }

    @Test
    fun testNoOverlappingTilesOnSameLayerForAllConstellations() {
        for (constellation in ConstellationRepository.constellations) {
            val positions = constellation.positions
            for (i in 0 until positions.size) {
                for (j in i + 1 until positions.size) {
                    val p1 = positions[i]
                    val p2 = positions[j]
                    if (p1.z == p2.z) {
                        assertFalse(
                            "Constellation ${constellation.name} has overlapping tiles on layer ${p1.z}: $p1 and $p2",
                            BoardSolvabilityGenerator.isOverlap2D(p1.x, p1.y, p2.x, p2.y)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun testLevelConstellationsArePortraitOrientedForSmartphones() {
        assertEquals("Should have 24 progressive levels across two chapters", 24, ConstellationRepository.levelConstellations.size)
        assertEquals("Total levels count should match", 24, ConstellationRepository.totalLevels)

        for (constellation in ConstellationRepository.levelConstellations) {
            assertTrue("Level constellation ${constellation.name} must be marked portrait-optimized", constellation.isPortraitOptimized)

            var minX = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE

            for (p in constellation.positions) {
                if (p.x < minX) minX = p.x
                if (p.x > maxX) maxX = p.x
                if (p.y < minY) minY = p.y
                if (p.y > maxY) maxY = p.y
            }

            val totalNormW = (maxX - minX) + 2f
            val totalNormH = ((maxY - minY) + 2f) * 1.333f
            val aspectRatio = totalNormW / totalNormH

            // Phone-optimized layouts should be slender / vertical (aspect ratio <= 0.60, width <= 14 units / 7 tiles)
            assertTrue(
                "Level constellation ${constellation.name} width ($totalNormW) must be <= 14 (7 tiles max)",
                totalNormW <= 14f
            )
            assertTrue(
                "Level constellation ${constellation.name} height ($totalNormH) must be >= 18 (utilize vertical space)",
                totalNormH >= 18f
            )
            assertTrue(
                "Level constellation ${constellation.name} normalized aspect ratio ($aspectRatio) should be <= 0.60 for phones",
                aspectRatio <= 0.60f
            )
        }
    }

    @Test
    fun testClassicWideConstellationsArePreservedForManualSelection() {
        assertEquals(24, ConstellationRepository.classicConstellations.size)

        val preservedIds = listOf(
            "mini_turtle", "cross", "diamond", "pyramid", "heart", "crab",
            "butterfly", "classic_turtle", "fortress", "castle", "dragon", "pagoda"
        )

        for (id in preservedIds) {
            val classic = ConstellationRepository.getById(id)
            assertNotNull("Classic constellation with id '$id' must be preserved", classic)
            assertEquals(id, classic.id)
            assertFalse("Classic constellation '$id' should not be marked portrait-optimized", classic.isPortraitOptimized)
        }

        // Verify classic turtle is indeed wide (> 30 units wide, aspect ratio > 1.0)
        val turtle = ConstellationRepository.getById("classic_turtle")
        val turtleW = (turtle.positions.maxOf { it.x } - turtle.positions.minOf { it.x }) + 2f
        val turtleH = ((turtle.positions.maxOf { it.y } - turtle.positions.minOf { it.y }) + 2f) * 1.333f
        assertTrue("Classic turtle must be wide", turtleW > 30f)
        assertTrue("Classic turtle aspect ratio must be > 1.0", turtleW / turtleH > 1.0f)
    }

    @Test
    fun testSavedGameStateSerializationAndRestoration() {
        val constellation = ConstellationRepository.getById("jade_pillar")
        val initialState = MahjongGameEngine.startNewGame(constellation)
        val initialPairs = MahjongGameEngine.findAvailablePairs(initialState.tiles)
        assertTrue(initialPairs.isNotEmpty())

        // Make one match
        val firstPair = initialPairs.first()
        val (stateAfterMatch, matchResult) = MahjongGameEngine.handleTileTap(initialState, firstPair.first)
        assertTrue(matchResult is TileTapResult.Selected)
        val (stateMatched, matchResult2) = MahjongGameEngine.handleTileTap(stateAfterMatch, firstPair.second)
        assertTrue(matchResult2 is TileTapResult.Matched)

        val simulatedState = stateMatched
        assertEquals(1, simulatedState.movesCount)
        assertEquals(1, simulatedState.moveHistory.size)
        assertEquals(34, simulatedState.remainingTilesCount)

        // Serialize
        val saved = SavedGameState.fromGameState(simulatedState, levelIndex = 1, timerSeconds = 42L)
        val raw = saved.serialize()
        assertTrue(raw.contains("jade_pillar"))
        assertTrue(raw.contains("\"version\":${SavedGameState.CURRENT_VERSION}"))

        // Deserialize
        val restoredSaved = SavedGameState.deserialize(raw)
        assertNotNull(restoredSaved)
        assertEquals("jade_pillar", restoredSaved!!.constellationId)
        assertEquals(1, restoredSaved.levelIndex)
        assertEquals(42L, restoredSaved.timerSeconds)
        assertEquals(1, restoredSaved.movesCount)
        assertEquals(1, restoredSaved.moveHistory.size)
        assertEquals(simulatedState.tiles.size, restoredSaved.tiles.size)

        // Convert back to GameState
        val restoredGameState = restoredSaved.toGameState()
        assertNotNull(restoredGameState)
        assertEquals("jade_pillar", restoredGameState.constellation.id)
        assertEquals(1, restoredGameState.movesCount)
        assertEquals(34, restoredGameState.remainingTilesCount)
        assertFalse(restoredGameState.isWon)

        // Verify that undo still works seamlessly on the restored state!
        val stateAfterUndo = MahjongGameEngine.undo(restoredGameState)
        assertEquals(0, stateAfterUndo.movesCount)
        assertEquals(0, stateAfterUndo.moveHistory.size)
        assertEquals(36, stateAfterUndo.remainingTilesCount)
    }

    @Test
    fun testSavedGameStateHandlesNullLevelIndex() {
        val constellation = ConstellationRepository.getById("classic_turtle")
        val initialState = MahjongGameEngine.startNewGame(constellation)

        val saved = SavedGameState.fromGameState(initialState, levelIndex = null, timerSeconds = 0L)
        val raw = saved.serialize()

        val restoredSaved = SavedGameState.deserialize(raw)
        assertNotNull(restoredSaved)
        assertEquals("classic_turtle", restoredSaved!!.constellationId)
        assertEquals(null, restoredSaved.levelIndex)
        assertEquals(144, restoredSaved.tiles.size)

        val restoredGameState = restoredSaved.toGameState()
        assertNotNull(restoredGameState)
        assertEquals(144, restoredGameState.tiles.size)
        assertEquals(144, restoredGameState.remainingTilesCount)
    }

    @Test
    fun testLegacySaveFormatStillLoads() {
        // Written by app version 1.2.4 and earlier
        val legacy = "mini_turtle|3|42|1|" +
            "0,BAMBOO,1,0.0,0.0,0,0;1,BAMBOO,1,4.0,0.0,0,0;2,WIND,1,8.0,0.0,0,1;3,WIND,1,12.0,0.0,0,1|2,3"
        val saved = SavedGameState.deserialize(legacy)
        assertNotNull(saved)
        assertEquals(1, saved!!.version)
        assertEquals("mini_turtle", saved.constellationId)
        assertEquals(3, saved.levelIndex)
        assertEquals(42L, saved.timerSeconds)
        assertEquals(4, saved.tiles.size)
        assertEquals(listOf(Move(2, 3)), saved.moveHistory)
        assertEquals(0, saved.hintsUsed)

        val state = saved.toGameState()
        assertEquals(2, state.remainingTilesCount)
        assertFalse(state.isAssisted)
    }

    @Test
    fun testSaveIgnoresUnknownFieldsAndRejectsGarbage() {
        val state = MahjongGameEngine.startNewGame(ConstellationRepository.getById("jade_pillar"))
        val raw = SavedGameState.fromGameState(state, levelIndex = 1, timerSeconds = 5L).serialize()
        val withFutureField = raw.replaceFirst("{", "{\"someFutureField\":true,")
        assertNotNull(SavedGameState.deserialize(withFutureField))

        assertEquals(null, SavedGameState.deserialize("{not json"))
        assertEquals(null, SavedGameState.deserialize(""))
    }

    @Test
    fun testAssistCountersArePersisted() {
        val state = MahjongGameEngine.startNewGame(ConstellationRepository.getById("jade_pillar"))
            .copy(hintsUsed = 2, undosUsed = 3, reshufflesUsed = 1)
        val restored = SavedGameState.deserialize(
            SavedGameState.fromGameState(state, levelIndex = 1, timerSeconds = 0L).serialize()
        )!!.toGameState()
        assertEquals(2, restored.hintsUsed)
        assertEquals(3, restored.undosUsed)
        assertEquals(1, restored.reshufflesUsed)
        assertTrue(restored.isAssisted)
    }

    @Test
    fun testTableSurfaceSettings() {
        val defaultSettings = GameSettings()
        assertEquals(TableSurface.GREEN_MAT, defaultSettings.tableSurface)
        assertEquals(TableSurface.GREEN_MAT, defaultSettings.theme)

        val blueSettings = defaultSettings.copy(tableSurface = TableSurface.BLUE_MAT)
        assertEquals(TableSurface.BLUE_MAT, blueSettings.tableSurface)
        assertEquals(R.string.surface_blue_mat, TableSurface.BLUE_MAT.labelRes)
    }

    @Test
    fun testTabletLevelConstellationsConsistOfHorizontalLevels() {
        val tabletLevels = ConstellationRepository.getLevelConstellations(isTablet = true)
        val phoneLevels = ConstellationRepository.getLevelConstellations(isTablet = false)

        assertEquals(24, tabletLevels.size)
        assertEquals(24, phoneLevels.size)

        for (constellation in tabletLevels) {
            assertFalse(
                "Tablet level constellation ${constellation.name} must not be portrait-optimized",
                constellation.isPortraitOptimized
            )
        }

        for (constellation in phoneLevels) {
            assertTrue(
                "Phone level constellation ${constellation.name} must be portrait-optimized",
                constellation.isPortraitOptimized
            )
        }
    }

    @Test
    fun testCornerIndexOffByDefault() {
        val defaultSettings = GameSettings()
        assertFalse(defaultSettings.showCornerIndex)
    }

    @Test
    fun testClockHiddenByDefault() {
        // A ticking clock can feel stressful, so players opt in to it
        assertFalse(GameSettings().showTimer)
    }

    @Test
    fun testWinSummaryComparesWithEarlierBest() {
        val stats = GameStats(
            bestTimes = mapOf("fast" to 120L, "helped" to 100L),
            assistedBestTimes = setOf("helped"),
        )

        // First win: nothing to beat, so no "new best" badge
        val first = stats.winSummary("new", timeSeconds = 300, isAssisted = false)
        assertTrue(first.isFirstWin)
        assertFalse(first.isNewBest)

        assertTrue(stats.winSummary("fast", timeSeconds = 90, isAssisted = false).isNewBest)
        assertFalse(stats.winSummary("fast", timeSeconds = 150, isAssisted = false).isNewBest)
        // A faster time with help does not beat one without
        assertFalse(stats.winSummary("fast", timeSeconds = 60, isAssisted = true).isNewBest)
        // ...but any time without help beats one with it
        val unassisted = stats.winSummary("helped", timeSeconds = 200, isAssisted = false)
        assertTrue(unassisted.isNewBest)
        assertEquals(100L, unassisted.previousBestSeconds)
    }

    @Test
    fun testThemeFollowsSystemByDefault() {
        assertEquals(DarkMode.SYSTEM, GameSettings().darkMode)
    }

    @Test
    fun testCheckTileSupportAcrossAllConstellations() {
        val problems = mutableListOf<String>()
        for (constellation in ConstellationRepository.constellations) {
            val positions = constellation.positions
            for (p in positions) {
                if (p.z > 0) {
                    val supporting = positions.filter { it.z == p.z - 1 && BoardSolvabilityGenerator.isOverlap2D(p.x, p.y, it.x, it.y) }
                    if (supporting.isEmpty()) {
                        problems.add("${constellation.name} (${constellation.id}) tile $p has ZERO supporting tiles at layer ${p.z - 1}")
                        continue
                    }
                    // Test 10x10 grid across tile footprint (offset by eps to stay inside boundaries)
                    val steps = 10
                    val eps = 0.05f
                    var unvisitedPoints = 0
                    for (ix in 0 until steps) {
                        for (iy in 0 until steps) {
                            val sx = p.x + eps + ix * ((2f - 2 * eps) / (steps - 1))
                            val sy = p.y + eps + iy * ((2f - 2 * eps) / (steps - 1))
                            val covered = supporting.any { b ->
                                sx >= b.x && sx <= b.x + 2f && sy >= b.y && sy <= b.y + 2f
                            }
                            if (!covered) unvisitedPoints++
                        }
                    }
                    if (unvisitedPoints > 0) {
                        problems.add("${constellation.name} (${constellation.id}) tile $p has $unvisitedPoints/100 points unsupported by layer ${p.z - 1}")
                    }
                }
            }
        }
        if (problems.isNotEmpty()) {
            throw AssertionError("Tile support issues:\n" + problems.joinToString("\n"))
        }
    }

    /**
     * Two free East Winds plus two Bamboo tiles stacked on top of each other: a pair is still
     * available, but the board can no longer be cleared.
     */
    private fun stackedDeadEndState(): GameState {
        val east = Tile(TileSuit.WIND, Tile.WIND_EAST)
        val bamboo = Tile(TileSuit.BAMBOO, 3)
        val tiles = listOf(
            BoardTile(id = 0, tile = east, position = TilePosition(0f, 0f, 0)),
            BoardTile(id = 1, tile = east, position = TilePosition(6f, 0f, 0)),
            BoardTile(id = 2, tile = bamboo, position = TilePosition(12f, 0f, 0)),
            BoardTile(id = 3, tile = bamboo, position = TilePosition(12f, 0f, 1)),
        )
        val constellation = Constellation(
            id = "test_stack",
            name = "Test Stack",
            difficulty = Difficulty.EASY,
            description = "",
            positions = tiles.map { it.position },
        )
        val refreshed = MahjongGameEngine.recalculateFreedom(tiles)
        return GameState(constellation = constellation, tiles = refreshed)
    }

    @Test
    fun testStackedMatchingTilesAreDetectedAsDeadEnd() {
        val state = stackedDeadEndState()
        val pairs = MahjongGameEngine.findAvailablePairs(state.tiles)
        assertEquals("East Winds are still a free pair", 1, pairs.size)
        assertTrue("Board must be detected as stuck", MahjongGameEngine.isStuck(state.tiles, pairs))
    }

    @Test
    fun testReshuffleResolvesFourTileDeadEnd() {
        repeat(20) {
            val reshuffled = MahjongGameEngine.reshuffleRemaining(stackedDeadEndState())
            assertFalse("Reshuffle must leave a solvable board", reshuffled.isStalemate)
            val active = reshuffled.tiles.filter { !it.isRemoved }
            assertEquals(4, active.size)
            assertEquals(true, BoardSolvabilityGenerator.canBeCleared(active.map { it.position to it.tile }))
        }
    }

    @Test
    fun testReshuffleTakesBackPairWhenLastTwoTilesAreStacked() {
        val start = stackedDeadEndState()
        val (selected, _) = MahjongGameEngine.handleTileTap(start, 0)
        val (matched, result) = MahjongGameEngine.handleTileTap(selected, 1)
        assertTrue(result is TileTapResult.Matched)
        assertTrue("Two stacked tiles left must be a stalemate", matched.isStalemate)

        val reshuffled = MahjongGameEngine.reshuffleRemaining(matched)
        assertFalse("Reshuffle must recover from the stacked pair", reshuffled.isStalemate)
        assertEquals(4, reshuffled.remainingTilesCount)
        assertTrue(reshuffled.moveHistory.isEmpty())
        assertEquals("Engine take-backs are not player undos", 0, reshuffled.undosUsed)
        assertEquals(1, reshuffled.reshufflesUsed)
    }

    /**
     * Four Seasons: ids 0 and 1 lie free on their own, id 2 lies on top of id 3.
     * Matching 0 with 1 leaves 2 stacked on 3, which can never be cleared.
     */
    private fun seasonsTrapState(): GameState {
        val tiles = listOf(
            BoardTile(id = 0, tile = Tile(TileSuit.SEASON, Tile.SEASON_SPRING), position = TilePosition(0f, 0f, 0)),
            BoardTile(id = 1, tile = Tile(TileSuit.SEASON, Tile.SEASON_SUMMER), position = TilePosition(6f, 0f, 0)),
            BoardTile(id = 2, tile = Tile(TileSuit.SEASON, Tile.SEASON_AUTUMN), position = TilePosition(12f, 0f, 1)),
            BoardTile(id = 3, tile = Tile(TileSuit.SEASON, Tile.SEASON_WINTER), position = TilePosition(12f, 0f, 0)),
        )
        val constellation = Constellation(
            id = "test_seasons",
            name = "Test Seasons",
            difficulty = Difficulty.EASY,
            description = "",
            positions = tiles.map { it.position },
        )
        return GameState(constellation = constellation, tiles = MahjongGameEngine.recalculateFreedom(tiles))
    }

    @Test
    fun testRemovablePairsCountsSeasonsOnce() {
        val state = seasonsTrapState()
        assertEquals("Three free Seasons give three combinations", 3, MahjongGameEngine.findAvailablePairs(state.tiles).size)
        assertEquals("...but only one pair can be removed at a time", 1, MahjongGameEngine.countRemovablePairs(state.tiles))
    }

    @Test
    fun testHintAvoidsDeadEndPair() {
        val state = seasonsTrapState()
        val hints = MahjongGameEngine.rankedHints(state.tiles)
        assertFalse("The trap pair must not be suggested", hints.contains(0 to 1))
        assertEquals(2, hints.size)
    }

    @Test
    fun testRepeatedHintCyclesThroughSuggestions() {
        val state = seasonsTrapState()
        val first = MahjongGameEngine.requestHint(state)
        val second = MahjongGameEngine.requestHint(first)
        val third = MahjongGameEngine.requestHint(second)
        assertNotNull(first.hintPair)
        assertFalse("Asking again must show another pair", first.hintPair == second.hintPair)
        assertEquals("Suggestions wrap around", first.hintPair, third.hintPair)
        assertEquals(3, third.hintsUsed)
    }

    /**
     * The Seasons trap plus a free pair of Characters (ids 4, 5). Matching Seasons 0+1 makes the
     * game unwinnable, but the dead end only becomes obvious after the Characters are taken too.
     */
    private fun delayedDeadEndState(): GameState {
        val trap = seasonsTrapState()
        val characters = Tile(TileSuit.CHARACTER, 7)
        val tiles = trap.tiles + listOf(
            BoardTile(id = 4, tile = characters, position = TilePosition(20f, 0f, 0)),
            BoardTile(id = 5, tile = characters, position = TilePosition(26f, 0f, 0)),
        )
        val state = trap.copy(
            constellation = trap.constellation.copy(positions = tiles.map { it.position }),
            tiles = MahjongGameEngine.recalculateFreedom(tiles),
        )
        val afterTrap = playPair(state, 0, 1)
        return playPair(afterTrap, 4, 5)
    }

    private fun playPair(state: GameState, a: Int, b: Int): GameState {
        val (selected, _) = MahjongGameEngine.handleTileTap(state, a)
        val (matched, result) = MahjongGameEngine.handleTileTap(selected, b)
        assertTrue(result is TileTapResult.Matched)
        return matched
    }

    @Test
    fun testSingleUndoDoesNotEscapeDelayedDeadEnd() {
        val dead = delayedDeadEndState()
        assertTrue(dead.isStalemate)
        val oneBack = MahjongGameEngine.undo(dead)
        assertTrue("The Characters are free again, but the Seasons are still stuck", oneBack.availablePairsCount > 0)
        assertTrue("One undo still leaves a dead end", oneBack.isStalemate)
    }

    @Test
    fun testUndoToWinnableGoesBackPastTheTrap() {
        val back = MahjongGameEngine.undoToWinnable(delayedDeadEndState())
        assertFalse(back.isStalemate)
        assertTrue("Both moves, including the trap, are taken back", back.moveHistory.isEmpty())
        assertEquals(6, back.remainingTilesCount)
        assertEquals("Going back is one undo, however many moves", 1, back.undosUsed)
    }

    @Test
    fun testUndoToWinnableFindsTheTrapFarBack() {
        // The Seasons trap, then six harmless pairs: the trap was 7 moves ago, and every
        // position since is lost
        val trap = seasonsTrapState()
        val extra = (0 until 6).flatMap { i ->
            val tile = Tile(TileSuit.CHARACTER, i + 1)
            listOf(
                BoardTile(id = 10 + i * 2, tile = tile, position = TilePosition(30f + i * 12f, 0f, 0)),
                BoardTile(id = 11 + i * 2, tile = tile, position = TilePosition(36f + i * 12f, 0f, 0)),
            )
        }
        val tiles = trap.tiles + extra
        var state = trap.copy(
            constellation = trap.constellation.copy(positions = tiles.map { it.position }),
            tiles = MahjongGameEngine.recalculateFreedom(tiles),
        )
        state = playPair(state, 0, 1)
        for (i in 0 until 6) state = playPair(state, 10 + i * 2, 11 + i * 2)
        assertEquals(7, state.moveHistory.size)

        val back = MahjongGameEngine.undoToWinnable(state)
        assertTrue("Back to before the trap", back.moveHistory.isEmpty())
        assertEquals(1, back.undosUsed)

        // From a winnable position one move further on, only that move is taken back
        val afterOneSafeMove = playPair(MahjongGameEngine.undoToWinnable(state), 10, 11)
        val trapAgain = playPair(afterOneSafeMove, 0, 1)
        assertEquals(1, trapAgain.moveHistory.size - MahjongGameEngine.undoToWinnable(trapAgain).moveHistory.size)
    }

    @Test
    fun testRewindReturnsEachStepAsOneUndo() {
        val dead = delayedDeadEndState()
        val steps = MahjongGameEngine.rewind(dead, 2)
        assertEquals(listOf(1, 0), steps.map { it.moveHistory.size })
        assertEquals(1, steps.last().undosUsed)
        assertEquals("Only the result counts", 0, steps.first().undosUsed)
    }

    private fun buriedTiles(vararg tiles: Pair<TilePosition, Tile>) = tiles.toList()

    @Test
    fun testBuriedMatchThroughATileInBetween() {
        val season = Tile(TileSuit.SEASON, Tile.SEASON_SPRING)
        val east = Tile(TileSuit.WIND, Tile.WIND_EAST)
        // A Season on an East Wind on the other Season, the other East Wind loose
        val tiles = buriedTiles(
            TilePosition(0f, 0f, 2) to season,
            TilePosition(0f, 0f, 1) to east,
            TilePosition(0f, 0f, 0) to Tile(TileSuit.SEASON, Tile.SEASON_WINTER),
            TilePosition(10f, 0f, 0) to east,
        )
        assertTrue(BoardSolvabilityGenerator.hasBuriedMatch(tiles))
        assertEquals(false, BoardSolvabilityGenerator.canBeCleared(tiles))
    }

    @Test
    fun testTwoTowersOfTheSameKindAreNotBuried() {
        val bamboo = Tile(TileSuit.BAMBOO, 3)
        // Two Bamboo on top of two Bamboo: take the top two, then the bottom two
        val tiles = buriedTiles(
            TilePosition(0f, 0f, 1) to bamboo,
            TilePosition(0f, 0f, 0) to bamboo,
            TilePosition(10f, 0f, 1) to bamboo,
            TilePosition(10f, 0f, 0) to bamboo,
        )
        assertFalse(BoardSolvabilityGenerator.hasBuriedMatch(tiles))
        assertEquals(true, BoardSolvabilityGenerator.canBeCleared(tiles))
    }

    @Test
    fun testBuriedPairIsStuckOnBigBoards() {
        // 40 free pairs plus the last two Seasons stacked: far too many tiles to search
        val free = (0 until 40).flatMap { i ->
            val tile = Tile(TileSuit.CHARACTER, i % 9 + 1)
            listOf(
                BoardTile(id = i * 2, tile = tile, position = TilePosition(i * 8f, 0f, 0)),
                BoardTile(id = i * 2 + 1, tile = tile, position = TilePosition(i * 8f + 4f, 10f, 0)),
            )
        }
        val stacked = listOf(
            BoardTile(id = 80, tile = Tile(TileSuit.SEASON, Tile.SEASON_SPRING), position = TilePosition(400f, 0f, 0)),
            BoardTile(id = 81, tile = Tile(TileSuit.SEASON, Tile.SEASON_SUMMER), position = TilePosition(400f, 0f, 1)),
        )
        val tiles = MahjongGameEngine.recalculateFreedom(free + stacked)
        assertTrue(MahjongGameEngine.isStuck(tiles, MahjongGameEngine.findAvailablePairs(tiles)))
    }

    @Test
    fun testLongSearchStopsWhenNoLongerWanted() {
        // 16 free pairs and a row of East, South, East, South that never opens up: to prove that,
        // every order of taking the free pairs is tried, far more than the budget allows
        val free = (0 until 16).flatMap { i ->
            val tile = Tile(TileSuit.CHARACTER, i % 9 + 1)
            listOf(TilePosition(i * 8f, 0f, 0) to tile, TilePosition(i * 8f + 4f, 10f, 0) to tile)
        }
        val east = Tile(TileSuit.WIND, Tile.WIND_EAST)
        val south = Tile(TileSuit.WIND, Tile.WIND_SOUTH)
        val row = listOf(
            TilePosition(200f, 0f, 0) to east,
            TilePosition(202f, 0f, 0) to south,
            TilePosition(204f, 0f, 0) to east,
            TilePosition(206f, 0f, 0) to south,
        )
        var asked = 0
        val verdict = BoardSolvabilityGenerator.canBeCleared(
            free + row,
            maxStates = 10_000_000,
            keepGoing = { asked++; false },
        )
        assertNull(verdict)
        assertEquals("Stops the first time it asks", 1, asked)
    }

    @Test
    fun testIsDeadEnd() {
        val trap = seasonsTrapState()
        assertFalse(MahjongGameEngine.isDeadEnd(trap))
        assertTrue(MahjongGameEngine.isDeadEnd(playPair(trap, 0, 1)))
    }

    @Test
    fun testSolverHandlesFullSizeBoards() {
        // Boards of 64+ tiles used to be skipped by the solver entirely
        val constellation = ConstellationRepository.getById("pagoda_spire")
        val board = BoardSolvabilityGenerator.generateSolvableBoard(constellation, kotlin.random.Random(7))
        assertEquals(144, board.size)
        assertEquals(
            "A freshly dealt board is solvable",
            true,
            BoardSolvabilityGenerator.canBeCleared(board.map { it.position to it.tile }, maxStates = 200_000)
        )
    }

    @Test
    fun testUndoCountsAsAssist() {
        val state = seasonsTrapState()
        val (selected, _) = MahjongGameEngine.handleTileTap(state, 0)
        val (matched, _) = MahjongGameEngine.handleTileTap(selected, 2)
        assertFalse(matched.isAssisted)
        val undone = MahjongGameEngine.undo(matched)
        assertEquals(1, undone.undosUsed)
        assertTrue(undone.isAssisted)
    }

    @Test
    fun testSolverLongMaskPathHandles64TileBoardAndCancellation() {
        // Exactly 64 tiles exercises the boundary of the primitive Long bitmask fast path
        val sixtyFour = (0 until 32).flatMap { i ->
            val tile = Tile(TileSuit.CHARACTER, (i % 9) + 1)
            val row = i / 8
            val col = i % 8
            listOf(
                TilePosition(col * 6f, row * 6f, 0) to tile,
                TilePosition(col * 6f + 2f, row * 6f, 0) to tile,
            )
        }
        assertEquals(64, sixtyFour.size)
        assertEquals(true, BoardSolvabilityGenerator.canBeCleared(sixtyFour, maxStates = 5_000))

        // Unsolvable 54-tile board (25 free pairs + 4-tile alternating wind row) stops promptly on keepGoing=false
        val freePairs = (0 until 25).flatMap { i ->
            val tile = Tile(TileSuit.CIRCLE, (i % 9) + 1)
            listOf(TilePosition(i * 8f, 0f, 0) to tile, TilePosition(i * 8f + 4f, 10f, 0) to tile)
        }
        val east = Tile(TileSuit.WIND, Tile.WIND_EAST)
        val south = Tile(TileSuit.WIND, Tile.WIND_SOUTH)
        val lockedRow = listOf(
            TilePosition(300f, 0f, 0) to east,
            TilePosition(302f, 0f, 0) to south,
            TilePosition(304f, 0f, 0) to east,
            TilePosition(306f, 0f, 0) to south,
        )
        assertEquals(54, freePairs.size + lockedRow.size)
        var checks = 0
        assertNull(
            BoardSolvabilityGenerator.canBeCleared(
                freePairs + lockedRow,
                maxStates = 300_000,
                keepGoing = { checks++; false },
            )
        )
        assertEquals(1, checks)
    }
}
