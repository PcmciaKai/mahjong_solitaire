package com.vortessence.mahjong.data.repository

import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.Chapter
import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.Tile
import com.vortessence.mahjong.data.model.TileSuit

object ConstellationRepository {

    const val TUTORIAL_ID = "tutorial"
    const val TUTORIAL_LEVEL = 0

    /**
     * Small scripted board that teaches the rules. It is Level 0 in both phone and tablet mode.
     */
    val tutorialConstellation: Constellation by lazy { createTutorial() }

    /**
     * Chapters of vertical, phone-optimized constellations for smartphones.
     */
    val phoneChapters: List<Chapter> by lazy {
        listOf(
            Chapter(
                number = 1,
                titleRes = R.string.chapter_1_title,
                subtitleRes = R.string.chapter_1_subtitle,
                constellations = PortraitConstellations.chapter1,
            ),
            Chapter(
                number = 2,
                titleRes = R.string.chapter_2_title,
                subtitleRes = R.string.chapter_2_subtitle,
                constellations = PortraitConstellationsChapter2.chapter2,
            ),
        )
    }

    /**
     * Chapters of classic wide constellations for tablets and Constellation Select.
     */
    val tabletChapters: List<Chapter> by lazy {
        listOf(
            Chapter(
                number = 1,
                titleRes = R.string.chapter_1_title,
                subtitleRes = R.string.chapter_1_subtitle,
                constellations = ClassicConstellations.chapter1,
            ),
            Chapter(
                number = 2,
                titleRes = R.string.chapter_2_title,
                subtitleRes = R.string.chapter_2_subtitle,
                constellations = ClassicConstellationsChapter2.chapter2,
            ),
        )
    }

    fun getChapters(isTablet: Boolean = false): List<Chapter> =
        if (isTablet) tabletChapters else phoneChapters

    /**
     * Vertical, phone-optimized constellations designed specifically for smartphones.
     * These use the vertical screen space efficiently and prevent excessive zooming out.
     * They serve as the progressive levels in Levels mode.
     */
    val levelConstellations: List<Constellation> by lazy {
        phoneChapters.flatMap { it.constellations }
    }

    /**
     * Classic layouts preserved for tablets and manual selection in Constellation Select mode.
     */
    val classicConstellations: List<Constellation> by lazy {
        tabletChapters.flatMap { it.constellations }
    }

    /**
     * All constellations available in the app (tutorial + level constellations + classic constellations).
     */
    val constellations: List<Constellation> by lazy {
        listOf(tutorialConstellation) + levelConstellations + classicConstellations
    }

    val tabletLevelConstellations: List<Constellation> by lazy {
        classicConstellations
    }

    fun getLevelConstellations(isTablet: Boolean = false): List<Constellation> =
        if (isTablet) tabletLevelConstellations else levelConstellations

    fun getById(id: String): Constellation {
        com.vortessence.mahjong.engine.DailyChallengeGenerator.parseDailyDate(id)?.let { date ->
            return com.vortessence.mahjong.engine.DailyChallengeGenerator.generateConstellation(date)
        }
        return constellations.firstOrNull { it.id == id } ?: levelConstellations.first()
    }

    fun getLevel(levelIndex: Int, isTablet: Boolean = false): Constellation {
        if (levelIndex == TUTORIAL_LEVEL) return tutorialConstellation
        val levels = getLevelConstellations(isTablet)
        val index = (levelIndex - 1).coerceIn(0, levels.size - 1)
        return levels[index]
    }

    val totalLevels: Int
        get() = levelConstellations.size

    fun getTotalLevels(isTablet: Boolean = false): Int = getLevelConstellations(isTablet).size

    /**
     * Whether [constellationId] is a level of the tablet level set (as opposed to the phone set).
     */
    fun isTabletLevel(constellationId: String): Boolean =
        tabletLevelConstellations.any { it.id == constellationId }

    // =========================================================================
    // TUTORIAL (Level 0)
    // =========================================================================

    // Level 0: Tutorial (14 tiles). The tile order defines the tile ids used by TutorialScript:
    //   row y=0: 0..3, row y=2: 4..7, row y=4: 8..11, top layer: 12 (on 5), 13 (on 6)
    private fun createTutorial(): Constellation {
        val bamboo5 = Tile(TileSuit.BAMBOO, 5)
        val redDragon = Tile(TileSuit.DRAGON, Tile.DRAGON_RED)
        val eastWind = Tile(TileSuit.WIND, Tile.WIND_EAST)
        val characters3 = Tile(TileSuit.CHARACTER, 3)
        val circles7 = Tile(TileSuit.CIRCLE, 7)
        // The bottom two rows mirror each other, so the free-play part can never get stuck
        val tiles = listOf(
            bamboo5, Tile(TileSuit.SEASON, Tile.SEASON_SPRING), Tile(TileSuit.SEASON, Tile.SEASON_AUTUMN), bamboo5,
            redDragon, characters3, circles7, eastWind,
            eastWind, circles7, characters3, redDragon,
            Tile(TileSuit.FLOWER, Tile.FLOWER_PLUM), Tile(TileSuit.FLOWER, Tile.FLOWER_CHRYSANTHEMUM),
        )

        return constellation(
            id = TUTORIAL_ID,
            name = "Tutorial",
            difficulty = Difficulty.EASY,
            description = "Learn which tiles can be selected and which tiles match, step by step.",
            isPortraitOptimized = true,
            fixedTiles = tiles,
        ) {
            rect(xs = listOf(0, 2, 4, 6), ys = listOf(0, 2, 4), z = 0)
            tile(2, 2, 1)
            tile(4, 2, 1)
        }
    }
}
