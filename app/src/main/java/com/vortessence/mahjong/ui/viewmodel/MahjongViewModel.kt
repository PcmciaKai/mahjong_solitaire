package com.vortessence.mahjong.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.vortessence.mahjong.audio.AudioManager
import com.vortessence.mahjong.audio.GameSounds
import com.vortessence.mahjong.data.model.BoardTile
import com.vortessence.mahjong.data.model.Chapter
import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.ContinueInfo
import com.vortessence.mahjong.data.model.DailyChallengeInfo
import com.vortessence.mahjong.data.model.DarkMode
import com.vortessence.mahjong.data.model.GameSettings
import com.vortessence.mahjong.data.model.GameState
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.data.model.SavedGameState
import com.vortessence.mahjong.data.model.WinSummary
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.data.repository.GameRepository
import com.vortessence.mahjong.data.repository.GameResult
import com.vortessence.mahjong.data.repository.PreferencesRepository
import com.vortessence.mahjong.engine.DailyChallengeGenerator
import com.vortessence.mahjong.engine.MahjongGameEngine
import com.vortessence.mahjong.engine.TileTapResult
import com.vortessence.mahjong.engine.TutorialScript
import com.vortessence.mahjong.engine.TutorialStep
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

sealed class Screen {
    data object MainMenu : Screen()
    data object LevelSelect : Screen()
    data object ConstellationSelect : Screen()
    data object DailyArchive : Screen()
    data object Game : Screen()
    data object Settings : Screen()
    data object Stats : Screen()
}

/** How far finding the way back to a position that can still be won has got. */
enum class WayBackStatus {
    IDLE,
    // Searching in the background how many moves back it lies
    SEARCHING,
    // The player asked to go back, and the moves are being taken back
    GOING_BACK,
}

/** A pending game launch that would overwrite an unfinished game with progress in the same slot. */
data class PendingGameReplace(
    val existing: ContinueInfo,
    val request: GameStartRequest,
)

sealed interface GameStartRequest {
    data class Level(val levelIndex: Int, val tablet: Boolean) : GameStartRequest
    data class ConstellationBoard(val constellation: Constellation) : GameStartRequest
    data class Daily(val date: LocalDate) : GameStartRequest
}

class MahjongViewModel(
    private val prefsRepo: GameRepository,
    private val sounds: GameSounds,
    private val isTabletProvider: () -> Boolean,
    // Board generation, solver-backed hints and reshuffles run here, off the main thread
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    val isTablet: Boolean
        get() = isTabletProvider()

    val currentChapters: List<Chapter>
        get() = ConstellationRepository.getChapters(isTablet)

    val currentLevelConstellations: List<Constellation>
        get() = ConstellationRepository.getLevelConstellations(isTablet)

    private val _currentScreen = MutableStateFlow<Screen>(Screen.MainMenu)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _gameState = MutableStateFlow<GameState?>(null)
    val gameState: StateFlow<GameState?> = _gameState.asStateFlow()

    // Kept apart from the game state so the board does not recompose with every tick
    private val _timerSeconds = MutableStateFlow(0L)
    val timerSeconds: StateFlow<Long> = _timerSeconds.asStateFlow()

    private val _currentLevelIndex = MutableStateFlow<Int?>(null)
    val currentLevelIndex: StateFlow<Int?> = _currentLevelIndex.asStateFlow()

    // Index into TutorialScript.steps while the guided tutorial runs, null otherwise
    private val _tutorialStepIndex = MutableStateFlow<Int?>(null)
    val tutorialStep: StateFlow<TutorialStep?> = _tutorialStepIndex
        .map { index -> index?.let { TutorialScript.steps.getOrNull(it) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val currentTutorialStep: TutorialStep?
        get() = _tutorialStepIndex.value?.let { TutorialScript.steps.getOrNull(it) }

    private val _settings = MutableStateFlow(GameSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    /**
     * The stored light or dark choice. Unlike [settings], it has no placeholder value before the
     * store has been read, so acting on it never briefly applies the default.
     */
    val storedDarkMode: Flow<DarkMode> = prefsRepo.settingsFlow.map { it.darkMode }.distinctUntilChanged()

    private val _stats = MutableStateFlow(GameStats())
    val stats: StateFlow<GameStats> = _stats.asStateFlow()

    private val _today = MutableStateFlow(todayProvider())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    val dailyInfo: StateFlow<DailyChallengeInfo> = combine(
        _today.map { date -> date to DailyChallengeGenerator.generateConstellation(date) },
        _stats,
    ) { dateAndBoard, currentStats ->
        val date = dateAndBoard.first
        val constellation = dateAndBoard.second
        DailyChallengeInfo(
            date = date,
            constellation = constellation,
            completion = currentStats.dailyStats.completionFor(date),
            currentStreak = currentStats.dailyStats.currentStreak(date),
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        run {
            val date = _today.value
            DailyChallengeInfo(
                date = date,
                constellation = DailyChallengeGenerator.generateConstellation(date),
                completion = null,
                currentStreak = 0,
            )
        },
    )

    // The time of the last won game against the best before it; null for the tutorial
    private val _winSummary = MutableStateFlow<WinSummary?>(null)
    val winSummary: StateFlow<WinSummary?> = _winSummary.asStateFlow()

    private val _savedGame = MutableStateFlow<SavedGameState?>(null)
    @Suppress("unused")
    val savedGame: StateFlow<SavedGameState?> = _savedGame.asStateFlow()

    private val _savedDailyGame = MutableStateFlow<SavedGameState?>(null)
    @Suppress("unused")
    val savedDailyGame: StateFlow<SavedGameState?> = _savedDailyGame.asStateFlow()

    private val _pendingGameReplace = MutableStateFlow<PendingGameReplace?>(null)
    val pendingGameReplace: StateFlow<PendingGameReplace?> = _pendingGameReplace.asStateFlow()

    // Last Daily Challenge date opened or played, so returning to the archive lands on that month
    private val _archiveInitialDate = MutableStateFlow<LocalDate?>(null)
    val archiveInitialDate: StateFlow<LocalDate?> = _archiveInitialDate.asStateFlow()

    /** Next uncompleted Daily Challenge date after the current daily board up to today, if any. */
    val nextUncompletedDailyDate: StateFlow<LocalDate?> = combine(
        _gameState,
        _stats,
        _today,
    ) { state, currentStats, currentToday ->
        val dailyDate = state?.let { DailyChallengeGenerator.parseDailyDate(it.constellation.id) }
            ?: return@combine null
        currentStats.dailyStats.nextUncompletedDateAfter(dailyDate, currentToday)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** In-progress regular game (level or constellation), independent of Daily Challenges. */
    val regularContinueInfo: StateFlow<ContinueInfo?> = combine(
        _gameState,
        _savedGame,
        _currentLevelIndex,
    ) { state, saved, levelIdx ->
        if (state != null && !state.isWon && state.remainingTilesCount > 0 &&
            !DailyChallengeGenerator.isDailyId(state.constellation.id)
        ) {
            ContinueInfo(
                levelIndex = levelIdx,
                constellationName = state.constellation.name,
                remainingTiles = state.remainingTilesCount,
                totalTiles = state.totalTilesCount,
                dailyDate = null,
                constellationId = state.constellation.id,
            )
        } else if (saved != null && saved.tiles.any { !it.isRemoved }) {
            saved.toContinueInfo()
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** In-progress Daily Challenge, independent of regular levels and constellations. */
    val dailyContinueInfo: StateFlow<ContinueInfo?> = combine(
        _gameState,
        _savedDailyGame,
    ) { state, savedDaily ->
        if (state != null && !state.isWon && state.remainingTilesCount > 0 &&
            DailyChallengeGenerator.isDailyId(state.constellation.id)
        ) {
            ContinueInfo(
                levelIndex = null,
                constellationName = state.constellation.name,
                remainingTiles = state.remainingTilesCount,
                totalTiles = state.totalTilesCount,
                dailyDate = DailyChallengeGenerator.parseDailyDate(state.constellation.id),
                constellationId = state.constellation.id,
            )
        } else if (savedDaily != null && savedDaily.tiles.any { !it.isRemoved }) {
            savedDaily.toContinueInfo()
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * What the main menu's Continue card displays: prefers the regular game in progress so the
     * Daily Challenge card can independently show and resume today's daily, falling back to the
     * daily save when no regular game is in progress.
     */
    val continueInfo: StateFlow<ContinueInfo?> = combine(
        regularContinueInfo,
        dailyContinueInfo,
    ) { regular, daily ->
        regular ?: daily
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** How many moves back the last winnable position lies, found for the board with [tiles]. */
    private class WinnableRewind(val tiles: List<BoardTile>, val moves: Int)

    private val _winnableRewind = MutableStateFlow<WinnableRewind?>(null)

    /**
     * Once the current game is known to be a dead end: how many moves have to be taken back to
     * reach a position that can still be won. Null while unknown or not a dead end.
     */
    val movesToWinnable: StateFlow<Int?> = combine(_gameState, _winnableRewind) { state, rewind ->
        rewind?.takeIf { state != null && it.tiles === state.tiles }?.moves
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Moves back to the last winnable position, while Undo asks whether to go back that far
    private val _undoPrompt = MutableStateFlow<Int?>(null)
    val undoPrompt: StateFlow<Int?> = _undoPrompt.asStateFlow()

    // The board the background search for the way back is running for
    private val _searchingWayBackFor = MutableStateFlow<List<BoardTile>?>(null)
    // From the player asking to go back until the last move has been taken back
    private val _goingBack = MutableStateFlow(false)

    val wayBackStatus: StateFlow<WayBackStatus> = combine(
        _gameState,
        _searchingWayBackFor,
        _goingBack,
    ) { state, searchedTiles, goingBack ->
        when {
            goingBack -> WayBackStatus.GOING_BACK
            state != null && searchedTiles === state.tiles -> WayBackStatus.SEARCHING
            else -> WayBackStatus.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, WayBackStatus.IDLE)

    /** The pair whose removal made the game unwinnable, for the board with [tiles]. */
    private class DeadEndMove(val tiles: List<BoardTile>, val pair: Pair<Int, Int>)

    private val _deadEndMove = MutableStateFlow<DeadEndMove?>(null)

    /**
     * After going back to the last winnable position: the pair whose removal led into the dead
     * end, back on the board. Shown until the board changes again.
     */
    val deadEndPair: StateFlow<Pair<Int, Int>?> = combine(_gameState, _deadEndMove) { state, move ->
        move?.takeIf { state != null && it.tiles === state.tiles }?.pair
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private var timerJob: Job? = null
    private var winRevealJob: Job? = null
    // Held during the brief win-reveal delay so leaving the game or pausing settles it cleanly
    private var pendingWonState: GameState? = null
    private var blockedClearJob: Job? = null
    // Deals a new board
    private var dealJob: Job? = null
    // Computes a hint or a reshuffle
    private var actionJob: Job? = null
    // Looks for a dead end on mid-sized boards
    private var deadEndJob: Job? = null
    // Coalesces rapid saves per slot so quick matches do not queue overlapping writes
    private var regularSaveJob: Job? = null
    private var dailySaveJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepo.settingsFlow.distinctUntilChanged().collect { s ->
                _settings.value = s
                sounds.updateSettings(s)
            }
        }
        viewModelScope.launch {
            prefsRepo.statsFlow.collect { st ->
                _stats.value = st
            }
        }
        viewModelScope.launch {
            prefsRepo.savedGameFlow.collect { saved ->
                if (saved != null && DailyChallengeGenerator.isDailyId(saved.constellationId)) {
                    if (_savedDailyGame.value == null) _savedDailyGame.value = saved
                    _savedGame.value = null
                } else {
                    _savedGame.value = saved
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.savedDailyGameFlow.collect { saved ->
                _savedDailyGame.value = saved
            }
        }
    }

    private fun SavedGameState.toContinueInfo(): ContinueInfo = ContinueInfo(
        levelIndex = levelIndex,
        constellationName = ConstellationRepository.getById(constellationId).name,
        remainingTiles = tiles.count { !it.isRemoved },
        totalTiles = tiles.size,
        dailyDate = DailyChallengeGenerator.parseDailyDate(constellationId),
        constellationId = constellationId,
    )

    private fun currentRegularSnapshot(): SavedGameState? {
        val current = _gameState.value
        if (current != null && !current.isWon && current.remainingTilesCount > 0 &&
            !DailyChallengeGenerator.isDailyId(current.constellation.id)
        ) {
            return SavedGameState.fromGameState(current, _currentLevelIndex.value, _timerSeconds.value)
        }
        return _savedGame.value?.takeIf { it.tiles.any { tile -> !tile.isRemoved } }
    }

    private fun currentDailySnapshot(): SavedGameState? {
        val current = _gameState.value
        if (current != null && !current.isWon && current.remainingTilesCount > 0 &&
            DailyChallengeGenerator.isDailyId(current.constellation.id)
        ) {
            return SavedGameState.fromGameState(current, null, _timerSeconds.value)
        }
        return _savedDailyGame.value?.takeIf { it.tiles.any { tile -> !tile.isRemoved } }
    }

    private fun refreshToday() {
        val now = todayProvider()
        if (_today.value != now) {
            _today.value = now
        }
    }

    fun navigateTo(screen: Screen) {
        if (screen != Screen.Game) {
            settlePendingWin()
            pauseTimer()
            saveCurrentGame()
        }
        if (screen == Screen.MainMenu || screen == Screen.Stats || screen == Screen.DailyArchive) {
            refreshToday()
        }
        _currentScreen.value = screen
    }

    fun continueGame() {
        val current = _gameState.value
        val currentIsActive = current != null && !current.isWon && current.remainingTilesCount > 0
        val currentIsDaily = currentIsActive && DailyChallengeGenerator.isDailyId(current.constellation.id)

        // Follow continueInfo priority: resume the regular game first if one exists, else daily
        if (currentIsActive && !currentIsDaily) {
            _currentScreen.value = Screen.Game
            startTimer()
            return
        }
        val savedRegular = _savedGame.value?.takeIf { it.tiles.any { tile -> !tile.isRemoved } }
        if (savedRegular != null) {
            if (currentIsDaily) saveCurrentGame()
            restoreSavedGame(savedRegular)
            return
        }
        if (currentIsActive) {
            _currentScreen.value = Screen.Game
            startTimer()
            return
        }
        val savedDaily = _savedDailyGame.value?.takeIf { it.tiles.any { tile -> !tile.isRemoved } }
        if (savedDaily != null) {
            restoreSavedGame(savedDaily)
        }
    }

    private fun restoreSavedGame(saved: SavedGameState) {
        val restored = saved.toGameState()
        if (!restored.isWon && restored.remainingTilesCount > 0) {
            cancelPendingWork()
            _currentLevelIndex.value = saved.levelIndex
            _gameState.value = restored
            _timerSeconds.value = saved.timerSeconds
            _tutorialStepIndex.value = TutorialScript.resumeStepFor(restored)
            DailyChallengeGenerator.parseDailyDate(saved.constellationId)?.let {
                _archiveInitialDate.value = it
            }
            _currentScreen.value = Screen.Game
            startTimer()
            checkForDeadEnd(restored)
        }
    }

    fun startLevel(levelIndex: Int, tablet: Boolean = isTablet, replaceExisting: Boolean = false) {
        val constellation = ConstellationRepository.getLevel(levelIndex, tablet)
        val existing = currentRegularSnapshot()

        // Tapping the same in-progress level resumes where the player left off
        if (existing != null && existing.constellationId == constellation.id && existing.levelIndex == levelIndex) {
            val current = _gameState.value
            if (current != null && !current.isWon && current.remainingTilesCount > 0 &&
                current.constellation.id == constellation.id && _currentLevelIndex.value == levelIndex
            ) {
                _currentScreen.value = Screen.Game
                startTimer()
            } else {
                saveCurrentGame()
                restoreSavedGame(existing)
            }
            return
        }

        if (!replaceExisting && existing != null && existing.hasProgress()) {
            _pendingGameReplace.value = PendingGameReplace(
                existing = existing.toContinueInfo(),
                request = GameStartRequest.Level(levelIndex, tablet),
            )
            return
        }

        // Preserve any active Daily Challenge in its own slot before switching to a regular level
        if (_gameState.value?.let { DailyChallengeGenerator.isDailyId(it.constellation.id) } == true) {
            saveCurrentGame()
        }
        _pendingGameReplace.value = null
        _currentLevelIndex.value = levelIndex
        initGame(constellation, countAsNewGame = true)
        _currentScreen.value = Screen.Game
    }

    fun startConstellation(constellation: Constellation, replaceExisting: Boolean = false) {
        val existing = currentRegularSnapshot()

        // Tapping the same in-progress constellation resumes where the player left off
        if (existing != null && existing.constellationId == constellation.id) {
            val current = _gameState.value
            if (current != null && !current.isWon && current.remainingTilesCount > 0 &&
                current.constellation.id == constellation.id
            ) {
                _currentScreen.value = Screen.Game
                startTimer()
            } else {
                saveCurrentGame()
                restoreSavedGame(existing)
            }
            return
        }

        if (!replaceExisting && existing != null && existing.hasProgress()) {
            _pendingGameReplace.value = PendingGameReplace(
                existing = existing.toContinueInfo(),
                request = GameStartRequest.ConstellationBoard(constellation),
            )
            return
        }

        if (_gameState.value?.let { DailyChallengeGenerator.isDailyId(it.constellation.id) } == true) {
            saveCurrentGame()
        }
        _pendingGameReplace.value = null
        _currentLevelIndex.value = null
        initGame(constellation, countAsNewGame = true)
        _currentScreen.value = Screen.Game
    }

    /**
     * Starts (or resumes, if already in progress) the seed-based Daily Challenge for [date],
     * defaulting to today's calendar date.
     */
    fun startDailyChallenge(date: LocalDate? = null, replaceExisting: Boolean = false) {
        refreshToday()
        val targetDate = date ?: _today.value
        val targetId = DailyChallengeGenerator.dailyId(targetDate)
        val existing = currentDailySnapshot()

        // Tapping the same in-progress daily resumes where the player left off
        if (existing != null && existing.constellationId == targetId) {
            _archiveInitialDate.value = targetDate
            val current = _gameState.value
            if (current != null && !current.isWon && current.remainingTilesCount > 0 &&
                current.constellation.id == targetId
            ) {
                _currentScreen.value = Screen.Game
                startTimer()
            } else {
                saveCurrentGame()
                restoreSavedGame(existing)
            }
            return
        }

        if (!replaceExisting && existing != null && existing.hasProgress()) {
            _pendingGameReplace.value = PendingGameReplace(
                existing = existing.toContinueInfo(),
                request = GameStartRequest.Daily(targetDate),
            )
            return
        }

        // Preserve any active regular game in its own slot before switching to a Daily Challenge
        if (_gameState.value?.let { !DailyChallengeGenerator.isDailyId(it.constellation.id) } == true) {
            saveCurrentGame()
        }
        _pendingGameReplace.value = null
        _currentLevelIndex.value = null
        _archiveInitialDate.value = targetDate
        val constellation = DailyChallengeGenerator.generateConstellation(targetDate)
        initGame(
            constellation = constellation,
            countAsNewGame = true,
            random = DailyChallengeGenerator.dealRandomFor(targetDate),
        )
        _currentScreen.value = Screen.Game
    }

    fun confirmPendingGameReplace() {
        val pending = _pendingGameReplace.value ?: return
        _pendingGameReplace.value = null
        when (val req = pending.request) {
            is GameStartRequest.Level -> startLevel(req.levelIndex, req.tablet, replaceExisting = true)
            is GameStartRequest.ConstellationBoard -> startConstellation(req.constellation, replaceExisting = true)
            is GameStartRequest.Daily -> startDailyChallenge(req.date, replaceExisting = true)
        }
    }

    fun dismissPendingGameReplace() {
        _pendingGameReplace.value = null
    }

    /** Starts the next uncompleted Daily Challenge after the current daily board up to today. */
    fun playNextDaily() {
        val nextDate = nextUncompletedDailyDate.value ?: return
        startDailyChallenge(nextDate)
    }

    private fun cancelPendingWork() {
        // A pending win reveal or computation from the previous game must not overwrite the new one
        winRevealJob?.cancel()
        pendingWonState = null
        dealJob?.cancel()
        actionJob?.cancel()
        deadEndJob?.cancel()
        blockedClearJob?.cancel()
        _winnableRewind.value = null
        _undoPrompt.value = null
        _deadEndMove.value = null
    }

    /** Finalises a win whose reveal animation was still in flight, without playing its sound off-screen. */
    private fun settlePendingWin() {
        val won = pendingWonState ?: return
        pendingWonState = null
        winRevealJob?.cancel()
        _gameState.value = won
    }

    /**
     * Deals a new board for [constellation]. [countAsNewGame] is false when the player restarts
     * a game they have not finished, so that restarting does not count as another game played.
     */
    private fun initGame(
        constellation: Constellation,
        countAsNewGame: Boolean,
        random: Random = Random,
    ) {
        cancelPendingWork()
        pauseTimer()
        _gameState.value = null
        _tutorialStepIndex.value = null
        _timerSeconds.value = 0L

        dealJob = viewModelScope.launch {
            val state = withContext(computeDispatcher) {
                MahjongGameEngine.startNewGame(constellation, random = random)
            }
            val isTutorial = TutorialScript.isTutorial(state)
            _gameState.value = state
            _tutorialStepIndex.value = if (isTutorial) 0 else null
            startTimer()
            saveCurrentGame()
            if (countAsNewGame && !isTutorial) {
                prefsRepo.recordGameStarted()
            }
        }
    }

    private fun saveCurrentGame() {
        val current = _gameState.value ?: return
        if (current.isWon || current.remainingTilesCount == 0) return
        val saved = SavedGameState.fromGameState(current, _currentLevelIndex.value, _timerSeconds.value)
        if (DailyChallengeGenerator.isDailyId(saved.constellationId)) {
            _savedDailyGame.value = saved
            dailySaveJob?.cancel()
            dailySaveJob = viewModelScope.launch {
                prefsRepo.saveDailyGame(saved)
            }
        } else {
            _savedGame.value = saved
            regularSaveJob?.cancel()
            regularSaveJob = viewModelScope.launch {
                prefsRepo.saveGame(saved)
            }
        }
    }

    private fun clearSavedGameFor(constellationId: String) {
        if (DailyChallengeGenerator.isDailyId(constellationId)) {
            _savedDailyGame.value = null
            dailySaveJob?.cancel()
            dailySaveJob = viewModelScope.launch {
                prefsRepo.clearSavedDailyGame()
            }
        } else {
            _savedGame.value = null
            regularSaveJob?.cancel()
            regularSaveJob = viewModelScope.launch {
                prefsRepo.clearSavedGame()
            }
        }
    }

    fun onTileTapped(tileId: Int) {
        val current = _gameState.value ?: return
        // While the moves are being taken back one by one, the board isn't played on. Nor while
        // the stalemate panel is up: its shade stops taps, but screen readers still reach tiles.
        if (current.isWon || _goingBack.value || current.showsStalemate(_settings.value.warnDeadEnds)) return

        val step = currentTutorialStep
        if (step != null && !TutorialScript.isTapAllowed(step, tileId)) return

        val (tappedState, result) = MahjongGameEngine.handleTileTap(current, tileId)
        // Taking a pair off a board that can't be cleared doesn't make it clearable, and the last
        // winnable position is now one more move back. Only matters with early warnings off,
        // otherwise the stalemate panel keeps the tiles from being played.
        val newState = if (
            result is TileTapResult.Matched && current.isStalemate && !tappedState.isWon
        ) {
            rewindFor(current)?.let { _winnableRewind.value = WinnableRewind(tappedState.tiles, it + 1) }
            tappedState.copy(isStalemate = true)
        } else {
            tappedState
        }
        _gameState.value = newState

        if (step != null && TutorialScript.isStepComplete(step, result, newState)) {
            advanceTutorial()
        }

        when (result) {
            is TileTapResult.Blocked -> {
                sounds.playTileBlocked()
                blockedClearJob?.cancel()
                blockedClearJob = viewModelScope.launch {
                    delay(BLOCKED_FLASH_DURATION)
                    if (_gameState.value?.blockedTileId == result.tileId) {
                        _gameState.value = _gameState.value?.copy(blockedTileId = null)
                    }
                }
            }
            is TileTapResult.Selected -> {
                sounds.playTileSelect()
            }
            is TileTapResult.Deselected -> {
                sounds.playTileDeselect()
            }
            is TileTapResult.SelectionChanged -> {
                sounds.playTileSelect()
            }
            is TileTapResult.Matched -> {
                sounds.playTileSelect()
                if (!_settings.value.animationsEnabled) {
                    sounds.playTileMatch()
                }
                if (result.isWon) {
                    onGameWon(newState)
                } else {
                    saveCurrentGame()
                    checkForDeadEnd(newState)
                }
            }
        }
    }

    private fun onGameWon(wonState: GameState) {
        pauseTimer()
        clearSavedGameFor(wonState.constellation.id)
        val constellationId = wonState.constellation.id
        val dailyDate = DailyChallengeGenerator.parseDailyDate(constellationId)
        val gameResult = GameResult(
            constellationId = constellationId,
            levelIndex = _currentLevelIndex.value,
            isTabletLevel = ConstellationRepository.isTabletLevel(constellationId),
            timeSeconds = _timerSeconds.value,
            isAssisted = wonState.isAssisted,
            isTutorial = TutorialScript.isTutorial(wonState),
            movesCount = wonState.movesCount,
        )
        // From the stats as they were before this win is recorded
        _winSummary.value = when {
            gameResult.isTutorial -> null
            dailyDate != null -> _stats.value.dailyWinSummary(
                date = dailyDate,
                timeSeconds = gameResult.timeSeconds,
                isAssisted = gameResult.isAssisted,
                movesCount = gameResult.movesCount,
                today = _today.value,
            )
            else -> _stats.value.winSummary(constellationId, gameResult.timeSeconds, gameResult.isAssisted)
        }
        viewModelScope.launch {
            prefsRepo.recordGameWon(gameResult)
        }
        val revealDelayMs = _settings.value.animationSpeed.scaleDuration(WIN_REVEAL_DELAY_MS)
        if (revealDelayMs <= 0L) {
            pendingWonState = null
            _gameState.value = wonState
            sounds.playWin()
        } else {
            // Keep isWon false briefly so the final pair has time to animate smashing
            pendingWonState = wonState
            _gameState.value = wonState.copy(isWon = false)
            winRevealJob = viewModelScope.launch {
                delay(revealDelayMs.milliseconds)
                pendingWonState = null
                _gameState.value = wonState
                sounds.playWin()
            }
        }
    }

    fun playTileMatch() {
        sounds.playTileMatch()
    }

    fun advanceTutorial() {
        val index = _tutorialStepIndex.value ?: return
        _tutorialStepIndex.value = (index + 1).takeIf { it < TutorialScript.steps.size }
    }

    /**
     * Takes back the last move. If the game is known to be a dead end that one move back doesn't
     * escape (possible when early warnings are off), the player is first asked whether to go back
     * to the last winnable position instead, see [undoPrompt].
     */
    fun undo() {
        // Undo and hints would get in the way of the guided tutorial steps
        if (_tutorialStepIndex.value != null || _goingBack.value) return
        val current = _gameState.value ?: return
        if (current.isWon || current.remainingTilesCount == 0 || current.moveHistory.isEmpty()) return
        val movesBack = rewindFor(current)
        if (current.isStalemate && movesBack != null && movesBack > 1) {
            _undoPrompt.value = movesBack
            return
        }
        undoSingleMove()
    }

    /** Takes back just the last move, also when that doesn't escape a dead end. */
    fun undoSingleMove() {
        _undoPrompt.value = null
        if (_tutorialStepIndex.value != null || _goingBack.value) return
        val current = _gameState.value ?: return
        if (!current.isWon && current.remainingTilesCount > 0 && current.moveHistory.isNotEmpty()) {
            actionJob?.cancel()
            val updated = MahjongGameEngine.undo(current)
            _gameState.value = updated
            saveCurrentGame()
            sounds.playTileSelect()
            checkForDeadEnd(updated)
        }
    }

    fun dismissUndoPrompt() {
        _undoPrompt.value = null
    }

    /**
     * Takes back as many moves as needed to reach a position that can still be won. Offered when
     * the player hits a dead end, where undoing a single move often doesn't help.
     *
     * The moves are taken back one after the other, so the player sees the tiles return, and
     * the pair that led into the dead end is pointed out at the end ([deadEndPair]). It all
     * counts as a single undo.
     */
    fun undoToWinnable() {
        _undoPrompt.value = null
        if (_tutorialStepIndex.value != null) return
        val requested = _gameState.value ?: return
        if (requested.isWon || requested.moveHistory.isEmpty() || actionJob?.isActive == true) return
        _goingBack.value = true
        actionJob = viewModelScope.launch {
            try {
                // The background search may be finding the way back right now: wait for it
                // rather than run the same search twice
                deadEndJob?.join()
                val current = _gameState.value?.takeIf { it.tiles === requested.tiles } ?: return@launch
                val known = rewindFor(current)
                val steps = withContext(computeDispatcher) {
                    val moves = known
                        ?: (current.moveHistory.size - MahjongGameEngine.undoToWinnable(current).moveHistory.size)
                    MahjongGameEngine.rewind(current, moves)
                }
                if (steps.isEmpty() || _gameState.value !== current) return@launch
                deadEndJob?.cancel()
                playRewind(steps)
                // The pair taken back last is the one whose removal led into the dead end
                val deadEndMove = current.moveHistory[current.moveHistory.size - steps.size]
                _deadEndMove.value = DeadEndMove(steps.last().tiles, deadEndMove.tileId1 to deadEndMove.tileId2)
                saveCurrentGame()
            } finally {
                _goingBack.value = false
            }
        }
    }

    /**
     * Shows the positions of [steps] one after the other, the tiles of each pair flying back to
     * their places, or just the last one without animations.
     */
    private suspend fun playRewind(steps: List<GameState>) {
        val speed = _settings.value.animationSpeed
        if (_settings.value.animationsEnabled && steps.size > 1) {
            val basePause = (REWIND_DURATION_MS / steps.size).coerceIn(REWIND_STEP_MIN_MS, REWIND_STEP_MAX_MS)
            val pause = speed.scaleDuration(basePause)
            for (step in steps.dropLast(1)) {
                // Only the last position counts; on the way there the stalemate panel makes way
                _gameState.value = step.copy(isStalemate = false)
                sounds.playTileSelect()
                delay(pause.milliseconds)
            }
        }
        _gameState.value = steps.last()
        sounds.playTileSelect()
    }

    /** The moves back to the last winnable position, if already found for the board of [state]. */
    private fun rewindFor(state: GameState): Int? =
        _winnableRewind.value?.takeIf { it.tiles === state.tiles }?.moves

    /**
     * The engine only searches small boards for dead ends after every move. Bigger boards are
     * searched here in the background, so a dead end shows up closer to the move that caused it:
     * mid-sized ones right away, big ones once the player pauses, with a far longer search.
     * Once a dead end is known, this also finds how far back the last winnable position lies.
     */
    private fun checkForDeadEnd(state: GameState) {
        deadEndJob?.cancel()
        if (state.isWon || state.remainingTilesCount == 0) return
        deadEndJob = viewModelScope.launch {
            if (!state.isStalemate) {
                val isBig = state.remainingTilesCount > BACKGROUND_DEAD_END_MAX_TILES
                // Most moves follow each other quickly; the next move cancels this anyway
                if (isBig) delay(BIG_BOARD_DEAD_END_IDLE_DELAY)
                val isDeadEnd = withContext(computeDispatcher) {
                    MahjongGameEngine.isDeadEnd(
                        state,
                        maxStates = if (isBig) {
                            BIG_BOARD_DEAD_END_MAX_STATES
                        } else {
                            MahjongGameEngine.BACKGROUND_DEAD_END_MAX_STATES
                        },
                    ) { isActive }
                }
                if (!isDeadEnd) return@launch
                // Selecting tiles meanwhile is fine, but if the board itself changed the result is
                // outdated; the check started for the new board covers it
                val current = _gameState.value ?: return@launch
                if (current.tiles !== state.tiles) return@launch
                _gameState.value = if (_settings.value.warnDeadEnds) {
                    current.copy(isStalemate = true, selectedTileId = null, hintPair = null)
                } else {
                    // Play goes on undisturbed; the dead end is only remembered for Undo
                    current.copy(isStalemate = true)
                }
            }
            findWinnableRewind(state)
        }
    }

    private suspend fun findWinnableRewind(state: GameState) {
        if (state.moveHistory.isEmpty() || rewindFor(state) != null) return
        _searchingWayBackFor.value = state.tiles
        val target = try {
            withContext(computeDispatcher) {
                // Stops once the board has moved on (e.g. reshuffled) and the job is cancelled
                MahjongGameEngine.undoToWinnable(state) { isActive }
            }
        } finally {
            // A search started for a newer board meanwhile keeps its mark
            if (_searchingWayBackFor.value === state.tiles) _searchingWayBackFor.value = null
        }
        if (_gameState.value?.tiles !== state.tiles) return
        _winnableRewind.value = WinnableRewind(state.tiles, state.moveHistory.size - target.moveHistory.size)
    }

    fun requestHint() {
        if (_tutorialStepIndex.value != null) return
        runAction { current ->
            MahjongGameEngine.requestHint(current).takeIf { it.hintPair != null }
        }
    }

    fun reshuffle() {
        runAction { current -> MahjongGameEngine.reshuffleRemaining(current) }
    }

    /**
     * Computes a new state off the main thread. The result is dropped if the game changed in the
     * meantime (e.g. the player tapped a tile), and further requests are ignored while one runs.
     */
    private fun runAction(compute: (GameState) -> GameState?) {
        val current = _gameState.value ?: return
        if (current.isWon || current.remainingTilesCount == 0 || actionJob?.isActive == true) return
        actionJob = viewModelScope.launch {
            val updated = withContext(computeDispatcher) { compute(current) } ?: return@launch
            if (_gameState.value !== current) return@launch
            // A dead-end search still running for the old board is of no use anymore
            if (updated.tiles !== current.tiles) deadEndJob?.cancel()
            _gameState.value = updated
            saveCurrentGame()
            sounds.playTileSelect()
        }
    }

    fun restartGame() {
        val current = _gameState.value ?: return
        // Playing again after finishing is a new game; restarting an unfinished one is not
        val isFinished = current.remainingTilesCount == 0
        val dailyDate = DailyChallengeGenerator.parseDailyDate(current.constellation.id)
        val dealRandom = if (dailyDate != null) {
            DailyChallengeGenerator.dealRandomFor(dailyDate)
        } else {
            Random
        }
        initGame(current.constellation, countAsNewGame = isFinished, random = dealRandom)
    }

    fun playNextLevel() {
        val currentLevel = _currentLevelIndex.value ?: return
        val current = _gameState.value ?: return
        // Stay in the level set of the game just played, even if the window size changed meanwhile
        val tablet = if (currentLevel == ConstellationRepository.TUTORIAL_LEVEL) {
            isTablet
        } else {
            ConstellationRepository.isTabletLevel(current.constellation.id)
        }
        if (currentLevel < ConstellationRepository.getTotalLevels(tablet)) {
            startLevel(currentLevel + 1, tablet)
        }
    }

    fun updateSettings(newSettings: GameSettings) {
        viewModelScope.launch {
            prefsRepo.updateSettings(newSettings)
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000.milliseconds)
                if (isTimerRunning()) {
                    _timerSeconds.value += 1
                }
            }
        }
    }

    /**
     * The clock only runs while the player can actually play: not in menus, not while the
     * stalemate dialog is open, not after winning, and never in the tutorial.
     */
    private fun isTimerRunning(): Boolean {
        val state = _gameState.value ?: return false
        return _currentScreen.value == Screen.Game &&
            state.isPlaying &&
            !state.isWon &&
            !state.showsStalemate(_settings.value.warnDeadEnds) &&
            state.remainingTilesCount > 0 &&
            !TutorialScript.isTutorial(state)
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun onResume() {
        refreshToday()
        sounds.onResume()
        if (_currentScreen.value == Screen.Game && _gameState.value?.isWon == false) {
            startTimer()
        }
    }

    fun onPause() {
        settlePendingWin()
        pauseTimer()
        saveCurrentGame()
        sounds.onPause()
    }

    override fun onCleared() {
        super.onCleared()
        sounds.release()
    }

    companion object {
        private val BLOCKED_FLASH_DURATION = 350.milliseconds

        // Boards up to this size are searched for dead ends right after every move
        private const val BACKGROUND_DEAD_END_MAX_TILES = 48
        // Bigger ones once the player pauses, with a longer search that stops at the next move
        private val BIG_BOARD_DEAD_END_IDLE_DELAY = 1500.milliseconds
        private const val BIG_BOARD_DEAD_END_MAX_STATES = 300_000
        // Going back to a winnable position takes about this long, however many moves it is,
        // but each pair gets at least a glimpse and no more than a short beat
        private const val REWIND_DURATION_MS = 1800L
        private const val REWIND_STEP_MIN_MS = 70L
        private const val REWIND_STEP_MAX_MS = 320L
        // The board's match animation (600 ms) plus a short pause before the win dialog, at normal speed
        private const val WIN_REVEAL_DELAY_MS = 780L

        val Factory = viewModelFactory {
            initializer {
                val application: Application = checkNotNull(this[APPLICATION_KEY])
                MahjongViewModel(
                    prefsRepo = PreferencesRepository(application),
                    sounds = AudioManager(application),
                    isTabletProvider = {
                        application.resources.configuration.smallestScreenWidthDp >= 600
                    },
                )
            }
        }
    }
}
