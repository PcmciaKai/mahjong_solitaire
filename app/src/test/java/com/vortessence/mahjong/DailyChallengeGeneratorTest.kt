package com.vortessence.mahjong

import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.TableSurface
import com.vortessence.mahjong.data.model.TilePosition
import com.vortessence.mahjong.engine.BoardSolvabilityGenerator
import com.vortessence.mahjong.engine.DailyChallengeGenerator
import com.vortessence.mahjong.engine.DailySeedRandom
import com.vortessence.mahjong.ui.components.BoardPadding
import com.vortessence.mahjong.ui.components.TableSurfaceRenderer
import com.vortessence.mahjong.ui.components.computeBoardTransform
import com.vortessence.mahjong.ui.components.effectiveBoardPadding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Determinism, geometry, tile-support, solvability, and 365-day stress tests for the procedural
 * Daily Challenge generator.
 */
class DailyChallengeGeneratorTest {

    @Test
    fun splitMix64Random_isBitExactAndMatchesKnownVectors() {
        // Standard SplitMix64 reference vectors for seed = 0
        val rng = DailySeedRandom(0L)
        assertEquals(0xE220A8397B1DCDAFuL.toLong(), rng.nextLong())
        assertEquals(0x6E789E6AA1B965F4uL.toLong(), rng.nextLong())
        assertEquals(0x06C45D188009454FuL.toLong(), rng.nextLong())

        // nextBits stays strictly within unsigned bit-width bounds
        assertEquals(0, rng.nextBits(0))
        for (bits in 1..30) {
            val maxExclusive = 1 shl bits
            repeat(20) {
                val value = rng.nextBits(bits)
                assertTrue("nextBits($bits) returned $value", value in 0 until maxExclusive)
            }
        }

        // Independent instances with identical seeds produce identical sequences
        val date = LocalDate.of(2026, 12, 13)
        val a = DailySeedRandom.forDate(date, DailySeedRandom.DOMAIN_DEAL)
        val b = DailySeedRandom.forDate(date, DailySeedRandom.DOMAIN_DEAL)
        repeat(100) {
            assertEquals(a.nextInt(), b.nextInt())
        }

        // Distinct domains produce distinct streams for the same date
        val shapeSeed = DailySeedRandom.seedFor(date, DailySeedRandom.DOMAIN_SHAPE)
        val dealSeed = DailySeedRandom.seedFor(date, DailySeedRandom.DOMAIN_DEAL)
        val metaSeed = DailySeedRandom.seedFor(date, DailySeedRandom.DOMAIN_META)
        assertNotEquals(shapeSeed, dealSeed)
        assertNotEquals(shapeSeed, metaSeed)
        assertNotEquals(dealSeed, metaSeed)
    }

    @Test
    fun dailyIdFormattingAndParsing_roundTripsAndRejectsInvalidInput() {
        val dates = listOf(
            LocalDate.of(2024, 2, 29), // leap day
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 12, 13),
            LocalDate.of(2030, 7, 4),
        )
        for (date in dates) {
            val id = DailyChallengeGenerator.dailyId(date)
            assertTrue(DailyChallengeGenerator.isDailyId(id))
            assertEquals(date, DailyChallengeGenerator.parseDailyDate(id))
        }

        assertFalse(DailyChallengeGenerator.isDailyId("jade_pillar"))
        assertFalse(DailyChallengeGenerator.isDailyId("daily_"))
        assertFalse(DailyChallengeGenerator.isDailyId("daily_2026-02-30"))
        assertFalse(DailyChallengeGenerator.isDailyId("daily_2026-1-1"))
        assertFalse(DailyChallengeGenerator.isDailyId("daily_2026-12-13_extra"))
        assertNull(DailyChallengeGenerator.parseDailyDate("not_a_daily"))
    }

    @Test
    fun startDailyGame_isWorldwideDeterministicAcrossRepeatedCalls() {
        val date = LocalDate.of(2026, 12, 13)
        val run1 = DailyChallengeGenerator.startDailyGame(date)
        val run2 = DailyChallengeGenerator.startDailyGame(date)

        assertEquals(run1.constellation, run2.constellation)
        assertEquals(run1.tiles, run2.tiles)
        assertEquals(run1.availablePairsCount, run2.availablePairsCount)

        // Adjacent day produces a different board and deal
        val nextDay = DailyChallengeGenerator.startDailyGame(date.plusDays(1))
        assertNotEquals(run1.constellation.id, nextDay.constellation.id)
        assertNotEquals(run1.constellation.positions, nextDay.constellation.positions)
    }

    @Test
    fun fullYear365Days_strictGeometrySupportSolvabilityAndDiversityStressTest() {
        val start = LocalDate.of(2026, 1, 1)
        val forbiddenIdChars = setOf(':', ',', '|', ' ', '\t', '\n', '\r')
        val uniqueLayouts = HashSet<List<TilePosition>>()
        val seenDifficulties = HashSet<Difficulty>()

        for (dayOffset in 0 until 365) {
            val date = start.plusDays(dayOffset.toLong())
            val result = DailyChallengeGenerator.generateWithDiagnostics(date)
            assertFalse("$date unexpectedly fell back to safety-net pyramid", result.usedFallback)
            val constellation = result.constellation

            // Metadata & serialization safety
            assertEquals(DailyChallengeGenerator.dailyId(date), constellation.id)
            assertFalse("${constellation.id} contains forbidden chars", constellation.id.any { it in forbiddenIdChars })
            assertTrue("${constellation.id} name blank", constellation.name.isNotBlank())
            assertTrue("${constellation.id} description blank", constellation.description.isNotBlank())
            seenDifficulties.add(constellation.difficulty)

            val positions = constellation.positions
            assertTrue("$date: tile count must be even, was ${positions.size}", positions.size % 2 == 0)
            assertTrue("$date: tile count ${positions.size} out of expected daily range", positions.size in 62..136)
            assertEquals("$date: duplicate positions", positions.size, positions.toSet().size)

            // Contiguous layers 0..maxZ with at least 3 layers
            val layers = positions.map { it.z }.toSet()
            val maxZ = layers.max()
            assertTrue("$date: expected at least 3 layers, got ${maxZ + 1}", maxZ >= 2)
            assertEquals("$date: layers not contiguous", (0..maxZ).toSet(), layers)

            // Zero same-layer overlaps
            val byLayer = positions.groupBy { it.z }
            for (entry in byLayer) {
                val z = entry.key
                val layerTiles = entry.value
                for (i in layerTiles.indices) {
                    val a = layerTiles[i]
                    for (j in (i + 1) until layerTiles.size) {
                        val b = layerTiles[j]
                        assertFalse(
                            "$date: same-layer overlap on z=$z between $a and $b",
                            BoardSolvabilityGenerator.isOverlap2D(a.x, a.y, b.x, b.y),
                        )
                    }
                }
            }

            // 100/100 sample-point physical tile support for every tile at z > 0
            for (p in positions) {
                if (p.z == 0) continue
                val supporting = positions.filter {
                    it.z == p.z - 1 && BoardSolvabilityGenerator.isOverlap2D(p.x, p.y, it.x, it.y)
                }
                assertTrue("$date: tile $p has zero supporting tiles", supporting.isNotEmpty())
                val steps = 10
                val eps = 0.05f
                for (ix in 0 until steps) {
                    for (iy in 0 until steps) {
                        val sx = p.x + eps + ix * ((2f - 2f * eps) / (steps - 1))
                        val sy = p.y + eps + iy * ((2f - 2f * eps) / (steps - 1))
                        val covered = supporting.any { b ->
                            sx >= b.x && sx <= b.x + 2f && sy >= b.y && sy <= b.y + 2f
                        }
                        assertTrue("$date: tile $p overhangs layer ${p.z - 1} at ($sx, $sy)", covered)
                    }
                }
            }

            // Universal aspect ratio bounds
            val width = (positions.maxOf { it.x } - positions.minOf { it.x }) + 2f
            val height = ((positions.maxOf { it.y } - positions.minOf { it.y }) + 2f) * 1.333f
            val aspect = width / height
            assertTrue("$date: width $width out of 10..16", width in 10f..16f)
            assertTrue("$date: height $height out of 13..22", height in 13f..22f)
            assertTrue("$date: aspect $aspect out of 0.58..1.02", aspect in 0.58f..1.02f)

            // Healthy initial freedom
            val freeCount = positions.count { BoardSolvabilityGenerator.isTileFree(it, positions) }
            assertTrue("$date: expected >= 10 initially free tiles, found $freeCount", freeCount >= 10)

            // Guaranteed solvability WITHOUT fallback using the exact daily deal seed
            val dealRng = DailyChallengeGenerator.dealRandomFor(date)
            val pairs = BoardSolvabilityGenerator.generateTilePairs(positions.size / 2, dealRng)
            val flatTiles = pairs.flatMap { listOf(it.first, it.second) }
            val assigned = BoardSolvabilityGenerator.reassignSolvable(positions, flatTiles, dealRng)
            assertNotNull("$date: failed reverse-simulation solvability (would hit fallback)", assigned)

            // Fresh game state is immediately playable
            val state = DailyChallengeGenerator.startDailyGame(date)
            assertFalse("$date: started in stalemate", state.isStalemate)
            assertTrue("$date: expected >= 1 removable pair", state.availablePairsCount >= 1)
            assertEquals(positions.size, state.tiles.size)

            uniqueLayouts.add(positions)
        }

        // All 4 difficulty tiers appear across the year
        assertEquals(Difficulty.entries.toSet(), seenDifficulties)
        // High silhouette diversity across the full year
        assertTrue(
            "Expected high silhouette diversity across 365 days, got only ${uniqueLayouts.size} unique shapes",
            uniqueLayouts.size >= 355,
        )
    }

    @Test
    fun leapYear366Days_neverHitsFallback() {
        val start = LocalDate.of(2024, 1, 1)
        for (dayOffset in 0 until 366) {
            val date = start.plusDays(dayOffset.toLong())
            val result = DailyChallengeGenerator.generateWithDiagnostics(date)
            assertFalse("$date unexpectedly fell back to safety-net pyramid", result.usedFallback)
        }
    }

    @Test
    fun leapYearAndSampleDailyBoards_stayClearOfTableBordersAcrossAllWindowSizes() {
        val sampleDates = listOf(
            LocalDate.of(2024, 2, 29), // leap day
            LocalDate.of(2026, 1, 5),  // Mon EASY
            LocalDate.of(2026, 3, 18), // Wed MEDIUM
            LocalDate.of(2026, 6, 12), // Fri HARD
            LocalDate.of(2026, 9, 19), // Sat HARD
            LocalDate.of(2026, 12, 13), // Sun EXPERT
        )
        val windowSizes = listOf(
            1080f to 2400f,
            2400f to 1080f,
            1800f to 2200f,
            1600f to 2560f,
            2560f to 1600f,
            800f to 1000f,
        )
        val zeroPadding = BoardPadding(0f, 0f, 0f, 0f)
        val eps = 0.01f

        for (date in sampleDates) {
            val state = DailyChallengeGenerator.startDailyGame(date)
            for (window in windowSizes) {
                val w = window.first
                val h = window.second
                for (surface in TableSurface.entries) {
                    val playable = TableSurfaceRenderer.playableInset(surface, w, h)
                    val padding = effectiveBoardPadding(zeroPadding, surface, w, h)
                    val transform = computeBoardTransform(
                        tiles = state.tiles,
                        availableWidth = w,
                        availableHeight = h,
                        paddingPx = padding,
                    )
                    for (tile in state.tiles) {
                        val left = transform.tilePixelX(tile.x, tile.z)
                        val top = transform.tilePixelY(tile.y, tile.z)
                        val right = left + transform.tileWidth + transform.depthX
                        val bottom = top + transform.tileHeight + transform.depthY

                        assertTrue("$date $surface ${w}x$h left clipped", left >= playable - eps)
                        assertTrue("$date $surface ${w}x$h top clipped", top >= playable - eps)
                        assertTrue("$date $surface ${w}x$h right clipped", right <= (w - playable) + eps)
                        assertTrue("$date $surface ${w}x$h bottom clipped", bottom <= (h - playable) + eps)
                    }
                }
            }
        }
    }
}
