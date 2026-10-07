package dd

import io.github.tukcps.aadd.Integer
import io.github.tukcps.aadd.Real
import io.github.tukcps.aadd.dd.*
import io.github.tukcps.aadd.util.Assertions.assertSafeInclusion
import io.github.tukcps.aadd.values.real.ia.RealRange
import testutil.ddTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DDFunctionsTests {

    /**
     * Check that typical use case parses and does not lead into infinite self-recursion.
     * Typical use case: development of methods that work with erased type information.
     */
    @Test
    fun testPlus() = ddTest {
        val select = true
        val a = if (select) real(1.0) else integer(2)
        val b = if (select) real(2.0) else integer(3)
        val c = a + b
        assertTrue(c is Real)
        assertEquals(3.0, c.min.finiteValue)
    }

    @Test
    fun testPlusDouble() = ddTest {
        val select = true
        val a = if (select) real(1.0) else integer(2)
        val c = a + 2.0
        assertTrue(c is Real)
        assertEquals(3.0, c.min.finiteValue)
    }

    @Test
    fun testMinus() = ddTest {
        val select = true
        val a = if (select) real(1.0) else integer(2)
        val b = if (select) real(2.0) else integer(3)
        val c = a - b
        assertTrue(c is Real)
        assertEquals(-1.0, c.min.finiteValue)
    }

    @Test
    fun testTimesTest() = ddTest {
        val select = true
        val a = if (select) real(1.0) else integer(2)
        val b = if (select) real(2.0) else integer(3)
        val c = a * b
        assertTrue(c is Real)
        assertEquals(2.0, c.min.finiteValue)
    }

    @Test
    fun divTest() = ddTest {
        for (select in listOf(true, false)) {
            val a = if (select) real(1.0) else integer(2)
            val b = if (select) real(2.0) else integer(3)
            val c = a / b
            if (select) {
                assertTrue(c is Real)
                assertEquals(0.5, c.min.finiteValue, 0.0000001)
            } else {
                assertTrue(c is Integer)
                assertEquals(0L, c.min.finiteValue)
            }
        }
    }

    @Test
    fun sqrSqrtTest() = ddTest {
        val x = real(-3.0 .. 2.0) as DD<*>
        val sq = sqr(x)
        assertSafeInclusion(0.0 .. 9.0, sq as AADD, 1e-10)
        val sqrtSq = sqrt(sq)
        assertSafeInclusion(0.0 .. 3.0, sqrtSq as AADD, 1e-10)
        val invSqrSq = inverseSqr(sq)
        assertSafeInclusion(-3.0 .. 3.0, invSqrSq as AADD, 1e-10)
    }

    @Test
    fun pow2log2Test() = ddTest {
        val x = real(-3.0 .. 2.0) as DD<*>
        val pow = pow2(x)
        assertSafeInclusion(0.125..4.0, pow as AADD, 1e-10)
        val logPow = log2(pow)
        assertSafeInclusion(-3.0 .. 2.0, logPow as AADD, 1e-10)
    }

    @Test
    fun iteTest() = ddTest {
        val select: DD<*> = real(1.0..2.0) greaterThanOrEquals real(0.5..1.5)
        val a: DD<*> = select.ite(real(1.0) as DD<*>, real(2.0) as DD<*>)
        assertSafeInclusion(1.0..2.0, a as AADD, 1e-10)
    }

    @Test
    fun inequalityTest() = ddTest {
        val a = real(1.0) as DD<*>
        val b = real(2.0) as DD<*>
        val c = a == b
        assertEquals(false, c)
    }

    @Test
    fun intersectTest() = ddTest {
        val a = real(1.0..3.0) as DD<*>
        val b = real(2.0..3.0) as DD<*>
        val c = a intersect b
        assertSafeInclusion(2.0..3.0, c.asAadd(), 1e-10)
    }

    @Test
    fun intersectTest2() = ddTest {
        val a = real(1.0..3.0)
        val b = RealRange(2.0, 3.0)
        val c = a intersect b
        assertSafeInclusion(2.0..3.0, c.asAadd(), 1e-10)
    }
}