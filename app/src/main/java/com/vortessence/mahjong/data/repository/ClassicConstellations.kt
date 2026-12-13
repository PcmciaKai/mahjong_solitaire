package com.vortessence.mahjong.data.repository

import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.TilePosition

/**
 * Classic wide layouts preserved for tablets and manual selection in Constellation Select mode.
 */
internal object ClassicConstellations {

    private fun pos(x: Number, y: Number, z: Int) = TilePosition(x.toFloat(), y.toFloat(), z)

    val chapter1: List<Constellation> by lazy {
        listOf(
            createMiniTurtle(),
            createCross(),
            createDiamond(),
            createPyramid(),
            createHeart(),
            createCrab(),
            createButterfly(),
            createClassicTurtle(),
            createFortress(),
            createCastle(),
            createDragon(),
            createPagoda(),
        )
    }

    // 1. Mini Turtle (36 tiles) - Easy
    private fun createMiniTurtle(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 6x4 = 24 tiles
        for (gx in 0 until 6) {
            for (gy in 0 until 4) {
                list.add(pos(2 + gx * 2, 2 + gy * 2, 0))
            }
        }
        // Layer 1: 4x2 = 8 tiles
        for (gx in 0 until 4) {
            for (gy in 0 until 2) {
                list.add(pos(4 + gx * 2, 4 + gy * 2, 1))
            }
        }
        // Layer 2: 2 tiles
        list.add(pos(6, 5, 2))
        list.add(pos(8, 5, 2))
        // Layer 0 outer wings: 2 tiles
        list.add(pos(0, 5, 0))
        list.add(pos(14, 5, 0))

        return Constellation(
            id = "mini_turtle",
            name = "Mini Turtle",
            difficulty = Difficulty.EASY,
            description = "A friendly compact constellation with accessible paths, perfect for quick games.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 2. Cross (48 tiles) - Easy
    private fun createCross(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0 (36 tiles):
        // Central 4x4 block: 16 tiles
        for (x in listOf(8, 10, 12, 14)) {
            for (y in listOf(4, 6, 8, 10)) {
                list.add(pos(x, y, 0))
            }
        }
        // Left arm: 6 tiles
        for (x in listOf(2, 4, 6)) {
            for (y in listOf(6, 8)) {
                list.add(pos(x, y, 0))
            }
        }
        // Right arm: 6 tiles
        for (x in listOf(16, 18, 20)) {
            for (y in listOf(6, 8)) {
                list.add(pos(x, y, 0))
            }
        }
        // Top arm: 4 tiles
        for (x in listOf(10, 12)) {
            for (y in listOf(0, 2)) {
                list.add(pos(x, y, 0))
            }
        }
        // Bottom arm: 4 tiles
        for (x in listOf(10, 12)) {
            for (y in listOf(12, 14)) {
                list.add(pos(x, y, 0))
            }
        }

        // Layer 1 (12 tiles):
        // Center 2x2: 4 tiles
        for (x in listOf(10, 12)) {
            for (y in listOf(6, 8)) {
                list.add(pos(x, y, 1))
            }
        }
        // Arms layer 1: 8 tiles
        list.add(pos(6, 7, 1))
        list.add(pos(8, 7, 1))
        list.add(pos(14, 7, 1))
        list.add(pos(16, 7, 1))
        list.add(pos(11, 2, 1))
        list.add(pos(11, 4, 1))
        list.add(pos(11, 10, 1))
        list.add(pos(11, 12, 1))

        return Constellation(
            id = "cross",
            name = "Four Winds Cross",
            difficulty = Difficulty.EASY,
            description = "A symmetrical cross layout honoring the four cardinal winds.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 3. Diamond (58 tiles) - Easy
    private fun createDiamond(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 41 tiles
        val rows = listOf(
            0 to listOf(10),
            2 to listOf(8, 10, 12),
            4 to listOf(6, 8, 10, 12, 14),
            6 to listOf(4, 6, 8, 10, 12, 14, 16),
            8 to listOf(2, 4, 6, 8, 10, 12, 14, 16, 18),
            10 to listOf(4, 6, 8, 10, 12, 14, 16),
            12 to listOf(6, 8, 10, 12, 14),
            14 to listOf(8, 10, 12),
            16 to listOf(10),
        )
        for ((y, xs) in rows) {
            for (x in xs) {
                list.add(pos(x, y, 0))
            }
        }
        // Layer 1: 13 tiles
        val rowsL1 = listOf(
            4 to listOf(10),
            6 to listOf(8, 10, 12),
            8 to listOf(6, 8, 10, 12, 14),
            10 to listOf(8, 10, 12),
            12 to listOf(10),
        )
        for ((y, xs) in rowsL1) {
            for (x in xs) {
                list.add(pos(x, y, 1))
            }
        }
        // Layer 2: 4 tiles
        list.add(pos(9, 7, 2))
        list.add(pos(11, 7, 2))
        list.add(pos(9, 9, 2))
        list.add(pos(11, 9, 2))

        return Constellation(
            id = "diamond",
            name = "Imperial Diamond",
            difficulty = Difficulty.EASY,
            description = "An exquisite diamond formation with stepped elevations leading to a central summit.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 4. Pyramid (64 tiles) - Easy
    private fun createPyramid(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 6x6 = 36 tiles
        for (x in 2..12 step 2) {
            for (y in 2..12 step 2) {
                list.add(pos(x, y, 0))
            }
        }
        // Layer 1: 4x4 = 16 tiles
        for (x in 4..10 step 2) {
            for (y in 4..10 step 2) {
                list.add(pos(x, y, 1))
            }
        }
        // Layer 2: 2x2 = 4 tiles
        for (x in 6..8 step 2) {
            for (y in 6..8 step 2) {
                list.add(pos(x, y, 2))
            }
        }
        // Layer 2 side accents: 4 tiles
        list.add(pos(4, 7, 2))
        list.add(pos(10, 7, 2))
        list.add(pos(7, 4, 2))
        list.add(pos(7, 10, 2))

        // Layer 3: 4 tiles
        list.add(pos(6, 6, 3))
        list.add(pos(8, 6, 3))
        list.add(pos(6, 8, 3))
        list.add(pos(8, 8, 3))

        return Constellation(
            id = "pyramid",
            name = "Terraced Pyramid",
            difficulty = Difficulty.EASY,
            description = "A classical tiered pyramid with concentric stepped terraces.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 5. Heart (72 tiles) - Medium
    private fun createHeart(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 52 tiles
        val heartRowMap = listOf(
            0 to listOf(4, 6, 12, 14),
            2 to listOf(2, 4, 6, 8, 10, 12, 14, 16),
            4 to listOf(0, 2, 4, 6, 8, 10, 12, 14, 16, 18),
            6 to listOf(0, 2, 4, 6, 8, 10, 12, 14, 16, 18),
            8 to listOf(2, 4, 6, 8, 10, 12, 14, 16),
            10 to listOf(4, 6, 8, 10, 12, 14),
            12 to listOf(6, 8, 10, 12),
            14 to listOf(8, 10),
        )
        for ((y, xs) in heartRowMap) {
            for (x in xs) {
                list.add(pos(x, y, 0))
            }
        }
        // Layer 1: 16 tiles
        val heartL1 = listOf(
            3 to listOf(4, 6, 12, 14),
            5 to listOf(4, 6, 8, 10, 12, 14),
            7 to listOf(6, 8, 10, 12),
            9 to listOf(8, 10),
        )
        for ((y, xs) in heartL1) {
            for (x in xs) {
                list.add(pos(x, y, 1))
            }
        }
        // Layer 2: 4 tiles
        list.add(pos(8, 6, 2))
        list.add(pos(10, 6, 2))
        list.add(pos(8, 8, 2))
        list.add(pos(10, 8, 2))

        return Constellation(
            id = "heart",
            name = "Jade Heart",
            difficulty = Difficulty.MEDIUM,
            description = "A harmonious heart silhouette symbolizing longevity and fortune.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 6. Crab (84 tiles) - Medium
    private fun createCrab(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Body (central 6x4 = 24 tiles at layer 0)
        for (x in 6..16 step 2) {
            for (y in 4..10 step 2) {
                list.add(pos(x, y, 0))
            }
        }
        // Claws: left 8, right 8 = 16 tiles
        val leftClaw = listOf(
            pos(4, 2, 0), pos(2, 2, 0), pos(0, 2, 0), pos(2, 0, 0),
            pos(4, 0, 0), pos(0, 4, 0), pos(2, 4, 0), pos(4, 4, 0),
        )
        val rightClaw = listOf(
            pos(18, 2, 0), pos(20, 2, 0), pos(22, 2, 0), pos(20, 0, 0),
            pos(18, 0, 0), pos(22, 4, 0), pos(20, 4, 0), pos(18, 4, 0),
        )
        list.addAll(leftClaw)
        list.addAll(rightClaw)

        // Legs: 6 left, 6 right = 12 tiles
        for (y in listOf(6, 8, 10)) {
            list.add(pos(4, y, 0))
            list.add(pos(2, y, 0))
            list.add(pos(18, y, 0))
            list.add(pos(20, y, 0))
        }

        // Tail: 8 tiles
        for (x in listOf(8, 10, 12, 14)) {
            list.add(pos(x, 12, 0))
            list.add(pos(x, 14, 0))
        }
        // Total Layer 0: 24 + 16 + 12 + 8 = 60 tiles

        // Layer 1 (20 tiles)
        for (x in listOf(8, 10, 12, 14)) {
            for (y in listOf(5, 7, 9, 11)) {
                list.add(pos(x, y, 1))
            }
        }
        list.add(pos(2, 2, 1))
        list.add(pos(4, 2, 1))
        list.add(pos(18, 2, 1))
        list.add(pos(20, 2, 1))

        // Layer 2 (4 tiles)
        list.add(pos(10, 7, 2))
        list.add(pos(12, 7, 2))
        list.add(pos(10, 9, 2))
        list.add(pos(12, 9, 2))

        return Constellation(
            id = "crab",
            name = "Golden Crab",
            difficulty = Difficulty.MEDIUM,
            description = "A lively maritime constellation with prominent pincers and protective armor.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 7. Butterfly (94 tiles) - Medium
    private fun createButterfly(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 68 tiles
        // Body center line: 7 tiles
        for (y in 2..14 step 2) {
            list.add(pos(11, y, 0))
        }
        // Left upper wing: 16 tiles
        for (x in listOf(3, 5, 7, 9)) {
            for (y in listOf(2, 4, 6, 8)) {
                list.add(pos(x, y, 0))
            }
        }
        // Right upper wing: 16 tiles
        for (x in listOf(13, 15, 17, 19)) {
            for (y in listOf(2, 4, 6, 8)) {
                list.add(pos(x, y, 0))
            }
        }
        // Left lower wing: 9 tiles
        for (x in listOf(5, 7, 9)) {
            for (y in listOf(10, 12, 14)) {
                list.add(pos(x, y, 0))
            }
        }
        // Right lower wing: 9 tiles
        for (x in listOf(13, 15, 17)) {
            for (y in listOf(10, 12, 14)) {
                list.add(pos(x, y, 0))
            }
        }
        // Wing tips: 6 tiles
        list.add(pos(1, 4, 0))
        list.add(pos(1, 6, 0))
        list.add(pos(21, 4, 0))
        list.add(pos(21, 6, 0))
        list.add(pos(3, 12, 0))
        list.add(pos(19, 12, 0))
        // Antennae: 4 tiles
        list.add(pos(9, 0, 0))
        list.add(pos(13, 0, 0))
        list.add(pos(7, 0, 0))
        list.add(pos(15, 0, 0))
        // Tail: 1 tile
        list.add(pos(11, 16, 0))

        // Layer 1: 22 tiles
        for (y in listOf(4, 6, 8, 10, 12)) {
            list.add(pos(11, y, 1))
        }
        list.add(pos(11, 2, 1))
        // Wing patterns
        for (x in listOf(5, 7)) {
            for (y in listOf(4, 6)) {
                list.add(pos(x, y, 1))
            }
        }
        for (x in listOf(15, 17)) {
            for (y in listOf(4, 6)) {
                list.add(pos(x, y, 1))
            }
        }
        list.add(pos(7, 10, 1))
        list.add(pos(7, 12, 1))
        list.add(pos(5, 12, 1))
        list.add(pos(15, 10, 1))
        list.add(pos(15, 12, 1))
        list.add(pos(17, 12, 1))
        list.add(pos(9, 6, 1))
        list.add(pos(13, 6, 1))

        // Layer 2: 4 tiles
        list.add(pos(6, 5, 2))
        list.add(pos(16, 5, 2))
        list.add(pos(11, 6, 2))
        list.add(pos(11, 8, 2))

        return Constellation(
            id = "butterfly",
            name = "Emerald Butterfly",
            difficulty = Difficulty.MEDIUM,
            description = "Graceful mirrored wings layered with intricate patterns and delicate edges.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 8. Classic Turtle (144 tiles) - Standard Shanghai Layout
    private fun createClassicTurtle(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 86 tiles
        // Row 0 (12)
        for (x in 6..28 step 2) list.add(pos(x, 0, 0))
        // Row 1 (8)
        for (x in 10..24 step 2) list.add(pos(x, 2, 0))
        // Row 2 (10)
        for (x in 8..26 step 2) list.add(pos(x, 4, 0))
        // Row 3 (12)
        for (x in 6..28 step 2) list.add(pos(x, 6, 0))
        // Row 4 (12)
        for (x in 6..28 step 2) list.add(pos(x, 8, 0))
        // Row 5 (10)
        for (x in 8..26 step 2) list.add(pos(x, 10, 0))
        // Row 6 (8)
        for (x in 10..24 step 2) list.add(pos(x, 12, 0))
        // Row 7 (12)
        for (x in 6..28 step 2) list.add(pos(x, 14, 0))
        // Outer wings (4 tiles)
        list.add(pos(2, 7, 0))
        list.add(pos(4, 7, 0))
        list.add(pos(30, 7, 0))
        list.add(pos(32, 7, 0))
        list.remove(pos(6, 0, 0))
        list.remove(pos(28, 0, 0))

        // Layer 1: 36 tiles (6x6 centered at x=12..22, y=3..13)
        for (gx in 0 until 6) {
            for (gy in 0 until 6) {
                list.add(pos(12 + gx * 2, 3 + gy * 2, 1))
            }
        }

        // Layer 2: 16 tiles (4x4 centered at x=14..20, y=5..11)
        for (gx in 0 until 4) {
            for (gy in 0 until 4) {
                list.add(pos(14 + gx * 2, 5 + gy * 2, 2))
            }
        }

        // Layer 3: 4 tiles (2x2 centered at x=16..18, y=7..9)
        for (gx in 0 until 2) {
            for (gy in 0 until 2) {
                list.add(pos(16 + gx * 2, 7 + gy * 2, 3))
            }
        }

        // Layer 4: 2 apex tiles
        list.add(pos(17, 8, 4))
        list.add(pos(0, 7, 0)) // Far outer wing

        return Constellation(
            id = "classic_turtle",
            name = "Classic Turtle",
            difficulty = Difficulty.MEDIUM,
            description = "The timeless 144-tile Shanghai Turtle formation revered by Mahjong players worldwide.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 9. Fortress (108 tiles) - Hard
    private fun createFortress(): Constellation {
        val list = mutableListOf<TilePosition>()
        // 4 Bastions: each has 3x3 at layer 0 (9) + 2x2 at layer 1 (4) + 1 at layer 2 (1) = 14 tiles
        val bastionOrigins = listOf(
            2 to 2,
            18 to 2,
            2 to 14,
            18 to 14,
        )
        for ((bx, by) in bastionOrigins) {
            for (dx in 0..2) {
                for (dy in 0..2) {
                    list.add(pos(bx + dx * 2, by + dy * 2, 0))
                }
            }
            for (dx in 0..1) {
                for (dy in 0..1) {
                    list.add(pos(bx + 1 + dx * 2, by + 1 + dy * 2, 1))
                }
            }
            list.add(pos(bx + 2, by + 2, 2))
        }

        // Connecting walls (North, South, East, West) at layer 0: 16 tiles
        for (x in listOf(8, 10, 12, 14, 16)) {
            list.add(pos(x, 4, 0))
            list.add(pos(x, 16, 0))
        }
        for (y in listOf(8, 10, 12)) {
            list.add(pos(4, y, 0))
            list.add(pos(20, y, 0))
        }
        // Additional wall thickness: 4 tiles
        list.add(pos(6, 8, 0))
        list.add(pos(18, 8, 0))
        list.add(pos(6, 12, 0))
        list.add(pos(18, 12, 0))

        // Central Keep:
        // Layer 0: 4x4 = 16 tiles
        for (x in listOf(9, 11, 13, 15)) {
            for (y in listOf(7, 9, 11, 13)) {
                list.add(pos(x, y, 0))
            }
        }
        // Layer 1: 3x3 = 9 tiles + 1 = 10 tiles
        for (x in listOf(10, 12, 14)) {
            for (y in listOf(8, 10, 12)) {
                list.add(pos(x, y, 1))
            }
        }
        list.add(pos(12, 4, 1))
        // Layer 2: 2x2 = 4 tiles
        list.add(pos(11, 9, 2))
        list.add(pos(13, 9, 2))
        list.add(pos(11, 11, 2))
        list.add(pos(13, 11, 2))
        // Layer 3: 2 tiles
        list.add(pos(12, 9, 3))
        list.add(pos(12, 11, 3))

        return Constellation(
            id = "fortress",
            name = "Iron Fortress",
            difficulty = Difficulty.HARD,
            description = "Heavily fortified ramparts with four corner bastions and a heavily guarded keep.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 10. Castle (128 tiles) - Hard
    private fun createCastle(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Base: 10x8 = 80 tiles
        for (x in 2..20 step 2) {
            for (y in 2..16 step 2) {
                list.add(pos(x, y, 0))
            }
        }
        // 4 corner towers (Layer 1: 4 tiles each = 16 tiles)
        val towers = listOf(
            listOf(pos(2, 2, 1), pos(4, 2, 1), pos(2, 4, 1), pos(4, 4, 1)),
            listOf(pos(18, 2, 1), pos(20, 2, 1), pos(18, 4, 1), pos(20, 4, 1)),
            listOf(pos(2, 14, 1), pos(4, 14, 1), pos(2, 16, 1), pos(4, 16, 1)),
            listOf(pos(18, 14, 1), pos(20, 14, 1), pos(18, 16, 1), pos(20, 16, 1)),
        )
        for (t in towers) list.addAll(t)

        // Central Great Hall (Layer 1: 4x4 = 16 tiles)
        for (x in listOf(8, 10, 12, 14)) {
            for (y in listOf(6, 8, 10, 12)) {
                list.add(pos(x, y, 1))
            }
        }

        // Inner Keep (Layer 2: 3x3 = 9 + 2 = 11 tiles)
        for (x in listOf(9, 11, 13)) {
            for (y in listOf(7, 9, 11)) {
                list.add(pos(x, y, 2))
            }
        }
        list.add(pos(3, 3, 2))
        list.add(pos(19, 3, 2))

        // Battlements High Crown (Layer 3: 4 tiles)
        list.add(pos(10, 8, 3))
        list.add(pos(12, 8, 3))
        list.add(pos(10, 10, 3))
        list.add(pos(12, 10, 3))

        // Keep finial (Layer 4: 1 tile)
        list.add(pos(11, 9, 4))

        return Constellation(
            id = "castle",
            name = "Dragon Castle",
            difficulty = Difficulty.HARD,
            description = "Grand fortress battlements, high watchtowers, and multi-tier defensive redoubts.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 11. Dragon (144 tiles) - Hard
    private fun createDragon(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Head at right: 24 tiles
        for (x in listOf(24, 26, 28)) {
            for (y in listOf(2, 4, 6)) {
                list.add(pos(x, y, 0))
            }
        }
        for (x in listOf(24, 26, 28)) {
            for (y in listOf(2, 4, 6)) {
                list.add(pos(x, y, 1))
            }
        }
        list.add(pos(25, 3, 2))
        list.add(pos(27, 3, 2))
        list.add(pos(25, 5, 2))
        list.add(pos(27, 5, 2))
        list.add(pos(25, 4, 3))
        list.add(pos(27, 4, 3))
        // Whiskers: 2 tiles
        list.add(pos(30, 3, 0))
        list.add(pos(30, 5, 0))

        // Serpentine Body: 18 undulating columns (x to top y), each 2 base tiles + ridge + spine = 72 tiles
        val upperBody = listOf(
            22 to 6, 20 to 7, 18 to 8, 16 to 8, 14 to 8,
            12 to 7, 10 to 6, 8 to 5, 6 to 5, 4 to 6,
        )
        val lowerBody = listOf(
            4 to 12, 6 to 13, 8 to 14, 10 to 14,
            12 to 14, 14 to 14, 16 to 14, 18 to 13,
        )
        for ((x, y) in upperBody + lowerBody) {
            list.add(pos(x, y, 0))
            list.add(pos(x, y + 2, 0))
            list.add(pos(x, y + 1, 1))
            list.add(pos(x, y + 1, 2))
        }
        // Dorsal plates along the upper body: 4 tiles
        for ((x, y) in upperBody.filter { it.first in listOf(6, 10, 14, 18) }) {
            list.add(pos(x, y + 1, 3))
        }

        // Coil joining upper and lower body: 9 tiles
        for (x in listOf(0, 2)) {
            for (y in listOf(8, 10, 12)) {
                list.add(pos(x, y, 0))
            }
        }
        list.add(pos(1, 9, 1))
        list.add(pos(1, 11, 1))
        list.add(pos(1, 10, 2))

        // Claws (4 claws x 6 tiles each = 24 tiles):
        val clawBases = listOf(
            4 to 0,
            14 to 2,
            6 to 19,
            14 to 19,
        )
        for ((cx, cy) in clawBases) {
            list.add(pos(cx, cy, 0))
            list.add(pos(cx + 2, cy, 0))
            list.add(pos(cx, cy + 2, 0))
            list.add(pos(cx + 2, cy + 2, 0))
            list.add(pos(cx + 1, cy + 1, 1))
            list.add(pos(cx + 1, cy + 1, 2))
        }

        // Tail: 9 tiles
        list.add(pos(20, 13, 0))
        list.add(pos(20, 15, 0))
        list.add(pos(22, 12, 0))
        list.add(pos(22, 14, 0))
        list.add(pos(24, 12, 0))
        list.add(pos(26, 13, 0))
        list.add(pos(20, 14, 1))
        list.add(pos(22, 13, 1))
        list.add(pos(20, 14, 2))

        return Constellation(
            id = "dragon",
            name = "Celestial Dragon",
            difficulty = Difficulty.HARD,
            description = "A magnificent coiled dragon spanning the heavens with layered spinal ridges.",
            positions = list,
            isPortraitOptimized = false,
        )
    }

    // 12. Pagoda (144 tiles) - Expert
    private fun createPagoda(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Tier 0 (Base Foundation): 12x4 = 48 tiles
        for (x in 2..24 step 2) {
            for (y in 6..12 step 2) {
                list.add(pos(x, y, 0))
            }
        }
        // Tier 1 (First Eaves): 10x3 = 30 tiles
        for (x in 4..22 step 2) {
            for (y in 7..11 step 2) {
                list.add(pos(x, y, 1))
            }
        }
        // Tier 2 (Second Eaves): 8x3 = 24 tiles
        for (x in 6..20 step 2) {
            for (y in 7..11 step 2) {
                list.add(pos(x, y, 2))
            }
        }
        // Tier 3 (Third Eaves): 6x2 = 12 tiles
        for (x in 8..18 step 2) {
            for (y in 8..10 step 2) {
                list.add(pos(x, y, 3))
            }
        }
        // Tier 4 (Spire Roof): 4x2 = 8 tiles
        for (x in 10..16 step 2) {
            for (y in 8..10 step 2) {
                list.add(pos(x, y, 4))
            }
        }
        // Tier 5 (Spire Finial): 4 tiles
        list.add(pos(12, 8, 5))
        list.add(pos(14, 8, 5))
        list.add(pos(12, 10, 5))
        list.add(pos(14, 10, 5))

        // Side prayer bells / pedestals: 18 tiles
        for (y in listOf(6, 8, 10)) {
            list.add(pos(0, y, 0))
            list.add(pos(-2, y, 0))
            list.add(pos(-1, y, 1))

            list.add(pos(26, y, 0))
            list.add(pos(28, y, 0))
            list.add(pos(27, y, 1))
        }

        return Constellation(
            id = "pagoda",
            name = "Nine Dragon Pagoda",
            difficulty = Difficulty.EXPERT,
            description = "An intricate five-tiered temple spire offering a supreme architectural challenge.",
            positions = list,
            isPortraitOptimized = false,
        )
    }
}
