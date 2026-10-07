package values.integer

import io.github.tukcps.aadd.util.Assertions.assertEquals
import io.github.tukcps.aadd.values.bounds.LongBound
import io.github.tukcps.aadd.values.bounds.LongBound.NegativeInfinity.eq
import io.github.tukcps.aadd.values.bounds.LongMath
import io.github.tukcps.aadd.values.bounds.LongMath.isNegative
import io.github.tukcps.aadd.values.bounds.LongMath.isPositive
import kotlin.test.*
import io.github.tukcps.aadd.values.bounds.*
import kotlin.test.Test
import kotlin.test.assertEquals

class LongBoundMathTest {

    private fun b(value: Long): LongBound = LongBound.Finite(value)

    private val pInf = LongBound.PositiveInfinity
    private val nInf: LongBound = LongBound.NegativeInfinity
    private val nan: LongBound? = null

    @Test
    fun testCompare() {
        // Inequality
        assertEquals(0, LongMath.compare(b(5), b(5)))
        assertTrue(LongMath.compare(b(4), b(5)) < 0)
        assertTrue(LongMath.compare(b(5), b(4)) > 0)

        assertTrue(LongMath.compare(nInf, b(0)) < 0)
        assertTrue(LongMath.compare(pInf, b(0)) > 0)
        assertTrue(LongMath.compare(pInf, nInf) > 0)

        assertTrue(pInf > nInf)
        assertTrue(LongBound.Finite(0L) eq 0L)
        assertEquals(pInf, pInf)
    }

    @Test
    fun testNegate() {
        assertEquals(b(-7), LongMath.negate(b(7)))
        assertEquals(b(7), LongMath.negate(b(-7)))
        assertEquals(b(0), LongMath.negate(b(0)))

        assertEquals(pInf, LongMath.negate(nInf))
        assertEquals(nInf, LongMath.negate(pInf))

        assertEquals(LongBound.PositiveInfinity, LongMath.negate(b(Long.MIN_VALUE)))
        assertEquals(LongBound.Finite(Long.MIN_VALUE+1), LongMath.negate(b(Long.MAX_VALUE)))
    }

    @Test
    fun testAbs() {
        assertEquals(b(5), LongMath.abs(b(5)))
        assertEquals(b(5), LongMath.abs(b(-5)))
        assertEquals(b(0), LongMath.abs(b(0)))

        assertEquals(pInf, LongMath.abs(pInf))
        assertEquals(pInf, LongMath.abs(nInf))
        // assertNull(LongMath.abs(nan))

        assertEquals(pInf, LongMath.abs(b(Long.MIN_VALUE)))
    }

    @Test
    fun testMin() {
        assertEquals(b(2), LongMath.min(b(2), b(3)))
        assertEquals(nInf, LongMath.min(nInf, b(3)))

        assertEquals(
            b(-5),
            LongMath.min(
                b(7),
                b(2),
                b(-5),
                b(11)
            )
        )

        assertEquals(
            nInf,
            LongMath.min(
                b(7),
                nInf,
                b(2),
                pInf
            )
        )

        assertEquals(b(-3), LongMath.min(b(-3)))

        // assertNull(LongMath.min(b(7), pInf, nan))
    }

    @Test
    fun testMax() {
        assertEquals(b(3), LongMath.max(b(2), b(3)))
        assertEquals(pInf, LongMath.max(pInf, b(3)))

        assertEquals(
            b(11),
            LongMath.max(
                b(7),
                b(2),
                b(-5),
                b(11)
            )
        )

        assertEquals(
            pInf,
            LongMath.max(
                b(7),
                nInf,
                b(2),
                pInf
            )
        )

        assertEquals(b(-3), LongMath.max(b(-3)))

        // assertNull(LongMath.max(b(7), pInf, nan))
    }

    @Test
    fun testIsPositiveNegative() {
        assertTrue(b(5).isPositive())
        assertFalse(b(-5).isPositive())

        assertTrue(b(-5).isNegative())
        assertFalse(b(5).isNegative())

        assertTrue(pInf.isPositive())
        assertTrue(nInf.isNegative())

        assertNull(nan?.isPositive())
        assertNull(nan?.isNegative())
    }

    @Test
    fun testMinMaxEmpty() {
        assertFailsWith<IllegalArgumentException> {
            LongMath.min()
        }

        assertFailsWith<IllegalArgumentException> {
            LongMath.max()
        }
    }

    @Test
    fun testEq() {
        val b1 = 1L eq LongBound.PositiveInfinity
        val b2 = LongBound.NegativeInfinity eq 1000L
        assertEquals(false, b2)
        assertEquals(false, b1)
    }

    @Test
    fun testParsing()
    {
        assertEquals(-1099, LongBound.parse("-1099"))
        // should "inf" be allowed for parity with DoubleBound.parse ?
        assertSame(LongBound.PositiveInfinity, LongBound.parse("*"))
        assertSame(LongBound.PositiveInfinity, LongBound.parse("+*"))
        assertSame(LongBound.NegativeInfinity, LongBound.parse("-*"))
        // boundary conditions
        assertEquals(Long.MIN_VALUE, LongBound.parse(Long.MIN_VALUE.toString()))
        assertEquals(Long.MAX_VALUE, LongBound.parse(Long.MAX_VALUE.toString()))

        // whitespace tolerance
        assertEquals(42, LongBound.parse("   42     "))
        assertEquals(-42, LongBound.parse("   -42     "))


        // error cases
        assertFailsWith<NumberFormatException> { LongBound.parse("not a number") }
        assertFailsWith<NumberFormatException> { LongBound.parse("-  42") }
        assertFailsWith<NumberFormatException> { LongBound.parse("---42") }
        assertFailsWith<NumberFormatException> { LongBound.parse("42   24") }
        // overflow
        assertFailsWith<NumberFormatException> { LongBound.parse("9999999999999999999") }
        assertFailsWith<NumberFormatException> { LongBound.parse(Long.MIN_VALUE.toString().removePrefix("-")) }
    }

    @Test
    fun longPowIsExact() {
        assertEquals(LongBound.Finite(4052555153018976267L), LongMath.pow(LongBound.Finite(3), 39))
        assertEquals(LongBound.Finite(-8L), LongMath.pow(LongBound.Finite(-2), 3))
        assertEquals(LongBound.NegativeInfinity, LongMath.pow(LongBound.Finite(-3), 41))
        assertEquals(LongBound.PositiveInfinity, LongMath.pow(LongBound.Finite(-3), 42))
        assertEquals(LongBound.Finite(-1L), LongMath.pow(LongBound.Finite(-1), 1_000_001))
    }

    @Test
    fun longSqrtIsExactFloor() {
        val n = 3037000499L
        assertEquals(LongBound.Finite(n), LongMath.sqrt(LongBound.Finite(n * n)))
        assertEquals(LongBound.Finite(n - 1), LongMath.sqrt(LongBound.Finite(n * n - 1)))
        assertEquals(LongBound.Finite(n), LongMath.sqrt(LongBound.Finite(Long.MAX_VALUE)))
    }
}
