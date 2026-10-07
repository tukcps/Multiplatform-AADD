package dd.iddtests

import io.github.tukcps.aadd.DDBuilder.IntMath.inverseSqr
import io.github.tukcps.aadd.DDBuilder.IntMath.log2
import io.github.tukcps.aadd.DDBuilder.IntMath.pow2
import io.github.tukcps.aadd.DDBuilder.IntMath.sqrt
import io.github.tukcps.aadd.dd.IDD
import io.github.tukcps.aadd.util.Assertions.assertEquals
import io.github.tukcps.aadd.values.IntegerRange
import io.github.tukcps.aadd.values.integer.sqr
import testutil.ddTest
import kotlin.test.Test
import kotlin.test.assertTrue
import io.github.tukcps.aadd.Integer
import io.github.tukcps.aadd.dd.*
import kotlin.test.assertEquals

class IDDMathTests {
    @Test
    fun sqrTest() = ddTest {
        assertEquals(0L..9L, sqr(IntegerRange(-3L, 2L)))
    }

    @Test
    fun inverseSqrTestSplit() = ddTest {
        val s = inverseSqr(integer(2L .. 3L))
        assertEquals(-2L..2L, s)
        assertTrue(s is IDD.Internal)
    }

    @Test
    fun sqrtTest() = ddTest {
        val s = sqrt(integer(2L .. 3L))
        assertEquals(1L..2L, s)
        assertTrue(s is IDD.Leaf)
    }

    @Test
    fun sqrtTestJoin() = ddTest {
        val s = sqrt(integer(0L .. 0L))
        assertEquals(0L..0L, s)
        assertTrue(s is IDD.Leaf)
    }


    @Test
    fun testPow2Log2() = ddTest {
        val x = integer(1L .. 2L)
        val y = pow2(x)
        assertEquals(2L .. 4L, y)

        val z = log2(y)
        assertEquals(1L .. 2L, z)

        val nr = integer(-4L .. 4L)
        val nrLog2 = log2(nr)
        assertEquals(0L .. 2L, nrLog2)
    }

    @Test
    fun iddTimesKeepsConditions() = ddTest {
        val x: Integer = boolean("x").ite(integer(1L), integer(2L))
        val y: Integer = integer(3L)
        val p = (x * y).asIdd()
        assertEquals(2, p.numLeaves())
        assertEquals(3L, p.getRange().min.finiteValue)
        assertEquals(6L, p.getRange().max.finiteValue)
    }
}
