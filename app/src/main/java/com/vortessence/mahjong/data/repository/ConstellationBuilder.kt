package com.vortessence.mahjong.data.repository

import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.Tile
import com.vortessence.mahjong.data.model.TilePosition
import com.vortessence.mahjong.engine.BoardSolvabilityGenerator
import kotlin.math.abs

/**
 * Builder DSL for authoring [Constellation] tile layouts cleanly.
 *
 * The board coordinate system uses half-tile units: every tile occupies a `2 x 2` footprint from
 * `(x, y)` to `(x + 2, y + 2)`. Adjacent tiles on the same layer are therefore spaced 2 units
 * apart, and odd offsets represent exact half-tile shifts.
 */
internal class ConstellationBuilder {
    private val positions = mutableListOf<TilePosition>()
    private val seen = HashSet<TilePosition>()

    private fun normalizedCoord(value: Float): Float = value + 0f

    fun tile(x: Number, y: Number, z: Int) {
        require(z >= 0) { "Layer z must be non-negative, was $z" }
        val pos = TilePosition(normalizedCoord(x.toFloat()), normalizedCoord(y.toFloat()), z)
        require(seen.add(pos)) { "Duplicate tile position at $pos" }
        positions.add(pos)
    }

    fun row(y: Number, z: Int, vararg xs: Number) {
        for (x in xs) tile(x, y, z)
    }

    fun row(y: Number, z: Int, xs: Iterable<Number>) {
        for (x in xs) tile(x, y, z)
    }

    fun col(x: Number, z: Int, vararg ys: Number) {
        for (y in ys) tile(x, y, z)
    }

    fun col(x: Number, z: Int, ys: Iterable<Number>) {
        for (y in ys) tile(x, y, z)
    }

    fun rect(xs: Iterable<Number>, ys: Iterable<Number>, z: Int) {
        for (y in ys) {
            for (x in xs) {
                tile(x, y, z)
            }
        }
    }

    /**
     * Parses a half-tile-unit ASCII grid for layer [z].
     *
     * Each character column represents 1 X-unit and each line represents 1 Y-unit.
     * - `#` places a tile's top-left corner at `(originX + col, originY + row, z)`.
     * - `.` and `' '` are empty cells.
     *
     * Common indentation and the single blank line right after/before triple quotes are stripped by
     * [String.trimIndent], so use `.` to preserve empty leading columns when column 0 has no `#`.
     * Any other character fails fast.
     */
    fun layer(z: Int, map: String, originX: Int = 0, originY: Int = 0) {
        require(z >= 0) { "Layer z must be non-negative, was $z" }
        val normalized = map.replace("\r\n", "\n").trimIndent()
        if (normalized.isEmpty()) return

        val lines = normalized.split('\n')
        for (rowIdx in lines.indices) {
            val line = lines[rowIdx]
            val y = originY + rowIdx
            for (colIdx in line.indices) {
                when (val ch = line[colIdx]) {
                    '#' -> tile(originX + colIdx, y, z)
                    '.', ' ' -> Unit
                    else -> throw IllegalArgumentException(
                        "Unexpected character '$ch' in layer $z at row $rowIdx, col $colIdx",
                    )
                }
            }
        }
    }

    /**
     * Mirrors all tiles added so far across the vertical line `x = [axisX]`.
     *
     * Because a tile spans `[x, x + 2]`, mirroring its center `x + 1` yields `2 * axisX - x - 2`.
     * Tiles already centered on [axisX] (or whose mirrored position is already present) are skipped.
     */
    fun mirrorX(axisX: Float) {
        val snapshot = positions.toList()
        for (p in snapshot) {
            val mirroredX = normalizedCoord(2f * axisX - p.x - 2f)
            if (abs(mirroredX - p.x) < 1e-4f) continue
            val mirrored = TilePosition(mirroredX, p.y, p.z)
            if (seen.add(mirrored)) {
                positions.add(mirrored)
            }
        }
    }

    /**
     * Mirrors all tiles added so far across the horizontal line `y = [axisY]`.
     *
     * Because a tile spans `[y, y + 2]`, mirroring its center `y + 1` yields `2 * axisY - y - 2`.
     * Tiles already centered on [axisY] (or whose mirrored position is already present) are skipped.
     */
    fun mirrorY(axisY: Float) {
        val snapshot = positions.toList()
        for (p in snapshot) {
            val mirroredY = normalizedCoord(2f * axisY - p.y - 2f)
            if (abs(mirroredY - p.y) < 1e-4f) continue
            val mirrored = TilePosition(p.x, mirroredY, p.z)
            if (seen.add(mirrored)) {
                positions.add(mirrored)
            }
        }
    }

    fun build(): List<TilePosition> {
        for (i in positions.indices) {
            val a = positions[i]
            for (j in (i + 1) until positions.size) {
                val b = positions[j]
                if (a.z == b.z) {
                    require(!BoardSolvabilityGenerator.isOverlap2D(a.x, a.y, b.x, b.y)) {
                        "Overlapping tiles on layer ${a.z}: $a and $b"
                    }
                }
            }
        }
        return positions.toList()
    }
}

internal fun constellation(
    id: String,
    name: String,
    difficulty: Difficulty,
    description: String,
    isPortraitOptimized: Boolean = true,
    fixedTiles: List<Tile>? = null,
    block: ConstellationBuilder.() -> Unit,
): Constellation {
    val positions = ConstellationBuilder().apply(block).build()
    return Constellation(
        id = id,
        name = name,
        difficulty = difficulty,
        description = description,
        positions = positions,
        isPortraitOptimized = isPortraitOptimized,
        fixedTiles = fixedTiles,
    )
}
