package com.vortessence.mahjong.data.model

import androidx.annotation.StringRes
import com.vortessence.mahjong.R
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class TableSurface(@param:StringRes val labelRes: Int, @param:StringRes val descriptionRes: Int) {
    GREEN_MAT(R.string.surface_green_mat, R.string.surface_green_mat_description),
    BLUE_MAT(R.string.surface_blue_mat, R.string.surface_blue_mat_description),
    LEATHER_MAT(R.string.surface_leather_mat, R.string.surface_leather_mat_description),
    CARD_TABLE(R.string.surface_card_table, R.string.surface_card_table_description),
}

/** Light or dark colours for the menus and dialogs; the table itself looks the same in both. */
enum class DarkMode(@param:StringRes val labelRes: Int) {
    SYSTEM(R.string.settings_dark_mode_system),
    LIGHT(R.string.settings_dark_mode_light),
    DARK(R.string.settings_dark_mode_dark),
}

/** How fast animations play, or off altogether. */
enum class AnimationSpeed(
    @param:StringRes val labelRes: Int,
    /** Multiplier for normal-speed durations; 0 turns animations off. */
    val durationScale: Float,
) {
    OFF(R.string.settings_animation_speed_off, 0f),
    SLOW(R.string.settings_animation_speed_slow, 1.5f),
    NORMAL(R.string.settings_animation_speed_normal, 1.0f),
    FAST(R.string.settings_animation_speed_fast, 0.5f);

    fun scaleDuration(normalMs: Int): Int = (normalMs * durationScale).roundToInt()
    fun scaleDuration(normalMs: Long): Long = (normalMs * durationScale).roundToLong()
}

@Suppress("unused")
typealias AppTheme = TableSurface

data class GameSettings(
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 1.0f,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.4f,
    val autoZoomEnabled: Boolean = true,
    /** The clock while playing. Off by default, as a ticking clock can feel stressful; times are recorded either way. */
    val showTimer: Boolean = false,
    val highlightFreeTiles: Boolean = false,
    /**
     * Stop the game as soon as the remaining tiles can no longer all be cleared, even while pairs
     * are left. When off, play goes on until no pair is left, and Undo offers to go back to the
     * last winnable position instead.
     */
    val warnDeadEnds: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val vibrationEnabled: Boolean = true,
    val showCornerIndex: Boolean = false,
    /** Warm lamp light on the table and the tiles. */
    val lampLightingEnabled: Boolean = true,
    /** Tiles with signs of years of use. */
    val wornTilesEnabled: Boolean = false,
    val tileSet: TileSet = TileSet.Default,
    /** Index into the colour variants of [tileSet]; out of range falls back to the first one. */
    val tileColorway: Int = 0,
    val tableSurface: TableSurface = TableSurface.GREEN_MAT,
    val darkMode: DarkMode = DarkMode.SYSTEM,
) {
    val animationsEnabled: Boolean get() = animationSpeed != AnimationSpeed.OFF
    val theme: TableSurface get() = tableSurface
}
