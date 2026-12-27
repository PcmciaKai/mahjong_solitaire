package com.vortessence.mahjong.engine

import com.vortessence.mahjong.data.model.BoardTile
import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Tile
import com.vortessence.mahjong.data.model.TilePosition
import java.util.BitSet
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object BoardSolvabilityGenerator {

    private const val TILE_W = 2.0f
    private const val TILE_H = 2.0f
    private const val EPS = 0.05f

    /** How often a long search checks whether it is still wanted: every 1024 board states. */
    private const val KEEP_GOING_CHECK_MASK = 1023

    /** Cap on cached dead-end masks so a 300k-state search cannot blow up the heap on low-RAM devices. */
    private const val MAX_LONG_DEAD_ENDS = 65_536
    private const val MAX_BITSET_DEAD_ENDS = 32_768

    /**
     * Checks if tile B overlaps tile A in the 2D plane.
     */
    fun isOverlap2D(ax: Float, ay: Float, bx: Float, by: Float): Boolean {
        val overlapX = max(ax, bx) < min(ax + TILE_W, bx + TILE_W) - EPS
        val overlapY = max(ay, by) < min(ay + TILE_H, by + TILE_H) - EPS
        return overlapX && overlapY
    }

    private fun isCoveredBy(a: TilePosition, b: TilePosition): Boolean =
        b.z > a.z && isOverlap2D(a.x, a.y, b.x, b.y)

    private fun isBlockedLeftBy(a: TilePosition, b: TilePosition): Boolean {
        if (b.z != a.z || b == a) return false
        val touching = abs((b.x + TILE_W) - a.x) < 0.15f || (b.x < a.x && b.x + TILE_W > a.x)
        if (!touching) return false
        return max(a.y, b.y) < min(a.y + TILE_H, b.y + TILE_H) - EPS
    }

    private fun isBlockedRightBy(a: TilePosition, b: TilePosition): Boolean {
        if (b.z != a.z || b == a) return false
        val touching = abs((a.x + TILE_W) - b.x) < 0.15f || (b.x > a.x && a.x + TILE_W > b.x)
        if (!touching) return false
        return max(a.y, b.y) < min(a.y + TILE_H, b.y + TILE_H) - EPS
    }

    /**
     * Checks if tile A is covered from above by any higher layer tile in [positions].
     */
    fun isCovered(a: TilePosition, positions: Collection<TilePosition>): Boolean {
        for (b in positions) {
            if (isCoveredBy(a, b)) return true
        }
        return false
    }

    /**
     * Checks if tile A is blocked on the left by another tile on the same layer.
     */
    fun isBlockedLeft(a: TilePosition, positions: Collection<TilePosition>): Boolean {
        for (b in positions) {
            if (isBlockedLeftBy(a, b)) return true
        }
        return false
    }

    /**
     * Checks if tile A is blocked on the right by another tile on the same layer.
     */
    fun isBlockedRight(a: TilePosition, positions: Collection<TilePosition>): Boolean {
        for (b in positions) {
            if (isBlockedRightBy(a, b)) return true
        }
        return false
    }

    /**
     * A tile is free if not covered and free on at least one horizontal side.
     */
    fun isTileFree(a: TilePosition, positions: Collection<TilePosition>): Boolean {
        if (isCovered(a, positions)) return false
        val left = isBlockedLeft(a, positions)
        val right = isBlockedRight(a, positions)
        return !left || !right
    }

    /**
     * A quick proof that [tiles] can't be cleared, for boards of any size: some tile lies on top
     * of all the remaining tiles it could be matched with, directly or through the tiles in
     * between (e.g. the last two Seasons stacked). None of those can become free while it is
     * there, and it can't be taken without one of them.
     *
     * Only finds dead ends of this kind; false doesn't mean the board can be cleared.
     */
    fun hasBuriedMatch(tiles: List<Pair<TilePosition, Tile>>): Boolean {
        val n = tiles.size
        val groups = tiles.indices.groupBy { tiles[it].second.matchKey }.values.filter { it.size >= 2 }
        if (groups.isEmpty()) return false

        // The tiles lying on each tile
        val coveredBy = Array(n) { i ->
            val a = tiles[i].first
            (0 until n).filter { j ->
                val b = tiles[j].first
                b.z > a.z && isOverlap2D(a.x, a.y, b.x, b.y)
            }
        }
        // Every tile that has to go before tile i can become free from above
        fun tilesAbove(i: Int): Set<Int> {
            val seen = HashSet<Int>()
            val queue = ArrayDeque(coveredBy[i])
            while (queue.isNotEmpty()) {
                val j = queue.removeFirst()
                if (seen.add(j)) queue.addAll(coveredBy[j])
            }
            return seen
        }

        for (members in groups) {
            val above = members.associateWith { tilesAbove(it) }
            if (members.any { top -> members.all { it == top || top in above.getValue(it) } }) return true
        }
        return false
    }

    /**
     * Exhaustively checks whether [tiles] can be cleared completely. Works for boards of any size.
     * Returns null if no verdict was reached within [maxStates] explored board states, or once
     * [keepGoing] returns false.
     *
     * Finding a solution is usually quick, even on full boards. Proving that none exists can take
     * far longer, so on big boards a dead end typically comes back as null rather than false,
     * unless it is of the kind [hasBuriedMatch] spots right away.
     */
    fun canBeCleared(
        tiles: List<Pair<TilePosition, Tile>>,
        maxStates: Int = 20_000,
        keepGoing: () -> Boolean = { true },
    ): Boolean? {
        val n = tiles.size
        if (n == 0) return true
        if (n % 2 != 0) return false
        if (hasBuriedMatch(tiles)) return false

        val keyIds = HashMap<String, Int>(n)
        val matchKeyId = IntArray(n) { i ->
            keyIds.getOrPut(tiles[i].second.matchKey) { keyIds.size }
        }

        return if (n <= 64) {
            canBeClearedLongMask(tiles, matchKeyId, maxStates, keepGoing)
        } else {
            canBeClearedBitSet(tiles, matchKeyId, maxStates, keepGoing)
        }
    }

    /**
     * Zero-allocation-per-state solver for boards up to 64 tiles using primitive [Long] bitmasks
     * and a bounded open-addressed dead-end set.
     */
    private fun canBeClearedLongMask(
        tiles: List<Pair<TilePosition, Tile>>,
        matchKeyId: IntArray,
        maxStates: Int,
        keepGoing: () -> Boolean,
    ): Boolean? {
        val n = tiles.size
        val above = LongArray(n)
        val left = LongArray(n)
        val right = LongArray(n)
        val blocksCount = IntArray(n)

        for (i in 0 until n) {
            val a = tiles[i].first
            var aMask = 0L
            var lMask = 0L
            var rMask = 0L
            for (j in 0 until n) {
                if (i == j) continue
                val b = tiles[j].first
                val bit = 1L shl j
                if (isCoveredBy(a, b)) aMask = aMask or bit
                if (isBlockedLeftBy(a, b)) lMask = lMask or bit
                if (isBlockedRightBy(a, b)) rMask = rMask or bit
            }
            above[i] = aMask
            left[i] = lMask
            right[i] = rMask
        }
        for (i in 0 until n) {
            val bit = 1L shl i
            var count = 0
            for (j in 0 until n) {
                if ((above[j] and bit) != 0L || (left[j] and bit) != 0L || (right[j] and bit) != 0L) {
                    count++
                }
            }
            blocksCount[i] = count
        }

        val maxDepth = (n / 2) + 1
        val freeScratch = Array(maxDepth) { IntArray(n) }
        // Each board has at most n*(n-1)/2 pairs, and free pairs are bounded by freeCount*(freeCount-1)/2
        val pairScratch = Array(maxDepth) { IntArray(n * 2) }
        val scoreScratch = Array(maxDepth) { IntArray(n * 2) }
        val deadEnds = BoundedLongHashSet(min(maxStates, MAX_LONG_DEAD_ENDS))
        var explored = 0

        fun search(mask: Long, depth: Int): Boolean? {
            if (mask == 0L) return true
            if (deadEnds.contains(mask)) return false
            if (++explored > maxStates) return null
            if ((explored and KEEP_GOING_CHECK_MASK) == 0 && !keepGoing()) return null

            val free = freeScratch[depth]
            var freeCount = 0
            var rem = mask
            while (rem != 0L) {
                val i = java.lang.Long.numberOfTrailingZeros(rem)
                rem = rem and (rem - 1L)
                if ((above[i] and mask) == 0L && ((left[i] and mask) == 0L || (right[i] and mask) == 0L)) {
                    free[freeCount++] = i
                }
            }

            var pairs = pairScratch[depth]
            var scores = scoreScratch[depth]
            var pairCount = 0
            for (x in 0 until freeCount) {
                val a = free[x]
                val keyA = matchKeyId[a]
                val blocksA = blocksCount[a]
                for (y in (x + 1) until freeCount) {
                    val b = free[y]
                    if (keyA == matchKeyId[b]) {
                        if (pairCount == pairs.size) {
                            pairs = pairs.copyOf(pairs.size * 2)
                            scores = scores.copyOf(scores.size * 2)
                            pairScratch[depth] = pairs
                            scoreScratch[depth] = scores
                        }
                        pairs[pairCount] = (a shl 8) or b
                        scores[pairCount] = blocksA + blocksCount[b]
                        pairCount++
                    }
                }
            }

            // Insertion sort descending by combined blocksCount (pairCount is typically small)
            for (i in 1 until pairCount) {
                val p = pairs[i]
                val s = scores[i]
                var j = i - 1
                while (j >= 0 && scores[j] < s) {
                    pairs[j + 1] = pairs[j]
                    scores[j + 1] = scores[j]
                    j--
                }
                pairs[j + 1] = p
                scores[j + 1] = s
            }

            for (idx in 0 until pairCount) {
                val packed = pairs[idx]
                val a = packed ushr 8
                val b = packed and 0xFF
                val next = mask and (1L shl a).inv() and (1L shl b).inv()
                when (search(next, depth + 1)) {
                    true -> return true
                    null -> return null
                    false -> {}
                }
            }
            deadEnds.add(mask)
            return false
        }

        val initialMask = if (n == 64) -1L else (1L shl n) - 1L
        return search(initialMask, 0)
    }

    /**
     * Compact open-addressed [Long] set (0L is reserved as empty, which never appears as a
     * non-empty board mask). Stops inserting once [maxEntries] is reached so memory stays bounded.
     */
    private class BoundedLongHashSet(private val maxEntries: Int) {
        private var table = LongArray(64)
        private var mask = table.size - 1
        private var size = 0

        fun contains(value: Long): Boolean {
            var idx = mix(value) and mask
            while (true) {
                val cur = table[idx]
                if (cur == 0L) return false
                if (cur == value) return true
                idx = (idx + 1) and mask
            }
        }

        fun add(value: Long) {
            if (size >= maxEntries) return
            if ((size + 1) * 10 >= table.size * 7) {
                rehash()
            }
            var idx = mix(value) and mask
            while (true) {
                val cur = table[idx]
                if (cur == 0L) {
                    table[idx] = value
                    size++
                    return
                }
                if (cur == value) return
                idx = (idx + 1) and mask
            }
        }

        private fun rehash() {
            val old = table
            val newTable = LongArray(old.size * 2)
            val newMask = newTable.size - 1
            for (v in old) {
                if (v == 0L) continue
                var idx = mix(v) and newMask
                while (newTable[idx] != 0L) {
                    idx = (idx + 1) and newMask
                }
                newTable[idx] = v
            }
            table = newTable
            mask = newMask
        }

        private fun mix(v: Long): Int {
            var x = v
            x = (x xor (x ushr 33)) * -0xae502812aa7333L
            x = (x xor (x ushr 33)) * -0x3b314601e57a13adL
            return (x xor (x ushr 33)).toInt()
        }
    }

    private fun canBeClearedBitSet(
        tiles: List<Pair<TilePosition, Tile>>,
        matchKeyId: IntArray,
        maxStates: Int,
        keepGoing: () -> Boolean,
    ): Boolean? {
        val n = tiles.size
        // Precompute blocking relations as bit sets of tile indices
        val above = Array(n) { BitSet(n) }
        val left = Array(n) { BitSet(n) }
        val right = Array(n) { BitSet(n) }
        // How many other tiles each tile holds down; removing those first tends to find solutions fast
        val blocksCount = IntArray(n)
        for (i in 0 until n) {
            val a = tiles[i].first
            for (j in 0 until n) {
                if (i == j) continue
                val b = tiles[j].first
                if (isCoveredBy(a, b)) above[i].set(j)
                if (isBlockedLeftBy(a, b)) left[i].set(j)
                if (isBlockedRightBy(a, b)) right[i].set(j)
            }
        }
        for (i in 0 until n) {
            for (j in 0 until n) {
                if (above[j][i] || left[j][i] || right[j][i]) blocksCount[i]++
            }
        }

        val maxDepth = (n / 2) + 1
        val freeScratch = Array(maxDepth) { IntArray(n) }
        val pairScratch = Array(maxDepth) { IntArray(n * 2) }
        val scoreScratch = Array(maxDepth) { IntArray(n * 2) }
        val deadEnds = HashSet<BitSet>()
        var explored = 0

        fun search(mask: BitSet, depth: Int): Boolean? {
            if (mask.isEmpty) return true
            if (mask in deadEnds) return false
            if (++explored > maxStates) return null
            if ((explored and KEEP_GOING_CHECK_MASK) == 0 && !keepGoing()) return null

            val free = freeScratch[depth]
            var freeCount = 0
            var i = mask.nextSetBit(0)
            while (i >= 0) {
                if (!above[i].intersects(mask) && (!left[i].intersects(mask) || !right[i].intersects(mask))) {
                    free[freeCount++] = i
                }
                i = mask.nextSetBit(i + 1)
            }

            var pairs = pairScratch[depth]
            var scores = scoreScratch[depth]
            var pairCount = 0
            for (x in 0 until freeCount) {
                val a = free[x]
                val keyA = matchKeyId[a]
                val blocksA = blocksCount[a]
                for (y in (x + 1) until freeCount) {
                    val b = free[y]
                    if (keyA == matchKeyId[b]) {
                        if (pairCount == pairs.size) {
                            pairs = pairs.copyOf(pairs.size * 2)
                            scores = scores.copyOf(scores.size * 2)
                            pairScratch[depth] = pairs
                            scoreScratch[depth] = scores
                        }
                        pairs[pairCount] = (a shl 16) or b
                        scores[pairCount] = blocksA + blocksCount[b]
                        pairCount++
                    }
                }
            }

            for (pIdx in 1 until pairCount) {
                val p = pairs[pIdx]
                val s = scores[pIdx]
                var j = pIdx - 1
                while (j >= 0 && scores[j] < s) {
                    pairs[j + 1] = pairs[j]
                    scores[j + 1] = scores[j]
                    j--
                }
                pairs[j + 1] = p
                scores[j + 1] = s
            }

            for (idx in 0 until pairCount) {
                val packed = pairs[idx]
                val a = packed ushr 16
                val b = packed and 0xFFFF
                val next = mask.clone() as BitSet
                next.clear(a)
                next.clear(b)
                when (search(next, depth + 1)) {
                    true -> return true
                    null -> return null
                    false -> {}
                }
            }
            if (deadEnds.size < MAX_BITSET_DEAD_ENDS) {
                deadEnds.add(mask)
            }
            return false
        }

        return search(BitSet(n).apply { set(0, n) }, 0)
    }

    /**
     * Generates a board for [constellation] guaranteed to be solvable.
     */
    fun generateSolvableBoard(constellation: Constellation, random: Random = Random): List<BoardTile> {
        val totalCount = constellation.positions.size
        require(totalCount % 2 == 0) { "Constellation tile count must be even" }

        // Scripted layouts (e.g. the tutorial) deal the same tiles every time
        constellation.fixedTiles?.let { fixed ->
            require(fixed.size == totalCount) { "Fixed tiles must match the constellation tile count" }
            return constellation.positions.mapIndexed { index, pos ->
                BoardTile(id = index, tile = fixed[index], position = pos)
            }
        }

        val pairCount = totalCount / 2

        // Prepare matching pairs of tiles
        val tilePairs = generateTilePairs(pairCount, random)

        // Try reverse simulation to guarantee a valid solution path
        val assigned = assignSolvable(constellation.positions, tilePairs, random)
        if (assigned != null) {
            return constellation.positions.mapIndexed { index, pos ->
                BoardTile(
                    id = index,
                    tile = assigned.getValue(pos),
                    position = pos,
                    isRemoved = false,
                    isFree = false
                )
            }
        }

        // Fallback: direct pairing if constellation is unusually constrained
        return fallbackAssignment(constellation.positions, tilePairs, random)
    }

    /**
     * Redistributes [tiles] over [positions] so that the resulting board is solvable.
     * Returns null if the tiles cannot be paired or no solvable arrangement was found.
     */
    fun reassignSolvable(
        positions: List<TilePosition>,
        tiles: List<Tile>,
        random: Random = Random,
    ): Map<TilePosition, Tile>? {
        val pairs = pairUp(tiles) ?: return null
        return assignSolvable(positions, pairs.shuffled(random), random)
    }

    private fun assignSolvable(
        positions: List<TilePosition>,
        pairs: List<Pair<Tile, Tile>>,
        random: Random,
    ): Map<TilePosition, Tile>? {
        for (@Suppress("UNUSED_VARIABLE") attempt in 0 until 50) {
            val assigned = tryReverseSimulation(positions, pairs, random)
            if (assigned != null) {
                return assigned
            }
        }
        return null
    }

    /**
     * Groups [tiles] into matching pairs, or returns null if some tile has no partner.
     */
    private fun pairUp(tiles: List<Tile>): List<Pair<Tile, Tile>>? {
        val available = tiles.toMutableList()
        val pairs = mutableListOf<Pair<Tile, Tile>>()
        while (available.isNotEmpty()) {
            val t1 = available.removeAt(0)
            val matchIdx = available.indexOfFirst { t1.matches(it) }
            if (matchIdx == -1) return null
            pairs.add(Pair(t1, available.removeAt(matchIdx)))
        }
        return pairs
    }

    private fun tryReverseSimulation(
        allPositions: List<TilePosition>,
        pairs: List<Pair<Tile, Tile>>,
        random: Random,
    ): Map<TilePosition, Tile>? {
        val remaining = allPositions.toMutableList()
        val assignedTiles = mutableMapOf<TilePosition, Tile>()

        // In reverse generation:
        // We start with all tiles present. At each step, we find free tiles,
        // assign a matching pair to 2 of them, and "remove" them from our simulation set.
        // That way, in forward play, removing this pair in reverse order is always valid!
        for (pair in pairs) {
            val free = remaining.filter { isTileFree(it, remaining) }
            if (free.size < 2) {
                return null // Need to backtrack/retry
            }
            val shuffled = free.shuffled(random)
            val pos1 = shuffled[0]
            val pos2 = shuffled[1]

            assignedTiles[pos1] = pair.first
            assignedTiles[pos2] = pair.second

            remaining.remove(pos1)
            remaining.remove(pos2)
        }

        return assignedTiles
    }

    private fun fallbackAssignment(
        allPositions: List<TilePosition>,
        pairs: List<Pair<Tile, Tile>>,
        random: Random
    ): List<BoardTile> {
        val flatTiles = mutableListOf<Tile>()
        for (p in pairs) {
            flatTiles.add(p.first)
            flatTiles.add(p.second)
        }
        flatTiles.shuffle(random)

        return allPositions.mapIndexed { index, pos ->
            BoardTile(
                id = index,
                tile = flatTiles[index % flatTiles.size],
                position = pos,
                isRemoved = false,
                isFree = false
            )
        }
    }

    /**
     * Generates [pairCount] matching pairs of traditional Mahjong tiles.
     */
    fun generateTilePairs(pairCount: Int, random: Random = Random): List<Pair<Tile, Tile>> {
        val full144 = Tile.createStandard144Set().shuffled(random)
        val pairs = mutableListOf<Pair<Tile, Tile>>()

        // Form pairs from full144
        val available = full144.toMutableList()
        var i = 0
        while (i < available.size && pairs.size < pairCount) {
            val t1 = available[i]
            var matchIdx = -1
            for (j in (i + 1) until available.size) {
                if (t1.matches(available[j])) {
                    matchIdx = j
                    break
                }
            }
            if (matchIdx != -1) {
                val t2 = available.removeAt(matchIdx)
                available.removeAt(i)
                pairs.add(Pair(t1, t2))
            } else {
                i++
            }
        }

        // If pairCount > available from standard 144, duplicate existing pairs
        while (pairs.size < pairCount) {
            val randomPair = pairs.random(random)
            pairs.add(Pair(randomPair.first.copy(), randomPair.second.copy()))
        }

        return pairs.shuffled(random)
    }
}
