package com.vortessence.mahjong

import com.vortessence.mahjong.audio.GameSounds
import com.vortessence.mahjong.data.model.AnimationSpeed
import com.vortessence.mahjong.data.model.GameSettings
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.data.model.Move
import com.vortessence.mahjong.data.model.SavedGameState
import com.vortessence.mahjong.data.model.SavedTile
import com.vortessence.mahjong.data.model.TileSuit
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.data.repository.GameRepository
import com.vortessence.mahjong.data.repository.GameResult
import com.vortessence.mahjong.engine.DailyChallengeGenerator
import com.vortessence.mahjong.engine.MahjongGameEngine
import com.vortessence.mahjong.ui.viewmodel.MahjongViewModel
import com.vortessence.mahjong.ui.viewmodel.Screen
import com.vortessence.mahjong.ui.viewmodel.WayBackStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MahjongViewModelTest {

    private class FakeRepository : GameRepository {
        override val settingsFlow = MutableStateFlow(GameSettings())
        override val statsFlow = MutableStateFlow(GameStats())
        override val savedGameFlow = MutableStateFlow<SavedGameState?>(null)
        override val savedDailyGameFlow = MutableStateFlow<SavedGameState?>(null)
        var gamesStarted = 0
        val wins = mutableListOf<GameResult>()

        override suspend fun updateSettings(settings: GameSettings) {
            settingsFlow.value = settings
        }

        override suspend fun recordGameStarted() {
            gamesStarted++
        }

        override suspend fun recordGameWon(result: GameResult) {
            wins += result
        }

        override suspend fun saveGame(savedState: SavedGameState) {
            savedGameFlow.value = savedState
        }

        override suspend fun clearSavedGame() {
            savedGameFlow.value = null
        }

        override suspend fun saveDailyGame(savedState: SavedGameState) {
            savedDailyGameFlow.value = savedState
        }

        override suspend fun clearSavedDailyGame() {
            savedDailyGameFlow.value = null
        }
    }

    private class FakeSounds : GameSounds {
        var matches = 0
        var wins = 0
        override fun updateSettings(settings: GameSettings) = Unit
        override fun onResume() = Unit
        override fun onPause() = Unit
        override fun release() = Unit
        override fun playTileSelect() = Unit
        override fun playTileDeselect() = Unit
        override fun playTileMatch() {
            matches++
        }
        override fun playTileBlocked() = Unit
        override fun playWin() {
            wins++
        }
    }

    private val dispatcher = StandardTestDispatcher()
    private val scheduler get() = dispatcher.scheduler
    private lateinit var repository: FakeRepository
    private lateinit var sounds: FakeSounds
    private lateinit var viewModel: MahjongViewModel
    private var fakeToday: LocalDate = LocalDate.of(2026, 12, 13)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        fakeToday = LocalDate.of(2026, 12, 13)
        repository = FakeRepository()
        sounds = FakeSounds()
        viewModel = MahjongViewModel(
            prefsRepo = repository,
            sounds = sounds,
            isTabletProvider = { false },
            computeDispatcher = dispatcher,
            todayProvider = { fakeToday },
        )
        scheduler.runCurrent()
    }

    @After
    fun tearDown() {
        // Stops the timer loop
        viewModel.navigateTo(Screen.MainMenu)
        Dispatchers.resetMain()
    }

    private fun advanceSeconds(seconds: Int) {
        scheduler.advanceTimeBy(seconds * 1000L + 1)
        scheduler.runCurrent()
    }

    private fun savedTile(id: Int, suit: TileSuit, value: Int, x: Float, z: Int = 0, removed: Boolean = false) =
        SavedTile(id, suit.name, value, x, 0f, z, removed)

    /** Two free matching tiles left: one match wins the game. */
    private fun oneMatchFromWinning(constellationId: String, levelIndex: Int?) = SavedGameState(
        constellationId = constellationId,
        levelIndex = levelIndex,
        timerSeconds = 100L,
        movesCount = 0,
        tiles = listOf(
            savedTile(0, TileSuit.BAMBOO, 1, x = 0f),
            savedTile(1, TileSuit.BAMBOO, 1, x = 4f),
        ),
        moveHistory = emptyList(),
    )

    /** Two matching tiles stacked on top of each other: a stalemate. */
    private fun stalemateSave() = SavedGameState(
        constellationId = "jade_pillar",
        levelIndex = 1,
        timerSeconds = 10L,
        movesCount = 1,
        tiles = listOf(
            savedTile(0, TileSuit.WIND, 1, x = 0f, removed = true),
            savedTile(1, TileSuit.WIND, 1, x = 4f, removed = true),
            savedTile(2, TileSuit.BAMBOO, 3, x = 8f, z = 0),
            savedTile(3, TileSuit.BAMBOO, 3, x = 8f, z = 1),
        ),
        moveHistory = listOf(Move(0, 1)),
    )

    private fun continueFrom(saved: SavedGameState) {
        repository.savedGameFlow.value = saved
        scheduler.runCurrent()
        viewModel.continueGame()
        scheduler.runCurrent()
    }

    @Test
    fun newBoardIsDealtInTheBackground() {
        viewModel.startConstellation(ConstellationRepository.getById("jade_pillar"))
        assertNull("Board is not ready before the deal job ran", viewModel.gameState.value)
        scheduler.runCurrent()
        assertEquals(36, viewModel.gameState.value?.remainingTilesCount)
        assertEquals(1, repository.gamesStarted)
    }

    @Test
    fun restartingUnfinishedGameIsNotAnotherGamePlayed() {
        viewModel.startConstellation(ConstellationRepository.getById("jade_pillar"))
        scheduler.runCurrent()
        viewModel.restartGame()
        scheduler.runCurrent()
        assertNotNull(viewModel.gameState.value)
        assertEquals(1, repository.gamesStarted)
    }

    @Test
    fun tutorialIsNotCountedAndUntimed() {
        viewModel.startLevel(ConstellationRepository.TUTORIAL_LEVEL)
        scheduler.runCurrent()
        assertEquals(0, repository.gamesStarted)
        advanceSeconds(5)
        assertEquals(0L, viewModel.timerSeconds.value)
    }

    @Test
    fun timerRunsDuringPlayAndPausesInMenus() {
        viewModel.startConstellation(ConstellationRepository.getById("jade_pillar"))
        scheduler.runCurrent()
        advanceSeconds(3)
        assertEquals(3L, viewModel.timerSeconds.value)

        viewModel.navigateTo(Screen.MainMenu)
        advanceSeconds(3)
        assertEquals(3L, viewModel.timerSeconds.value)
    }

    @Test
    fun timerPausesWhileStalemateDialogIsShown() {
        continueFrom(stalemateSave())
        assertTrue(viewModel.gameState.value!!.isStalemate)
        assertEquals(10L, viewModel.timerSeconds.value)
        advanceSeconds(5)
        assertEquals(10L, viewModel.timerSeconds.value)
    }

    @Test
    fun winRecordsTimeLevelSetAndAssists() {
        continueFrom(oneMatchFromWinning("mini_turtle", levelIndex = 1))
        advanceSeconds(2)
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()

        val result = repository.wins.single()
        assertEquals("mini_turtle", result.constellationId)
        assertEquals(102L, result.timeSeconds)
        assertTrue("mini_turtle belongs to the tablet level set", result.isTabletLevel)
        assertFalse(result.isAssisted)
        assertFalse(result.isTutorial)
        assertNull("Finished games are not kept for Continue", repository.savedGameFlow.value)

        // The win is revealed after the final match animation
        assertFalse(viewModel.gameState.value!!.isWon)
        scheduler.advanceTimeBy(900)
        scheduler.runCurrent()
        assertTrue(viewModel.gameState.value!!.isWon)
        assertEquals(1, sounds.wins)
    }

    @Test
    fun hintIsComputedInBackgroundAndMarksWinAsAssisted() {
        continueFrom(oneMatchFromWinning("jade_pillar", levelIndex = 1))
        viewModel.requestHint()
        assertNull(viewModel.gameState.value!!.hintPair)
        scheduler.runCurrent()
        assertEquals(0 to 1, viewModel.gameState.value!!.hintPair)

        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()
        val result = repository.wins.single()
        assertTrue(result.isAssisted)
        assertFalse(result.isTabletLevel)
    }

    @Test
    fun hintResultIsDroppedWhenBoardChangedMeanwhile() {
        continueFrom(oneMatchFromWinning("jade_pillar", levelIndex = 1))
        viewModel.requestHint()
        viewModel.onTileTapped(0)
        scheduler.runCurrent()
        val state = viewModel.gameState.value!!
        assertNull(state.hintPair)
        assertEquals(0, state.hintsUsed)
        assertEquals(0, state.selectedTileId)
    }

    @Test
    fun undoIsCountedAndSaved() {
        viewModel.startConstellation(ConstellationRepository.getById("jade_pillar"))
        scheduler.runCurrent()
        val pair = MahjongGameEngine.findAvailablePairs(viewModel.gameState.value!!.tiles).first()
        viewModel.onTileTapped(pair.first)
        viewModel.onTileTapped(pair.second)
        viewModel.undo()
        scheduler.runCurrent()
        assertEquals(1, viewModel.gameState.value!!.undosUsed)
        assertEquals(1, repository.savedGameFlow.value!!.undosUsed)
    }

    @Test
    fun blockedFlashIsClearedAfterAShortTime() {
        // East, South, East in a row and a loose South: the South in the middle is blocked
        continueFrom(
            boardOf(
                listOf(
                    savedTile(0, TileSuit.WIND, 1, x = 0f),
                    savedTile(1, TileSuit.WIND, 2, x = 2f),
                    savedTile(2, TileSuit.WIND, 1, x = 4f),
                    savedTile(3, TileSuit.WIND, 2, x = 20f),
                )
            )
        )
        assertFalse(viewModel.gameState.value!!.isStalemate)
        viewModel.onTileTapped(1)
        assertEquals(1, viewModel.gameState.value!!.blockedTileId)
        scheduler.advanceTimeBy(400)
        scheduler.runCurrent()
        assertNull(viewModel.gameState.value!!.blockedTileId)
    }

    /** Ten free pairs, ids 0 to 19, out of each other's way. */
    private fun tenFreePairs(): List<SavedTile> {
        val suits = listOf(TileSuit.BAMBOO, TileSuit.CHARACTER)
        return (0 until 10).flatMap { pair ->
            val suit = suits[pair % 2]
            val value = pair / 2 + 1
            listOf(
                savedTile(pair * 2, suit, value, x = pair * 8f),
                savedTile(pair * 2 + 1, suit, value, x = pair * 8f + 4f, z = 0).copy(y = 4f),
            )
        }
    }

    private fun boardOf(tiles: List<SavedTile>) = SavedGameState(
        constellationId = "jade_pillar",
        levelIndex = 1,
        timerSeconds = 0L,
        movesCount = 0,
        tiles = tiles,
        moveHistory = emptyList(),
    )

    /**
     * 22 tiles like in the bug report: ten free pairs plus two Seasons stacked on top of each
     * other. Pairs are left, but the board can't be cleared.
     */
    private fun deadEndWith22Tiles() = boardOf(
        tenFreePairs() + listOf(
            savedTile(20, TileSuit.SEASON, 1, x = 100f, z = 0),
            savedTile(21, TileSuit.SEASON, 2, x = 100f, z = 1),
        )
    )

    /**
     * Ten free pairs plus a row of East, South, East, South: only the two ends are ever free, and
     * they don't match. Not a buried pair, so only the solver finds it, and 24 tiles are too many
     * for the per-move search.
     */
    private fun rowDeadEndWith24Tiles() = boardOf(
        tenFreePairs() + listOf(
            savedTile(20, TileSuit.WIND, 1, x = 200f),
            savedTile(21, TileSuit.WIND, 2, x = 202f),
            savedTile(22, TileSuit.WIND, 1, x = 204f),
            savedTile(23, TileSuit.WIND, 2, x = 206f),
        )
    )

    @Test
    fun buriedPairIsFoundRightAwayOnAnyBoardSize() {
        repository.savedGameFlow.value = deadEndWith22Tiles()
        scheduler.runCurrent()
        viewModel.continueGame()
        // Before any background work has run
        assertTrue(viewModel.gameState.value!!.isStalemate)
    }

    @Test
    fun deadEndOnMidSizedBoardIsFoundInBackground() {
        repository.savedGameFlow.value = rowDeadEndWith24Tiles()
        scheduler.runCurrent()
        viewModel.continueGame()
        assertFalse("Not known before the search", viewModel.gameState.value!!.isStalemate)
        scheduler.runCurrent()
        val state = viewModel.gameState.value!!
        assertEquals(24, state.remainingTilesCount)
        assertTrue("Pairs are still available", state.availablePairsCount > 0)
        assertTrue("The background check reports the dead end", state.isStalemate)
    }

    @Test
    fun undoToWinnableFromStalemate() {
        // Four Seasons, two of them stacked: matching the two loose ones was the losing move
        continueFrom(
            SavedGameState(
                constellationId = "jade_pillar",
                levelIndex = 1,
                timerSeconds = 0L,
                movesCount = 1,
                tiles = listOf(
                    savedTile(0, TileSuit.SEASON, 1, x = 0f, removed = true),
                    savedTile(1, TileSuit.SEASON, 2, x = 6f, removed = true),
                    savedTile(2, TileSuit.SEASON, 3, x = 12f, z = 1),
                    savedTile(3, TileSuit.SEASON, 4, x = 12f, z = 0),
                ),
                moveHistory = listOf(Move(0, 1)),
            )
        )
        assertTrue(viewModel.gameState.value!!.isStalemate)
        viewModel.undoToWinnable()
        scheduler.runCurrent()
        val state = viewModel.gameState.value!!
        assertFalse(state.isStalemate)
        assertTrue(state.moveHistory.isEmpty())
        assertEquals(1, repository.savedGameFlow.value!!.undosUsed)
    }

    /**
     * Four Seasons, two of them stacked, plus a Characters and a Bamboo pair. Matching the two
     * loose Seasons was the losing move; the Characters were taken after it. The Bamboo pair is
     * still free, so this is a dead end with pairs left, two moves past the last winnable position.
     */
    private fun twoMovesPastTheTrap() = SavedGameState(
        constellationId = "jade_pillar",
        levelIndex = 1,
        timerSeconds = 0L,
        movesCount = 2,
        tiles = listOf(
            savedTile(0, TileSuit.SEASON, 1, x = 0f, removed = true),
            savedTile(1, TileSuit.SEASON, 2, x = 6f, removed = true),
            savedTile(2, TileSuit.SEASON, 3, x = 12f, z = 1),
            savedTile(3, TileSuit.SEASON, 4, x = 12f, z = 0),
            savedTile(4, TileSuit.CHARACTER, 7, x = 20f, removed = true),
            savedTile(5, TileSuit.CHARACTER, 7, x = 26f, removed = true),
            savedTile(6, TileSuit.BAMBOO, 2, x = 32f),
            savedTile(7, TileSuit.BAMBOO, 2, x = 38f),
        ),
        moveHistory = listOf(Move(0, 1), Move(4, 5)),
    )

    private fun turnOffDeadEndWarnings() {
        repository.settingsFlow.value = GameSettings(warnDeadEnds = false)
        scheduler.runCurrent()
    }

    /** Lets the moves taken back one by one play out. */
    private fun finishGoingBack() {
        scheduler.advanceTimeBy(3_000)
        scheduler.runCurrent()
    }

    @Test
    fun deadEndPanelTellsHowFarBackTheGameWasWinnable() {
        continueFrom(twoMovesPastTheTrap())
        val state = viewModel.gameState.value!!
        assertTrue(state.availablePairsCount > 0)
        assertTrue(state.showsStalemate(warnDeadEnds = true))
        assertEquals(2, viewModel.movesToWinnable.value)

        viewModel.undoToWinnable()
        finishGoingBack()
        val back = viewModel.gameState.value!!
        assertFalse(back.isStalemate)
        assertTrue(back.moveHistory.isEmpty())
        assertNull("The count belonged to the old position", viewModel.movesToWinnable.value)
    }

    @Test
    fun tilesCantBePlayedBehindTheStalematePanel() {
        continueFrom(twoMovesPastTheTrap())
        // The free Bamboo pair, as a screen reader could still reach it
        viewModel.onTileTapped(6)
        viewModel.onTileTapped(7)
        val state = viewModel.gameState.value!!
        assertEquals(2, state.moveHistory.size)
        assertNull(state.selectedTileId)
    }

    @Test
    fun withoutWarningsPlayGoesOnInADeadEnd() {
        turnOffDeadEndWarnings()
        continueFrom(twoMovesPastTheTrap())
        val state = viewModel.gameState.value!!
        assertTrue("The dead end is still known", state.isStalemate)
        assertFalse("...but not shown", state.showsStalemate(warnDeadEnds = false))
        advanceSeconds(2)
        assertEquals("The clock keeps running", 2L, viewModel.timerSeconds.value)
    }

    @Test
    fun withoutWarningsBackgroundCheckKeepsTheSelection() {
        turnOffDeadEndWarnings()
        repository.savedGameFlow.value = rowDeadEndWith24Tiles()
        scheduler.runCurrent()
        viewModel.continueGame()
        viewModel.onTileTapped(0)
        scheduler.runCurrent()
        val state = viewModel.gameState.value!!
        assertTrue(state.isStalemate)
        assertEquals(0, state.selectedTileId)
    }

    @Test
    fun undoInDeadEndOffersToGoBackToWinnablePosition() {
        turnOffDeadEndWarnings()
        continueFrom(twoMovesPastTheTrap())
        viewModel.undo()
        assertEquals(2, viewModel.undoPrompt.value)
        assertEquals("Nothing is undone before the player chooses", 2, viewModel.gameState.value!!.moveHistory.size)

        viewModel.undoToWinnable()
        finishGoingBack()
        assertNull(viewModel.undoPrompt.value)
        val state = viewModel.gameState.value!!
        assertTrue(state.moveHistory.isEmpty())
        assertFalse(state.isStalemate)
        assertEquals("Going back counts as one undo", 1, state.undosUsed)
    }

    @Test
    fun undoPromptCanStillUndoASingleMove() {
        turnOffDeadEndWarnings()
        continueFrom(twoMovesPastTheTrap())
        viewModel.undo()
        viewModel.undoSingleMove()
        scheduler.runCurrent()
        assertNull(viewModel.undoPrompt.value)
        val state = viewModel.gameState.value!!
        assertEquals(1, state.moveHistory.size)
        assertTrue("Still past the losing move", state.isStalemate)
        assertEquals(1, viewModel.movesToWinnable.value)

        // One move back is enough now, so Undo doesn't ask again
        viewModel.undo()
        scheduler.runCurrent()
        assertNull(viewModel.undoPrompt.value)
        assertTrue(viewModel.gameState.value!!.moveHistory.isEmpty())
    }

    @Test
    fun playingOnInAKnownDeadEndKeepsCountingTheWayBack() {
        turnOffDeadEndWarnings()
        continueFrom(twoMovesPastTheTrap())
        assertEquals(2, viewModel.movesToWinnable.value)
        // The last free pair; only the stacked Seasons are left after it
        viewModel.onTileTapped(6)
        viewModel.onTileTapped(7)
        scheduler.runCurrent()
        val state = viewModel.gameState.value!!
        assertTrue("No pairs left: the panel shows now", state.showsStalemate(warnDeadEnds = false))
        assertEquals(3, viewModel.movesToWinnable.value)
    }

    @Test
    fun goingBackWhileTheSearchStillRunsWaitsForIt() {
        repository.savedGameFlow.value = twoMovesPastTheTrap()
        scheduler.runCurrent()
        viewModel.continueGame()
        // Before the background search for the way back has run
        viewModel.undoToWinnable()
        scheduler.runCurrent()
        assertEquals("Still taking the moves back", WayBackStatus.GOING_BACK, viewModel.wayBackStatus.value)
        finishGoingBack()
        val state = viewModel.gameState.value!!
        assertTrue(state.moveHistory.isEmpty())
        assertFalse(state.isStalemate)
        assertEquals(1, state.undosUsed)
        assertEquals(WayBackStatus.IDLE, viewModel.wayBackStatus.value)
    }

    @Test
    fun goingBackShowsEachMoveThenPointsOutThePairThatLedIntoTheDeadEnd() {
        continueFrom(twoMovesPastTheTrap())
        viewModel.undoToWinnable()
        scheduler.runCurrent()

        // First the Characters come back, and the panel has made way
        val midway = viewModel.gameState.value!!
        assertEquals(1, midway.moveHistory.size)
        assertFalse(midway.showsStalemate(warnDeadEnds = true))
        assertEquals(WayBackStatus.GOING_BACK, viewModel.wayBackStatus.value)
        viewModel.onTileTapped(6)
        assertNull("The board isn't played on meanwhile", viewModel.gameState.value!!.selectedTileId)

        finishGoingBack()
        val back = viewModel.gameState.value!!
        assertTrue(back.moveHistory.isEmpty())
        assertEquals("The loose Seasons were the losing pair", 0 to 1, viewModel.deadEndPair.value)
        assertEquals(WayBackStatus.IDLE, viewModel.wayBackStatus.value)
        assertEquals(0, repository.savedGameFlow.value!!.moveHistory.size)

        // Gone once the board changes
        viewModel.onTileTapped(6)
        viewModel.onTileTapped(7)
        scheduler.runCurrent()
        assertNull(viewModel.deadEndPair.value)
    }

    @Test
    fun reshuffleResolvesStalemate() {
        continueFrom(stalemateSave())
        viewModel.reshuffle()
        scheduler.runCurrent()
        val state = viewModel.gameState.value!!
        assertFalse(state.isStalemate)
        assertEquals(1, state.reshufflesUsed)
    }

    @Test
    fun animationsOffRevealsWinAndRewindsImmediately() {
        repository.settingsFlow.value = GameSettings(animationSpeed = AnimationSpeed.OFF)
        scheduler.runCurrent()

        continueFrom(oneMatchFromWinning("jade_pillar", levelIndex = 1))
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()

        assertTrue("Win shows at once with animations off", viewModel.gameState.value!!.isWon)
        assertEquals(1, sounds.matches)
        assertEquals(1, sounds.wins)

        continueFrom(twoMovesPastTheTrap())
        viewModel.undoToWinnable()
        scheduler.runCurrent()
        assertTrue("Rewind finishes without stepping pauses", viewModel.gameState.value!!.moveHistory.isEmpty())
        assertEquals(WayBackStatus.IDLE, viewModel.wayBackStatus.value)
    }

    @Test
    fun animationSpeedScalesWinRevealDelay() {
        repository.settingsFlow.value = GameSettings(animationSpeed = AnimationSpeed.FAST)
        scheduler.runCurrent()
        continueFrom(oneMatchFromWinning("jade_pillar", levelIndex = 1))
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()
        assertFalse(viewModel.gameState.value!!.isWon)
        // Fast: 780 * 0.5 = 390 ms
        scheduler.advanceTimeBy(450)
        scheduler.runCurrent()
        assertTrue(viewModel.gameState.value!!.isWon)

        repository.settingsFlow.value = GameSettings(animationSpeed = AnimationSpeed.SLOW)
        scheduler.runCurrent()
        continueFrom(oneMatchFromWinning("jade_pillar", levelIndex = 1))
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()
        // Slow: 780 * 1.5 = 1170 ms — still waiting past normal delay
        scheduler.advanceTimeBy(900)
        scheduler.runCurrent()
        assertFalse(viewModel.gameState.value!!.isWon)
        scheduler.advanceTimeBy(350)
        scheduler.runCurrent()
        assertTrue(viewModel.gameState.value!!.isWon)
    }

    @Test
    fun undoIsIgnoredDuringWinRevealDelay() {
        continueFrom(oneMatchFromWinning("jade_pillar", levelIndex = 1))
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()

        // Board is cleared, win panel is waiting for the final match animation
        assertEquals(0, viewModel.gameState.value!!.remainingTilesCount)
        assertFalse(viewModel.gameState.value!!.isWon)

        viewModel.undo()
        scheduler.runCurrent()
        assertEquals(0, viewModel.gameState.value!!.remainingTilesCount)
        assertNull("Already-won game must not be saved again", repository.savedGameFlow.value)

        scheduler.advanceTimeBy(900)
        scheduler.runCurrent()
        assertTrue(viewModel.gameState.value!!.isWon)
    }

    @Test
    fun leavingGameDuringWinRevealSettlesWinWithoutOffscreenSound() {
        continueFrom(oneMatchFromWinning("jade_pillar", levelIndex = 1))
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()
        assertFalse(viewModel.gameState.value!!.isWon)

        viewModel.navigateTo(Screen.MainMenu)
        assertTrue(viewModel.gameState.value!!.isWon)
        scheduler.advanceTimeBy(1_500)
        scheduler.runCurrent()
        assertEquals("Win sound must not play on the main menu", 0, sounds.wins)
    }

    @Test
    fun playNextLevelCrossesFromChapter1IntoChapter2ForPhone() {
        // Finishing Level 12 (pagoda_spire) advances to Level 13 (temple_bell)
        continueFrom(oneMatchFromWinning("pagoda_spire", levelIndex = 12))
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.advanceTimeBy(900)
        scheduler.runCurrent()
        assertTrue(viewModel.gameState.value!!.isWon)

        viewModel.playNextLevel()
        scheduler.runCurrent()
        assertEquals(13, viewModel.currentLevelIndex.value)
        assertEquals("temple_bell", viewModel.gameState.value!!.constellation.id)
    }

    @Test
    fun playNextLevelCrossesFromChapter1IntoChapter2ForTablet() {
        // Finishing tablet Level 12 (pagoda) advances to tablet Level 13 (moon_bridge), even on a phone VM
        continueFrom(oneMatchFromWinning("pagoda", levelIndex = 12))
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.advanceTimeBy(900)
        scheduler.runCurrent()
        assertTrue(viewModel.gameState.value!!.isWon)

        viewModel.playNextLevel()
        scheduler.runCurrent()
        assertEquals(13, viewModel.currentLevelIndex.value)
        assertEquals("moon_bridge", viewModel.gameState.value!!.constellation.id)
    }

    @Test
    fun startDailyChallengeDealsDeterministicBoardAndSameSeedRestart() {
        val expected = DailyChallengeGenerator.startDailyGame(fakeToday)
        viewModel.startDailyChallenge()
        scheduler.runCurrent()

        val dealt = viewModel.gameState.value!!
        assertEquals(DailyChallengeGenerator.dailyId(fakeToday), dealt.constellation.id)
        assertNull(viewModel.currentLevelIndex.value)
        assertEquals(
            expected.tiles.map { Triple(it.id, it.tile, it.position) },
            dealt.tiles.map { Triple(it.id, it.tile, it.position) },
        )
        assertEquals(1, repository.gamesStarted)

        // Make one move, then restart: must restore the exact same daily deal without counting another game
        val pair = MahjongGameEngine.findAvailablePairs(dealt.tiles).first()
        viewModel.onTileTapped(pair.first)
        viewModel.onTileTapped(pair.second)
        scheduler.runCurrent()
        assertEquals(1, viewModel.gameState.value!!.movesCount)

        viewModel.restartGame()
        scheduler.runCurrent()
        val restarted = viewModel.gameState.value!!
        assertEquals(0, restarted.movesCount)
        assertEquals(1, repository.gamesStarted)
        assertEquals(
            expected.tiles.map { Triple(it.id, it.tile, it.position) },
            restarted.tiles.map { Triple(it.id, it.tile, it.position) },
        )
    }

    @Test
    fun startDailyChallengeResumesInProgressDailyWithoutResetting() {
        viewModel.startDailyChallenge()
        scheduler.runCurrent()
        val pair = MahjongGameEngine.findAvailablePairs(viewModel.gameState.value!!.tiles).first()
        viewModel.onTileTapped(pair.first)
        viewModel.onTileTapped(pair.second)
        scheduler.runCurrent()
        val remainingAfterMove = viewModel.gameState.value!!.remainingTilesCount

        viewModel.navigateTo(Screen.MainMenu)
        assertEquals(fakeToday, viewModel.continueInfo.value?.dailyDate)
        assertEquals(remainingAfterMove, viewModel.continueInfo.value?.remainingTiles)

        viewModel.startDailyChallenge()
        scheduler.runCurrent()
        assertEquals(Screen.Game, viewModel.currentScreen.value)
        assertEquals(remainingAfterMove, viewModel.gameState.value!!.remainingTilesCount)
        assertEquals(1, repository.gamesStarted)
    }

    @Test
    fun dailySaveResumeAcrossMidnightKeepsOriginalDateAndUpdatesMenuDate() {
        val yesterday = LocalDate.of(2026, 12, 13)
        val yesterdayId = DailyChallengeGenerator.dailyId(yesterday)
        // Save a 1-move-from-winning state for yesterday
        repository.savedGameFlow.value = oneMatchFromWinning(yesterdayId, levelIndex = null)
        scheduler.runCurrent()

        // Clock crosses midnight to Dec 14
        val tomorrow = LocalDate.of(2026, 12, 14)
        fakeToday = tomorrow
        viewModel.onResume()
        scheduler.runCurrent()

        assertEquals(tomorrow, viewModel.today.value)
        assertEquals(tomorrow, viewModel.dailyInfo.value.date)
        assertEquals(yesterday, viewModel.continueInfo.value?.dailyDate)

        // Continuing resumes yesterday's board and credits yesterday on win
        viewModel.continueGame()
        scheduler.runCurrent()
        assertEquals(yesterdayId, viewModel.gameState.value!!.constellation.id)

        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()

        val result = repository.wins.single()
        assertEquals(yesterdayId, result.constellationId)
        assertEquals(1, result.movesCount)
        assertNull(result.levelIndex)
        assertFalse(result.isTutorial)
        assertNotNull(viewModel.winSummary.value)
        assertFalse(viewModel.winSummary.value!!.isNewBest)
    }

    @Test
    fun restartingYesterdayDailyAcrossMidnightUsesYesterdaySeed() {
        val yesterday = LocalDate.of(2026, 12, 13)
        val yesterdayId = DailyChallengeGenerator.dailyId(yesterday)
        val expectedYesterday = DailyChallengeGenerator.startDailyGame(yesterday)

        repository.savedGameFlow.value = oneMatchFromWinning(yesterdayId, levelIndex = null)
        scheduler.runCurrent()

        fakeToday = LocalDate.of(2026, 12, 14)
        viewModel.onResume()
        viewModel.continueGame()
        scheduler.runCurrent()

        viewModel.restartGame()
        scheduler.runCurrent()

        val restarted = viewModel.gameState.value!!
        assertEquals(yesterdayId, restarted.constellation.id)
        assertEquals(
            expectedYesterday.tiles.map { Triple(it.id, it.tile, it.position) },
            restarted.tiles.map { Triple(it.id, it.tile, it.position) },
        )
    }

    @Test
    fun navigatingToDailyArchiveRefreshesTodayAndAllowsPlayingArchiveDate() {
        val archiveDate = LocalDate.of(2026, 11, 20)
        val expectedArchive = DailyChallengeGenerator.startDailyGame(archiveDate)

        fakeToday = LocalDate.of(2026, 12, 14)
        viewModel.navigateTo(Screen.DailyArchive)
        assertEquals(Screen.DailyArchive, viewModel.currentScreen.value)
        assertEquals(LocalDate.of(2026, 12, 14), viewModel.today.value)

        viewModel.startDailyChallenge(archiveDate)
        scheduler.runCurrent()

        val state = viewModel.gameState.value!!
        assertEquals(Screen.Game, viewModel.currentScreen.value)
        assertEquals(DailyChallengeGenerator.dailyId(archiveDate), state.constellation.id)
        assertEquals(
            expectedArchive.tiles.map { Triple(it.id, it.tile, it.position) },
            state.tiles.map { Triple(it.id, it.tile, it.position) },
        )
    }

    @Test
    fun winningTodaysDailyPopulatesPostWinStreakInWinSummary() {
        val yesterday = fakeToday.minusDays(1)
        repository.statsFlow.value = GameStats(
            dailyStats = com.vortessence.mahjong.data.model.DailyStats(
                mapOf(
                    yesterday to com.vortessence.mahjong.data.model.DailyCompletion(
                        date = yesterday,
                        timeSeconds = 150L,
                        movesCount = 48,
                        isAssisted = false,
                    ),
                ),
            ),
        )
        scheduler.runCurrent()

        continueFrom(oneMatchFromWinning(DailyChallengeGenerator.dailyId(fakeToday), levelIndex = null))
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()

        assertEquals(2, viewModel.winSummary.value?.dailyStreak)
    }

    @Test
    fun switchingBetweenRegularLevelAndDailyPreservesBothSaveSlots() {
        // 1. Start Level 1 and make one match
        viewModel.startLevel(1)
        scheduler.runCurrent()
        val levelPair = MahjongGameEngine.findAvailablePairs(viewModel.gameState.value!!.tiles).first()
        viewModel.onTileTapped(levelPair.first)
        viewModel.onTileTapped(levelPair.second)
        scheduler.runCurrent()
        val levelRemaining = viewModel.gameState.value!!.remainingTilesCount
        val levelConstellationId = viewModel.gameState.value!!.constellation.id

        // 2. Back to menu, start today's Daily Challenge and make one match
        viewModel.navigateTo(Screen.MainMenu)
        viewModel.startDailyChallenge()
        scheduler.runCurrent()
        assertNull("Switching between regular and daily must not ask for confirmation", viewModel.pendingGameReplace.value)
        val dailyPair = MahjongGameEngine.findAvailablePairs(viewModel.gameState.value!!.tiles).first()
        viewModel.onTileTapped(dailyPair.first)
        viewModel.onTileTapped(dailyPair.second)
        scheduler.runCurrent()
        val dailyRemaining = viewModel.gameState.value!!.remainingTilesCount

        // 3. Back to menu: both slots are intact, Continue shows Level 1, daily card shows Daily
        viewModel.navigateTo(Screen.MainMenu)
        scheduler.runCurrent()
        assertNotNull(repository.savedGameFlow.value)
        assertNotNull(repository.savedDailyGameFlow.value)
        assertEquals(1, viewModel.continueInfo.value?.levelIndex)
        assertEquals(levelRemaining, viewModel.continueInfo.value?.remainingTiles)
        assertEquals(fakeToday, viewModel.dailyContinueInfo.value?.dailyDate)
        assertEquals(dailyRemaining, viewModel.dailyContinueInfo.value?.remainingTiles)

        // 4. Continue resumes Level 1; Daily remains saved in its own slot
        viewModel.continueGame()
        scheduler.runCurrent()
        assertEquals(levelConstellationId, viewModel.gameState.value!!.constellation.id)
        assertEquals(1, viewModel.currentLevelIndex.value)
        assertEquals(levelRemaining, viewModel.gameState.value!!.remainingTilesCount)

        // 5. Return and tap Daily: resumes Daily where left off; Level 1 remains saved
        viewModel.navigateTo(Screen.MainMenu)
        viewModel.startDailyChallenge()
        scheduler.runCurrent()
        assertEquals(DailyChallengeGenerator.dailyId(fakeToday), viewModel.gameState.value!!.constellation.id)
        assertEquals(dailyRemaining, viewModel.gameState.value!!.remainingTilesCount)
        assertEquals(levelRemaining, viewModel.regularContinueInfo.value?.remainingTiles)
    }

    @Test
    fun winningDailyDoesNotClearSavedRegularGame() {
        viewModel.startLevel(1)
        scheduler.runCurrent()
        val levelPair = MahjongGameEngine.findAvailablePairs(viewModel.gameState.value!!.tiles).first()
        viewModel.onTileTapped(levelPair.first)
        viewModel.onTileTapped(levelPair.second)
        scheduler.runCurrent()
        val levelRemaining = viewModel.gameState.value!!.remainingTilesCount

        viewModel.navigateTo(Screen.MainMenu)
        repository.savedDailyGameFlow.value =
            oneMatchFromWinning(DailyChallengeGenerator.dailyId(fakeToday), levelIndex = null)
        scheduler.runCurrent()

        viewModel.startDailyChallenge()
        scheduler.runCurrent()
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()

        assertNull("Daily save is cleared on win", repository.savedDailyGameFlow.value)
        assertNotNull("Regular save survives daily win", repository.savedGameFlow.value)
        assertEquals(levelRemaining, viewModel.continueInfo.value?.remainingTiles)
        assertEquals(1, viewModel.continueInfo.value?.levelIndex)
    }

    @Test
    fun tappingSameInProgressLevelResumesWithoutResettingOrPrompting() {
        viewModel.startLevel(1)
        scheduler.runCurrent()
        val pair = MahjongGameEngine.findAvailablePairs(viewModel.gameState.value!!.tiles).first()
        viewModel.onTileTapped(pair.first)
        viewModel.onTileTapped(pair.second)
        scheduler.runCurrent()
        val remaining = viewModel.gameState.value!!.remainingTilesCount

        viewModel.navigateTo(Screen.LevelSelect)
        viewModel.startLevel(1)
        scheduler.runCurrent()

        assertNull(viewModel.pendingGameReplace.value)
        assertEquals(Screen.Game, viewModel.currentScreen.value)
        assertEquals(remaining, viewModel.gameState.value!!.remainingTilesCount)
        assertEquals(1, repository.gamesStarted)
    }

    @Test
    fun startingDifferentLevelWithProgressPromptsBeforeOverwriting() {
        viewModel.startLevel(1)
        scheduler.runCurrent()
        val pair = MahjongGameEngine.findAvailablePairs(viewModel.gameState.value!!.tiles).first()
        viewModel.onTileTapped(pair.first)
        viewModel.onTileTapped(pair.second)
        scheduler.runCurrent()
        val level1Remaining = viewModel.gameState.value!!.remainingTilesCount

        viewModel.navigateTo(Screen.LevelSelect)
        viewModel.startLevel(2)
        scheduler.runCurrent()

        // Confirmation required; Level 1 is untouched while prompt is open
        val pending = viewModel.pendingGameReplace.value
        assertNotNull(pending)
        assertEquals(1, pending!!.existing.levelIndex)
        assertEquals(level1Remaining, pending.existing.remainingTiles)
        assertEquals(Screen.LevelSelect, viewModel.currentScreen.value)

        // Dismissing keeps Level 1 intact
        viewModel.dismissPendingGameReplace()
        assertNull(viewModel.pendingGameReplace.value)
        assertEquals(1, viewModel.regularContinueInfo.value?.levelIndex)

        // Confirming replaces Level 1 with Level 2
        viewModel.startLevel(2)
        viewModel.confirmPendingGameReplace()
        scheduler.runCurrent()
        assertNull(viewModel.pendingGameReplace.value)
        assertEquals(Screen.Game, viewModel.currentScreen.value)
        assertEquals(2, viewModel.currentLevelIndex.value)
    }

    @Test
    fun startingDifferentLevelWithZeroProgressSkipsConfirmation() {
        viewModel.startLevel(1)
        scheduler.runCurrent()
        viewModel.navigateTo(Screen.LevelSelect)

        viewModel.startLevel(2)
        scheduler.runCurrent()

        assertNull(viewModel.pendingGameReplace.value)
        assertEquals(Screen.Game, viewModel.currentScreen.value)
        assertEquals(2, viewModel.currentLevelIndex.value)
    }

    @Test
    fun startingDifferentDailyWithProgressPromptsAndPreservesRegularSlot() {
        // Put a regular level in progress too
        viewModel.startLevel(1)
        scheduler.runCurrent()
        val levelPair = MahjongGameEngine.findAvailablePairs(viewModel.gameState.value!!.tiles).first()
        viewModel.onTileTapped(levelPair.first)
        viewModel.onTileTapped(levelPair.second)
        scheduler.runCurrent()

        val pastDate = LocalDate.of(2026, 12, 10)
        viewModel.navigateTo(Screen.DailyArchive)
        viewModel.startDailyChallenge(pastDate)
        scheduler.runCurrent()
        val dailyPair = MahjongGameEngine.findAvailablePairs(viewModel.gameState.value!!.tiles).first()
        viewModel.onTileTapped(dailyPair.first)
        viewModel.onTileTapped(dailyPair.second)
        scheduler.runCurrent()

        viewModel.navigateTo(Screen.DailyArchive)
        viewModel.startDailyChallenge(fakeToday)
        scheduler.runCurrent()

        val pending = viewModel.pendingGameReplace.value
        assertNotNull(pending)
        assertEquals(pastDate, pending!!.existing.dailyDate)
        assertEquals(Screen.DailyArchive, viewModel.currentScreen.value)

        viewModel.confirmPendingGameReplace()
        scheduler.runCurrent()

        assertEquals(Screen.Game, viewModel.currentScreen.value)
        assertEquals(DailyChallengeGenerator.dailyId(fakeToday), viewModel.gameState.value!!.constellation.id)
        assertEquals("Regular save stays intact when replacing daily save", 1, viewModel.regularContinueInfo.value?.levelIndex)
    }

    @Test
    fun nextUncompletedDailyDateSkipsCompletedDaysAndPlayNextDailyLaunchesIt() {
        val dec10 = LocalDate.of(2026, 12, 10)
        val dec11 = LocalDate.of(2026, 12, 11)
        val dec12 = LocalDate.of(2026, 12, 12)
        // fakeToday is 2026-12-13; mark Dec 11 as already completed
        repository.statsFlow.value = GameStats(
            dailyStats = com.vortessence.mahjong.data.model.DailyStats(
                mapOf(
                    dec11 to com.vortessence.mahjong.data.model.DailyCompletion(
                        date = dec11,
                        timeSeconds = 120L,
                        movesCount = 40,
                        isAssisted = false,
                    ),
                ),
            ),
        )
        scheduler.runCurrent()

        repository.savedDailyGameFlow.value = oneMatchFromWinning(DailyChallengeGenerator.dailyId(dec10), levelIndex = null)
        scheduler.runCurrent()
        viewModel.startDailyChallenge(dec10)
        scheduler.runCurrent()

        // Win Dec 10
        viewModel.onTileTapped(0)
        viewModel.onTileTapped(1)
        scheduler.runCurrent()

        assertEquals(dec12, viewModel.nextUncompletedDailyDate.value)

        viewModel.playNextDaily()
        scheduler.runCurrent()

        assertEquals(Screen.Game, viewModel.currentScreen.value)
        assertEquals(DailyChallengeGenerator.dailyId(dec12), viewModel.gameState.value!!.constellation.id)
        assertEquals(dec12, viewModel.archiveInitialDate.value)
        assertEquals(fakeToday, viewModel.nextUncompletedDailyDate.value)
    }

    @Test
    fun nextUncompletedDailyDateIsNullOnTodayOrWhenAllLaterDaysCompleted() {
        val dec11 = LocalDate.of(2026, 12, 11)
        val dec12 = LocalDate.of(2026, 12, 12)
        repository.statsFlow.value = GameStats(
            dailyStats = com.vortessence.mahjong.data.model.DailyStats(
                mapOf(
                    dec12 to com.vortessence.mahjong.data.model.DailyCompletion(dec12, 100L, 36, false),
                    fakeToday to com.vortessence.mahjong.data.model.DailyCompletion(fakeToday, 110L, 36, false),
                ),
            ),
        )
        scheduler.runCurrent()

        viewModel.startDailyChallenge(dec11)
        scheduler.runCurrent()
        assertNull("All days after Dec 11 through today are already completed", viewModel.nextUncompletedDailyDate.value)

        viewModel.startDailyChallenge(fakeToday)
        scheduler.runCurrent()
        assertNull("Today has no next daily", viewModel.nextUncompletedDailyDate.value)
    }
}
