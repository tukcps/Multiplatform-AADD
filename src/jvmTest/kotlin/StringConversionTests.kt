package org.sysmd.math.jvm

import io.github.tukcps.aadd.util.internal.*
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.real.rounding.Rounding
import org.sysmd.math.StringConversionTests.Companion.assertBitEqual
import org.sysmd.math.StringConversionTests.Companion.assertExact
import java.math.*
import kotlin.test.*

class StringConversionTests {

    private fun assertExact(big : BigDecimal) = assertExact(big.toString(), big.toDouble())

    private val infPrecision = MathContext(0, RoundingMode.UNNECESSARY)
    private fun assertExact(n : Int, d : Int) = assertExact(BigDecimal(n).divide(BigDecimal(d), infPrecision))

    @Test fun `binary fraction 1`() = assertExact(27, 32)
    @Test fun `binary fraction 2`() = assertExact(55, 64)
    @Test fun `binary fraction 3`() = assertExact(115, 128)
    @Test fun `binary fraction 4`() = assertExact(241, 256)
    @Test fun `binary fraction 5`() = assertExact(231, 256)
    @Test fun `binary fraction 6`() = assertExact(4095, 4096)

    @Test fun `ensure tied value rounds towards even`() {
        val x = PowersOf2[0].value + PowersOf2[-BINARY64.MANTISSA_WIDTH].value +
                PowersOf2[-BINARY64.MANTISSA_WIDTH - 1].value

        val e = assertIs<EncodedDecimal.Sane>(Decimal(x).encode())
        assertTrue(e.wasRounded)
        assertFalse(e.isNearest)
        assertBitEqual(BINARY64.makeNormal(false, 0, 1), e.truncated)
        assertBitEqual(BINARY64.makeNormal(false, 0, 2), assertIs<DoubleBound.Finite>(e.toDoubleBound(Rounding.NEAREST)).value)
    }

    @Test fun `ensure tied value rounds away from odd`() {
        val x = PowersOf2[0].value + PowersOf2[-BINARY64.MANTISSA_WIDTH + 1].value +
                PowersOf2[-BINARY64.MANTISSA_WIDTH - 1].value

        val e = assertIs<EncodedDecimal.Sane>(Decimal(x).encode())
        assertTrue(e.wasRounded)
        assertTrue(e.isNearest)
        assertBitEqual(BINARY64.makeNormal(false, 0, 2), e.truncated)
        assertBitEqual(BINARY64.makeNormal(false, 0, 2), assertIs<DoubleBound.Finite>(e.toDoubleBound(Rounding.NEAREST)).value)
    }
}