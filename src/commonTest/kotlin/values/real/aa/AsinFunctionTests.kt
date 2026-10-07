package values.real.aa

import io.github.tukcps.aadd.util.Assertions.assertSafeInclusion
import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.real.aa.AsinFunction
import io.github.tukcps.aadd.values.real.aa.asin
import io.github.tukcps.aadd.values.real.aa.linearize
import testutil.ddTest
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertTrue
import io.github.tukcps.aadd.values.real.aa.*
import io.github.tukcps.aadd.values.real.ia.RealRange
import kotlin.test.assertEquals

class AsinFunctionTests {
    @Test
    fun asinZero() = ddTest {
        assertSafeInclusion(0.0..0.0, asin(AffineForm.scalar(this, 0.0)), 1e-8)
    }

    @Test
    fun asinOne() = ddTest {
        assertSafeInclusion(PI / 2.0..PI / 2.0, asin(AffineForm.scalar(this, 1.0)), 1e-8)
    }

    @Test
    fun asinMinusOne() = ddTest {
        assertSafeInclusion(-PI / 2.0..-PI / 2.0, asin(AffineForm.scalar(this, -1.0)), 1e-8)
    }

    @Test
    fun asinHalf() = ddTest {
        assertSafeInclusion(PI / 6.0..PI / 6.0, asin(AffineForm.scalar(this, 0.5)), 1e-8)
    }

    @Test
    fun asinInterval() = ddTest {
        val y = asin(AffineForm.range(this, -0.5..0.5))
        assertSafeInclusion(-PI / 6.0..PI / 6.0, y, 1e-6)
    }

    @Test
    fun asinDomain() = ddTest {
        val y = asin(AffineForm.range(this, -1.0..1.0))
        assertSafeInclusion(-PI / 2.0..PI / 2.0, y, 1e-6)
    }

    @Test
    fun asinOutsideDomain() = ddTest {
        assertTrue(asin(AffineForm.scalar(this, 2.0)).isEmpty())
    }

    @Test
    fun asinPartialDomain() = ddTest {
        val y = asin(AffineForm.range(this, -2.0..0.5))
        assertSafeInclusion(-PI / 2.0..PI / 6.0, y, 1e-6)
    }

    @Test
    fun asinLinearizationPositive() = ddTest {
        val x = AffineForm.range(this, 0.2..0.8)
        assertTrue(AsinFunction.linearize(x)!!.noise > 0.0)
    }

    @Test
    fun asinLinearizationNegative() = ddTest {
        val x = AffineForm.range(this, -0.8..-0.2)
        assertTrue(AsinFunction.linearize(x)!!.noise > 0.0)
    }

    @Test
    fun curvatureSigns() {
        assertEquals(Curvature.CONCAVE, AsinFunction.curvature(RealRange(-0.9, -0.1)))
        assertEquals(Curvature.CONVEX, AsinFunction.curvature(RealRange(0.1, 0.9)))
    }
}
