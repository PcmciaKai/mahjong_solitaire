package com.vortessence.mahjong.data.model

import androidx.annotation.StringRes

/**
 * A themed group of progressive levels in Levels mode.
 *
 * Keeping levels organized into chapters lets new chapters be appended without shifting existing
 * players' level numbers or breaking saved progress.
 */
data class Chapter(
    val number: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    val constellations: List<Constellation>,
)
