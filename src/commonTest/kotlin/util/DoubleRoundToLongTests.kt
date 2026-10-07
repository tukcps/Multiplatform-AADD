package util

import io.github.tukcps.aadd.util.roundToLong
import io.github.tukcps.aadd.util.toDouble
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.bounds.LongBound
import io.github.tukcps.aadd.values.bounds.LongBound.Finite
import io.github.tukcps.aadd.values.real.rounding.Rounding
import io.github.tukcps.aadd.values.real.rounding.Rounding.*
import kotlin.math.pow
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Black-box tests for [io.github.tukcps.aadd.util.roundToLong], exercised through the public
 * [DoubleBound.roundToLong] / [Double.roundToLong] API. */
class DoubleRoundToLongTests {

    companion object {
        /**
         * Asserts the result of every [fractionRounding] mode for a value with a fractional part.
         * [nearest], [down] and [up] are the round-to-nearest-even, floor and ceiling results.
         */
        private fun assertRounds(v: Double, nearest: Long, down: Long, up: Long) {
            fun check(r: Rounding, expected: Long) =
                assertEquals(Finite(expected), v.roundToLong(r), "$v rounded $r")

            check(NEAREST, nearest)
            check(DOWN, down)
            check(UP, up)
            check(TO_ZERO, if (v < 0) up else down)
            check(AWAY, if (v < 0) down else up)
        }

        /**
         * Asserts the result of every [wholeRounding] mode for a whole, but imprecisely stored,
         * value [d]. [nearest] is the value as literally stored (expected for NEAREST/TO_ZERO);
         * [away] is that value with every missing low bit set to 1 (expected for AWAY).
         */
        private fun assertWholeImprecise(d: Double, nearest: Long, away: Long) {
            for (fr in Rounding.entries) {
                assertEquals(Finite(nearest), d.roundToLong(fr, NEAREST), "$d wholeRounding=NEAREST")
                assertEquals(Finite(nearest), d.roundToLong(fr, TO_ZERO), "$d wholeRounding=TO_ZERO")
                assertEquals(Finite(away), d.roundToLong(fr, AWAY), "$d wholeRounding=AWAY")
                assertEquals(Finite(if (d < 0) nearest else away), d.roundToLong(fr, UP), "$d wholeRounding=UP")
                assertEquals(Finite(if (d < 0) away else nearest), d.roundToLong(fr, DOWN), "$d wholeRounding=DOWN")
            }
        }
    }

    @Test
    fun zeroRoundsToZeroUnderEveryMode() {
        for (fr in Rounding.entries) for (wr in Rounding.entries) {
            assertEquals(Finite(0L), DoubleBound.Finite(0.0).roundToLong(fr, wr))
            assertEquals(Finite(0L), DoubleBound.Finite(-0.0).roundToLong(fr, wr))
        }
    }

    @Test
    fun tiesRoundToEven() {
        assertRounds(1.5, nearest = 2, down = 1, up = 2)
        assertRounds(2.5, nearest = 2, down = 2, up = 3)
        assertRounds(-1.5, nearest = -2, down = -2, up = -1)
        assertRounds(-2.5, nearest = -2, down = -3, up = -2)
    }

    @Test
    fun nonTieFractionsRoundTowardsTheNearerNeighbour() {
        assertRounds(1.3, nearest = 1, down = 1, up = 2)
        assertRounds(1.7, nearest = 2, down = 1, up = 2)
        assertRounds(-1.3, nearest = -1, down = -2, up = -1)
        assertRounds(-1.7, nearest = -2, down = -2, up = -1)
    }

    @Test
    fun exactWholeNumbersAreUnaffectedByEitherRoundingMode() {
        // magnitude in [2^52, 2^53), i.e. e == MANTISSA_WIDTH: no bits are ever missing here
        val values = listOf(1L shl 52, (1L shl 53) - 1, -(1L shl 52), -((1L shl 53) - 1))

        for (v in values) for (fr in Rounding.entries) for (wr in Rounding.entries) {
            assertEquals(Finite(v), v.toDouble().roundToLong(fr, wr), "$v with fractionRounding=$fr wholeRounding=$wr")
        }
    }

    @Test
    fun impreciseWholeNumbersFillMissingBitsPerWholeRounding() {
        // e == 53, lostBits == 1
        assertWholeImprecise((1L shl 53).toDouble(), nearest = 1L shl 53, away = (1L shl 53) + 1)
        assertWholeImprecise(-(1L shl 53).toDouble(), nearest = -(1L shl 53), away = -((1L shl 53) + 1))

        // e == 62, lostBits == 10
        assertWholeImprecise((1L shl 62).toDouble(), nearest = 1L shl 62, away = (1L shl 62) + 1023)
        assertWholeImprecise(-(1L shl 62).toDouble(), nearest = -(1L shl 62), away = -((1L shl 62) + 1023))
    }

    @Test
    fun exponent63SaturatesExceptForExactLongMinValue() {
        val twoTo63 = 2.0.pow(63) // smallest double with exponent 63

        assertEquals(LongBound.PositiveInfinity, twoTo63.roundToLong(NEAREST))
        assertEquals(Finite(Long.MIN_VALUE), (-twoTo63).roundToLong(NEAREST))

        // same exponent, but mantissa != 0: strictly outside the representable Long range
        val oneAndAHalfTimes = twoTo63 * 1.5
        assertEquals(LongBound.PositiveInfinity, oneAndAHalfTimes.roundToLong(NEAREST))
        assertEquals(LongBound.NegativeInfinity, (-oneAndAHalfTimes).roundToLong(NEAREST))
    }

    @Test
    fun magnitudesBeyond2Pow64SaturateToInfinity() {
        assertEquals(LongBound.PositiveInfinity, 1e300.roundToLong(NEAREST))
        assertEquals(LongBound.NegativeInfinity, (-1e300).roundToLong(NEAREST))
        assertEquals(LongBound.PositiveInfinity, Double.MAX_VALUE.roundToLong(NEAREST))
        assertEquals(LongBound.NegativeInfinity, (-Double.MAX_VALUE).roundToLong(NEAREST))
    }

    @Test
    fun infiniteAndNanInputsPassThrough() {
        for (fr in Rounding.entries) for (wr in Rounding.entries) {
            assertEquals(LongBound.PositiveInfinity, Double.POSITIVE_INFINITY.roundToLong(fr, wr))
            assertEquals(LongBound.NegativeInfinity, Double.NEGATIVE_INFINITY.roundToLong(fr, wr))
            assertNull(Double.NaN.roundToLong(fr, wr))
        }
    }

    @Test
    fun impreciseWholeNumbersBracketTheOriginalLong() {
        val rng = Random(20261002)

        repeat(20_000) {
            val v = rng.nextLong(-(1L shl 62), 1L shl 62)
            // TO_ZERO truncates the magnitude down to the grid point below |v|, so the bracket below holds.
            val d = v.toDouble(TO_ZERO)

            val base = (d.roundToLong(NEAREST, TO_ZERO) as Finite).value
            val filled = (d.roundToLong(NEAREST, AWAY) as Finite).value

            val (lo, hi) = if (v < 0) filled to base else base to filled
            assertTrue(v in lo..hi, "$v should be bracketed by [$lo, $hi] via $d")
        }
    }
}
