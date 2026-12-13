package com.vortessence.mahjong.engine

import java.time.LocalDate
import kotlin.random.Random

/**
 * Deterministic, platform- and Kotlin-version-independent SplitMix64 PRNG extending
 * [kotlin.random.Random] so it can be passed directly into [BoardSolvabilityGenerator] and
 * Kotlin collection shuffles.
 *
 * Pinning the algorithm guarantees that every player in the world receives the exact same
 * Daily Challenge board shape and tile deal for a given [LocalDate], regardless of device
 * architecture, Android version, or stdlib updates.
 */
class DailySeedRandom(seed: Long) : Random() {

    private var state: Long = seed

    override fun nextLong(): Long {
        state += INCREMENT
        return mix64(state)
    }

    override fun nextInt(): Int = (nextLong() ushr 32).toInt()

    override fun nextBits(bitCount: Int): Int {
        if (bitCount <= 0) return 0
        if (bitCount >= 32) return nextInt()
        return (nextLong() ushr (64 - bitCount)).toInt()
    }

    companion object {
        private val INCREMENT: Long = 0x9E3779B97F4A7C15uL.toLong()
        private val MUL_1: Long = 0xBF58476D1CE4E5B9uL.toLong()
        private val MUL_2: Long = 0x94D049BB133111EBuL.toLong()
        private val VERSION_MUL: Long = 0x517CC1B727220A95uL.toLong()

        /** Fixed application salt ("VORTMAHJ" in ASCII). */
        private const val APP_SALT: Long = 0x564F5254_4D41484AL

        /** Independent substream domain for procedural board shapes ("SHAPE_V1"). */
        const val DOMAIN_SHAPE: Long = 0x53484150_455F5631L

        /** Independent substream domain for dealing tiles onto a shape ("DEAL_V1\0"). */
        const val DOMAIN_DEAL: Long = 0x4445414C_5F563100L

        /** Independent substream domain for daily titles/metadata ("META_V1\0"). */
        const val DOMAIN_META: Long = 0x4D455441_5F563100L

        /** SplitMix64 avalanche finalizer. */
        fun mix64(value: Long): Long {
            var z = value
            z = (z xor (z ushr 30)) * MUL_1
            z = (z xor (z ushr 27)) * MUL_2
            return z xor (z ushr 31)
        }

        /**
         * Derives a canonical 64-bit seed from a calendar [date], independent of timezone,
         * locale, or `String.hashCode()`.
         */
        fun seedFor(date: LocalDate, domain: Long, version: Int = 1): Long {
            val packedDate = (date.year.toLong() shl 16) or
                (date.monthValue.toLong() shl 8) or
                date.dayOfMonth.toLong()
            val mixed = packedDate xor APP_SALT xor domain xor (version.toLong() * VERSION_MUL)
            return mix64(mixed + INCREMENT)
        }

        /** Creates a [DailySeedRandom] seeded for [date] and [domain]. */
        fun forDate(date: LocalDate, domain: Long, version: Int = 1): DailySeedRandom =
            DailySeedRandom(seedFor(date, domain, version))
    }
}
