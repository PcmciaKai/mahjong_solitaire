package com.vortessence.mahjong.ui.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.data.model.AnimationSpeed
import com.vortessence.mahjong.data.model.DarkMode
import com.vortessence.mahjong.data.model.GameSettings
import com.vortessence.mahjong.data.model.Move
import com.vortessence.mahjong.data.model.TableSurface
import com.vortessence.mahjong.data.model.WinSummary
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.engine.MahjongGameEngine
import com.vortessence.mahjong.ui.components.MahjongBoard
import com.vortessence.mahjong.ui.components.TableSurfaceRenderer
import com.vortessence.mahjong.ui.screens.GameScreen
import com.vortessence.mahjong.ui.theme.MahjongTheme

@Preview(widthDp = 360, heightDp = 600, showBackground = true)
@Composable
fun TableSurfacesPreview() {
    MahjongTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            TableSurfaceItem("Green Mat", TableSurface.GREEN_MAT)
            Spacer(modifier = Modifier.height(24.dp))
            TableSurfaceItem("Blue Mat", TableSurface.BLUE_MAT)
        }
    }
}

@Composable
private fun TableSurfaceItem(name: String, surface: TableSurface) {
    val context = LocalContext.current
    Column {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                TableSurfaceRenderer.drawTableSurface(
                    scope = this,
                    surface = surface,
                    width = size.width,
                    height = size.height,
                    context = context,
                )
            }
        }
    }
}

@Preview(widthDp = 400, heightDp = 650, showBackground = true)
@Composable
fun BoardWithLeatherPreview() {
    val miniTurtle = ConstellationRepository.getById("mini_turtle")
    val state = MahjongGameEngine.startNewGame(miniTurtle)

    MahjongTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            MahjongBoard(
                gameState = state,
                settings = GameSettings(
                    tableSurface = TableSurface.LEATHER_MAT,
                    highlightFreeTiles = false
                ),
                onTileClick = {}
            )
        }
    }
}

@Preview(name = "Portrait", widthDp = 412, heightDp = 915)
@Preview(name = "Landscape", widthDp = 915, heightDp = 412)
@Composable
fun GameScreenPreview() {
    val state = MahjongGameEngine.startNewGame(ConstellationRepository.getById("celadon_hourglass"))

    MahjongTheme {
        GameScreen(
            gameState = state,
            timerSeconds = { 187L },
            levelIndex = 6,
            settings = GameSettings(tableSurface = TableSurface.LEATHER_MAT),
            onBack = {},
            onTileClick = {},
            onHint = {},
            onUndo = {},
            onRestart = {},
            onReshuffle = {},
            onNextLevel = {},
            onChooseConstellation = {},
            onMainMenu = {},
        )
    }
}

@Preview(name = "Portrait", widthDp = 412, heightDp = 915)
@Preview(name = "Landscape", widthDp = 915, heightDp = 412)
@Composable
fun GameWonPreview() {
    val state = MahjongGameEngine.startNewGame(ConstellationRepository.getById("celadon_hourglass"))
    val won = state.copy(
        tiles = state.tiles.map { it.copy(isRemoved = true) },
        movesCount = 40,
        isWon = true,
    )

    MahjongTheme(darkMode = DarkMode.DARK) {
        GameScreen(
            gameState = won,
            winSummary = WinSummary(timeSeconds = 187L, previousBestSeconds = 214L, isNewBest = true),
            levelIndex = 6,
            settings = GameSettings(tableSurface = TableSurface.LEATHER_MAT, animationSpeed = AnimationSpeed.OFF),
            onBack = {},
            onTileClick = {},
            onHint = {},
            onUndo = {},
            onRestart = {},
            onReshuffle = {},
            onNextLevel = {},
            onChooseConstellation = {},
            onMainMenu = {},
        )
    }
}

/** Light theme, first time solved, with help, and no next level to go to. */
@Preview(widthDp = 412, heightDp = 915)
@Composable
fun GameWonLightPreview() {
    val state = MahjongGameEngine.startNewGame(ConstellationRepository.getById("jade_pillar"))
    val won = state.copy(
        tiles = state.tiles.map { it.copy(isRemoved = true) },
        movesCount = 21,
        hintsUsed = 2,
        undosUsed = 1,
        isWon = true,
    )

    MahjongTheme(darkMode = DarkMode.LIGHT) {
        GameScreen(
            gameState = won,
            winSummary = WinSummary(timeSeconds = 95L, previousBestSeconds = null, isNewBest = false),
            levelIndex = null,
            settings = GameSettings(animationSpeed = AnimationSpeed.OFF),
            onBack = {},
            onTileClick = {},
            onHint = {},
            onUndo = {},
            onRestart = {},
            onReshuffle = {},
            onNextLevel = {},
            onChooseConstellation = {},
            onMainMenu = {},
        )
    }
}

@Preview(name = "Portrait", widthDp = 360, heightDp = 800)
@Preview(name = "Landscape", widthDp = 915, heightDp = 412)
@Composable
fun StalematePreview() {
    val state = MahjongGameEngine.startNewGame(ConstellationRepository.getById("jade_pillar"))
    val stuck = state.copy(
        moveHistory = listOf(Move(0, 1)),
        isStalemate = true,
        availablePairsCount = 1,
    )

    MahjongTheme(darkMode = DarkMode.LIGHT) {
        GameScreen(
            gameState = stuck,
            levelIndex = 1,
            settings = GameSettings(animationSpeed = AnimationSpeed.OFF),
            onBack = {},
            onTileClick = {},
            onHint = {},
            onUndo = {},
            onRestart = {},
            onReshuffle = {},
            movesToWinnable = 3,
            onNextLevel = {},
            onChooseConstellation = {},
            onMainMenu = {},
        )
    }
}

/** Right after going back: the pair that led into the dead end, highlighted and named. */
@Preview(name = "Dead end move", widthDp = 360, heightDp = 800)
@Composable
fun DeadEndMovePreview() {
    val state = MahjongGameEngine.startNewGame(ConstellationRepository.getById("jade_pillar"))
    val pair = MahjongGameEngine.findAvailablePairs(state.tiles).first()

    MahjongTheme(darkMode = DarkMode.LIGHT) {
        GameScreen(
            gameState = state,
            levelIndex = 1,
            settings = GameSettings(animationSpeed = AnimationSpeed.OFF),
            deadEndPair = pair,
            onBack = {},
            onTileClick = {},
            onHint = {},
            onUndo = {},
            onRestart = {},
            onReshuffle = {},
            onNextLevel = {},
            onChooseConstellation = {},
            onMainMenu = {},
        )
    }
}

@Preview(widthDp = 400, heightDp = 650, showBackground = true)
@Composable
fun BoardPreview() {
    val miniTurtle = ConstellationRepository.getById("mini_turtle")
    val state = MahjongGameEngine.startNewGame(miniTurtle)

    MahjongTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            MahjongBoard(
                gameState = state,
                settings = GameSettings(highlightFreeTiles = false),
                onTileClick = {}
            )
        }
    }
}

@Preview(name = "Chapter II Unlocked (Light)", widthDp = 390, heightDp = 844)
@Composable
fun LevelSelectChaptersPreview() {
    val chapter1Ids = ConstellationRepository.phoneChapters.first().constellations.map { it.id }.toSet()
    val stats = com.vortessence.mahjong.data.model.GameStats(
        highestLevelReached = 13,
        completedConstellations = chapter1Ids,
        bestTimes = chapter1Ids.associateWith { 145L },
    )
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        com.vortessence.mahjong.ui.screens.LevelSelectScreen(
            stats = stats,
            isTablet = false,
            onLevelSelected = {},
            onBack = {},
        )
    }
}

@Preview(name = "Chapter II Dark", widthDp = 390, heightDp = 844)
@Composable
fun LevelSelectChaptersDarkPreview() {
    val stats = com.vortessence.mahjong.data.model.GameStats(
        highestLevelReached = 5,
        completedConstellations = setOf("jade_pillar", "bamboo_spire", "dragon_saber", "celestial_lantern"),
        bestTimes = mapOf("jade_pillar" to 92L, "bamboo_spire" to 118L),
    )
    MahjongTheme(darkMode = DarkMode.DARK) {
        com.vortessence.mahjong.ui.screens.LevelSelectScreen(
            stats = stats,
            isTablet = false,
            onLevelSelected = {},
            onBack = {},
        )
    }
}

@Preview(name = "Chapter II Phone Board", widthDp = 390, heightDp = 844)
@Composable
fun Chapter2PhoneBoardPreview() {
    val state = MahjongGameEngine.startNewGame(ConstellationRepository.getById("emperor_citadel"))
    MahjongTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            MahjongBoard(
                gameState = state,
                settings = GameSettings(highlightFreeTiles = false),
                onTileClick = {},
            )
        }
    }
}

@Preview(name = "Chapter II Tablet Board", widthDp = 960, heightDp = 640)
@Composable
fun Chapter2TabletBoardPreview() {
    val state = MahjongGameEngine.startNewGame(ConstellationRepository.getById("jade_tortoise"))
    MahjongTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            MahjongBoard(
                gameState = state,
                settings = GameSettings(highlightFreeTiles = false),
                onTileClick = {},
            )
        }
    }
}

@Preview(name = "Constellation Catalog (Light)", widthDp = 390, heightDp = 844)
@Composable
fun ConstellationSelectLightPreview() {
    val stats = com.vortessence.mahjong.data.model.GameStats(
        completedConstellations = setOf("tutorial", "jade_pillar", "temple_bell", "mini_turtle"),
        bestTimes = mapOf("jade_pillar" to 84L, "temple_bell" to 136L, "mini_turtle" to 112L),
        assistedBestTimes = setOf("mini_turtle"),
    )
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        com.vortessence.mahjong.ui.screens.ConstellationSelectScreen(
            stats = stats,
            onConstellationSelected = {},
            onBack = {},
        )
    }
}

@Preview(name = "Constellation Catalog (Dark)", widthDp = 390, heightDp = 844)
@Composable
fun ConstellationSelectDarkPreview() {
    val stats = com.vortessence.mahjong.data.model.GameStats(
        completedConstellations = setOf("jade_pillar", "dragon_saber", "classic_turtle"),
        bestTimes = mapOf("jade_pillar" to 84L, "classic_turtle" to 312L),
    )
    MahjongTheme(darkMode = DarkMode.DARK) {
        com.vortessence.mahjong.ui.screens.ConstellationSelectScreen(
            stats = stats,
            onConstellationSelected = {},
            onBack = {},
        )
    }
}

@Preview(name = "Constellation Catalog (Empty Uncompleted)", widthDp = 390, heightDp = 844)
@Composable
fun ConstellationSelectEmptyPreview() {
    val allIds = ConstellationRepository.constellations.map { it.id }.toSet()
    val stats = com.vortessence.mahjong.data.model.GameStats(
        completedConstellations = allIds,
    )
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        com.vortessence.mahjong.ui.screens.ConstellationSelectScreen(
            stats = stats,
            onConstellationSelected = {},
            onBack = {},
            initialOnlyUncompleted = true,
        )
    }
}

@Preview(name = "Thumbnails Showcase", widthDp = 360, heightDp = 500)
@Composable
fun ConstellationThumbnailGridPreview() {
    val sampleIds = listOf(
        "tutorial", "jade_pillar", "pagoda",
        "twin_pagodas", "emperor_citadel", "classic_turtle",
        "dragon", "jade_tortoise", "grand_sanctuary",
    )
    Column {
        ThumbnailRowShowcase(darkMode = DarkMode.LIGHT, ids = sampleIds)
        ThumbnailRowShowcase(darkMode = DarkMode.DARK, ids = sampleIds)
    }
}

@Composable
private fun ThumbnailRowShowcase(darkMode: DarkMode, ids: List<String>) {
    MahjongTheme(darkMode = darkMode) {
        androidx.compose.material3.Surface(
            color = com.vortessence.mahjong.ui.components.groupItemContainerColor(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ids.chunked(3).forEachIndexed { rowIdx, rowIds ->
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                    ) {
                        rowIds.forEachIndexed { colIdx, id ->
                            val c = ConstellationRepository.getById(id)
                            com.vortessence.mahjong.ui.components.ConstellationThumbnail(
                                constellation = c,
                                isCompleted = (rowIdx + colIdx) % 3 == 0,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Daily Board (Phone)", widthDp = 390, heightDp = 844)
@Preview(name = "Daily Board (Tablet)", widthDp = 960, heightDp = 640)
@Composable
fun DailyChallengeBoardPreview() {
    val state = com.vortessence.mahjong.engine.DailyChallengeGenerator.startDailyGame(
        java.time.LocalDate.of(2026, 12, 13),
    )
    MahjongTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            MahjongBoard(
                gameState = state,
                settings = GameSettings(highlightFreeTiles = false),
                onTileClick = {},
            )
        }
    }
}

@Preview(name = "Daily Challenge 6-Day Archetypes", widthDp = 360, heightDp = 240)
@Composable
fun DailyChallengeArchetypesPreview() {
    val start = java.time.LocalDate.of(2026, 12, 13)
    val constellations = (0 until 6).map { offset ->
        com.vortessence.mahjong.engine.DailyChallengeGenerator.generateConstellation(start.plusDays(offset.toLong()))
    }
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        androidx.compose.material3.Surface(
            color = com.vortessence.mahjong.ui.components.groupItemContainerColor(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                constellations.chunked(3).forEach { row ->
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    ) {
                        row.forEach { c ->
                            com.vortessence.mahjong.ui.components.ConstellationThumbnail(
                                constellation = c,
                                size = 76.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Stats Daily (Light 360dp)", widthDp = 360, heightDp = 800)
@Composable
fun StatsScreenDailyPreview() {
    val today = java.time.LocalDate.of(2026, 12, 13)
    val dailyCompletions = mapOf(
        today to com.vortessence.mahjong.data.model.DailyCompletion(today, 184L, 50, false),
        today.minusDays(1) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(1), 212L, 48, false),
        today.minusDays(2) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(2), 165L, 44, true),
        today.minusDays(5) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(5), 240L, 46, false),
        today.minusDays(6) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(6), 198L, 46, false),
        today.minusDays(7) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(7), 204L, 44, false),
        today.minusDays(8) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(8), 190L, 44, false),
    )
    val stats = com.vortessence.mahjong.data.model.GameStats(
        gamesPlayed = 42,
        gamesCompleted = 35,
        highestLevelReached = 14,
        bestTimes = mapOf("jade_pillar" to 84L, "celadon_hourglass" to 192L),
        dailyStats = com.vortessence.mahjong.data.model.DailyStats(dailyCompletions),
    )
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        com.vortessence.mahjong.ui.screens.StatsScreen(
            stats = stats,
            isTablet = false,
            today = today,
            onDailyArchive = {},
            onBack = {},
        )
    }
}

@Preview(name = "Stats Daily (Dark 360dp)", widthDp = 360, heightDp = 800)
@Composable
fun StatsScreenDailyDarkPreview() {
    val today = java.time.LocalDate.of(2026, 12, 13)
    val dailyCompletions = mapOf(
        today to com.vortessence.mahjong.data.model.DailyCompletion(today, 184L, 50, false),
        today.minusDays(1) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(1), 212L, 48, false),
        today.minusDays(2) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(2), 165L, 44, true),
    )
    val stats = com.vortessence.mahjong.data.model.GameStats(
        gamesPlayed = 18,
        gamesCompleted = 15,
        highestLevelReached = 8,
        bestTimes = mapOf("jade_pillar" to 84L),
        dailyStats = com.vortessence.mahjong.data.model.DailyStats(dailyCompletions),
    )
    MahjongTheme(darkMode = DarkMode.DARK) {
        com.vortessence.mahjong.ui.screens.StatsScreen(
            stats = stats,
            isTablet = false,
            today = today,
            onBack = {},
        )
    }
}

@Preview(name = "Daily Challenge Won (Portrait)", widthDp = 412, heightDp = 915)
@Preview(name = "Daily Challenge Won (Landscape)", widthDp = 915, heightDp = 412)
@Composable
fun GameWonDailyPreview() {
    val date = java.time.LocalDate.of(2026, 12, 13)
    val state = com.vortessence.mahjong.engine.DailyChallengeGenerator.startDailyGame(date)
    val won = state.copy(
        tiles = state.tiles.map { it.copy(isRemoved = true) },
        movesCount = state.totalTilesCount / 2,
        isWon = true,
    )

    MahjongTheme(darkMode = DarkMode.LIGHT) {
        GameScreen(
            gameState = won,
            winSummary = WinSummary(
                timeSeconds = 184L,
                previousBestSeconds = null,
                isNewBest = false,
                dailyStreak = 5,
            ),
            levelIndex = null,
            settings = GameSettings(animationSpeed = AnimationSpeed.OFF),
            onBack = {},
            onTileClick = {},
            onHint = {},
            onUndo = {},
            onRestart = {},
            onReshuffle = {},
            onNextLevel = {},
            onChooseConstellation = {},
            onDailyArchive = {},
            onMainMenu = {},
        )
    }
}

@Preview(name = "Daily Archive (Light 390dp)", widthDp = 390, heightDp = 844)
@Composable
fun DailyArchiveLightPreview() {
    val today = java.time.LocalDate.of(2026, 12, 13)
    val stats = sampleDailyArchiveStats(today)
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        com.vortessence.mahjong.ui.screens.DailyArchiveScreen(
            dailyStats = stats,
            today = today,
            continueInfo = com.vortessence.mahjong.data.model.ContinueInfo(
                levelIndex = null,
                constellationName = "Azure Courtyard",
                remainingTiles = 42,
                totalTiles = 96,
                dailyDate = today.minusDays(4),
            ),
            onPlayDate = {},
            onBack = {},
        )
    }
}

@Preview(name = "Daily Archive (Dark 390dp)", widthDp = 390, heightDp = 844)
@Composable
fun DailyArchiveDarkPreview() {
    val today = java.time.LocalDate.of(2026, 12, 13)
    val stats = sampleDailyArchiveStats(today)
    MahjongTheme(darkMode = DarkMode.DARK) {
        com.vortessence.mahjong.ui.screens.DailyArchiveScreen(
            dailyStats = stats,
            today = today,
            onPlayDate = {},
            onBack = {},
        )
    }
}

@Preview(name = "Daily Archive (Small Phone 360dp)", widthDp = 360, heightDp = 640)
@Composable
fun DailyArchiveSmallPhonePreview() {
    val today = java.time.LocalDate.of(2026, 12, 13)
    val stats = sampleDailyArchiveStats(today)
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        com.vortessence.mahjong.ui.screens.DailyArchiveScreen(
            dailyStats = stats,
            today = today,
            onPlayDate = {},
            onBack = {},
        )
    }
}

private fun sampleDailyArchiveStats(today: java.time.LocalDate): com.vortessence.mahjong.data.model.DailyStats {
    val completions = mapOf(
        today to com.vortessence.mahjong.data.model.DailyCompletion(today, 184L, 61, false),
        today.minusDays(1) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(1), 212L, 52, false),
        today.minusDays(2) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(2), 165L, 48, true),
        today.minusDays(6) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(6), 198L, 46, false),
        today.minusDays(7) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(7), 204L, 44, false),
        today.minusDays(8) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(8), 190L, 44, false),
        today.minusDays(9) to com.vortessence.mahjong.data.model.DailyCompletion(today.minusDays(9), 175L, 44, false),
    )
    return com.vortessence.mahjong.data.model.DailyStats(completions)
}
