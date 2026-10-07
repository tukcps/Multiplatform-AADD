package values.real.aa

import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.util.Assertions.assertSafeInclusion
import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.aa.pow
import io.github.tukcps.aadd.values.real.ia.pow
import testutil.ddTest
import kotlin.test.Test
import kotlin.test.assertTrue
import io.github.tukcps.aadd.values.real.aa.*
import kotlin.math.pow
import kotlin.test.*
import kotlin.test.assertEquals

class PowFunctionTests {

    @Test
    fun powZero() = ddTest {
        val x = AffineForm.scalar(this, 5.0)
        val y = pow(x, 0.0)
        assertSafeInclusion(1.0..1.0, y, 1e-9)
    }

    @Test
    fun powOne() = ddTest {
        val x = AffineForm.scalar(this, 5.0)
        val y = pow(x, 1.0)
        assertSafeInclusion(5.0..5.0, y, 1e-8)
    }

    @Test
    fun powSquare() = ddTest {
        val x = AffineForm.scalar(this, 3.0)
        val y = pow(x, 2.0)
        assertSafeInclusion(9.0..9.0, y, 1e-8)
    }

    @Test
    fun powCube() = ddTest {
        val x = AffineForm.scalar(this, 2.0)
        val y = pow(x, 3.0)
        assertSafeInclusion(8.0..8.0, y, 1e-8)
    }

    @Test
    fun powAffineRadiusNearOne() = ddTest {
        val x = AffineForm.range(this, 0.9..1.1)
        val y = AffineForm.range(this, -2.0..2.0)

        val z = pow(x, y)

        assertTrue(z.radius > 0.0)
        assertSafeInclusion(pow(RealRange(x), RealRange(y)), z, 1e-9)
    }

    @Test
    fun powAffineRadiusPositive() = ddTest {
        val x = AffineForm.range(this, 2.0..4.0)
        val y = AffineForm.range(this, 0.5..1.5)

        val z = pow(x, y)

        assertSafeInclusion(pow(RealRange(x), RealRange(y)), z, 1e-9)
    }

    /** Regression test: odd exponent on a negative-only range must not get a negative noise bound. */
    @Test
    fun powCubeNegativeRange() = ddTest {
        val x = AffineForm.range(this, -3.0..-2.0)
        val y = pow(x, 3.0)
        assertSafeInclusion(-27.0..-8.0, y, 1e-8)
        assertTrue(y.min.toDouble() <= -27.0 + 1e-8 && y.max.toDouble() >= -8.0 - 1e-8)
    }

    @Test
    fun powCubeMixedRange() = ddTest {
        val x = AffineForm.range(this, -3.0..2.0)
        val y = pow(x, 3.0)
        assertSafeInclusion(-27.0..8.0, y, 1e-8)
    }

    @Test
    fun powFifthNegativeRange() = ddTest {
        val x = AffineForm.range(this, -2.0..-1.0)
        val y = pow(x, 5.0)
        assertSafeInclusion(-32.0..-1.0, y, 1e-8)
    }

    private val bugBuilder = DDBuilder()
    private fun afRange(lo: Double, hi: Double) = AffineForm.range(bugBuilder, lo..hi)

    @Test fun powOfAffineFormsWithNegativeBase() {
        val r = pow(afRange(-3.0, 1.0), afRange(0.4, 0.6))
        assertFalse(r.isEmpty())
        assertTrue(r.min.toDouble() <= 0.0)
        assertTrue(r.max.toDouble() >= 1.0)
        assertFalse(r.min.toDouble().isNaN())
        assertTrue(pow(afRange(-3.0, -1.0), afRange(0.4, 0.6)).isEmpty())
    }

    @Test fun powOfAffineFormsEnclosesSamples() {
        val x = afRange(1.0, 3.0)
        val y = afRange(-1.0, 2.0)
        val r = pow(x, y)
        var xv = 1.0
        while (xv <= 3.0) {
            var yv = -1.0
            while (yv <= 2.0) {
                val v = xv.pow(yv)
                assertTrue(r.min.toDouble() <= v && v <= r.max.toDouble(), "$xv^$yv = $v not in $r")
                yv += 0.25
            }
            xv += 0.25
        }
    }

    @Test
    fun curvatureSigns() {
        assertEquals(Curvature.CONCAVE, PowFunction(-1.0).curvature(RealRange(-2.0, -1.0)))
        assertEquals(Curvature.CONVEX, PowFunction(-1.0).curvature(RealRange(1.0, 2.0)))
        assertEquals(Curvature.CONVEX, PowFunction(-2.0).curvature(RealRange(-2.0, -1.0)))
    }
}
