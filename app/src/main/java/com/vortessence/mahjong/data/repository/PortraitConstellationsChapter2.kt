package com.vortessence.mahjong.data.repository

import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Difficulty

/**
 * Chapter II phone-optimized vertical constellations (Levels 13–24).
 */
internal object PortraitConstellationsChapter2 {

    val chapter2: List<Constellation> by lazy {
        listOf(
            createTempleBell(),
            createLotusBud(),
            createJadeBridge(),
            createBambooCourtyard(),
            createCloudScroll(),
            createTwinPagodas(),
            createJadeAmphora(),
            createObsidianObelisk(),
            createCrimsonShrine(),
            createCelestialLadder(),
            createPhoenixCrown(),
            createEmperorCitadel(),
        )
    }

    // Level 13: Temple Bell (84 tiles) - Medium
    private fun createTempleBell(): Constellation = constellation(
        id = "temple_bell",
        name = "Temple Bell",
        difficulty = Difficulty.MEDIUM,
        description = "A hanging bronze temple bell with twin acoustic bosses and a flared rim.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 56 tiles
        row(0, 0, 4, 6)
        row(2, 0, 2, 4, 6, 8)
        rect(xs = 0..10 step 2, ys = 4..18 step 2, z = 0)
        row(20, 0, 4, 6)

        // Layer 1: 20 tiles
        rect(xs = 2..8 step 2, ys = listOf(4, 6, 10, 12, 16), z = 1)

        // Layer 2: 6 tiles (bridging the two acoustic bands)
        row(5, 2, 3, 5, 7)
        row(11, 2, 3, 5, 7)

        // Layer 3: 2 tiles (twin seals)
        tile(5, 5, 3)
        tile(5, 11, 3)
    }

    // Level 14: Lotus Bud (92 tiles) - Medium
    private fun createLotusBud(): Constellation = constellation(
        id = "lotus_bud",
        name = "Lotus Bud",
        difficulty = Difficulty.MEDIUM,
        description = "A folded sacred lotus rising above layered petals and a floating leaf.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 60 tiles
        row(0, 0, 6)
        row(2, 0, 4, 6, 8)
        row(4, 0, 2, 4, 6, 8, 10)
        rect(xs = 0..12 step 2, ys = 6..12 step 2, z = 0)
        rect(xs = 2..10 step 2, ys = listOf(14, 16), z = 0)
        row(18, 0, 4, 6, 8)
        row(20, 0, 0..12 step 2)
        row(22, 0, 4, 6, 8)

        // Layer 1: 24 tiles
        row(4, 1, 4, 6, 8)
        rect(xs = 2..10 step 2, ys = listOf(6, 8, 10), z = 1)
        row(12, 1, 4, 6, 8)
        row(14, 1, 4, 6, 8)

        // Layer 2: 6 tiles (inner petals)
        rect(xs = listOf(4, 6, 8), ys = listOf(7, 9), z = 2)

        // Layer 3: 2 tiles (lotus heart)
        row(8, 3, 5, 7)
    }

    // Level 15: Jade Bridge (108 tiles) - Hard
    private fun createJadeBridge(): Constellation = constellation(
        id = "jade_bridge",
        name = "Jade Bridge",
        difficulty = Difficulty.HARD,
        description = "Twin waterside pavilions joined by a stepped stone arch over calm pools.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 68 tiles (top half mirrored across y = 12)
        row(0, 0, 2..10 step 2)
        rect(xs = 0..12 step 2, ys = listOf(2, 4), z = 0)
        row(6, 0, 0, 2, 10, 12)
        row(8, 0, 0, 2, 4, 8, 10, 12)
        row(10, 0, 2..10 step 2)

        // Layer 1: 28 tiles (top half mirrored across y = 12)
        rect(xs = listOf(4, 6, 8), ys = listOf(2, 4), z = 1)
        rect(xs = listOf(1, 11), ys = listOf(6, 8), z = 1)
        row(10, 1, 3, 5, 7, 9)

        // Layer 2: 8 mirrored + 2 center = 10 tiles
        row(3, 2, 5, 7)
        row(7, 2, 1, 11)

        // Layer 3: 2 tiles
        tile(6, 3, 3)

        mirrorY(axisY = 12f)

        // Center span crest (bridges y=10 and y=12 on Layer 1)
        row(11, 2, 5, 7)
    }

    // Level 16: Bamboo Courtyard (116 tiles) - Hard
    private fun createBambooCourtyard(): Constellation = constellation(
        id = "bamboo_courtyard",
        name = "Bamboo Courtyard",
        difficulty = Difficulty.HARD,
        description = "Walled cloisters surrounding an open garden pond with twin stepping stones.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 68 tiles
        rect(xs = 0..12 step 2, ys = listOf(0, 2, 4), z = 0)
        rect(xs = listOf(0, 2, 10, 12), ys = listOf(6, 8, 10), z = 0)
        tile(6, 10, 0)

        // Layer 1: 34 tiles
        rect(xs = 2..10 step 2, ys = listOf(2, 4), z = 1)
        rect(xs = listOf(1, 11), ys = listOf(6, 8, 10), z = 1)
        tile(6, 10, 1)

        // Layer 2: 12 tiles
        row(3, 2, 3, 5, 7, 9)
        row(9, 2, 1, 11)

        // Layer 3: 2 tiles
        tile(6, 3, 3)

        mirrorY(axisY = 12f)
    }

    // Level 17: Cloud Scroll (124 tiles) - Hard
    private fun createCloudScroll(): Constellation = constellation(
        id = "cloud_scroll",
        name = "Cloud Scroll",
        difficulty = Difficulty.HARD,
        description = "An unrolled silk scroll anchored by jade rollers and twin imperial seals.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 76 tiles (top half mirrored across y = 12)
        rect(xs = 0..12 step 2, ys = listOf(0, 2), z = 0)
        rect(xs = 2..10 step 2, ys = listOf(4, 6, 8, 10), z = 0)
        rect(xs = listOf(0, 12), ys = listOf(6, 8), z = 0)

        // Layer 1: 32 tiles
        row(1, 1, 0..12 step 2)
        rect(xs = listOf(4, 6, 8), ys = listOf(6, 8, 10), z = 1)

        // Layer 2: 12 tiles
        row(1, 2, 1, 11)
        rect(xs = listOf(5, 7), ys = listOf(7, 9), z = 2)

        // Layer 3: 4 tiles
        col(6, 3, 7, 9)

        mirrorY(axisY = 12f)
    }

    // Level 18: Twin Pagodas (132 tiles) - Hard
    private fun createTwinPagodas(): Constellation = constellation(
        id = "twin_pagodas",
        name = "Twin Pagodas",
        difficulty = Difficulty.HARD,
        description = "Two slender five-tier temple towers rising side by side from a stone terrace.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 78 tiles
        row(0, 0, 2, 4, 8, 10)
        rect(xs = 0..12 step 2, ys = 2..20 step 2, z = 0)
        row(22, 0, 2, 4, 8, 10)

        // Layer 1: 36 tiles (left and right tower bodies)
        rect(xs = listOf(2, 4, 8, 10), ys = 2..18 step 2, z = 1)

        // Layer 2: 12 tiles (stepped tower tiers)
        rect(xs = listOf(3, 9), ys = listOf(4, 6, 8, 10, 14, 16), z = 2)

        // Layer 3: 4 tiles (upper eaves)
        rect(xs = listOf(3, 9), ys = listOf(5, 9), z = 3)

        // Layer 4: 2 tiles (twin spire tips)
        row(5, 4, 3, 9)
    }

    // Level 19: Jade Amphora (136 tiles) - Hard
    private fun createJadeAmphora(): Constellation = constellation(
        id = "jade_amphora",
        name = "Jade Amphora",
        difficulty = Difficulty.HARD,
        description = "A ceremonial vessel with looped handles, terraced belly, and twin jade pearls.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 74 tiles
        row(0, 0, 2..10 step 2)
        rect(xs = listOf(0, 4, 6, 8, 12), ys = listOf(2, 4), z = 0)
        rect(xs = 0..12 step 2, ys = 6..18 step 2, z = 0)
        row(20, 0, 4, 6, 8)
        row(22, 0, 0..12 step 2)

        // Layer 1: 40 tiles
        col(6, 1, 2, 4)
        rect(xs = 2..10 step 2, ys = 6..18 step 2, z = 1)
        row(22, 1, 4, 6, 8)

        // Layer 2: 16 tiles
        rect(xs = listOf(3, 5, 7, 9), ys = listOf(8, 10, 12, 14), z = 2)

        // Layer 3: 4 tiles
        rect(xs = listOf(5, 7), ys = listOf(9, 13), z = 3)

        // Layer 4: 2 tiles
        col(6, 4, 9, 13)
    }

    // Level 20: Obsidian Obelisk (144 tiles) - Expert
    private fun createObsidianObelisk(): Constellation = constellation(
        id = "obsidian_obelisk",
        name = "Obsidian Obelisk",
        difficulty = Difficulty.EXPERT,
        description = "A dense six-tier monolith whose deeply buried heart rewards careful planning.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 72 tiles
        row(0, 0, 4, 6, 8)
        row(2, 0, 2..10 step 2)
        rect(xs = 0..12 step 2, ys = 4..18 step 2, z = 0)
        row(20, 0, 2..10 step 2)
        row(22, 0, 4, 6, 8)

        // Layer 1: 40 tiles
        rect(xs = 2..10 step 2, ys = 4..18 step 2, z = 1)

        // Layer 2: 18 tiles
        rect(xs = listOf(4, 6, 8), ys = 6..16 step 2, z = 2)

        // Layer 3: 8 tiles
        rect(xs = listOf(5, 7), ys = listOf(7, 9, 11, 13), z = 3)

        // Layer 4: 4 tiles
        col(6, 4, 7, 9, 11, 13)

        // Layer 5: 2 tiles
        col(6, 5, 8, 12)
    }

    // Level 21: Crimson Shrine (140 tiles) - Expert
    private fun createCrimsonShrine(): Constellation = constellation(
        id = "crimson_shrine",
        name = "Crimson Shrine",
        difficulty = Difficulty.EXPERT,
        description = "A lofty mountain sanctuary reached by steep central stairs past guardian pillars.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 78 tiles
        row(0, 0, 2..10 step 2)
        rect(xs = 0..12 step 2, ys = 2..10 step 2, z = 0)
        row(12, 0, 2..10 step 2)
        rect(xs = listOf(0, 4, 6, 8, 12), ys = listOf(14, 16, 18), z = 0)
        rect(xs = 0..12 step 2, ys = listOf(20, 22), z = 0)
        row(24, 0, 2, 4, 8, 10)

        // Layer 1: 38 tiles
        rect(xs = 2..10 step 2, ys = 2..10 step 2, z = 1)
        tile(6, 12, 1)
        rect(xs = listOf(5, 7), ys = listOf(14, 16, 18), z = 1)
        rect(xs = listOf(4, 6, 8), ys = listOf(20, 22), z = 1)

        // Layer 2: 16 tiles
        rect(xs = listOf(3, 5, 7, 9), ys = listOf(4, 6, 8), z = 2)
        col(6, 2, 15, 17)
        row(21, 2, 5, 7)

        // Layer 3: 6 tiles
        rect(xs = listOf(4, 6, 8), ys = listOf(5, 7), z = 3)

        // Layer 4: 2 tiles
        row(6, 4, 5, 7)
    }

    // Level 22: Celestial Ladder (144 tiles) - Expert
    private fun createCelestialLadder(): Constellation = constellation(
        id = "celestial_ladder",
        name = "Celestial Ladder",
        difficulty = Difficulty.EXPERT,
        description = "Three elevated cloud platforms linked by narrow rails in a vertical ascent.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 84 tiles
        rect(xs = 0..12 step 2, ys = 0..22 step 2, z = 0)

        // Layer 1: 38 tiles (three 5x2 platforms + connecting side rails)
        rect(xs = 2..10 step 2, ys = listOf(2, 4, 10, 12, 18, 20), z = 1)
        rect(xs = listOf(4, 8), ys = listOf(6, 8, 14, 16), z = 1)

        // Layer 2: 12 tiles (stepped ridges on each platform)
        rect(xs = listOf(3, 5, 7, 9), ys = listOf(3, 11, 19), z = 2)

        // Layer 3: 8 tiles
        row(3, 3, 4, 6, 8)
        row(11, 3, 4, 8)
        row(19, 3, 4, 6, 8)

        // Layer 4: 2 tiles
        col(6, 4, 3, 19)
    }

    // Level 23: Phoenix Crown (144 tiles) - Expert
    private fun createPhoenixCrown(): Constellation = constellation(
        id = "phoenix_crown",
        name = "Phoenix Crown",
        difficulty = Difficulty.EXPERT,
        description = "An imperial headdress crowned with feathered plumes and twin hanging pendants.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 76 tiles
        row(0, 0, 0, 2, 6, 10, 12)
        rect(xs = 0..12 step 2, ys = 2..16 step 2, z = 0)
        row(18, 0, 0, 2, 4, 8, 10, 12)
        row(20, 0, 0, 2, 6, 10, 12)
        row(22, 0, 0, 2, 10, 12)

        // Layer 1: 42 tiles
        row(2, 1, 2, 4, 8, 10)
        rect(xs = 2..10 step 2, ys = 4..14 step 2, z = 1)
        row(16, 1, 2, 4, 8, 10)
        rect(xs = listOf(1, 11), ys = listOf(18, 20), z = 1)

        // Layer 2: 18 tiles
        rect(xs = listOf(3, 5, 7, 9), ys = listOf(6, 8, 10, 12), z = 2)
        row(19, 2, 1, 11)

        // Layer 3: 6 tiles
        rect(xs = listOf(4, 6, 8), ys = listOf(7, 11), z = 3)

        // Layer 4: 2 tiles
        col(6, 4, 7, 11)
    }

    // Level 24: Emperor's Citadel (144 tiles) - Expert
    private fun createEmperorCitadel(): Constellation = constellation(
        id = "emperor_citadel",
        name = "Emperor's Citadel",
        difficulty = Difficulty.EXPERT,
        description = "A six-tier vertical palace guarded by four watchtowers and a soaring central keep.",
        isPortraitOptimized = true,
    ) {
        // Layer 0: 80 tiles
        row(0, 0, 0, 2, 6, 10, 12)
        rect(xs = 0..12 step 2, ys = 2..20 step 2, z = 0)
        row(22, 0, 0, 2, 6, 10, 12)

        // Layer 1: 36 tiles (four 2x2 corner watchtowers, twin gatehouses, and central keep)
        rect(xs = listOf(0, 2, 10, 12), ys = listOf(2, 4, 18, 20), z = 1)
        col(6, 1, 4, 18)
        rect(xs = listOf(4, 6, 8), ys = 6..16 step 2, z = 1)

        // Layer 2: 16 tiles (watchtower roofs + keep tier 2)
        rect(xs = listOf(1, 11), ys = listOf(3, 19), z = 2)
        rect(xs = listOf(5, 7), ys = 6..16 step 2, z = 2)

        // Layer 3: 8 tiles (keep tier 3)
        rect(xs = listOf(5, 7), ys = listOf(8, 10, 12, 14), z = 3)

        // Layer 4: 3 tiles (keep ridge)
        col(6, 4, 9, 11, 13)

        // Layer 5: 1 tile (golden finial)
        tile(6, 11, 5)
    }
}
