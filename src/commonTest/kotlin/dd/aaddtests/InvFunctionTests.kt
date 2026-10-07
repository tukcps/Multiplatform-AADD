package dd.aaddtests

import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.DDBuilder.RealMath.inv
import io.github.tukcps.aadd.util.Assertions
import io.github.tukcps.aadd.values.real.aa.InvFunction
import testutil.ddTest
import kotlin.test.Test
import io.github.tukcps.aadd.values.real.aa.*
import io.github.tukcps.aadd.values.real.ia.RealRange
import kotlin.test.*
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble

class InvFunctionTests {

    @Test
    fun invPositive() = ddTest {
        val x = real(1.0..2.0)
        val z = inv(x)
        Assertions.assertSafeInclusion(0.5..1.0, z, 1e-8)
    }

    @Test
    fun invNegative() = ddTest {
        val x = real(-2.0..-1.0)
        val z = inv(x)
        Assertions.assertSafeInclusion(-1.0..-0.5, z, 1e-8)
    }

    @Test
    fun invCrossingZero() = ddTest {
        val x = real(-2.0..2.0)
        val z = inv(x)
    }

    @Test
    fun i() = ddTest {
        val x = real(1.0..2.0)

        println("x       = $x")
        println("min/max = ${x.min} .. ${x.max}")
        println("curv    = ${InvFunction.curvature(x.getRange())}")
    }

    private val bugBuilder = DDBuilder()
    private fun afRange(lo: Double, hi: Double) = AffineForm.range(bugBuilder, lo..hi)

    @Test fun inverseDerivativeOfInv() {
        // f'(x) = -1/x^2 = -4  =>  x = 0.5
        assertEquals(0.5, InvFunction.inverseDerivative(-4.0, RealRange(0.1, 1.0)))
        assertEquals(-0.5, InvFunction.inverseDerivative(-4.0, RealRange(-1.0, -0.1)))
        assertNull(InvFunction.inverseDerivative(1.0, RealRange(0.1, 1.0)))
    }

    @Test fun inverseOfAffineFormIsSound() {
        val x = afRange(2.0, 4.0)
        val r = io.github.tukcps.aadd.values.real.aa.InvFunction.approximate(x)
        assertTrue(r.min.toDouble() <= 0.25)
        assertTrue(r.max.toDouble() >= 0.5)
    }
}
