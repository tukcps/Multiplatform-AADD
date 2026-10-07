package org.sysmd.math

import io.github.tukcps.aadd.util.toDouble
import io.github.tukcps.aadd.util.toDoubleExact
import io.github.tukcps.aadd.values.real.rounding.Rounding
import io.github.tukcps.aadd.values.real.rounding.Rounding.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests for [io.github.tukcps.aadd.util.toDouble].*/
class LongToDoubleTests
{
    companion object
    {
        /**
         * Asserts the result of every rounding mode at once.
         * All of [nearest], [down] and [up] must themselves be exactly representable as doubles.
         */
        private fun assertRounds(v : Long, nearest : Long, down : Long, up : Long)
        {
            fun check(r : Rounding, expected : Long) =
                assertEquals(expected.toDouble(), v.toDouble(r), "$v rounded $r")

            check(NEAREST, nearest)
            check(DOWN, down)
            check(UP, up)
            check(TO_ZERO, if(v < 0) up else down)
            check(AWAY, if(v < 0) down else up)
        }

        /** Asserts that [v] is exactly representable, i.e. that no rounding mode changes it. */
        private fun assertExact(v : Long) = assertRounds(v, v, v, v)
    }

    @Test
    fun smallValuesAreExact()
    {
        for(v in -1000L..1000L)
            assertExact(v)

        // largest magnitudes that still fit in the 53-bit mantissa
        assertExact(1L shl 52)
        assertExact((1L shl 53) - 1)
        assertExact(-((1L shl 53) - 1))

        // 0 must be +0.0, never -0.0
        for(r in Rounding.entries)
            assertEquals(0L.toDouble().toRawBits(), 0L.toDouble(r).toRawBits())
    }

    /**
     * Regression: values whose discarded bits are all zero are exactly representable, so *every*
     * rounding mode has to be the identity on them. The directed modes used to round them away.
     */
    @Test
    fun exactValuesAreNeverRounded()
    {
        assertExact(1L shl 53)
        assertExact((1L shl 53) + 2)
        assertExact(1L shl 54)
        assertExact((1L shl 54) + 4)
        assertExact(1L shl 55)
        assertExact(3L shl 60)
        assertExact(1L shl 62)
        assertExact(Long.MIN_VALUE) // -2^63, the only input with lostBits == 11
        assertExact(-(1L shl 54))
        assertExact(-(3L shl 60))
    }

    /**
     * Regression: exact ties must round to even. The sticky-bit test has to look at the lowest
     * `lostBits - 1` bits, which is easy to get wrong for a single `lostBits` value and so is
     * covered here for several.
     */
    @Test
    fun tiesRoundToEven()
    {
        // lostBits == 1: representable values are the even integers, halfway points are odd
        assertRounds((1L shl 53) + 1, nearest = 1L shl 53, down = 1L shl 53, up = (1L shl 53) + 2)
        assertRounds((1L shl 53) + 3, nearest = (1L shl 53) + 4, down = (1L shl 53) + 2, up = (1L shl 53) + 4)

        // lostBits == 2: representable values are the multiples of 4
        assertRounds((1L shl 54) + 2, nearest = 1L shl 54, down = 1L shl 54, up = (1L shl 54) + 4)
        assertRounds((1L shl 54) + 6, nearest = (1L shl 54) + 8, down = (1L shl 54) + 4, up = (1L shl 54) + 8)

        // lostBits == 3
        assertRounds((1L shl 55) + 4, nearest = 1L shl 55, down = 1L shl 55, up = (1L shl 55) + 8)
        assertRounds((1L shl 55) + 12, nearest = (1L shl 55) + 16, down = (1L shl 55) + 8, up = (1L shl 55) + 16)

        // lostBits == 10
        assertRounds((1L shl 62) + 512, nearest = 1L shl 62, down = 1L shl 62, up = (1L shl 62) + 1024)
        assertRounds((1L shl 62) + 1536, nearest = (1L shl 62) + 2048, down = (1L shl 62) + 1024, up = (1L shl 62) + 2048)
    }

    @Test
    fun negativeTiesRoundToEven()
    {
        assertRounds(-((1L shl 53) + 1), nearest = -(1L shl 53), down = -((1L shl 53) + 2), up = -(1L shl 53))
        assertRounds(-((1L shl 54) + 2), nearest = -(1L shl 54), down = -((1L shl 54) + 4), up = -(1L shl 54))
        assertRounds(-((1L shl 55) + 12), nearest = -((1L shl 55) + 16), down = -((1L shl 55) + 16), up = -((1L shl 55) + 8))
    }

    /** Values just below a tie round towards it, values just above round past it. */
    @Test
    fun nonTiesRoundTowardsTheNearerNeighbour()
    {
        assertRounds((1L shl 54) + 1, nearest = 1L shl 54, down = 1L shl 54, up = (1L shl 54) + 4)
        assertRounds((1L shl 54) + 3, nearest = (1L shl 54) + 4, down = 1L shl 54, up = (1L shl 54) + 4)
        assertRounds((1L shl 62) + 511, nearest = 1L shl 62, down = 1L shl 62, up = (1L shl 62) + 1024)
        assertRounds((1L shl 62) + 513, nearest = (1L shl 62) + 1024, down = 1L shl 62, up = (1L shl 62) + 1024)
    }

    @Test
    fun extremeValues()
    {
        // Long.MAX_VALUE = 2^63 - 1, strictly between 2^63 - 2048 and 2^63; nearest is 2^63
        val lastBelow = Long.MAX_VALUE - 1023 // 2^63 - 1024, exactly representable
        assertEquals(lastBelow.toDouble(), Long.MAX_VALUE.toDouble(DOWN))
        assertEquals(lastBelow.toDouble(), Long.MAX_VALUE.toDouble(TO_ZERO))
        assertEquals(9.223372036854776E18, Long.MAX_VALUE.toDouble(UP))
        assertEquals(9.223372036854776E18, Long.MAX_VALUE.toDouble(AWAY))
        assertEquals(9.223372036854776E18, Long.MAX_VALUE.toDouble(NEAREST))

        assertEquals(-9.223372036854776E18, Long.MIN_VALUE.toDouble(NEAREST))
    }

    /**
     * [Long.toDouble] is specified as round-to-nearest-even, so it is a free oracle for [NEAREST].
     */
    @Test
    fun nearestAgreesWithTheBuiltInConversion()
    {
        val rng = Random(20260101)

        repeat(100_000) {
            val v = rng.nextLong()
            assertEquals(v.toDouble(), v.toDouble(NEAREST), "nearest rounding of $v")
        }
    }

    /**
     * Cross-check every mode against [toDoubleExact], which yields the two adjacent doubles
     * enclosing the exact value (a single value when it is representable).
     */
    @Test
    fun allModesAgreeWithTheEnclosingRange()
    {
        val rng = Random(20260102)

        repeat(20_000) {
            val v = rng.nextLong()
            val enclosing = v.toString().toDoubleExact()
            val lo = enclosing.min.finiteValue
            val hi = enclosing.max.finiteValue

            assertEquals(lo, v.toDouble(DOWN), "$v rounded DOWN")
            assertEquals(hi, v.toDouble(UP), "$v rounded UP")
            assertEquals(if(v < 0) hi else lo, v.toDouble(TO_ZERO), "$v rounded TO_ZERO")
            assertEquals(if(v < 0) lo else hi, v.toDouble(AWAY), "$v rounded AWAY")
        }
    }
}
