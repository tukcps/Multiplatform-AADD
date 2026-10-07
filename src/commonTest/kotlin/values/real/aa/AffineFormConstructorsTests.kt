package values.real.aa

import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import testutil.ddTest
import kotlin.test.Test
import kotlin.test.assertEquals
import io.github.tukcps.aadd.values.bounds.DoubleBound.Finite
import io.github.tukcps.aadd.values.real.aa.*
import kotlin.test.*

class AffineFormConstructorsTests {

    private val precision = 0.000001

    @Test
    fun testConstructorRangeWithNoiseSymbolNumber() {
        DDBuilder {
            val af = AffineForm.range(this, 1.0 ..2.0, "1")
            assertEquals(1.5, af.central, precision)
            assertEquals(2.0, af.max.toDouble())
            assertEquals(1.0, af.min.toDouble())
            assertEquals(0.5, af.radius, precision)
            assertEquals(1, af.xi.size)
            assertEquals(0.5, af.xi[1])
        }
    }

    @Test
    fun testConstructorRangeWithNoisSymbolNumberAndEqual() {
        DDBuilder {
            val af = AffineForm.range(this, 1.0..1.0, "1")
            assertEquals(1.0, af.central)
            assertEquals(1.0, af.max.toDouble())
            assertEquals(1.0, af.min.toDouble())
            assertEquals(0.0, af.radius)
            assertEquals(0, af.xi.size)
        }
    }

    @Test
    fun testAffineFormSingletons() = ddTest {
        val reals = AF.All
        assertEquals(DoubleBound.NegativeInfinity ..DoubleBound.PositiveInfinity, reals.min..reals.max )
        assertEquals(Double.NaN, reals.central)

        val empty = AF.Empty
        assertEquals(DoubleBound.PositiveInfinity ..DoubleBound.NegativeInfinity, empty.min .. empty.max)
        assertEquals(Double.NaN, empty.central)
    }

    private val bugBuilder = DDBuilder()
    private fun afRange(lo: Double, hi: Double) = AffineForm.range(bugBuilder, lo..hi)

    @Test fun createDoesNotMutateItsArgument() {
        val xi = hashMapOf(7L to 1.0)
        AffineForm.create(bugBuilder, Finite(-2.0), Finite(2.0), 0.0, 0.5, xi)
        assertEquals(hashMapOf(7L to 1.0), xi)
    }
}
