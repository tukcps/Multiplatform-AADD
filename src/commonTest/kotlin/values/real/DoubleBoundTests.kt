package values.real

import io.github.tukcps.aadd.util.Assertions.assertEquals
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.bounds.plus
import kotlin.test.Test
import kotlin.test.assertNull
import io.github.tukcps.aadd.values.bounds.*
import kotlin.test.assertEquals
import io.github.tukcps.aadd.values.real.rounding.Rounding
import io.github.tukcps.aadd.values.bounds.DoubleBound.Finite
import io.github.tukcps.aadd.values.bounds.DoubleBound.PositiveInfinity
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath
import io.github.tukcps.aadd.values.real.ia.plus
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.ia.multiply
import kotlin.test.*

class DoubleBoundTests {
    @Test
    fun plusTest() {
        val a = DoubleBound.Finite(1.0)
        val b = DoubleBound.Finite(2.0)
        val c = a + b
        assertEquals(DoubleBound.Finite(3.0), c)

        val d = DoubleBound.NegativeInfinity + DoubleBound.PositiveInfinity
        assertNull(d)

        val e = d + c
        assertNull(e)
    }

    @Test
    fun createHandlesNaN() {
        assertEquals(null, DoubleBound.PositiveInfinity.create(Double.NaN))
        assertEquals(DoubleBound.NegativeInfinity, DoubleBound.PositiveInfinity.create(Double.NEGATIVE_INFINITY))
    }

    @Test
    fun overflowingAddAndDivideBecomeInfinite() {
        val max = DoubleBound.Finite(Double.MAX_VALUE)
        assertEquals(DoubleBound.PositiveInfinity, DoubleBoundMath.add(max, max, Rounding.UP))
        assertEquals(
            DoubleBound.PositiveInfinity,
            DoubleBoundMath.divide(max, DoubleBound.Finite(1e-300), Rounding.UP)
        )
    }

    @Test
    fun powOfInfiniteBase() {
        assertEquals(DoubleBound.PositiveInfinity, DoubleBoundMath.pow(DoubleBound.NegativeInfinity, 2.0, Rounding.UP))
        assertEquals(DoubleBound.NegativeInfinity, DoubleBoundMath.pow(DoubleBound.NegativeInfinity, 3.0, Rounding.UP))
        assertEquals(DoubleBound.Finite(0.0), DoubleBoundMath.pow(DoubleBound.PositiveInfinity, -1.0, Rounding.UP))
    }

    @Test fun directedOverflowStaysFinite() {
        val max = Finite(Double.MAX_VALUE)
        assertEquals(Finite(Double.MAX_VALUE), DoubleBoundMath.add(max, max, Rounding.DOWN))
        assertEquals(PositiveInfinity, DoubleBoundMath.add(max, max, Rounding.UP))
        assertEquals(Finite(-Double.MAX_VALUE), DoubleBoundMath.add(Finite(-Double.MAX_VALUE), Finite(-Double.MAX_VALUE), Rounding.UP))
        assertEquals(Finite(Double.MAX_VALUE), DoubleBoundMath.multiply(max, Finite(2.0), Rounding.DOWN))
        assertEquals(Finite(Double.MAX_VALUE), DoubleBoundMath.exp(Finite(1000.0), Rounding.DOWN))
        // [1e308,1e308] + [1e308,1e308] must be a valid, non-empty enclosure
        val sum = RealRange(1e308, 1e308) + RealRange(1e308, 1e308)
        assertFalse(sum.isEmpty())
        assertEquals(PositiveInfinity, sum.max)
    }

    @Test fun signedZeroIsOrderedAsEqual() {
        assertEquals(0, DoubleBoundMath.compare(Finite(-0.0), Finite(0.0)))
        assertFalse(Finite(-0.0) < Finite(0.0))
        assertTrue(Finite(0.0) in RealRange(-1.0, -0.0))
        assertFalse(RealRange(0.0, -0.0).isEmpty())
    }
}
