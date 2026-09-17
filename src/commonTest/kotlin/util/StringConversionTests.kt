package org.sysmd.math

import io.github.tukcps.aadd.util.internal.BINARY64
import io.github.tukcps.aadd.util.internal.BINARY64.MANTISSA_MASK
import io.github.tukcps.aadd.util.internal.BINARY64.MIN_NORMAL_EXPONENT
import io.github.tukcps.aadd.util.internal.BINARY64.biasedExponent
import io.github.tukcps.aadd.util.internal.BINARY64.exponent
import io.github.tukcps.aadd.util.internal.BINARY64.mantissa
import io.github.tukcps.aadd.util.internal.BINARY64.signBit
import io.github.tukcps.aadd.util.internal.Decimal
import io.github.tukcps.aadd.util.internal.PowersOf2
import io.github.tukcps.aadd.util.toDoubleExact
import io.github.tukcps.aadd.values.real.DoubleBound
import io.github.tukcps.aadd.values.real.DoubleBoundMath.toDouble
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.ia.times
import kotlin.test.*

/** All 715 digits of 2^-1022 */
const val MINIMUM_NORMAL = "2.225073858507201383090232717332404064219215980462331830553327416887204434813918195854283" +
        "159012511020564067339731035811005152434161553460108856012385377718821130777993532002330479610147442583" +
        "636071921565046942503734208375250806650616658158948720491179968591639648500635908770118304874799780887" +
        "753749949451580451605050915399856582470818645113537935804992115981085766051992433352114352390148795699" +
        "609591288891602992641511063466313393663477586513029371762047325631781485664350872122828637642044846811" +
        "407613911477062801689853244110024161447421618567166150540154285084716752901903161322778896729707373123" +
        "334086988983175067838846926092773977972858659654941091369095406136467568702398678315290680984617210924" +
        "625396728515625E-308"

/** 2^-1050 (a subnormal number) */
const val ARBITRARY_SUBNORMAL = "8.2890460584580949809038367768094094999850391613778912669171669218212531313818625" +
        "951345382594038211575302010019534670226467863997874910388471782668880288258982106223461479035410270472893" +
        "215106281337200293203536560170664461359629430497369131025690256803057776378411823358713467355999156824532" +
        "440071923637821542158911038763815782311216691326854301087744240313063776718526796748940436258545100528732" +
        "299480173423997783717180172589175167064278815427026590781186730853523525012689535425180108921410397120103" +
        "758256027951899537937496230906302013308501510551219439293633577106628637878646060038236145204794531095288" +
        "283496166312651594210146888269963065521975647336583413412290348436772774097147981859170541574233226356227" +
        "532960474491119384765625E-317"

class StringConversionTests
{
    companion object {
        private fun StringBuilder.showBits(d : Double)
        {
            append(if(signBit(d)) '-' else '+')
            append("Double(mantissa = ")
            append(mantissa(d).toHexString(HexFormat {
                upperCase = false
                number {
                    prefix = "0x"
                    removeLeadingZeros = true
                }
            }))
            append(", exponent = ")
            exponent(d).let {
                append(if(it < 0) '-' else '+')
                append(it)
            }
            when {
                d.isNaN() -> append(", NaN")
                d.isInfinite() -> append(", INF")
                d == 0.0 -> append(", ZERO")
            }
            append(", value = ").append(d)
            append(")")
        }

        fun Double.toBitString() = buildString { showBits(this@toBitString) }

        private fun StringBuilder.showBits(db : DoubleBound)
        {
            when(db) {
                is DoubleBound.Finite -> showBits(db.value)
                DoubleBound.NegativeInfinity -> append("-INF")
                DoubleBound.PositiveInfinity -> append("+INF")
            }
        }

        fun RealRange.toBitString() = buildString {
            showBits(min)

            if(min != max)
            {
                append("..")
                showBits(max)
            }
        }


        internal fun assertExact(real : String, exact : Double)
        {
            real.toDoubleExact().let {
                val min = it.min
                if(!it.isScalar() || min !is DoubleBound.Finite || exact != min.value)
                    throw AssertionError("Expected <${exact.toBitString()}>, got <${it.toBitString()}>")
            }
        }

        internal fun assertInexact(literal : String, factor : Double, result : Double)
        {
            val r = literal.toDoubleExact()
            val prod = r * factor

            val msg = "${r.toBitString()} * $factor = ${prod.toBitString()} != $result"

            // strict inequalities only guaranteed with proper outwards rounding
            assertIs<DoubleBound.Finite>(prod.min).also {
                assertTrue(it.value < result, msg)
            }
            assertIs<DoubleBound.Finite>(prod.max).also {
                assertTrue(it.value > result, msg)
            }
        }

        internal fun checkMinimumNormal(sign : Boolean, result : RealRange)
        {
            assertFalse(result.isEmpty())
            assertTrue(result.isScalar(), "Not scalar: " + result.toBitString())
            val x = assertIs<DoubleBound.Finite>(result.min).value
            assertEquals(sign, signBit(x))
            assertEquals(0L, mantissa(x))
            assertEquals(1,  biasedExponent(x))
        }

        internal fun assertBitEqual(a : Double, b : Double)
        {
            if(a.toRawBits() != b.toRawBits())
                throw AssertionError("Expected <${a.toBitString()}>, actual <${b.toBitString()}>")
        }

        internal fun checkNormalSubnormalBorderValue(sign : Boolean)
        {
            /** A value too small to be normal but larger than the largest subnormal */
            val borderLiteral = MINIMUM_NORMAL.replace("5E", "4E")
            assertNotEquals(MINIMUM_NORMAL, borderLiteral)

            val r = (if(sign) "-$borderLiteral" else borderLiteral).toDoubleExact()

            assertFalse(r.isEmpty())
            assertFalse(r.isScalar(), r.toBitString())
            val inner = assertIs<DoubleBound.Finite>(if(sign) r.max else r.min).value
            val outer = assertIs<DoubleBound.Finite>(if(sign) r.min else r.max).value

            // largest subnormal
            assertBitEqual(BINARY64.makeSubnormal(sign, MANTISSA_MASK), inner)
            // smallest normal
            assertEquals(BINARY64.makeNormal(sign, MIN_NORMAL_EXPONENT, 0L), outer)
        }
    }

    @Test fun `minimum normal sanity check`() = assertEquals(
        assertNotNull(Decimal.fromString(MINIMUM_NORMAL)),
        PowersOf2[-1022]
    )
    @Test fun `subnormal sanity check`() = assertEquals(
        assertNotNull(Decimal.fromString(ARBITRARY_SUBNORMAL)),
        PowersOf2[-1050]
    )

    @Test fun `simple exact fraction`() = assertExact("1.125", 1.125)
    @Test fun `leading zeroes`() = assertExact("000001.125", 1.125)
    @Test fun `trailing zeroes`() = assertExact("1.125000", 1.125)
    @Test fun `zeroes everywhere`() = assertExact("000001.125000", 1.125)

    @Test fun `whole number`() = assertExact("-100", -100.0)


    @Test fun `simple inexact fraction`() = assertInexact("0.3", 10.0, 3.0)
    @Test fun `inexact with exponent`() = assertInexact("0.233e-7", 1e10, 233.0)


    @Test fun `minimum normal number`() = checkMinimumNormal(false, MINIMUM_NORMAL.toDoubleExact())
    @Test fun `negative minimum normal`() = checkMinimumNormal(true, "-$MINIMUM_NORMAL".toDoubleExact())



    @Test fun `normal subnormal border`() = checkNormalSubnormalBorderValue(false)
    @Test fun `negative normal subnormal border`() = checkNormalSubnormalBorderValue(true)

    @Test fun `exact subnormal`() = ARBITRARY_SUBNORMAL.toDoubleExact().let { r ->
        assertFalse(r.isEmpty())
        assertTrue(r.isScalar(), "Not scalar: " + r.toBitString())
        val x = assertIs<DoubleBound.Finite>(r.min).value

        assertEquals(0, biasedExponent(x), "must be subnormal")
        assertEquals(1, mantissa(x).countOneBits(), "must be power of 2")
    }

    @Test fun `inexact subnormal`() = "8.289046E-317".toDoubleExact().let { r ->
        // number between 2^-1051 and 2^-1050
        assertFalse(r.isEmpty())
        assertFalse(r.isScalar())
        val min = assertIs<DoubleBound.Finite>(r.min).value
        val max = assertIs<DoubleBound.Finite>(r.max).value
        assertEquals(0, biasedExponent(min), "must be subnormal: " + min.toBitString())
        assertEquals(0, biasedExponent(max), "must be subnormal: " + max.toBitString())

        assertEquals(mantissa(min) + 1, mantissa(max))
    }

    @Test
    fun `absurdly small number`()
    {
        "1e-100000".toDoubleExact().also {
            assertFalse(it.isEmpty())
            assertFalse(it.isScalar())
            assertEquals(0.0, it.min.toDouble())
            assertEquals(Double.MIN_VALUE, it.max.toDouble())
        }
    }

    @Test
    fun `absurdly small negative number`()
    {
        "-800e-999".toDoubleExact().also {
            assertFalse(it.isEmpty())
            assertFalse(it.isScalar())
            assertEquals(-Double.MIN_VALUE, it.min.toDouble(), it.toBitString())
            assertBitEqual(-0.0, it.max.toDouble())
        }
    }

    @Test
    fun `absurdly huge number`()
    {
        "1e+1000".toDoubleExact().also {
            assertFalse(it.isEmpty())
            assertFalse(it.isScalar())
            assertIs<DoubleBound.Finite>(it.min).also { min ->
                assertEquals(Double.MAX_VALUE, min.value)
            }
            assertEquals(DoubleBound.PositiveInfinity, it.max)
        }
    }

    @Test
    fun `absurdly huge negative number`()
    {
        "-99e+9999999".toDoubleExact().also {
            assertFalse(it.isEmpty())
            assertFalse(it.isScalar())
            assertEquals(DoubleBound.NegativeInfinity, it.min)
            assertIs<DoubleBound.Finite>(it.max).also { min ->
                assertEquals(-Double.MAX_VALUE, min.value)
            }
        }
    }

    @Test
    fun `absurdly absurdly small number`()
    {
        "12345e-999999999999999".toDoubleExact().also {
            assertFalse(it.isEmpty())
            assertFalse(it.isScalar())
            assertEquals(0.0, it.min.toDouble())
            assertEquals(Double.MIN_VALUE, it.max.toDouble())
        }
    }

    @Test
    fun `absurdly absurdly huge number`()
    {
        "7787e4294967296".toDoubleExact().also {
            assertFalse(it.isEmpty())
            assertFalse(it.isScalar())
            assertEquals(Double.MAX_VALUE, it.min.toDouble())
            assertEquals(DoubleBound.PositiveInfinity, it.max)
        }
    }

    @Test
    fun `without leading 0`() = assertExact(".5", 0.5)
}