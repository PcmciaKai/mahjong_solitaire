package com.vortessence.mahjong.data.repository

import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.TilePosition

/**
 * Vertical, phone-optimized constellations designed specifically for smartphones.
 * These use the vertical screen space efficiently and prevent excessive zooming out.
 */
internal object PortraitConstellations {

    private fun pos(x: Number, y: Number, z: Int) = TilePosition(x.toFloat(), y.toFloat(), z)

    val chapter1: List<Constellation> by lazy {
        listOf(
            createJadePillar(),
            createBambooSpire(),
            createDragonSaber(),
            createCelestialLantern(),
            createToriiArch(),
            createCeladonHourglass(),
            createCascadingFalls(),
            createPhoenixTower(),
            createImperialMonolith(),
            createRuyiScepter(),
            createPillarOfHeaven(),
            createGrandPagodaSpire(),
        )
    }

    // Level 1: Jade Pillar (36 tiles) - Easy
    private fun createJadePillar(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 26 tiles
        val rowsL0 = listOf(
            0 to listOf(4, 6),
            2 to listOf(2, 4, 6, 8),
            4 to listOf(4, 6),
            6 to listOf(2, 4, 6, 8),
            8 to listOf(4, 6),
            10 to listOf(2, 4, 6, 8),
            12 to listOf(4, 6),
            14 to listOf(2, 4, 6, 8),
            16 to listOf(4, 6),
        )
        for ((y, xs) in rowsL0) {
            for (x in xs) list.add(pos(x, y, 0))
        }

        // Layer 1: 8 tiles (Shaft center ridge)
        for (y in listOf(4, 6, 8, 10)) {
            list.add(pos(4, y, 1))
            list.add(pos(6, y, 1))
        }

        // Layer 2: 2 tiles (Gem crown)
        list.add(pos(5, 6, 2))
        list.add(pos(5, 8, 2))

        return Constellation(
            id = "jade_pillar",
            name = "Jade Pillar",
            difficulty = Difficulty.EASY,
            description = "A slender sacred jade obelisk with a tiered capital and glowing gem crest.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 2: Bamboo Spire (48 tiles) - Easy
    private fun createBambooSpire(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 36 tiles
        val rowsL0 = listOf(
            0 to listOf(2, 4, 6),
            2 to listOf(2, 4, 6),
            4 to listOf(0, 2, 4, 6, 8),
            6 to listOf(2, 4, 6),
            8 to listOf(0, 2, 4, 6, 8),
            10 to listOf(2, 4, 6),
            12 to listOf(0, 2, 4, 6, 8),
            14 to listOf(2, 4, 6),
            16 to listOf(0, 2, 4, 6, 8),
            18 to listOf(4),
        )
        for ((y, xs) in rowsL0) {
            for (x in xs) list.add(pos(x, y, 0))
        }

        // Layer 1: 10 tiles (Node ridges)
        for (y in listOf(4, 8, 12)) {
            list.add(pos(2, y, 1))
            list.add(pos(4, y, 1))
            list.add(pos(6, y, 1))
        }
        list.add(pos(4, 6, 1))

        // Layer 2: 2 tiles (Heart node)
        list.add(pos(4, 6, 2))
        list.add(pos(4, 8, 2))

        return Constellation(
            id = "bamboo_spire",
            name = "Bamboo Spire",
            difficulty = Difficulty.EASY,
            description = "A soaring vertical bamboo stalk with stepped nodes and angled side shoots.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 3: Dragon Saber (56 tiles) - Easy
    private fun createDragonSaber(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 42 tiles
        val rowsL0 = listOf(
            0 to listOf(4),
            2 to listOf(2, 4, 6),
            4 to listOf(2, 4, 6),
            6 to listOf(0, 2, 4, 6, 8),
            8 to listOf(2, 4, 6),
            10 to listOf(0, 2, 4, 6, 8),
            12 to listOf(2, 4, 6),
            14 to listOf(0, 2, 4, 6, 8),
            16 to listOf(0, 2, 4, 6, 8),
            18 to listOf(2, 4, 6),
            20 to listOf(0, 2, 4, 6, 8),
            22 to listOf(4),
        )
        for ((y, xs) in rowsL0) {
            for (x in xs) list.add(pos(x, y, 0))
        }

        // Layer 1: 12 tiles (Fuller spine, crossguard & pommel)
        for (y in listOf(4, 6, 8, 10, 12)) {
            list.add(pos(4, y, 1))
        }
        list.add(pos(2, 14, 1))
        list.add(pos(4, 14, 1))
        list.add(pos(6, 14, 1))
        list.add(pos(4, 16, 1))
        list.add(pos(4, 18, 1))
        list.add(pos(2, 20, 1))
        list.add(pos(6, 20, 1))

        // Layer 2: 2 tiles (Guard dragon eye & spine jewel)
        list.add(pos(4, 14, 2))
        list.add(pos(4, 8, 2))

        return Constellation(
            id = "dragon_saber",
            name = "Dragon Saber",
            difficulty = Difficulty.EASY,
            description = "A double-edged ceremonial blade featuring an ornamental guard, grip, and pommel.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 4: Celestial Lantern (64 tiles) - Easy
    private fun createCelestialLantern(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 48 tiles
        val rowsL0 = listOf(
            0 to listOf(4, 6),
            2 to listOf(4, 6),
            4 to listOf(2, 4, 6, 8),
            6 to listOf(0, 2, 4, 6, 8, 10),
            8 to listOf(0, 2, 4, 6, 8, 10),
            10 to listOf(0, 2, 4, 6, 8, 10),
            12 to listOf(0, 2, 4, 6, 8, 10),
            14 to listOf(2, 4, 6, 8),
            16 to listOf(4, 6),
            18 to listOf(2, 4, 6, 8),
            20 to listOf(0, 2, 4, 6, 8, 10),
        )
        for ((y, xs) in rowsL0) {
            for (x in xs) list.add(pos(x, y, 0))
        }

        // Layer 1: 12 tiles (Luminous core window)
        for (y in listOf(8, 10, 12)) {
            for (x in listOf(2, 4, 6, 8)) {
                list.add(pos(x, y, 1))
            }
        }

        // Layer 2: 4 tiles (Central medallion)
        list.add(pos(4, 9, 2))
        list.add(pos(6, 9, 2))
        list.add(pos(4, 11, 2))
        list.add(pos(6, 11, 2))

        return Constellation(
            id = "celestial_lantern",
            name = "Celestial Lantern",
            difficulty = Difficulty.EASY,
            description = "A traditional hanging lantern with suspension cord, luminous chamber, and flowing tassel.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 5: Torii Arch (72 tiles) - Medium
    private fun createToriiArch(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 54 tiles
        // Kasagi (y=0)
        for (x in listOf(0, 2, 4, 6, 8, 10)) list.add(pos(x, 0, 0))
        // Shimaki (y=2)
        for (x in listOf(2, 4, 6, 8)) list.add(pos(x, 2, 0))
        // Nuki (y=4)
        for (x in listOf(0, 2, 4, 6, 8, 10)) list.add(pos(x, 4, 0))
        // Center plaque (y=6, 8)
        list.add(pos(4, 6, 0))
        list.add(pos(6, 6, 0))
        list.add(pos(4, 8, 0))
        list.add(pos(6, 8, 0))
        // Twin pillars (y=6..16)
        for (y in listOf(6, 8, 10, 12, 14, 16)) {
            list.add(pos(0, y, 0))
            list.add(pos(2, y, 0))
            list.add(pos(8, y, 0))
            list.add(pos(10, y, 0))
        }
        // Pillar plinths (y=18)
        list.add(pos(0, 18, 0))
        list.add(pos(2, 18, 0))
        list.add(pos(8, 18, 0))
        list.add(pos(10, 18, 0))
        // Courtyard foundation (y=20)
        for (x in listOf(0, 2, 4, 6, 8, 10)) list.add(pos(x, 20, 0))

        // Layer 1: 14 tiles (Upper beam crest, pillar ridges & tablet)
        for (x in listOf(2, 4, 6, 8)) list.add(pos(x, 0, 1))
        for (y in listOf(8, 10, 12, 14)) {
            list.add(pos(1, y, 1))
            list.add(pos(9, y, 1))
        }
        list.add(pos(4, 6, 1))
        list.add(pos(6, 6, 1))

        // Layer 2: 4 tiles (Roof crown & shrine mirror)
        list.add(pos(4, 0, 2))
        list.add(pos(6, 0, 2))
        list.add(pos(4, 6, 2))
        list.add(pos(6, 6, 2))

        return Constellation(
            id = "torii_arch",
            name = "Torii Arch",
            difficulty = Difficulty.MEDIUM,
            description = "A grand ceremonial gateway flanked by towering pillars and a sacred crossbeam.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 6: Celadon Hourglass (80 tiles) - Medium
    private fun createCeladonHourglass(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 56 tiles
        val rowsL0 = listOf(
            0 to listOf(0, 2, 4, 6, 8, 10),
            2 to listOf(2, 4, 6, 8),
            4 to listOf(0, 2, 4, 6, 8, 10),
            6 to listOf(0, 2, 4, 6, 8, 10),
            8 to listOf(2, 4, 6, 8),
            10 to listOf(4, 6),
            12 to listOf(4, 6),
            14 to listOf(2, 4, 6, 8),
            16 to listOf(0, 2, 4, 6, 8, 10),
            18 to listOf(0, 2, 4, 6, 8, 10),
            20 to listOf(2, 4, 6, 8),
            22 to listOf(0, 2, 4, 6, 8, 10),
        )
        for ((y, xs) in rowsL0) {
            for (x in xs) list.add(pos(x, y, 0))
        }

        // Layer 1: 20 tiles (Upper bulb, waist collar, lower bulb)
        for (y in listOf(4, 6)) {
            for (x in listOf(2, 4, 6, 8)) list.add(pos(x, y, 1))
        }
        for (y in listOf(10, 12)) {
            for (x in listOf(4, 6)) list.add(pos(x, y, 1))
        }
        for (y in listOf(16, 18)) {
            for (x in listOf(2, 4, 6, 8)) list.add(pos(x, y, 1))
        }

        // Layer 2: 4 tiles (Chamber emblems)
        list.add(pos(4, 5, 2))
        list.add(pos(6, 5, 2))
        list.add(pos(4, 17, 2))
        list.add(pos(6, 17, 2))

        return Constellation(
            id = "celadon_hourglass",
            name = "Celadon Hourglass",
            difficulty = Difficulty.MEDIUM,
            description = "A harmonious vessel form with flared rim, slender waist, and twin tiered chambers.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 7: Cascading Falls (96 tiles) - Medium
    private fun createCascadingFalls(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 72 tiles (6 columns x 12 rows)
        for (y in (0..22) step 2) {
            for (x in listOf(0, 2, 4, 6, 8, 10)) {
                list.add(pos(x, y, 0))
            }
        }

        // Layer 1: 20 tiles (Left & right stepped canyon terraces)
        for (y in listOf(2, 4, 8, 10)) {
            list.add(pos(0, y, 1))
            list.add(pos(2, y, 1))
        }
        list.add(pos(0, 14, 1))
        list.add(pos(0, 16, 1))

        for (y in listOf(4, 6, 10, 12)) {
            list.add(pos(8, y, 1))
            list.add(pos(10, y, 1))
        }
        list.add(pos(10, 16, 1))
        list.add(pos(10, 18, 1))

        // Layer 2: 4 tiles (High canyon promontories)
        list.add(pos(1, 3, 2))
        list.add(pos(1, 9, 2))
        list.add(pos(9, 5, 2))
        list.add(pos(9, 11, 2))

        return Constellation(
            id = "cascading_falls",
            name = "Cascading Falls",
            difficulty = Difficulty.MEDIUM,
            description = "A deep mountain chasm with flanking stepped cliffs framing a central waterfall.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 8: Phoenix Tower (108 tiles) - Medium
    private fun createPhoenixTower(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 76 tiles
        for (x in listOf(2, 4, 6, 8, 10)) {
            list.add(pos(x, 0, 0))
            list.add(pos(x, 2, 0))
        }
        for (y in (4..20) step 2) {
            for (x in listOf(0, 2, 4, 6, 8, 10, 12)) {
                list.add(pos(x, y, 0))
            }
        }
        for (x in listOf(4, 6, 8)) {
            list.add(pos(x, 22, 0))
        }

        // Layer 1: 24 tiles (Center keep & outer wing bastions)
        for (y in (4..14) step 2) {
            for (x in listOf(4, 6, 8)) {
                list.add(pos(x, y, 1))
            }
        }
        for (y in listOf(8, 10, 12)) {
            list.add(pos(0, y, 1))
            list.add(pos(12, y, 1))
        }

        // Layer 2: 8 tiles (High spire sanctum & wing turrets)
        for (y in listOf(6, 8, 10, 12)) {
            list.add(pos(6, y, 2))
        }
        list.add(pos(0, 10, 2))
        list.add(pos(12, 10, 2))
        list.add(pos(4, 8, 2))
        list.add(pos(8, 8, 2))

        return Constellation(
            id = "phoenix_tower",
            name = "Phoenix Tower",
            difficulty = Difficulty.MEDIUM,
            description = "A soaring citadel flanked by vertical wing buttresses and a fortified keep.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 9: Imperial Monolith (120 tiles) - Hard
    private fun createImperialMonolith(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 72 tiles (6 columns x 12 rows)
        for (y in (0..22) step 2) {
            for (x in listOf(0, 2, 4, 6, 8, 10)) {
                list.add(pos(x, y, 0))
            }
        }

        // Layer 1: 36 tiles (Inner 4 columns across 9 rows)
        for (y in (2..18) step 2) {
            for (x in listOf(2, 4, 6, 8)) {
                list.add(pos(x, y, 1))
            }
        }

        // Layer 2: 10 tiles (Stele central spine & terminal caps)
        for (y in listOf(6, 8, 10, 12)) {
            list.add(pos(4, y, 2))
            list.add(pos(6, y, 2))
        }
        list.add(pos(4, 4, 2))
        list.add(pos(6, 14, 2))

        // Layer 3: 2 tiles (Summit crown)
        list.add(pos(5, 7, 3))
        list.add(pos(5, 9, 3))

        return Constellation(
            id = "imperial_monolith",
            name = "Imperial Monolith",
            difficulty = Difficulty.HARD,
            description = "A monumental stone stele enclosed within concentric tiered defensive terraces.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 10: Ruyi Scepter (132 tiles) - Hard
    private fun createRuyiScepter(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 84 tiles (7 columns x 12 rows)
        for (y in (0..22) step 2) {
            for (x in listOf(0, 2, 4, 6, 8, 10, 12)) {
                list.add(pos(x, y, 0))
            }
        }

        // Layer 1: 36 tiles (Cloud head, handle curve & finial)
        for (y in listOf(0, 2, 4)) {
            for (x in listOf(2, 4, 6, 8, 10)) list.add(pos(x, y, 1))
        }
        for (y in listOf(6, 8)) {
            for (x in listOf(4, 6, 8)) list.add(pos(x, y, 1))
        }
        for (y in listOf(10, 12)) {
            for (x in listOf(2, 4, 6)) list.add(pos(x, y, 1))
        }
        for (y in listOf(14, 16)) {
            for (x in listOf(4, 6, 8)) list.add(pos(x, y, 1))
        }
        for (x in listOf(4, 6, 8)) list.add(pos(x, 18, 1))

        // Layer 2: 10 tiles (Cloud boss & spine ridge)
        for (y in listOf(2, 4)) {
            for (x in listOf(4, 6, 8)) list.add(pos(x, y, 2))
        }
        for (y in listOf(8, 10, 12, 14)) {
            list.add(pos(5, y, 2))
        }

        // Layer 3: 2 tiles (Dragon pearl gems)
        list.add(pos(6, 3, 3))
        list.add(pos(5, 9, 3))

        return Constellation(
            id = "ruyi_scepter",
            name = "Ruyi Scepter",
            difficulty = Difficulty.HARD,
            description = "An auspicious curved jade scepter carved with cloud crests and dragon pearls.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 11: Pillar of Heaven (140 tiles) - Hard
    private fun createPillarOfHeaven(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 84 tiles (7 columns x 12 rows)
        for (y in (0..22) step 2) {
            for (x in listOf(0, 2, 4, 6, 8, 10, 12)) {
                list.add(pos(x, y, 0))
            }
        }

        // Layer 1: 42 tiles (Inner 5 columns x 8 rows + side cloud wings)
        for (y in (2..16) step 2) {
            for (x in listOf(2, 4, 6, 8, 10)) {
                list.add(pos(x, y, 1))
            }
        }
        list.add(pos(0, 8, 1))
        list.add(pos(12, 8, 1))

        // Layer 2: 12 tiles (Central sanctum)
        for (y in listOf(6, 8, 10, 12)) {
            for (x in listOf(4, 6, 8)) {
                list.add(pos(x, y, 2))
            }
        }

        // Layer 3: 2 tiles (Apex celestial crown)
        list.add(pos(6, 8, 3))
        list.add(pos(6, 10, 3))

        return Constellation(
            id = "pillar_of_heaven",
            name = "Pillar of Heaven",
            difficulty = Difficulty.HARD,
            description = "A titanic column anchoring earth and heavens with multi-tiered cloud ramparts.",
            positions = list,
            isPortraitOptimized = true,
        )
    }

    // Level 12: Grand Pagoda Spire (144 tiles) - Expert
    private fun createGrandPagodaSpire(): Constellation {
        val list = mutableListOf<TilePosition>()
        // Layer 0: 78 tiles
        for (x in listOf(2, 4, 6, 8, 10)) {
            list.add(pos(x, 0, 0))
            list.add(pos(x, 2, 0))
        }
        for (y in (4..20) step 2) {
            for (x in listOf(0, 2, 4, 6, 8, 10, 12)) {
                list.add(pos(x, y, 0))
            }
        }
        for (x in listOf(2, 4, 6, 8, 10)) {
            list.add(pos(x, 22, 0))
        }

        // Layer 1: 38 tiles
        for (y in (4..16) step 2) {
            for (x in listOf(2, 4, 6, 8, 10)) {
                list.add(pos(x, y, 1))
            }
        }
        list.add(pos(0, 10, 1))
        list.add(pos(12, 10, 1))
        list.add(pos(6, 2, 1))

        // Layer 2: 18 tiles
        for (y in (6..16) step 2) {
            for (x in listOf(4, 6, 8)) {
                list.add(pos(x, y, 2))
            }
        }

        // Layer 3: 6 tiles
        for (y in listOf(7, 9, 11)) {
            list.add(pos(4, y, 3))
            list.add(pos(6, y, 3))
        }

        // Layer 4: 3 tiles
        list.add(pos(5, 7, 4))
        list.add(pos(5, 9, 4))
        list.add(pos(5, 11, 4))

        // Layer 5: 1 tile (Golden finial)
        list.add(pos(5, 9, 5))

        return Constellation(
            id = "pagoda_spire",
            name = "Grand Pagoda Spire",
            difficulty = Difficulty.EXPERT,
            description = "A soaring six-tier vertical pagoda temple reaching 144 tiles, tailored for mobile mastery.",
            positions = list,
            isPortraitOptimized = true,
        )
    }
}
