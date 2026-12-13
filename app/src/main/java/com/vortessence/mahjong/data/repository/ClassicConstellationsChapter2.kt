package com.vortessence.mahjong.data.repository

import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Difficulty

/**
 * Chapter II wide/classic constellations for tablets and Constellation Select (Levels 13–24).
 */
internal object ClassicConstellationsChapter2 {

    val chapter2: List<Constellation> by lazy {
        listOf(
            createMoonBridge(),
            createLotusPond(),
            createJadeCourtyard(),
            createPhoenixWings(),
            createLanternFestival(),
            createTwinCitadels(),
            createImperialFan(),
            createGreatWall(),
            createCelestialCompass(),
            createImperialPalace(),
            createJadeTortoise(),
            createGrandSanctuary(),
        )
    }

    // Level 13: Moon Bridge (84 tiles) - Medium
    private fun createMoonBridge(): Constellation = constellation(
        id = "moon_bridge",
        name = "Moon Bridge",
        difficulty = Difficulty.MEDIUM,
        description = "A graceful stone arch spanning between twin waterside pavilions.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 56 tiles
        rect(xs = listOf(0, 2, 4, 18, 20, 22), ys = 2..10 step 2, z = 0)
        rect(xs = 6..16 step 2, ys = listOf(4, 6, 8), z = 0)
        rect(xs = listOf(6, 10, 12, 16), ys = listOf(2, 10), z = 0)

        // Layer 1: 20 tiles
        rect(xs = listOf(2, 20), ys = listOf(4, 6, 8), z = 1)
        rect(xs = 6..16 step 2, ys = listOf(5, 7), z = 1)
        row(6, 1, 0, 22)

        // Layer 2: 6 tiles
        row(6, 2, 2, 8, 10, 12, 14, 20)

        // Layer 3: 2 tiles
        row(6, 3, 10, 12)
    }

    // Level 14: Lotus Pond (92 tiles) - Medium
    private fun createLotusPond(): Constellation = constellation(
        id = "lotus_pond",
        name = "Lotus Pond",
        difficulty = Difficulty.MEDIUM,
        description = "A wide blooming lotus blossom layered outward from a serene golden heart.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 60 tiles (top half mirrored across y = 8)
        row(0, 0, 8, 10, 12)
        row(2, 0, 4..16 step 2)
        row(4, 0, 2..18 step 2)
        row(6, 0, 0..20 step 2)

        // Layer 1: 24 tiles
        row(4, 1, 6..14 step 2)
        row(6, 1, 4..16 step 2)

        // Layer 2: 6 tiles
        row(6, 2, 8, 10, 12)

        mirrorY(axisY = 8f)

        // Layer 3: 2 tiles (bridging y = 6 and y = 8)
        row(7, 3, 9, 11)
    }

    // Level 15: Jade Courtyard (108 tiles) - Hard
    private fun createJadeCourtyard(): Constellation = constellation(
        id = "jade_courtyard",
        name = "Jade Courtyard",
        difficulty = Difficulty.HARD,
        description = "A traditional four-sided courtyard palace framing an open tranquil garden.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 68 tiles (top half mirrored across y = 8)
        row(0, 0, 2..20 step 2)
        row(2, 0, 0..22 step 2)
        rect(xs = listOf(0, 2, 4, 18, 20, 22), ys = listOf(4, 6), z = 0)

        // Layer 1: 28 tiles
        row(1, 1, 4..18 step 2)
        rect(xs = listOf(1, 21), ys = listOf(4, 6), z = 1)
        row(6, 1, 3, 19)

        // Layer 2: 8 mirrored + 2 side ridge caps = 10 tiles
        row(1, 2, 8, 10, 12, 14)

        // Layer 3: 2 tiles
        tile(11, 1, 3)

        mirrorY(axisY = 8f)

        // East and West ridge caps bridging y = 6 and y = 8
        row(7, 2, 2, 20)
    }

    // Level 16: Phoenix Wings (116 tiles) - Hard
    private fun createPhoenixWings(): Constellation = constellation(
        id = "phoenix_wings",
        name = "Phoenix Wings",
        difficulty = Difficulty.HARD,
        description = "Broad feathered wings unfurling from a lofty central phoenix crest.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 76 tiles
        row(0, 0, 12, 14)
        row(2, 0, 0, 2, 4, 6, 10, 12, 14, 16, 20, 22, 24, 26)
        rect(xs = 0..26 step 2, ys = listOf(4, 6), z = 0)
        row(8, 0, 2..24 step 2)
        row(10, 0, 4..22 step 2)
        row(12, 0, 6..20 step 2)
        row(14, 0, 10, 12, 14, 16)

        // Layer 1: 28 tiles
        rect(xs = 4..22 step 2, ys = listOf(4, 6), z = 1)
        row(8, 1, 8..18 step 2)
        row(12, 1, 12, 14)

        // Layer 2: 10 tiles
        row(5, 2, 5, 7, 11, 13, 15, 19, 21)
        row(7, 2, 11, 13, 15)

        // Layer 3: 2 tiles
        row(6, 3, 12, 14)
    }

    // Level 17: Lantern Festival (128 tiles) - Hard
    private fun createLanternFestival(): Constellation = constellation(
        id = "lantern_festival",
        name = "Lantern Festival",
        difficulty = Difficulty.HARD,
        description = "Three glowing silk lanterns suspended in a row from a carved pavilion beam.",
        isPortraitOptimized = false,
    ) {
        val lanternCenters = listOf(0, 10, 20)

        // Layer 0: 80 tiles
        row(0, 0, 0..26 step 2)
        for (ox in lanternCenters) {
            row(2, 0, ox + 2, ox + 4)
            rect(xs = listOf(ox, ox + 2, ox + 4, ox + 6), ys = listOf(4, 6, 8, 10), z = 0)
            row(12, 0, ox + 2, ox + 4)
            row(14, 0, ox + 2, ox + 4)
        }

        // Layer 1: 30 tiles
        for (ox in lanternCenters) {
            row(0, 1, ox + 2, ox + 4)
            rect(xs = listOf(ox + 2, ox + 4), ys = listOf(4, 6, 8, 10), z = 1)
        }

        // Layer 2: 12 tiles
        for (ox in lanternCenters) {
            rect(xs = listOf(ox + 2, ox + 4), ys = listOf(5, 9), z = 2)
        }

        // Layer 3: 6 tiles
        for (ox in lanternCenters) {
            col(ox + 3, 3, 5, 9)
        }
    }

    // Level 18: Twin Citadels (132 tiles) - Hard
    private fun createTwinCitadels(): Constellation = constellation(
        id = "twin_citadels",
        name = "Twin Citadels",
        difficulty = Difficulty.HARD,
        description = "Mirrored five-tier stone fortresses linked by an elevated sky-bridge.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 76 tiles (left half mirrored across x = 13)
        row(0, 0, 2, 6)
        rect(xs = listOf(0, 2, 4, 6, 8), ys = 2..12 step 2, z = 0)
        row(14, 0, 2, 6)
        rect(xs = listOf(10, 12), ys = listOf(6, 8), z = 0)
        col(12, 0, 4, 10)

        // Layer 1: 36 tiles
        rect(xs = listOf(2, 4, 6), ys = listOf(3, 5, 7, 9, 11), z = 1)
        rect(xs = listOf(10, 12), ys = listOf(6, 8), z = 1)

        // Layer 2: 14 tiles
        rect(xs = listOf(3, 5), ys = listOf(5, 7, 9), z = 2)
        tile(11, 7, 2)

        // Layer 3: 4 tiles
        col(4, 3, 6, 8)

        // Layer 4: 2 tiles
        tile(4, 7, 4)

        mirrorX(axisX = 13f)
    }

    // Level 19: Imperial Fan (136 tiles) - Hard
    private fun createImperialFan(): Constellation = constellation(
        id = "imperial_fan",
        name = "Imperial Fan",
        difficulty = Difficulty.HARD,
        description = "A broad ceremonial folding fan with stepped arc ribs and an inlaid crest.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 80 tiles
        row(0, 0, 6..20 step 2)
        row(2, 0, 2..24 step 2)
        rect(xs = 0..26 step 2, ys = listOf(4, 6), z = 0)
        row(8, 0, 2..24 step 2)
        row(10, 0, 4..22 step 2)
        row(12, 0, 8..18 step 2)
        row(14, 0, 10, 12, 14, 16)

        // Layer 1: 36 tiles
        row(2, 1, 6..20 step 2)
        rect(xs = 4..22 step 2, ys = listOf(4, 6), z = 1)
        row(8, 1, 6..20 step 2)

        // Layer 2: 16 tiles
        row(3, 2, 8..18 step 2)
        row(5, 2, 6..20 step 2)
        row(7, 2, 12, 14)

        // Layer 3: 4 tiles
        row(4, 3, 9, 11, 15, 17)
    }

    // Level 20: Great Wall (140 tiles) - Expert
    private fun createGreatWall(): Constellation = constellation(
        id = "great_wall",
        name = "Great Wall",
        difficulty = Difficulty.EXPERT,
        description = "A sweeping fortified rampart punctuated by three towering beacon watchtowers.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 84 tiles
        rect(xs = listOf(0, 2, 4, 6, 24, 26, 28, 30), ys = listOf(2, 4, 6, 8), z = 0)
        rect(xs = listOf(12, 14, 16, 18), ys = listOf(6, 8, 10, 12), z = 0)
        rect(xs = listOf(8, 10, 20, 22), ys = listOf(2, 4, 6, 8, 10, 12), z = 0)
        rect(xs = listOf(2, 4, 26, 28), ys = listOf(0, 10), z = 0)
        rect(xs = listOf(14, 16), ys = listOf(4, 14), z = 0)

        // Layer 1: 36 tiles
        rect(xs = listOf(2, 4, 26, 28), ys = listOf(2, 4, 6, 8), z = 1)
        rect(xs = listOf(14, 16), ys = listOf(6, 8, 10, 12), z = 1)
        rect(xs = listOf(8, 10, 20, 22), ys = listOf(5, 7, 9), z = 1)

        // Layer 2: 14 tiles
        rect(xs = listOf(2, 4, 26, 28), ys = listOf(4, 6), z = 2)
        rect(xs = listOf(14, 16), ys = listOf(8, 10), z = 2)
        row(7, 2, 9, 21)

        // Layer 3: 6 tiles
        rect(xs = listOf(3, 27), ys = listOf(4, 6), z = 3)
        col(15, 3, 8, 10)
    }

    // Level 21: Celestial Compass (144 tiles) - Expert
    private fun createCelestialCompass(): Constellation = constellation(
        id = "celestial_compass",
        name = "Celestial Compass",
        difficulty = Difficulty.EXPERT,
        description = "A radiant cardinal compass rose built around a five-tier octagonal hub.",
        isPortraitOptimized = false,
    ) {
        // Build top-left quadrant and mirror across x = 14 and y = 8
        // Layer 0: 76 tiles
        row(0, 0, 12)
        row(2, 0, 4, 6, 8, 10, 12)
        row(4, 0, 2, 4, 6, 8, 10, 12)
        row(6, 0, 0, 2, 4, 6, 8, 10, 12)

        // Layer 1: 40 tiles
        row(2, 1, 10, 12)
        row(4, 1, 6, 8, 10, 12)
        row(6, 1, 6, 8, 10, 12)

        // Layer 2: 20 tiles
        row(4, 2, 10, 12)
        row(6, 2, 8, 10, 12)

        mirrorX(axisX = 14f)
        mirrorY(axisY = 8f)

        // Layer 3: 6 tiles (bridging Layer 2 across center)
        rect(xs = listOf(11, 13, 15), ys = listOf(6, 8), z = 3)

        // Layer 4: 2 tiles (compass apex)
        row(7, 4, 12, 14)
    }

    // Level 22: Imperial Palace (144 tiles) - Expert
    private fun createImperialPalace(): Constellation = constellation(
        id = "imperial_palace",
        name = "Imperial Palace",
        difficulty = Difficulty.EXPERT,
        description = "A grand walled palace complex with twin colonnades and a five-tier throne hall.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 84 tiles (top half mirrored across y = 8)
        row(0, 0, 2..20 step 2)
        row(2, 0, 0..22 step 2)
        rect(xs = listOf(0, 2, 6, 8, 10, 12, 14, 16, 20, 22), ys = listOf(4, 6), z = 0)

        // Layer 1: 36 tiles
        row(1, 1, 10, 12)
        rect(xs = listOf(1, 21), ys = listOf(4, 6), z = 1)
        rect(xs = 6..16 step 2, ys = listOf(4, 6), z = 1)

        // Layer 2: 12 mirrored + 4 center = 16 tiles
        row(5, 2, 1, 8, 10, 12, 14, 21)

        // Layer 3: 6 tiles
        row(6, 3, 9, 11, 13)

        mirrorY(axisY = 8f)

        // Layer 2 center hall ridge (bridges y = 6 and y = 8)
        row(7, 2, 8, 10, 12, 14)

        // Layer 4: 2 tiles (dragon roof crest)
        row(7, 4, 10, 12)
    }

    // Level 23: Jade Tortoise (144 tiles) - Expert
    private fun createJadeTortoise(): Constellation = constellation(
        id = "jade_tortoise",
        name = "Jade Tortoise",
        difficulty = Difficulty.EXPERT,
        description = "A deep six-tier domed tortoise shell crafted as an expert counterpart to the classic turtle.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 68 mirrored + 2 tail = 70 tiles
        row(0, 0, 6, 8, 18, 20)
        row(2, 0, 6..20 step 2)
        rect(xs = 4..22 step 2, ys = listOf(4, 6), z = 0)
        row(6, 0, 24, 26)

        // Layer 1: 40 mirrored + 2 head/tail = 42 tiles
        row(2, 1, 10, 12, 14, 16)
        rect(xs = 6..20 step 2, ys = listOf(4, 6), z = 1)

        // Layer 2: 12 mirrored + 8 center = 20 tiles
        row(5, 2, 8..18 step 2)

        // Layer 3: 8 tiles
        row(6, 3, 10, 12, 14, 16)

        mirrorY(axisY = 8f)

        // Centerline features (y = 7)
        row(7, 0, 0, 2)
        row(7, 1, 1, 25)
        row(7, 2, 6..20 step 2)

        // Layer 4: 3 tiles
        row(7, 4, 11, 13, 15)

        // Layer 5: 1 tile (jade pearl apex)
        tile(13, 7, 5)
    }

    // Level 24: Grand Sanctuary (144 tiles) - Expert
    private fun createGrandSanctuary(): Constellation = constellation(
        id = "grand_sanctuary",
        name = "Grand Sanctuary",
        difficulty = Difficulty.EXPERT,
        description = "A monumental six-tier mountain monastery rising in concentric stepped terraces.",
        isPortraitOptimized = false,
    ) {
        // Layer 0: 72 tiles (top half mirrored across y = 8)
        row(0, 0, 6..16 step 2)
        row(2, 0, 4..18 step 2)
        row(4, 0, 2..20 step 2)
        row(6, 0, 0..22 step 2)

        // Layer 1: 40 tiles
        row(2, 1, 8, 10, 12, 14)
        row(4, 1, 6..16 step 2)
        row(6, 1, 2..20 step 2)

        // Layer 2: 20 tiles
        row(4, 2, 8, 10, 12, 14)
        row(6, 2, 6..16 step 2)

        // Layer 3: 8 tiles
        row(6, 3, 8, 10, 12, 14)

        mirrorY(axisY = 8f)

        // Layer 4: 3 tiles
        row(7, 4, 9, 11, 13)

        // Layer 5: 1 tile (monastery finial)
        tile(11, 7, 5)
    }
}
