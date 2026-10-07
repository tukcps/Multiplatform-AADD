package values.real.ia

import io.github.tukcps.aadd.util.Assertions
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.ia.pow
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import io.github.tukcps.aadd.values.real.aa.*
import io.github.tukcps.aadd.values.real.ia.pow as powIA
import kotlin.test.*
import io.github.tukcps.aadd.values.bounds.DoubleBound.Finite
import io.github.tukcps.aadd.values.bounds.DoubleBound.NegativeInfinity
import io.github.tukcps.aadd.values.bounds.DoubleBound.PositiveInfinity
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble

class PowTests {
    @Test
    fun powRangeRandomized() {

        val random = Random(1)

        repeat(10_000) {
            val a = random.nextDouble(-5.0, 10.0)
            val b = random.nextDouble(-5.0, 10.0)
            val c = random.nextDouble(-3.0, 3.0)
            val d = random.nextDouble(-3.0, 3.0)

            val x = RealRange(min(a, b)..max(a, b))
            val y = RealRange(min(c, d)..max(c, d))

            val ia = pow(x, y)

            repeat(200) {

                val xx = random.nextDouble(x.min.finiteValue, x.max.finiteValue)
                val yy = random.nextDouble(y.min.finiteValue, y.max.finiteValue)

                if (xx < 0.0)
                    return@repeat

                if (xx == 0.0 && yy < 0.0)
                    return@repeat

                val value = xx.pow(yy)

                assertTrue(
                    value in ia,
                    "pow($x,$y) = $ia does not contain $value for ($xx,$yy)"
                )
            }
        }
    }
    @Test
    fun powZeroExponent() =
        Assertions.assertSafeInclusion(RealRange.One, pow(RealRange(-5.0..5.0), RealRange.Zero))

    @Test
    fun powOneExponent() =
        Assertions.assertSafeInclusion(2.0..4.0, pow(RealRange(2.0..4.0), RealRange.One), 0.0)

    @Test
    fun powOneBase() =
        Assertions.assertSafeInclusion(RealRange.One, pow(RealRange.One, RealRange(-10.0..10.0)))

    @Test
    fun powNegativeBase() =
        assertTrue(pow(RealRange(-5.0..-1.0), RealRange(0.5..2.0)).isEmpty())

    @Test
    fun powCrossingZeroBase() {
        val r = pow(RealRange(-2.0..4.0), RealRange(0.5..2.0))
        assertTrue(2.0 in r)
        assertTrue(4.0 in r)
    }

    @Test
    fun powNegativeExponentThroughZero() =
        assertTrue(pow(RealRange(0.0..2.0), RealRange(-2.0..-1.0)).isReals())

    @Test
    fun powInfiniteExponent() {
        val r = pow(RealRange(10.0, 10.0), RealRange(0.0, Double.POSITIVE_INFINITY))
        assertTrue(1.0 in r)
        assertTrue(r.max.isPositiveInfinity)
    }

    @Test
    fun powInfiniteBase() {
        val r = pow(RealRange(0.0, Double.POSITIVE_INFINITY), RealRange(2.0, 2.0))
        assertTrue(r.min.isZero)
        assertTrue(r.max.isPositiveInfinity)
    }

    /** Encloses [lo, hi] within a computed range, tolerating directed rounding. */
    private fun assertEncloses(r: RealRange, lo: Double, hi: Double) {
        assertFalse(r.isEmpty(), "empty: $r")
        assertTrue(r.min.toDouble() <= lo, "min of $r must be <= $lo")
        assertTrue(r.max.toDouble() >= hi, "max of $r must be >= $hi")
    }

    @Test fun powWithNegativeExponents() {
        assertEncloses(powIA(RealRange(1.0, 2.0), -1.0), 0.5, 1.0)
        assertEncloses(powIA(RealRange(-2.0, -1.0), -1.0), -1.0, -0.5)
        assertEncloses(powIA(RealRange(1.0, 2.0), -2.0), 0.25, 1.0)
        assertEncloses(powIA(RealRange(-2.0, -1.0), -2.0), 0.25, 1.0)
        assertEncloses(powIA(RealRange(2.0, 4.0), -0.5), 0.5, 1.0 / kotlin.math.sqrt(2.0))
        assertTrue(powIA(RealRange(-1.0, 1.0), -1.0).isReals())
    }

    @Test fun powWithPositiveExponents() {
        assertEncloses(powIA(RealRange(-2.0, 3.0), 3.0), -8.0, 27.0)
        assertEncloses(powIA(RealRange(-2.0, 3.0), 2.0), 0.0, 9.0)
        assertEncloses(powIA(RealRange(-3.0, -2.0), 2.0), 4.0, 9.0)
        assertEncloses(powIA(RealRange(4.0, 9.0), 0.5), 2.0, 3.0)
    }

    @Test fun powNonIntegerOnNegativeDomainIsEmpty() {
        assertTrue(powIA(RealRange(-3.0, -1.0), 0.5).isEmpty())
        assertTrue(powIA(RealRange(-3.0, -1.0), -0.5).isEmpty())
        // partly negative domains are restricted to the valid part
        assertEncloses(powIA(RealRange(-3.0, 4.0), 0.5), 0.0, 2.0)
    }

    @Test fun powOfInfiniteRange() {
        val r = powIA(RealRange(NegativeInfinity, Finite(-1.0)), 2.0)
        assertFalse(r.isEmpty())
        assertTrue(r.min.toDouble() <= 1.0)
        assertEquals(PositiveInfinity, r.max)
        val q = powIA(RealRange(Finite(1.0), PositiveInfinity), -1.0)
        assertFalse(q.isEmpty())
        assertTrue(q.min.toDouble() <= 0.0 || q.min.toDouble() < 1e-300)
    }
}
