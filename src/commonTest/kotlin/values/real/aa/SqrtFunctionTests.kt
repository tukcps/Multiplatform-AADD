package values.real.aa

import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.DDBuilder.RealMath.abs
import io.github.tukcps.aadd.DDBuilder.RealMath.minus
import io.github.tukcps.aadd.DDBuilder.RealMath.times
import io.github.tukcps.aadd.dd.AADD
import io.github.tukcps.aadd.util.Assertions.assertEquals
import io.github.tukcps.aadd.util.Assertions.assertSafeInclusion
import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.real.aa.*
import testutil.ddTest
import kotlin.test.Test
import kotlin.test.assertTrue
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import kotlin.test.*

class SqrtFunctionTests {
    @Test
    fun sqrtZero() = ddTest {
        val x = AffineForm.scalar(this, 0.0)
        val y = sqrt(x)
        assertSafeInclusion(0.0..0.0, y, 0.0)
    }

    @Test
    fun sqrtOne() = ddTest {
        val x = AffineForm.scalar(this, 1.0)
        val y = sqrt(x)
        assertSafeInclusion(1.0..1.0, y, 0.0)
        val yInv = abs(inverseSqr(x))
        assertSafeInclusion(1.0..1.0, yInv, 0.0)
    }

    @Test
    fun sqrtFour() = ddTest {
        val x = AffineForm.scalar(this, 4.0)
        val y = sqrt(x)
        assertSafeInclusion(2.0..2.0, y, 1e-6)
        val yInv = abs(inverseSqr(x))
        assertSafeInclusion(2.0..2.0, yInv, 1e-6)
    }

    @Test
    fun sqrtInterval() = ddTest {
        val x = AffineForm.range(this, 1.0..4.0)
        val y = sqrt(x)
        assertSafeInclusion(1.0..2.0, y, 1e-6)
        val yInv = abs(inverseSqr(x))
        assertSafeInclusion(1.0..2.0, yInv, 1e-6)
    }

    @Test
    fun sqrtInfinity() = ddTest {
        val y = sqrt(AffineForm.scalar(this, Double.POSITIVE_INFINITY))
        assertEquals(DoubleBound.PositiveInfinity, y.max)
    }

    @Test
    fun sqrtNegative() = ddTest {
        assertTrue(sqrt(AffineForm.scalar(this, -1.0)).isEmpty())
        assertTrue(inverseSqr(AffineForm.scalar(this, -1.0)).isEmpty())
    }

    @Test
    fun sqrtNegativeInterval() = ddTest {
        val x = AffineForm.range(this, -4.0..-1.0)
        assertTrue(sqrt(x).isEmpty())
        assertTrue(inverseSqr(x).isEmpty())
    }

    @Test
    fun sqrtCrossingZero() = ddTest {
        val x = AffineForm.range(this, -1.0..4.0)
        val sqrt = sqrt(x)
        assertSafeInclusion(0.0..2.0, sqrt, 1e-6)
        assertTrue(sqrt in SqrtFunction.image)
    }

    @Test
    fun sqrtSquare() = ddTest {
        val x = AffineForm.range(this, 1.0..4.0)
        val y = sqrt(sqr(x))
        assertSafeInclusion(1.0..4.0, y, 1e-6)
        val yInv = inverseSqr(sqr(x))
        assertSafeInclusion(-4.0..4.0, yInv, 1e-6)
    }

    @Test
    fun squareSqrt() = ddTest {
        val x = AffineForm.range(this, 1.0..4.0)
        val y = sqrt(x)
        assertSafeInclusion(1.0..4.0, y * y, 1e-6)
    }

    @Test
    fun sqrtMinusSelf() = ddTest {
        val x = AffineForm.range(this, 1.0..4.0)
        val a = sqrt(x)
        val y = a - a
        assertSafeInclusion(0.0..0.0, y, 1e-9)
    }

    @Test
    fun sqrtLinearCombination() = ddTest {
        val x = AffineForm.range(this, 1.0..4.0)
        val a = sqrt(x)
        val p = a * 2.0
        val y = p - a
        assertSafeInclusion(1.0..2.0, y, 0.4)
        assertTrue(y.radius <= a.radius + 1e-9)

        val aInv = inverseSqr(x)
        val pInv = aInv * 2.0
        val yInv = pInv - aInv
        assertSafeInclusion(-2.0..2.0, yInv, 0.4)
        val yRadius = ((yInv as AADD.Internal).T as AADD.Leaf).radius
        val aRadius = ((aInv as AADD.Internal).T as AADD.Leaf).radius
        assertTrue(yRadius <= aRadius)
    }

    @Test
    fun sqrtDifference() = ddTest {
        val x = AffineForm.range(this, 100.0..101.0)
        val y = sqrt(x + 1.0) - sqrt(x)
        assertTrue(y.radius < 0.05)

        val yInv = inverseSqr(x + 1.0) - inverseSqr(x)
        val yInvRadius = (((yInv as AADD.Internal).T as AADD.Internal).T as AADD.Leaf).radius
        assertTrue(yInvRadius < 0.05)
    }

    @Test
    fun sqrtRationalization() = ddTest {
        val x = AffineForm.range(this, 100.0..101.0)
        val a = sqrt(x + 1.0)
        val b = sqrt(x)
        val y = (a - b) * (a + b)
        assertTrue(1.0 in y)
    }

    private val bugBuilder = DDBuilder()
    private fun afRange(lo: Double, hi: Double) = AffineForm.range(bugBuilder, lo..hi)

    @Test fun sqrtOfRangeReachingBelowZeroEnclosesAllValues() {
        val r = sqrt(afRange(-1.0, 4.0))
        assertEquals(0.0, r.min.toDouble(), 0.0)
        assertTrue(r.max.toDouble() >= 2.0)
    }
}
