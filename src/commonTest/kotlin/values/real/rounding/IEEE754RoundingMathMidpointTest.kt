package values.real.rounding

import io.github.tukcps.aadd.values.bounds.DoubleBound.Finite
import io.github.tukcps.aadd.values.bounds.DoubleBound.NegativeInfinity
import io.github.tukcps.aadd.values.bounds.DoubleBound.PositiveInfinity
import io.github.tukcps.aadd.values.real.aa.*
import io.github.tukcps.aadd.values.real.rounding.IEEE754RoundingMath
import kotlin.test.*

class IEEE754RoundingMathMidpointTest {

    @Test fun midpointDoesNotOverflow() {
        val m = IEEE754RoundingMath.midpoint(1e308, 1.7e308)
        assertTrue(m.value.isFinite())
        assertEquals(1.35e308, m.value, 1e293)
        assertEquals(0.0, IEEE754RoundingMath.midpoint(-1.0, 1.0).value)
        assertEquals(Double.POSITIVE_INFINITY, IEEE754RoundingMath.midpoint(Finite(1.0), PositiveInfinity).value)
        assertEquals(0.0, IEEE754RoundingMath.midpoint(NegativeInfinity, PositiveInfinity).value)
    }
}
