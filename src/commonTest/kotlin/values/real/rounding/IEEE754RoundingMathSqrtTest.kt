package values.real.rounding

import io.github.tukcps.aadd.values.real.aa.*
import io.github.tukcps.aadd.values.real.rounding.ErrorFreeTransforms
import io.github.tukcps.aadd.values.real.rounding.IEEE754RoundingMath
import io.github.tukcps.aadd.values.real.rounding.Rounding
import kotlin.math.nextUp
import kotlin.test.*

class IEEE754RoundingMathSqrtTest {

    @Test fun sqrtIsDirected() {
        for (i in 1..20000) {
            val x = i * 1.0000001
            val down = IEEE754RoundingMath.sqrt(x, Rounding.DOWN)
            val up = IEEE754RoundingMath.sqrt(x, Rounding.UP)
            val pd = ErrorFreeTransforms.twoProd(down, down)
            val pu = ErrorFreeTransforms.twoProd(up, up)
            assertTrue((pd.value - x) + pd.error <= 0.0, "sqrt DOWN of $x too large")
            assertTrue((pu.value - x) + pu.error >= 0.0, "sqrt UP of $x too small")
            assertTrue(up <= down.nextUp().nextUp(), "sqrt enclosure of $x too wide")
        }
        assertEquals(2.0, IEEE754RoundingMath.sqrt(4.0, Rounding.DOWN))
        assertEquals(2.0, IEEE754RoundingMath.sqrt(4.0, Rounding.UP))
    }
}
