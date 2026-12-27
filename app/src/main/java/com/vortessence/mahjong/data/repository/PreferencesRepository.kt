package com.vortessence.mahjong.data.repository

import android.content.Context
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vortessence.mahjong.data.model.AnimationSpeed
import com.vortessence.mahjong.data.model.DailyCompletion
import com.vortessence.mahjong.data.model.DailyStats
import com.vortessence.mahjong.data.model.DarkMode
import com.vortessence.mahjong.data.model.GameSettings
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.data.model.SavedGameState
import com.vortessence.mahjong.data.model.TableSurface
import com.vortessence.mahjong.data.model.TileSet
import com.vortessence.mahjong.data.model.isBetterTime
import com.vortessence.mahjong.engine.DailyChallengeGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mahjong_preferences")

/**
 * Outcome of a won game, as recorded in the statistics.
 */
data class GameResult(
    val constellationId: String,
    val levelIndex: Int?,
    // Which level set [levelIndex] refers to
    val isTabletLevel: Boolean,
    val timeSeconds: Long,
    // Hints, undos or reshuffles were used
    val isAssisted: Boolean,
    // The tutorial is not counted in games played/completed and has no best time
    val isTutorial: Boolean,
    val movesCount: Int = 0,
)

/**
 * Persistent storage for settings, statistics and in-progress games.
 * Regular games (levels and constellations) and Daily Challenges each have their own save slot so
 * switching between modes never overwrites the other.
 */
interface GameRepository {
    val settingsFlow: Flow<GameSettings>
    val statsFlow: Flow<GameStats>
    val savedGameFlow: Flow<SavedGameState?>
    val savedDailyGameFlow: Flow<SavedGameState?>
    suspend fun updateSettings(settings: GameSettings)
    suspend fun recordGameStarted()
    suspend fun recordGameWon(result: GameResult)
    suspend fun saveGame(savedState: SavedGameState)
    suspend fun clearSavedGame()
    suspend fun saveDailyGame(savedState: SavedGameState)
    suspend fun clearSavedDailyGame()
}

class PreferencesRepository(private val context: Context) : GameRepository {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val AUTO_ZOOM = booleanPreferencesKey("auto_zoom")
        val SHOW_TIMER = booleanPreferencesKey("show_timer")
        val HIGHLIGHT_FREE_TILES = booleanPreferencesKey("highlight_free_tiles")
        val WARN_DEAD_ENDS = booleanPreferencesKey("warn_dead_ends")
        val ANIMATIONS = booleanPreferencesKey("animations")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val VIBRATION = booleanPreferencesKey("vibration")
        val SHOW_CORNER_INDEX = booleanPreferencesKey("show_corner_index")
        val LAMP_LIGHTING = booleanPreferencesKey("lamp_lighting")
        val WORN_TILES = booleanPreferencesKey("worn_tiles")
        val TILE_SET = stringPreferencesKey("tile_set")
        val TILE_COLORWAY = intPreferencesKey("tile_colorway")
        // Holds the table surface in old versions, kept in sync for them; see DARK_MODE for light/dark
        val THEME = stringPreferencesKey("theme")
        val DARK_MODE = stringPreferencesKey("dark_mode")

        val GAMES_PLAYED = intPreferencesKey("games_played")
        val GAMES_COMPLETED = intPreferencesKey("games_completed")
        // Phone level progress; also the shared progress of app versions before 1.2.5
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val HIGHEST_LEVEL_TABLET = intPreferencesKey("highest_level_tablet")
        val COMPLETED_CONSTELLATIONS = stringSetPreferencesKey("completed_constellations")
        // format: "id1:120,id2:85:a" where a trailing ":a" marks a time set with assists
        val BEST_TIMES = stringPreferencesKey("best_times")
        // format: "2026-12-13:142:48,2026-12-12:195:52:a"
        val DAILY_COMPLETIONS = stringPreferencesKey("daily_completions")
        val SAVED_GAME = stringPreferencesKey("saved_game")
        val SAVED_DAILY_GAME = stringPreferencesKey("saved_daily_game")
        val TABLE_SURFACE = stringPreferencesKey("table_surface")
    }

    /** True when "Animator duration scale" in the developer options is set to "Animation off". */
    private fun isSystemAnimationScaleZero(): Boolean =
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

    /** Fallback when no in-app animation speed has been chosen yet. */
    private fun defaultAnimationSpeed(prefs: Preferences): AnimationSpeed = when {
        isSystemAnimationScaleZero() || (prefs[Keys.ANIMATIONS] == false) -> AnimationSpeed.OFF
        else -> AnimationSpeed.NORMAL
    }

    private data class BestTime(val seconds: Long, val isAssisted: Boolean)

    private fun parseBestTimes(raw: String): MutableMap<String, BestTime> {
        val result = mutableMapOf<String, BestTime>()
        if (raw.isEmpty()) return result
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size in 2..3) {
                parts[1].toLongOrNull()?.let { seconds ->
                    result[parts[0]] = BestTime(seconds, isAssisted = parts.getOrNull(2) == "a")
                }
            }
        }
        return result
    }

    private fun formatBestTimes(times: Map<String, BestTime>): String =
        times.entries.joinToString(",") { (id, best) ->
            if (best.isAssisted) "$id:${best.seconds}:a" else "$id:${best.seconds}"
        }

    override val settingsFlow: Flow<GameSettings> = context.dataStore.data.map { prefs ->
        val surfaceStr = prefs[Keys.TABLE_SURFACE] ?: prefs[Keys.THEME] ?: TableSurface.GREEN_MAT.name
        val surface = when (surfaceStr) {
            // Earlier versions had a blue automatic table; walnut and other removed surfaces fall
            // through to the green mat below
            "AUTOMATIC_TABLE" -> TableSurface.BLUE_MAT
            "DARK" -> TableSurface.GREEN_MAT
            else -> try {
                TableSurface.valueOf(surfaceStr)
            } catch (_: Exception) {
                TableSurface.GREEN_MAT
            }
        }

        val defaultSpeed = defaultAnimationSpeed(prefs)
        val animationSpeed = prefs[Keys.ANIMATION_SPEED]
            ?.let { name -> AnimationSpeed.entries.firstOrNull { it.name == name } }
            ?: defaultSpeed

        GameSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 1.0f,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.4f,
            autoZoomEnabled = prefs[Keys.AUTO_ZOOM] ?: true,
            showTimer = prefs[Keys.SHOW_TIMER] ?: false,
            highlightFreeTiles = prefs[Keys.HIGHLIGHT_FREE_TILES] ?: false,
            warnDeadEnds = prefs[Keys.WARN_DEAD_ENDS] ?: true,
            animationSpeed = animationSpeed,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            showCornerIndex = prefs[Keys.SHOW_CORNER_INDEX] ?: false,
            lampLightingEnabled = prefs[Keys.LAMP_LIGHTING] ?: true,
            wornTilesEnabled = prefs[Keys.WORN_TILES] ?: false,
            tileSet = prefs[Keys.TILE_SET]
                ?.let { name -> TileSet.entries.firstOrNull { it.name == name } }
                ?: TileSet.Default,
            tileColorway = prefs[Keys.TILE_COLORWAY] ?: 0,
            tableSurface = surface,
            darkMode = prefs[Keys.DARK_MODE]
                ?.let { name -> DarkMode.entries.firstOrNull { it.name == name } }
                ?: DarkMode.SYSTEM,
        )
    }

    override val statsFlow: Flow<GameStats> = context.dataStore.data.map { prefs ->
        val played = prefs[Keys.GAMES_PLAYED] ?: 0
        val completed = prefs[Keys.GAMES_COMPLETED] ?: 0
        val highest = prefs[Keys.HIGHEST_LEVEL] ?: 1
        // Tablets used the shared counter before it was split, so fall back to it
        val highestTablet = prefs[Keys.HIGHEST_LEVEL_TABLET] ?: highest
        val completedSet = prefs[Keys.COMPLETED_CONSTELLATIONS] ?: emptySet()
        val bestTimes = parseBestTimes(prefs[Keys.BEST_TIMES] ?: "")
        val dailyCompletions = DailyStats.parse(prefs[Keys.DAILY_COMPLETIONS] ?: "")

        GameStats(
            gamesPlayed = played,
            gamesCompleted = completed,
            highestLevelReached = highest,
            highestTabletLevelReached = highestTablet,
            bestTimes = bestTimes.mapValues { it.value.seconds },
            assistedBestTimes = bestTimes.filterValues { it.isAssisted }.keys,
            completedConstellations = completedSet,
            dailyStats = DailyStats(dailyCompletions),
        )
    }

    override suspend fun updateSettings(settings: GameSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.SOUND_VOLUME] = settings.soundVolume
            prefs[Keys.MUSIC_ENABLED] = settings.musicEnabled
            prefs[Keys.MUSIC_VOLUME] = settings.musicVolume
            prefs[Keys.AUTO_ZOOM] = settings.autoZoomEnabled
            prefs[Keys.SHOW_TIMER] = settings.showTimer
            prefs[Keys.HIGHLIGHT_FREE_TILES] = settings.highlightFreeTiles
            prefs[Keys.WARN_DEAD_ENDS] = settings.warnDeadEnds
            // Only pin an explicit speed once the player picks one, so toggling unrelated settings
            // still lets Android's "Remove animations" (0x scale) turn animations off automatically
            if (prefs[Keys.ANIMATION_SPEED] != null || settings.animationSpeed != defaultAnimationSpeed(prefs)) {
                prefs[Keys.ANIMATION_SPEED] = settings.animationSpeed.name
                prefs[Keys.ANIMATIONS] = settings.animationsEnabled
            }
            prefs[Keys.VIBRATION] = settings.vibrationEnabled
            prefs[Keys.SHOW_CORNER_INDEX] = settings.showCornerIndex
            prefs[Keys.LAMP_LIGHTING] = settings.lampLightingEnabled
            prefs[Keys.WORN_TILES] = settings.wornTilesEnabled
            prefs[Keys.TILE_SET] = settings.tileSet.name
            prefs[Keys.TILE_COLORWAY] = settings.tileColorway
            prefs[Keys.TABLE_SURFACE] = settings.tableSurface.name
            prefs[Keys.THEME] = settings.tableSurface.name
            prefs[Keys.DARK_MODE] = settings.darkMode.name
        }
    }

    override suspend fun recordGameStarted() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.GAMES_PLAYED] ?: 0
            prefs[Keys.GAMES_PLAYED] = current + 1
        }
    }

    override suspend fun recordGameWon(result: GameResult) {
        context.dataStore.edit { prefs ->
            if (!result.isTutorial) {
                val completed = prefs[Keys.GAMES_COMPLETED] ?: 0
                prefs[Keys.GAMES_COMPLETED] = completed + 1
            }

            // Level progression, tracked per level set
            val levelIndex = result.levelIndex
            if (levelIndex != null) {
                val legacyHighest = prefs[Keys.HIGHEST_LEVEL] ?: 1
                val key = if (result.isTabletLevel) Keys.HIGHEST_LEVEL_TABLET else Keys.HIGHEST_LEVEL
                val currentHighest = prefs[key] ?: legacyHighest
                if (levelIndex >= currentHighest) {
                    prefs[key] = levelIndex + 1
                }
            }

            val dailyDate = DailyChallengeGenerator.parseDailyDate(result.constellationId)
            if (dailyDate != null) {
                val existing = DailyStats(DailyStats.parse(prefs[Keys.DAILY_COMPLETIONS] ?: ""))
                val updated = existing.record(
                    DailyCompletion(
                        date = dailyDate,
                        timeSeconds = result.timeSeconds,
                        movesCount = result.movesCount,
                        isAssisted = result.isAssisted,
                    ),
                )
                prefs[Keys.DAILY_COMPLETIONS] = DailyStats.format(updated.completions)
            } else {
                // Completed set (catalog constellations only)
                val completedSet = (prefs[Keys.COMPLETED_CONSTELLATIONS] ?: emptySet()).toMutableSet()
                completedSet.add(result.constellationId)
                prefs[Keys.COMPLETED_CONSTELLATIONS] = completedSet

                // Best times: an unassisted time always beats an assisted one
                if (!result.isTutorial) {
                    val bestTimes = parseBestTimes(prefs[Keys.BEST_TIMES] ?: "")
                    val new = BestTime(result.timeSeconds, result.isAssisted)
                    val existing = bestTimes[result.constellationId]
                    val isBetter = isBetterTime(
                        seconds = new.seconds,
                        isAssisted = new.isAssisted,
                        bestSeconds = existing?.seconds,
                        bestIsAssisted = existing?.isAssisted ?: false,
                    )
                    if (isBetter) {
                        bestTimes[result.constellationId] = new
                    }
                    prefs[Keys.BEST_TIMES] = formatBestTimes(bestTimes)
                }
            }
        }
    }

    override val savedGameFlow: Flow<SavedGameState?> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.SAVED_GAME] ?: ""
        if (raw.isEmpty()) return@map null
        val saved = SavedGameState.deserialize(raw) ?: return@map null
        // Older versions stored daily saves in SAVED_GAME; route those to savedDailyGameFlow instead
        saved.takeUnless { DailyChallengeGenerator.isDailyId(it.constellationId) }
    }

    override val savedDailyGameFlow: Flow<SavedGameState?> = context.dataStore.data.map { prefs ->
        val dailyRaw = prefs[Keys.SAVED_DAILY_GAME] ?: ""
        if (dailyRaw.isNotEmpty()) {
            return@map SavedGameState.deserialize(dailyRaw)
        }
        val legacyRaw = prefs[Keys.SAVED_GAME] ?: ""
        if (legacyRaw.isEmpty()) return@map null
        val legacy = SavedGameState.deserialize(legacyRaw) ?: return@map null
        legacy.takeIf { DailyChallengeGenerator.isDailyId(it.constellationId) }
    }

    override suspend fun saveGame(savedState: SavedGameState) {
        context.dataStore.edit { prefs ->
            migrateLegacyDailySaveIfNeeded(prefs)
            prefs[Keys.SAVED_GAME] = savedState.serialize()
        }
    }

    override suspend fun clearSavedGame() {
        context.dataStore.edit { prefs ->
            migrateLegacyDailySaveIfNeeded(prefs)
            prefs.remove(Keys.SAVED_GAME)
        }
    }

    /**
     * Older app versions stored Daily Challenge saves in [Keys.SAVED_GAME]. Copy any such save
     * into [Keys.SAVED_DAILY_GAME] before modifying [Keys.SAVED_GAME] so starting a regular game
     * after upgrading never destroys a pre-existing Daily Challenge save.
     */
    private fun migrateLegacyDailySaveIfNeeded(prefs: androidx.datastore.preferences.core.MutablePreferences) {
        if (!prefs[Keys.SAVED_DAILY_GAME].isNullOrEmpty()) return
        val legacyRaw = prefs[Keys.SAVED_GAME] ?: return
        val legacy = SavedGameState.deserialize(legacyRaw) ?: return
        if (DailyChallengeGenerator.isDailyId(legacy.constellationId)) {
            prefs[Keys.SAVED_DAILY_GAME] = legacyRaw
        }
    }

    override suspend fun saveDailyGame(savedState: SavedGameState) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAVED_DAILY_GAME] = savedState.serialize()
            // Clean up any legacy daily save left in the regular slot from older app versions
            val legacy = prefs[Keys.SAVED_GAME]?.let { SavedGameState.deserialize(it) }
            if (legacy != null && DailyChallengeGenerator.isDailyId(legacy.constellationId)) {
                prefs.remove(Keys.SAVED_GAME)
            }
        }
    }

    override suspend fun clearSavedDailyGame() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_DAILY_GAME)
            val legacy = prefs[Keys.SAVED_GAME]?.let { SavedGameState.deserialize(it) }
            if (legacy != null && DailyChallengeGenerator.isDailyId(legacy.constellationId)) {
                prefs.remove(Keys.SAVED_GAME)
            }
        }
    }
}
