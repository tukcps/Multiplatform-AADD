package values.real.ia

import io.github.tukcps.aadd.util.Assertions.assertEquals
import io.github.tukcps.aadd.util.Assertions.assertSafeInclusion
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.bounds.plus
import io.github.tukcps.aadd.values.real.ia.*
import kotlin.math.*
import kotlin.test.*
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import io.github.tukcps.aadd.values.real.aa.*
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.ia.sqrt as sqrtIA
import io.github.tukcps.aadd.values.real.ia.multiply
import io.github.tukcps.aadd.values.bounds.DoubleBound.PositiveInfinity
import io.github.tukcps.aadd.values.real.ia.divide
import io.github.tukcps.aadd.values.real.ia.inv
import io.github.tukcps.aadd.values.bounds.DoubleBound.NegativeInfinity
import io.github.tukcps.aadd.values.real.ia.log

class RealRangeTests {

    @Test
    fun rangeEqualsTestRange() {
        val realRangeA = RealRange(3.0..3.0)
        val realRangeB = RealRange(3.0..3.0)
        assertSafeInclusion(realRangeA, realRangeB)
    }

    @Test
    fun rangeEqualsTestScalar() {
        val realRangeA = RealRange(2.0..2.0)
        val realRangeB = RealRange(2.0..2.0)
        println(realRangeA == realRangeB)
    }

    val a = RealRange(-1.0, 2.0)
    val b = RealRange(2.0, 3.0)

    /** A real is the range +-MAX_VALUE. It is identified by isReal() */
    @Test fun realTest() {
        val real = RealRange(RealRange.Reals)
        assertEquals(DoubleBound.NegativeInfinity, real.min)
        assertEquals(DoubleBound.PositiveInfinity, real.max)
        assertTrue(real.isReals())
    }

    @Test
    fun testPlus() {
        val c = a+b
        assertEquals(c.min, a.min+b.min)
        assertEquals(c.max, a.max+b.max)
    }

    @Test
    fun testMinus() {
        val c = a-b
        assertEquals(c.max.finiteValue,
            max(a.min.finiteValue - b.max.finiteValue, b.min.finiteValue - a.max.finiteValue)
        )
        assertEquals(c.min.finiteValue,
            min(a.min.finiteValue - b.max.finiteValue, b.min.finiteValue - a.max.finiteValue)
        )
    }

    @Test
    fun testExp() {
        val c = exp(RealRange(1.0, 2.0))
        assertSafeInclusion(exp(1.0)..exp(2.0), c, 0.0000000001)
    }

    @Test
    fun testLn() {
        val c = ln(RealRange(1.0, 2.0))
        assertSafeInclusion(ln(1.0)..ln(2.0), c, 0.0000000001)
    }

    @Test
    fun testParse() {
        fun assertScalar(expect : DoubleBound, str : String) = RealRange.parse(str).let {
            assertTrue(it.isScalar(), "Not scalar: $it")
            assertEquals(expect, it.min)
        }

        RealRange.parse("42").let {
            assertTrue(it.isScalar(), "Not scalar: $it")
            assertEquals(42.0, it.min)
        }
        // update this to assertSafeInclusion once tolerance imported from DDUpdate
        RealRange.parse("42.222").let { assertTrue(42.222 in it, it.toString()) }
        RealRange.parse("42.222e99").let { assertTrue(42.222e99 in it, it.toString()) }
        assertScalar(DoubleBound.PositiveInfinity, "inf")
        assertScalar(DoubleBound.PositiveInfinity, "+inf")
        assertScalar(DoubleBound.NegativeInfinity, "-inf")

        // invalid format
        assertFailsWith<NumberFormatException> { RealRange.parse("10,5") }
        assertFailsWith<NumberFormatException> { RealRange.parse("not a literal") }
        assertFailsWith<NumberFormatException> { RealRange.parse("NaN") }

        // overflow
        assertEquals<RealRange>(
            RealRange(DoubleBound.Finite(Double.MAX_VALUE), DoubleBound.PositiveInfinity),
            RealRange.parse("999e999")
        )
        assertEquals<RealRange>(
            RealRange(0.0, Double.MIN_VALUE),
            RealRange.parse("1e-999")
        )
    }

    private fun assertRange(lo: Double, hi: Double, r: RealRange) {
        assertFalse(r.isEmpty(), "expected [$lo,$hi] but got empty")
        assertEquals(lo, r.min.toDouble(), "min of $r")
        assertEquals(hi, r.max.toDouble(), "max of $r")
    }

    /** Encloses [lo, hi] within a computed range, tolerating directed rounding. */
    private fun assertEncloses(r: RealRange, lo: Double, hi: Double) {
        assertFalse(r.isEmpty(), "empty: $r")
        assertTrue(r.min.toDouble() <= lo, "min of $r must be <= $lo")
        assertTrue(r.max.toDouble() >= hi, "max of $r must be >= $hi")
    }

    @Test fun sqrtOfNegativeZero() {
        val r = sqrtIA(RealRange(-0.0, -0.0))
        assertFalse(r.isEmpty())
        assertTrue(r.min.toDouble() == 0.0 && r.max.toDouble() == 0.0, "got $r")
    }

    @Test fun multiplyByZeroAndReals() {
        val zero = RealRange(0.0, 0.0)
        assertRange(0.0, 0.0, multiply(zero, RealRange.Reals))
        assertRange(0.0, 0.0, multiply(RealRange.Reals, zero))
        assertTrue(multiply(RealRange.Reals, RealRange(1.0, 2.0)).isReals())
        assertRange(0.0, Double.POSITIVE_INFINITY, multiply(RealRange(0.0, 1.0), RealRange(0.0, Double.POSITIVE_INFINITY)))
        assertRange(-1.0, 0.0, multiply(RealRange(0.0, 1.0), RealRange(-1.0, -1.0)))
    }

    @Test fun divisionWithZero() {
        val zero = RealRange(0.0, 0.0)
        assertRange(0.0, 0.0, divide(zero, RealRange(-1.0, 1.0)))
        assertTrue(inv(zero).isEmpty(), "1/{0} is empty")
        assertTrue(divide(RealRange(1.0, 2.0), zero).isEmpty())
        assertRange(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, inv(RealRange(-1.0, 1.0)))
        assertEquals(1.0, inv(RealRange(0.0, 1.0)).min.toDouble())
        assertEquals(PositiveInfinity, inv(RealRange(0.0, 1.0)).max)
    }

    @Test fun inverseOfTinyRangeDoesNotThrow() {
        val r = inv(RealRange(1e-320, 1.0))
        assertEquals(PositiveInfinity, r.max)
        assertTrue(r.min.toDouble() <= 1.0)
    }

    @Test fun intersectOfDisjointRangesIsCanonicallyEmpty() {
        assertEquals(RealRange.Empty, RealRange(1.0, 2.0).intersect(RealRange(3.0, 4.0)))
        assertRange(2.0, 2.0, RealRange(1.0, 2.0).intersect(RealRange(2.0, 4.0)))
    }

    @Test fun lnOfRangeStartingAtZero() {
        assertEquals(NegativeInfinity, io.github.tukcps.aadd.values.real.ia.ln(RealRange(0.0, 1.0)).min)
    }

    @Test fun logEnclosesConstant() {
        val r = log(RealRange(100.0, 100.0), 10.0)
        assertEncloses(r, 2.0, 2.0)
        assertTrue(r.max.toDouble() - r.min.toDouble() < 1e-12)
    }
}
