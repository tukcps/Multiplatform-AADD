package values.integer

import io.github.tukcps.aadd.values.bounds.*
import kotlin.test.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LongBoundOperatorsTests {

    @Test
    fun unaryMinusFinite() {
        assertEquals(LongBound.Finite(-5), -LongBound.Finite(5))
        assertEquals(LongBound.Finite(5), -LongBound.Finite(-5))
    }

    @Test
    fun unaryMinusOverflow() {
        assertEquals(LongBound.PositiveInfinity, -LongBound.Finite(Long.MIN_VALUE))
    }

    @Test
    fun unaryMinusInfinity() {
        assertEquals(LongBound.PositiveInfinity, -LongBound.NegativeInfinity)
        assertEquals(LongBound.NegativeInfinity, -LongBound.PositiveInfinity)
    }

    @Test
    fun absFinite() {
        assertEquals(LongBound.Finite(5), abs(LongBound.Finite(-5)))
        assertEquals(LongBound.Finite(5), abs(LongBound.Finite(5)))
    }

    @Test
    fun absInfinity() {
        assertEquals(LongBound.PositiveInfinity, abs(LongBound.PositiveInfinity))
        assertEquals(LongBound.PositiveInfinity, abs(LongBound.NegativeInfinity))
    }

    @Test
    fun plusFinite() {
        assertEquals(LongBound.Finite(8), LongBound.Finite(3) + LongBound.Finite(5))
    }

    @Test
    fun plusOverflow() {
        assertEquals(
            LongBound.PositiveInfinity,
            LongBound.Finite(Long.MAX_VALUE) + LongBound.Finite(1)
        )
    }

    @Test
    fun plusInfinity() {
        assertEquals(LongBound.PositiveInfinity, LongBound.PositiveInfinity + LongBound.Finite(5))
        assertEquals(LongBound.NegativeInfinity, LongBound.NegativeInfinity + LongBound.Finite(5))
    }

    @Test
    fun plusOppositeInfinity() {
        assertNull(LongBound.PositiveInfinity + LongBound.NegativeInfinity)
    }

    @Test
    fun minusFinite() {
        assertEquals(LongBound.Finite(2), LongBound.Finite(5) - LongBound.Finite(3))
    }

    @Test
    fun mixedDoubleLongCompareIsExact() {
        val l: Bound = LongBound.Finite(Long.MAX_VALUE)
        val d: Bound = DoubleBound.Finite(9.223372036854775807E18) // == 2^63
        assertTrue(l < d)
        assertTrue(d > l)
        assertEquals(0, LongBound.Finite(5).compareTo(DoubleBound.Finite(5.0)))
        assertTrue(LongBound.Finite(5) < DoubleBound.Finite(5.5))
        assertTrue(LongBound.Finite(-5) > DoubleBound.Finite(-5.5))
        assertTrue(LongBound.Finite((1L shl 53) + 1) > DoubleBound.Finite((1L shl 53).toDouble()))
    }
}
