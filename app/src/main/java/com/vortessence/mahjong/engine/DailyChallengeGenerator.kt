package com.vortessence.mahjong.engine

import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.GameState
import com.vortessence.mahjong.data.model.TilePosition
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Seed-based procedural Daily Challenge generator producing one universal, balanced Mahjong
 * Solitaire board per calendar date.
 *
 * Every player worldwide gets the exact same silhouette and tile deal for a given [LocalDate],
 * designed to fit comfortably on both portrait smartphones and wide tablets while strictly
 * enforcing 100% tile support, symmetry, healthy opening freedom, and guaranteed solvability.
 */
object DailyChallengeGenerator {

    const val DAILY_ID_PREFIX = "daily_"
    const val GENERATOR_VERSION = 1

    private const val TILE_ASPECT_RATIO = 1.333f
    private const val MAX_GENERATION_ATTEMPTS = 24
    private const val MIN_INITIAL_FREE_TILES = 10

    private val ADJECTIVES = listOf(
        "Jade", "Crimson", "Celadon", "Golden", "Obsidian", "Amber",
        "Ivory", "Azure", "Vermilion", "Lotus", "Bamboo", "Cloud",
        "Moonlit", "Imperial", "Emerald", "Autumn", "Silver", "Tranquil",
    )

    private enum class Archetype(
        val nouns: List<String>,
        val description: String,
        val verticalSymmetric: Boolean,
    ) {
        COURTYARD(
            nouns = listOf("Courtyard", "Pavilion", "Cloister", "Atrium"),
            description = "A terraced daily courtyard ringed with layered walkways around an open heart.",
            verticalSymmetric = true,
        ),
        ZIGGURAT(
            nouns = listOf("Ziggurat", "Pyramid", "Cairn", "Terrace"),
            description = "A stepped daily pyramid climbing in offset half-tile tiers toward a central crest.",
            verticalSymmetric = true,
        ),
        TWIN_SANCTUARY(
            nouns = listOf("Sanctuary", "Gatehouse", "Twin Towers", "Bridge"),
            description = "Balanced twin chambers linked by a central crossing and crowned with layered eaves.",
            verticalSymmetric = true,
        ),
        COMPASS_SHRINE(
            nouns = listOf("Compass", "Shrine", "Crossroads", "Star"),
            description = "Four cardinal wings radiating from a stacked central keep.",
            verticalSymmetric = true,
        ),
        PAGODA_LANTERN(
            nouns = listOf("Pagoda", "Lantern", "Belfry", "Spire"),
            description = "A sculpted silhouette with stepped eaves, a tapered waist, and a crowned summit.",
            verticalSymmetric = false,
        ),
        CITADEL(
            nouns = listOf("Citadel", "Keep", "Bastion", "Fortress"),
            description = "A fortified daily keep with corner bastions and staggered inner ramparts.",
            verticalSymmetric = true,
        ),
    }

    private data class GridBox(val tilesW: Int, val tilesH: Int)

    private data class DailyProfile(
        val difficulty: Difficulty,
        val minTiles: Int,
        val maxTiles: Int,
        val maxLayers: Int,
        val candidateBoxes: List<GridBox>,
    )

    private data class IntTile(val x: Int, val y: Int, val z: Int)

    internal data class GeneratedDailyResult(
        val constellation: Constellation,
        val usedFallback: Boolean,
        val attempts: Int,
    )

    /** Canonical serialization-safe constellation ID for [date], e.g. `"daily_2026-12-13"`. */
    fun dailyId(date: LocalDate): String = "$DAILY_ID_PREFIX${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}"

    /** Returns true if [constellationId] is a valid daily challenge identifier. */
    fun isDailyId(constellationId: String): Boolean = parseDailyDate(constellationId) != null

    /** Parses a daily ID such as `"daily_2026-12-13"` back into a [LocalDate], or null if invalid. */
    fun parseDailyDate(constellationId: String): LocalDate? {
        if (!constellationId.startsWith(DAILY_ID_PREFIX)) return null
        val rawDate = constellationId.removePrefix(DAILY_ID_PREFIX)
        if (rawDate.length != 10) return null
        return try {
            LocalDate.parse(rawDate, DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    /** Returns the pinned deterministic RNG used to deal tiles onto [date]'s board. */
    fun dealRandomFor(date: LocalDate): DailySeedRandom =
        DailySeedRandom.forDate(date, DailySeedRandom.DOMAIN_DEAL, GENERATOR_VERSION)

    /**
     * Deterministically builds the universal-aspect [Constellation] for [date].
     * Fast enough to generate an entire month of calendar thumbnails on demand.
     */
    fun generateConstellation(date: LocalDate): Constellation =
        generateWithDiagnostics(date).constellation

    internal fun generateWithDiagnostics(date: LocalDate): GeneratedDailyResult {
        val profile = profileFor(date.dayOfWeek)
        val archetype = archetypeFor(date)
        val metaRng = DailySeedRandom.forDate(date, DailySeedRandom.DOMAIN_META, GENERATOR_VERSION)
        val shapeRng = DailySeedRandom.forDate(date, DailySeedRandom.DOMAIN_SHAPE, GENERATOR_VERSION)

        val name = buildTitle(archetype, metaRng)
        var usedFallback = false
        var acceptedAttempts = MAX_GENERATION_ATTEMPTS
        var acceptedPositions: List<TilePosition>? = null

        for (attempt in 0 until MAX_GENERATION_ATTEMPTS) {
            val candidate = generateCandidatePositions(
                profile = profile,
                archetype = archetype,
                rng = shapeRng,
                relaxCutouts = attempt >= 8,
            )
            if (isValidDailyShape(candidate, profile, shapeRng)) {
                acceptedPositions = normalizeOrigin(candidate)
                acceptedAttempts = attempt + 1
                break
            }
        }

        val finalPositions = acceptedPositions ?: run {
            usedFallback = true
            normalizeOrigin(buildFallbackPyramid(profile.minTiles))
        }

        return GeneratedDailyResult(
            constellation = Constellation(
                id = dailyId(date),
                name = name,
                difficulty = profile.difficulty,
                description = archetype.description,
                positions = finalPositions,
                isPortraitOptimized = false,
            ),
            usedFallback = usedFallback,
            attempts = acceptedAttempts,
        )
    }

    /**
     * Starts a fresh playable [GameState] for [date]'s Daily Challenge using the pinned seed so
     * every player worldwide receives the exact same board shape and tile deal.
     */
    fun startDailyGame(date: LocalDate): GameState {
        val constellation = generateConstellation(date)
        return MahjongGameEngine.startNewGame(constellation, random = dealRandomFor(date))
    }

    private fun profileFor(dayOfWeek: DayOfWeek): DailyProfile = when (dayOfWeek) {
        DayOfWeek.MONDAY -> DailyProfile(
            difficulty = Difficulty.EASY,
            minTiles = 68,
            maxTiles = 78,
            maxLayers = 3,
            candidateBoxes = listOf(GridBox(6, 6), GridBox(6, 7), GridBox(7, 6), GridBox(7, 7)),
        )
        DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY -> DailyProfile(
            difficulty = Difficulty.MEDIUM,
            minTiles = 82,
            maxTiles = 94,
            maxLayers = 4,
            candidateBoxes = listOf(GridBox(7, 6), GridBox(7, 7), GridBox(7, 8), GridBox(8, 7)),
        )
        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY -> DailyProfile(
            difficulty = Difficulty.HARD,
            minTiles = 92,
            maxTiles = 106,
            maxLayers = 4,
            candidateBoxes = listOf(GridBox(7, 7), GridBox(7, 8), GridBox(8, 7), GridBox(8, 8)),
        )
        DayOfWeek.SATURDAY -> DailyProfile(
            difficulty = Difficulty.HARD,
            minTiles = 100,
            maxTiles = 114,
            maxLayers = 5,
            candidateBoxes = listOf(GridBox(7, 8), GridBox(8, 7), GridBox(8, 8)),
        )
        DayOfWeek.SUNDAY -> DailyProfile(
            difficulty = Difficulty.EXPERT,
            minTiles = 108,
            maxTiles = 124,
            maxLayers = 5,
            candidateBoxes = listOf(GridBox(8, 7), GridBox(8, 8)),
        )
    }

    /**
     * Cycles across all 6 archetypes cleanly so consecutive days never repeat the same archetype,
     * while pairing coprime 6 with 7 weekdays so every archetype appears across all difficulty tiers.
     */
    private fun archetypeFor(date: LocalDate): Archetype {
        val entries = Archetype.entries
        val idx = Math.floorMod(date.toEpochDay(), entries.size.toLong()).toInt()
        return entries[idx]
    }

    private fun buildTitle(archetype: Archetype, rng: DailySeedRandom): String {
        val adjective = ADJECTIVES[rng.nextInt(ADJECTIVES.size)]
        val noun = archetype.nouns[rng.nextInt(archetype.nouns.size)]
        return "$adjective $noun"
    }

    private fun generateCandidatePositions(
        profile: DailyProfile,
        archetype: Archetype,
        rng: DailySeedRandom,
        relaxCutouts: Boolean,
    ): List<TilePosition> {
        val box = profile.candidateBoxes[rng.nextInt(profile.candidateBoxes.size)]
        val gridW = box.tilesW * 2
        val gridH = box.tilesH * 2
        val boxCapacity = box.tilesW * box.tilesH

        val evenSteps = ((profile.maxTiles - profile.minTiles) / 2).coerceAtLeast(0)
        val targetTotal = profile.minTiles + rng.nextInt(evenSteps + 1) * 2
        val highDensity = targetTotal >= (boxCapacity * 1.75f).toInt()
        val variant = rng.nextInt(3)

        val covered = Array(profile.maxLayers) { Array(gridW) { BooleanArray(gridH) } }
        val placed = ArrayList<IntTile>(targetTotal)

        // 1. Build base layer z = 0 using symmetric orbits on the 2-step tile grid
        val baseRatio = when (archetype) {
            Archetype.COURTYARD, Archetype.COMPASS_SHRINE -> 0.54f
            Archetype.TWIN_SANCTUARY, Archetype.PAGODA_LANTERN -> 0.53f
            Archetype.CITADEL -> 0.51f
            Archetype.ZIGGURAT -> 0.50f
        }
        val baseBudget = ((targetTotal * baseRatio).toInt() and 1.inv()).coerceIn(30, boxCapacity)
        val baseOrbits = collectSymmetricOrbits(
            gridW = gridW,
            gridH = gridH,
            parityX = 0,
            parityY = 0,
            verticalSymmetric = archetype.verticalSymmetric,
            coveredBelow = null,
        )

        val scoredBase = baseOrbits.map { orbit ->
            val score = scoreBaseOrbit(
                orbit = orbit,
                gridW = gridW,
                gridH = gridH,
                archetype = archetype,
                variant = variant,
                highDensity = highDensity,
                rng = rng,
                relaxCutouts = relaxCutouts,
            )
            orbit to score
        }.sortedByDescending { it.second }

        var baseCount = 0
        for (entry in scoredBase) {
            val orbit = entry.first
            val score = entry.second
            if (score <= -50f && !relaxCutouts) continue
            if (baseCount + orbit.size > baseBudget && baseCount >= 28) continue
            if (canPlaceOrbit(orbit, covered[0])) {
                placeOrbit(orbit, 0, covered[0], placed)
                baseCount += orbit.size
            }
            if (baseCount >= baseBudget) break
        }

        // 2. Build upper layers z = 1 .. maxLayers - 1 with 100% exact support on covered[z - 1]
        for (z in 1 until profile.maxLayers) {
            val remainingBudget = targetTotal - placed.size
            if (remainingBudget < 2) break

            val prevLayerCount = placed.count { it.z == z - 1 }
            if (prevLayerCount < 4) break

            val layersLeft = profile.maxLayers - z
            val layerShare = when {
                layersLeft <= 1 -> remainingBudget
                else -> {
                    val ratio = if (highDensity) 0.68f else 0.58f
                    val tapered = (prevLayerCount * (ratio + rng.nextFloat() * 0.14f)).toInt()
                    min(remainingBudget, max(4, tapered))
                }
            }

            val preferredParities = preferredParitiesFor(archetype, z, variant, rng)
            var bestOrbits: List<List<Pair<Int, Int>>> = emptyList()
            for (parity in preferredParities) {
                val orbits = collectSymmetricOrbits(
                    gridW = gridW,
                    gridH = gridH,
                    parityX = parity.first,
                    parityY = parity.second,
                    verticalSymmetric = archetype.verticalSymmetric,
                    coveredBelow = covered[z - 1],
                )
                if (orbits.isNotEmpty()) {
                    bestOrbits = orbits
                    break
                }
            }
            if (bestOrbits.isEmpty()) break

            val scoredUpper = bestOrbits.map { orbit ->
                val score = scoreUpperOrbit(orbit, z, gridW, gridH, archetype, variant, rng)
                orbit to score
            }.sortedByDescending { it.second }

            var layerCount = 0
            for (entry in scoredUpper) {
                val orbit = entry.first
                if (placed.size + orbit.size > targetTotal + 2) continue
                if (layerCount + orbit.size > layerShare + 2 && layerCount >= 2) continue
                if (canPlaceOrbit(orbit, covered[z])) {
                    placeOrbit(orbit, z, covered[z], placed)
                    layerCount += orbit.size
                }
                if (layerCount >= layerShare || placed.size >= targetTotal) break
            }

            if (layerCount == 0) break
        }

        // 3. Enforce exact even tile count without breaking symmetry or support
        if (placed.size % 2 != 0) {
            fixOddParity(placed, covered, gridW, gridH, archetype.verticalSymmetric)
        }

        return placed.map { TilePosition(it.x.toFloat(), it.y.toFloat(), it.z) }
    }

    private fun preferredParitiesFor(
        archetype: Archetype,
        z: Int,
        variant: Int,
        rng: DailySeedRandom,
    ): List<Pair<Int, Int>> {
        val aligned = 0 to 0
        val halfBoth = 1 to 1
        val halfX = 1 to 0
        val halfY = 0 to 1
        return when (archetype) {
            Archetype.ZIGGURAT -> if ((z + variant) % 2 == 1) {
                listOf(halfBoth, aligned, halfX, halfY)
            } else {
                listOf(aligned, halfBoth, halfX, halfY)
            }
            Archetype.COURTYARD -> if (z == 1 && variant != 2) {
                listOf(aligned, halfBoth, halfX, halfY)
            } else {
                listOf(halfBoth, aligned, halfX, halfY)
            }
            Archetype.TWIN_SANCTUARY -> when {
                variant == 1 -> listOf(halfX, aligned, halfBoth, halfY)
                rng.nextInt(2) == 0 -> listOf(halfY, aligned, halfBoth, halfX)
                else -> listOf(aligned, halfY, halfBoth, halfX)
            }
            Archetype.COMPASS_SHRINE -> if (z % 2 == 1) {
                listOf(aligned, halfBoth, halfX, halfY)
            } else {
                listOf(halfBoth, aligned, halfX, halfY)
            }
            Archetype.PAGODA_LANTERN -> if (z % 2 == 1) {
                listOf(halfX, halfBoth, aligned, halfY)
            } else {
                listOf(aligned, halfBoth, halfX, halfY)
            }
            Archetype.CITADEL -> if (z == 1 && variant == 0) {
                listOf(aligned, halfBoth, halfX, halfY)
            } else {
                listOf(halfBoth, aligned, halfX, halfY)
            }
        }
    }

    /**
     * Enumerates all unique symmetric tile orbits with grid parity ([parityX], [parityY])
     * where every tile in the orbit has 100% support on [coveredBelow] (for `z > 0`).
     */
    private fun collectSymmetricOrbits(
        gridW: Int,
        gridH: Int,
        parityX: Int,
        parityY: Int,
        verticalSymmetric: Boolean,
        coveredBelow: Array<BooleanArray>?,
    ): List<List<Pair<Int, Int>>> {
        val seen = HashSet<Pair<Int, Int>>()
        val orbits = ArrayList<List<Pair<Int, Int>>>()

        var x = parityX
        while (x <= gridW - 2) {
            var y = parityY
            while (y <= gridH - 2) {
                val seed = x to y
                if (seed !in seen) {
                    val mx = gridW - 2 - x
                    val my = gridH - 2 - y
                    val orbitSet = LinkedHashSet<Pair<Int, Int>>(4)
                    orbitSet.add(x to y)
                    orbitSet.add(mx to y)
                    if (verticalSymmetric) {
                        orbitSet.add(x to my)
                        orbitSet.add(mx to my)
                    }
                    val orbit = orbitSet.toList()
                    for (pt in orbit) seen.add(pt)

                    val supported = coveredBelow == null || orbit.all { pt ->
                        isFullySupported(pt.first, pt.second, coveredBelow)
                    }
                    if (supported && !orbitSelfOverlaps(orbit)) {
                        orbits.add(orbit)
                    }
                }
                y += 2
            }
            x += 2
        }
        return orbits
    }

    private fun isFullySupported(x: Int, y: Int, coveredBelow: Array<BooleanArray>): Boolean =
        coveredBelow[x][y] &&
            coveredBelow[x + 1][y] &&
            coveredBelow[x][y + 1] &&
            coveredBelow[x + 1][y + 1]

    private fun orbitSelfOverlaps(orbit: List<Pair<Int, Int>>): Boolean {
        for (i in orbit.indices) {
            val a = orbit[i]
            for (j in (i + 1) until orbit.size) {
                val b = orbit[j]
                if (abs(a.first - b.first) < 2 && abs(a.second - b.second) < 2) return true
            }
        }
        return false
    }

    private fun canPlaceOrbit(orbit: List<Pair<Int, Int>>, layerGrid: Array<BooleanArray>): Boolean =
        orbit.all { pt ->
            val x = pt.first
            val y = pt.second
            !layerGrid[x][y] &&
                !layerGrid[x + 1][y] &&
                !layerGrid[x][y + 1] &&
                !layerGrid[x + 1][y + 1]
        }

    private fun placeOrbit(
        orbit: List<Pair<Int, Int>>,
        z: Int,
        layerGrid: Array<BooleanArray>,
        placed: MutableList<IntTile>,
    ) {
        for (pt in orbit) {
            val x = pt.first
            val y = pt.second
            layerGrid[x][y] = true
            layerGrid[x + 1][y] = true
            layerGrid[x][y + 1] = true
            layerGrid[x + 1][y + 1] = true
            placed.add(IntTile(x, y, z))
        }
    }

    private fun scoreBaseOrbit(
        orbit: List<Pair<Int, Int>>,
        gridW: Int,
        gridH: Int,
        archetype: Archetype,
        variant: Int,
        highDensity: Boolean,
        rng: DailySeedRandom,
        relaxCutouts: Boolean,
    ): Float {
        val anchor = orbit.first()
        val x = anchor.first
        val y = anchor.second
        val midX = (gridW - 2) * 0.5f
        val midY = (gridH - 2) * 0.5f
        val nx = if (midX > 0f) abs(x - midX) / midX else 0f // 0 at center, 1 at outer edge
        val ny = if (midY > 0f) abs(y - midY) / midY else 0f
        val signedY = if (midY > 0f) (y - midY) / midY else 0f // -1 top, +1 bottom
        val jitter = rng.nextFloat() * 0.65f

        return when (archetype) {
            Archetype.COURTYARD -> {
                // Hollow open center or sculpted corner alcoves around a terraced ring
                val dist = max(nx, ny)
                val holeLimit = if (highDensity) 0.18f else 0.30f
                val cornerAlcove = variant == 2 && !highDensity && nx > 0.85f && ny > 0.85f
                when {
                    !relaxCutouts && ((nx < holeLimit && ny < holeLimit) || cornerAlcove) -> -100f
                    else -> (1f - abs(dist - 0.68f)) * 1.8f + jitter
                }
            }
            Archetype.ZIGGURAT -> {
                // Rounded octagon / diamond footprint: strong core, trimmed extreme corners
                val cornerThreshold = when {
                    highDensity -> 1.92f
                    variant == 1 -> 1.62f
                    else -> 1.78f
                }
                val manhattan = nx + ny
                if (!relaxCutouts && manhattan > cornerThreshold) -100f
                else (2f - manhattan) + jitter
            }
            Archetype.TWIN_SANCTUARY -> {
                // Two broad side halls (or upper/lower halls for variant 2) linked by a bridge
                val swapAxes = variant == 2
                val primary = if (swapAxes) ny else nx
                val secondary = if (swapAxes) nx else ny
                val notchDepth = if (highDensity) 0.68f else 0.44f
                if (!relaxCutouts && primary < 0.22f && secondary > notchDepth) -100f
                else {
                    val hallBonus = if (primary in 0.30f..0.88f) 1.35f else 0.7f
                    val bridgeBonus = if (secondary < 0.36f) 0.9f else 0f
                    hallBonus + bridgeBonus - secondary * 0.25f + jitter
                }
            }
            Archetype.COMPASS_SHRINE -> {
                // Cross/star with 4 protruding cardinal wings; keep corners denser on high-budget days
                val cornerLimit = when {
                    highDensity -> 0.76f
                    variant == 1 -> 0.56f
                    else -> 0.64f
                }
                if (!relaxCutouts && nx > cornerLimit && ny > cornerLimit) -100f
                else {
                    val axisProximity = 1f - min(nx, ny)
                    axisProximity * 1.6f + (1f - (nx + ny) * 0.35f) + jitter
                }
            }
            Archetype.PAGODA_LANTERN -> {
                // Sculpted X-symmetric profile with subtle top/bottom asymmetry
                val flip = variant == 1
                val vy = if (flip) -signedY else signedY
                val desiredWidth = when {
                    vy < -0.72f -> if (highDensity) 0.78f else 0.52f
                    vy < -0.22f -> 0.98f
                    vy < 0.28f -> if (highDensity) 0.92f else 0.78f
                    vy < 0.72f -> 0.96f
                    else -> if (highDensity) 0.82f else 0.68f
                }
                if (!relaxCutouts && nx > desiredWidth + 0.08f) -100f
                else (1.5f - nx) + (1f - abs(nx - desiredWidth * 0.6f)) * 0.55f + jitter
            }
            Archetype.CITADEL -> {
                // Broad bastion base with recessed gates on mid-edges
                val gateCut = !relaxCutouts && !highDensity && when (variant) {
                    0 -> (nx > 0.84f && ny < 0.26f) || (ny > 0.84f && nx < 0.26f)
                    1 -> nx > 0.84f && ny < 0.28f
                    else -> ny > 0.84f && nx < 0.28f
                }
                if (gateCut) -100f
                else {
                    val cornerBonus = if (nx > 0.55f && ny > 0.55f) 0.65f else 0f
                    val keepBonus = if (nx < 0.45f && ny < 0.45f) 0.85f else 0f
                    1.0f + cornerBonus + keepBonus + jitter
                }
            }
        }
    }

    private fun scoreUpperOrbit(
        orbit: List<Pair<Int, Int>>,
        z: Int,
        gridW: Int,
        gridH: Int,
        archetype: Archetype,
        variant: Int,
        rng: DailySeedRandom,
    ): Float {
        val anchor = orbit.first()
        val x = anchor.first
        val y = anchor.second
        val midX = (gridW - 2) * 0.5f
        val midY = (gridH - 2) * 0.5f
        val nx = if (midX > 0f) abs(x - midX) / midX else 0f
        val ny = if (midY > 0f) abs(y - midY) / midY else 0f
        val jitter = rng.nextFloat() * 0.65f

        return when (archetype) {
            Archetype.COURTYARD -> {
                val targetRing = (0.56f - z * 0.08f).coerceAtLeast(0.24f)
                (1.5f - abs(max(nx, ny) - targetRing) * 1.9f) + jitter
            }
            Archetype.ZIGGURAT, Archetype.COMPASS_SHRINE -> {
                (2.2f - (nx + ny)) + jitter
            }
            Archetype.TWIN_SANCTUARY -> {
                val swapAxes = variant == 2
                val primary = if (swapAxes) ny else nx
                val secondary = if (swapAxes) nx else ny
                val pillarDist = abs(primary - 0.48f) + secondary * 0.85f
                (2.0f - pillarDist * 1.7f) + jitter
            }
            Archetype.PAGODA_LANTERN -> {
                (2.0f - nx * 1.85f - ny * 0.55f) + jitter
            }
            Archetype.CITADEL -> {
                val centerWeight = 1.6f - (nx + ny) * 0.85f
                val cornerTower = if (z == 1 && nx > 0.55f && ny > 0.55f) 0.85f else 0f
                centerWeight + cornerTower + jitter
            }
        }
    }

    /**
     * Resolves an odd total tile count without breaking symmetry or tile support:
     * - For 4-way symmetric layouts, size-1 tiles live at `(centerX, centerY)`.
     * - For 2-way X-symmetric layouts (Pagoda/Lantern), size-1 tiles live anywhere along `x == centerX`.
     */
    private fun fixOddParity(
        placed: MutableList<IntTile>,
        covered: Array<Array<BooleanArray>>,
        gridW: Int,
        gridH: Int,
        verticalSymmetric: Boolean,
    ) {
        val centerX = (gridW - 2) / 2
        val centerY = (gridH - 2) / 2
        val maxZ = placed.maxOfOrNull { it.z } ?: 0

        // 1. Prefer removing an uncovered self-symmetric (size-1) tile from highest layer down
        for (z in maxZ downTo 0) {
            val idx = placed.indexOfLast { tile ->
                tile.z == z &&
                    tile.x == centerX &&
                    (!verticalSymmetric || tile.y == centerY) &&
                    (z + 1 >= covered.size || !hasOverlapAbove(tile.x, tile.y, covered[z + 1]))
            }
            if (idx >= 0) {
                val removed = placed.removeAt(idx)
                clearTile(removed.x, removed.y, covered[z])
                return
            }
        }

        // 2. Otherwise add a supported self-symmetric tile on the highest possible layer
        val candidateYs = if (verticalSymmetric) {
            listOf(centerY)
        } else {
            (0..(gridH - 2)).sortedBy { abs(it - centerY) }
        }
        for (z in (maxZ + 1).coerceAtMost(covered.lastIndex) downTo 1) {
            for (y in candidateYs) {
                if (isFullySupported(centerX, y, covered[z - 1]) &&
                    canPlaceOrbit(listOf(centerX to y), covered[z])
                ) {
                    placeOrbit(listOf(centerX to y), z, covered[z], placed)
                    return
                }
            }
        }
    }

    private fun hasOverlapAbove(x: Int, y: Int, layerAbove: Array<BooleanArray>): Boolean =
        layerAbove[x][y] || layerAbove[x + 1][y] || layerAbove[x][y + 1] || layerAbove[x + 1][y + 1]

    private fun clearTile(x: Int, y: Int, layerGrid: Array<BooleanArray>) {
        layerGrid[x][y] = false
        layerGrid[x + 1][y] = false
        layerGrid[x][y + 1] = false
        layerGrid[x + 1][y + 1] = false
    }

    private fun isValidDailyShape(
        positions: List<TilePosition>,
        profile: DailyProfile,
        rng: DailySeedRandom,
    ): Boolean {
        if (positions.size % 2 != 0) return false
        if (positions.size !in (profile.minTiles - 6).coerceAtLeast(48)..(profile.maxTiles + 6).coerceAtMost(136)) {
            return false
        }

        // Contiguous layers 0..maxZ with at least 3 tiers
        val layers = positions.map { it.z }.toSet()
        val maxZ = layers.maxOrNull() ?: return false
        if (maxZ < 2 || layers != (0..maxZ).toSet()) return false

        // Universal balanced aspect ratio (comfortable on portrait phones & wide tablets alike)
        val width = (positions.maxOf { it.x } - positions.minOf { it.x }) + 2f
        val height = ((positions.maxOf { it.y } - positions.minOf { it.y }) + 2f) * TILE_ASPECT_RATIO
        val aspect = width / height
        if (width !in 10f..16f || height !in 13f..22f || aspect !in 0.58f..1.02f) return false

        // Base layer connectivity (avoid detached floating islands)
        if (!isBaseConnected(positions)) return false

        // Healthy opening freedom
        val freeCount = positions.count { BoardSolvabilityGenerator.isTileFree(it, positions) }
        if (freeCount < MIN_INITIAL_FREE_TILES) return false

        // Verify reverse-simulation solvability so no shape can ever force fallback assignment
        val testRng = DailySeedRandom(rng.nextLong())
        val pairs = BoardSolvabilityGenerator.generateTilePairs(positions.size / 2, testRng)
        val flatTiles = pairs.flatMap { listOf(it.first, it.second) }
        return BoardSolvabilityGenerator.reassignSolvable(positions, flatTiles, testRng) != null
    }

    private fun isBaseConnected(positions: List<TilePosition>): Boolean {
        val base = positions.filter { it.z == 0 }
        if (base.isEmpty()) return false
        val visited = BooleanArray(base.size)
        val queue = ArrayDeque<Int>()
        queue.add(0)
        visited[0] = true
        var seen = 1
        while (queue.isNotEmpty()) {
            val cur = base[queue.removeFirst()]
            for (i in base.indices) {
                if (!visited[i]) {
                    val other = base[i]
                    val dx = abs(cur.x - other.x)
                    val dy = abs(cur.y - other.y)
                    // Orthogonally edge-sharing 2x2 tiles (avoid corner-only diagonal dangles)
                    val touchesEdge = (dx <= 2.05f && dy < 1.95f) || (dy <= 2.05f && dx < 1.95f)
                    if (touchesEdge) {
                        visited[i] = true
                        seen++
                        queue.add(i)
                    }
                }
            }
        }
        return seen == base.size
    }

    /** Shifts all coordinates so `minX == 0f` and `minY == 0f`, normalizing `-0.0f`. */
    private fun normalizeOrigin(positions: List<TilePosition>): List<TilePosition> {
        if (positions.isEmpty()) return emptyList()
        val minX = positions.minOf { it.x }
        val minY = positions.minOf { it.y }
        return positions
            .map { TilePosition((it.x - minX) + 0f, (it.y - minY) + 0f, it.z) }
            .sortedWith(compareBy({ it.z }, { it.y }, { it.x }))
    }

    /** Deterministic safety-net pyramid if all procedural attempts were rejected. */
    private fun buildFallbackPyramid(targetTiles: Int): List<TilePosition> {
        val positions = ArrayList<TilePosition>()
        // Layer 0: 7x6 = 42 tiles
        for (x in 0 until 14 step 2) {
            for (y in 0 until 12 step 2) {
                positions.add(TilePosition(x.toFloat(), y.toFloat(), 0))
            }
        }
        // Layer 1: 6x5 half-offset = 30 tiles (total 72)
        for (x in 1 until 13 step 2) {
            for (y in 1 until 11 step 2) {
                positions.add(TilePosition(x.toFloat(), y.toFloat(), 1))
            }
        }
        // Layer 2: 4x3 aligned = 12 tiles (total 84, always >= 3 layers)
        for (x in 2 until 10 step 2) {
            for (y in 2 until 8 step 2) {
                positions.add(TilePosition(x.toFloat(), y.toFloat(), 2))
            }
        }
        // Layer 3: 2x2 half-offset = 4 tiles (total 88)
        if (targetTiles >= 86) {
            for (x in 3 until 7 step 2) {
                for (y in 3 until 7 step 2) {
                    positions.add(TilePosition(x.toFloat(), y.toFloat(), 3))
                }
            }
        }
        return positions
    }
}
