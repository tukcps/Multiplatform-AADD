package values.real.aa

import io.github.tukcps.aadd.util.Assertions.assertSafeInclusion
import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.real.aa.AcosFunction
import io.github.tukcps.aadd.values.real.aa.linearize
import io.github.tukcps.aadd.values.real.ia.acos
import testutil.ddTest
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertTrue
import io.github.tukcps.aadd.values.real.aa.*
import io.github.tukcps.aadd.values.real.ia.RealRange
import kotlin.test.assertEquals

class AcosFunctionTests {
    @Test
    fun acosZero() = ddTest {
        assertSafeInclusion(PI / 2.0..PI / 2.0, acos(AffineForm.scalar(this, 0.0)), 1e-8)
    }

    @Test
    fun acosOne() = ddTest {
        assertSafeInclusion(0.0..0.0, acos(AffineForm.scalar(this, 1.0)), 1e-8)
    }

    @Test
    fun acosMinusOne() = ddTest {
        assertSafeInclusion(PI..PI, acos(AffineForm.scalar(this, -1.0)), 1e-8)
    }

    @Test
    fun acosHalf() = ddTest {
        assertSafeInclusion(PI / 3.0..PI / 3.0, acos(AffineForm.scalar(this, 0.5)), 1e-8)
    }

    @Test
    fun acosInterval() = ddTest {
        val y = acos(AffineForm.range(this, -0.5..0.5))
        assertSafeInclusion(PI / 3.0..2.0 * PI / 3.0, y, 1e-6)
    }

    @Test
    fun acosDomain() = ddTest {
        val y = acos(AffineForm.range(this, -1.0..1.0))
        assertSafeInclusion(0.0..PI, y, 1e-6)
    }

    @Test
    fun acosOutsideDomain() = ddTest {
        assertTrue(acos(AffineForm.scalar(this, 2.0)).isEmpty())
    }

    @Test
    fun acosPartialDomain() = ddTest {
        val y = acos(AffineForm.range(this, -2.0..0.5))
        assertSafeInclusion(PI / 3.0..PI, y, 1e-6)
    }

    @Test
    fun acosLinearizationPositive() = ddTest {
        val x = AffineForm.range(this, 0.2..0.8)
        assertTrue(AcosFunction.linearize(x)!!.noise > 0.0)
    }

    @Test
    fun acosLinearizationNegative() = ddTest {
        val x = AffineForm.range(this, -0.8..-0.2)
        assertTrue(AcosFunction.linearize(x)!!.noise > 0.0)
    }

    @Test
    fun curvatureSigns() {
        assertEquals(Curvature.CONVEX, AcosFunction.curvature(RealRange(-0.9, -0.1)))
        assertEquals(Curvature.CONCAVE, AcosFunction.curvature(RealRange(0.1, 0.9)))
    }
}
