package values.real.aa

import io.github.tukcps.aadd.DDBuilder.RealMath.abs
import io.github.tukcps.aadd.DDBuilder.RealMath.minus
import io.github.tukcps.aadd.DDBuilder.RealMath.plus
import io.github.tukcps.aadd.DDBuilder.RealMath.times
import io.github.tukcps.aadd.dd.AADD
import io.github.tukcps.aadd.util.Assertions.assertEquals
import io.github.tukcps.aadd.util.Assertions.assertSafeInclusion
import io.github.tukcps.aadd.values.real.DoubleBound
import io.github.tukcps.aadd.values.real.aa.*
import testutil.ddTest
import kotlin.test.Test
import kotlin.test.assertTrue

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
        val y = abs(sqrt(x))
        assertSafeInclusion(1.0..1.0, y, 0.0)
    }

    @Test
    fun sqrtFour() = ddTest {
        val x = AffineForm.scalar(this, 4.0)
        val y = abs(sqrt(x))
        assertSafeInclusion(2.0..2.0, y, 1e-6)
    }

    @Test
    fun sqrtInterval() = ddTest {
        val x = AffineForm.range(this, 1.0..4.0)
        val y = abs(sqrt(x))
        assertSafeInclusion(1.0..2.0, y, 1e-6)
    }

    @Test
    fun sqrtInfinity() = ddTest {
        val y = sqrt(AffineForm.scalar(this, Double.POSITIVE_INFINITY))
        assertEquals(DoubleBound.PositiveInfinity, y.max)
    }

    @Test
    fun sqrtNegative() = ddTest {
        assertTrue(sqrt(AffineForm.scalar(this, -1.0)).isEmpty())
    }

    @Test
    fun sqrtNegativeInterval() = ddTest {
        val x = AffineForm.range(this, -4.0..-1.0)
        assertTrue(sqrt(x).isEmpty())
    }

    @Test
    fun sqrtCrossingZero() = ddTest {
        val x = AffineForm.range(this, -1.0..4.0)
        val sqrt = abs(sqrt(x)).getRange()
        assertSafeInclusion(0.0..2.0, sqrt, 1e-6)
        assertTrue(sqrt in SqrtFunction.image)
    }

    @Test
    fun sqrtSquare() = ddTest {
        val x = AffineForm.range(this, 1.0..4.0)
        val y = sqrt(sqr(x))
        assertSafeInclusion(-4.0..4.0, y, 1e-6)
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
        // y is now a (1..2) ... in best case.
        assertSafeInclusion(-2.0..2.0, y, 0.4)
        val yRadius = ((y as AADD.Internal).T as AADD.Leaf).radius
        val aRadius = ((a as AADD.Internal).T as AADD.Leaf).radius
        assertTrue(yRadius <= aRadius)
    }

    @Test
    fun sqrtDifference() = ddTest {
        val x = AffineForm.range(this, 100.0..101.0)
        val y = sqrt(x + 1.0) - sqrt(x)
       /* assertSafeInclusion(
            kotlin.math.sqrt(101.0) - kotlin.math.sqrt(100.0)
                    ..kotlin.math.sqrt(102.0) - kotlin.math.sqrt(101.0),
            y, 0.1
        ) */
        val yRadius = (((y as AADD.Internal).T as AADD.Internal).T as AADD.Leaf).radius
        assertTrue(yRadius < 0.05)
    }

    @Test
    fun sqrtRationalization() = ddTest {
        val x = AffineForm.range(this, 100.0..101.0)
        val a = sqrt(x + 1.0)
        val b = sqrt(x)
        val y = (a - b) * (a + b)
        assertTrue(1.0 in y)
        // assertTrue(y.radius < 0.02)
    }
}