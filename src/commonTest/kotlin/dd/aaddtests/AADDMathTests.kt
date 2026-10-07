package dd.aaddtests

import io.github.tukcps.aadd.DDBuilder.RealMath.log2
import io.github.tukcps.aadd.DDBuilder.RealMath.pow2
import io.github.tukcps.aadd.DDBuilder.RealMath.sqr
import io.github.tukcps.aadd.util.Assertions.assertSafeInclusion
import testutil.ddTest
import kotlin.test.Test
import io.github.tukcps.aadd.dd.*
import kotlin.test.assertEquals

class AADDMathTests {

    @Test
    fun pow2Log2Test() = ddTest {
        val x = real(1.0 .. 2.0)
        val y = pow2(x)
        assertSafeInclusion(2.0 .. 4.0, y, 1e-8)

        val z = log2(y)
        assertSafeInclusion(1.0 .. 2.0, z, 1e-8)
    }


    @Test
    fun sqrTest() = ddTest {
        val x = real(-3.0 .. 2.0)
        val sq = sqr(x)
        assertSafeInclusion(0.0 .. 9.0, sq, 1e-8)

        val y = real(1.0 .. 4.0)
        val sqy = sqr(y)
        assertSafeInclusion(1.0 .. 16.0, sqy, 1e-8)
    }

    @Test
    fun toIntRangeRoundsOutwards() = ddTest {
        realMath {
            val i = real(-1.5..2.5).toIntRange()
            assertEquals(-2L, i.min.finiteValue)
            assertEquals(3L, i.max.finiteValue)
        }
    }
}
