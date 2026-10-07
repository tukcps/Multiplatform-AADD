package values.integer

import io.github.tukcps.aadd.util.Assertions.assertEquals
import io.github.tukcps.aadd.values.IntegerRange
import io.github.tukcps.aadd.values.bounds.LongBound
import io.github.tukcps.aadd.values.integer.*
import kotlin.test.Test
import kotlin.test.assertTrue

class IntegerRangeTests {
    @Test
    fun pow2Test() {
        assertEquals(IntegerRange(1L, 1L), pow2(IntegerRange(0L)))
        assertEquals(IntegerRange(1L, 2L), pow2(IntegerRange(0L, 1L)))
        assertEquals(IntegerRange(4L, 16L), pow2(IntegerRange(2L, 4L)))
        assertEquals(IntegerRange(1024L, 1_048_576L), pow2(IntegerRange(10L, 20L)))

        val p = pow2(IntegerRange(-1L, 2L))
    }

    @Test
    fun powTest() {
        assertEquals(IntegerRange.One, pow(IntegerRange(-3L, 2L), 0L))
        assertEquals(IntegerRange(-27L, 8L), pow(IntegerRange(-3L, 2L), 3L))
        assertEquals(IntegerRange(0L, 9L), pow(IntegerRange(-3L, 2L), 2L))

        assertEquals(IntegerRange.Empty, pow(IntegerRange(2L, 3L), -1L))
        assertEquals(IntegerRange.One, pow(IntegerRange(1L, 3L), -2L))
        assertEquals(IntegerRange(-1L), pow(IntegerRange(-3L, -1L), -3L))
        assertEquals(IntegerRange(-1L, 1L), pow(IntegerRange(-1L, 1L), -1L))
    }

    @Test
    fun powRangeTest() {
        assertEquals(IntegerRange(0L, 4L), pow(IntegerRange(0L, 2L), IntegerRange(0L, 2L)))
        assertEquals(IntegerRange(-8L, 4L), pow(IntegerRange(-2L, -1L), IntegerRange(2L, 3L)))
        assertEquals(IntegerRange(-1L, 1L), pow(IntegerRange(-1L, 1L), IntegerRange(-1L, 1L)))
        assertEquals(IntegerRange.Empty, pow(IntegerRange.Empty, IntegerRange(0L)))
        assertEquals(IntegerRange.Empty, pow(IntegerRange(0L), IntegerRange.Empty))
    }

    @Test
    fun sqrTest() {
        assertEquals(0L .. 9L, sqr(IntegerRange(-3L, 2L)))
    }

    @Test
    fun parseTest() {
        val i = IntegerRange.parse("-* .. *")
        assertTrue(i.isAll())
        val j = IntegerRange.parse("*..*")
        assertEquals(LongBound.PositiveInfinity..LongBound.PositiveInfinity, j)
        val k = IntegerRange.parse("-*..-*")
        assertEquals(LongBound.NegativeInfinity..LongBound.NegativeInfinity, k)
        val l = IntegerRange.parse("-3 .. 4")
        assertEquals(-3L..4L, l)
        val m = IntegerRange.parse("3 .. *")
        assertEquals(LongBound.Finite(3)..LongBound.PositiveInfinity, m)
    }

    @Test
    fun remTest() {
        assertEquals(IntegerRange(1L), IntegerRange(7L) % IntegerRange(3L))
        assertEquals(IntegerRange(-1L), IntegerRange(-7L) % IntegerRange(3L))
        assertEquals(IntegerRange(0L, 2L), IntegerRange(0L, 100L) % IntegerRange(3L))
        assertEquals(IntegerRange(-2L, 2L), IntegerRange(-100L, 100L) % IntegerRange(-3L, 3L))
        assertEquals(IntegerRange(2L, 4L), IntegerRange(2L, 4L) % IntegerRange(5L, 9L))
        assertEquals(IntegerRange.Empty, IntegerRange(1L, 5L) % IntegerRange(0L))
    }

    @Test
    fun powIsExactForLargeValues() {
        // 3^39 = 4052555153018976267 > 2^53, not exactly representable as Double
        assertEquals(IntegerRange(4052555153018976267L), pow(IntegerRange(3L), 39L))
        assertTrue(pow(IntegerRange(-3L, 3L), 41L).min === LongBound.NegativeInfinity)
    }

    @Test
    fun largeDegreeRangesTerminate() {
        val huge = IntegerRange(-1_000_000_000_000L, 1_000_000_000_000L)
        pow(IntegerRange(-2L, 3L), huge)
        root(IntegerRange(-8L, 8L), huge)
    }

    @Test
    fun remEdgeCasesTest() {
        assertEquals(IntegerRange(0L, 4L), IntegerRange(0L, 100L) % IntegerRange(-5L, 5L))
        assertEquals(IntegerRange(-4L, 0L), IntegerRange(-100L, 0L) % IntegerRange(5L))
        assertEquals(IntegerRange(0L, 10L), IntegerRange(0L, 10L) % IntegerRange(LongBound.Finite(1L), LongBound.PositiveInfinity))
        assertEquals(IntegerRange.Empty, IntegerRange.Empty % IntegerRange(3L))
        assertEquals(IntegerRange(1L), 7L % IntegerRange(3L))
        assertEquals(IntegerRange(0L, 2L), IntegerRange(0L, 100L) % 3L)
    }

    @Test
    fun powSaturatesTest() {
        assertTrue(pow(IntegerRange(2L), 63L).max === LongBound.PositiveInfinity)
        assertEquals(IntegerRange(1L shl 62), pow(IntegerRange(2L), 62L))
        assertEquals(IntegerRange(-8L), pow(IntegerRange(-2L), 3L))
        assertTrue(pow(IntegerRange(-2L), 63L).min.let { it === LongBound.NegativeInfinity || (it is LongBound.Finite && it.value == Long.MIN_VALUE) })
        assertEquals(IntegerRange(0L), pow(IntegerRange(0L), 5L))
    }

    @Test
    fun powRangeLargeExponentsTest() {
        val huge = IntegerRange(0L, 1_000_000_000_000L)
        val r = pow(IntegerRange(-1L, 1L), huge)
        assertEquals(IntegerRange(-1L, 1L), r)
        // negative bases: both parities must contribute
        val n = pow(IntegerRange(-3L, -2L), IntegerRange(100L, 1000L))
        assertTrue(n.min === LongBound.NegativeInfinity)
        assertTrue(n.max === LongBound.PositiveInfinity)
    }

    @Test
    fun rootDegreeRangeTest() {
        // odd degrees keep negative values even if the range ends are even
        val r = root(IntegerRange(-8L, 8L), IntegerRange(100L, 200L))
        assertTrue(r.min < LongBound.Finite(0L))
        assertEquals(IntegerRange(2L), root(IntegerRange(8L), 3L))
        assertEquals(IntegerRange.Empty, root(IntegerRange(-8L), IntegerRange(0L)))
        assertEquals(IntegerRange.Empty, root(IntegerRange(-8L, -1L), 2L))
    }
}
