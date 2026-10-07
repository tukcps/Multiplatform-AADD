package io.github.tukcps.aadd.util.internal

import io.github.tukcps.aadd.util.internal.EncodedDecimal.*
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.bounds.DoubleBound.*
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.rounding.Rounding
import io.github.tukcps.aadd.values.real.rounding.Rounding.*
import kotlin.math.nextDown
import kotlin.math.nextUp

internal fun Double.setSign(sign : Boolean) = if(sign) unaryMinus() else this

internal val Long.isOdd get() = (this and 1L) == 1L // assume no negative

/** Encodes a decimal as a binary fraction, s.t. the fraction's MSB is at bit [referenceIndex] and its LSB at bit [0]
 * @param referenceBit Reference exponent used to fix the scale of encoded bits. Must be >= the fraction's most significant bit.
 * @param referenceIndex Bit-position (i.e. 0=LSB, 63=MSB) of [referenceBit]
 * @return The encoded bits and the leftover decimal digits, if any.
 */
private fun encodeFraction(
    fraction : Decimal, referenceBit : PowersOf2.Entry, referenceIndex: Int
) : Pair<Long, Decimal?>
{
    require(referenceIndex in 0..<64) { "referenceIndex must be valid bit index" }

    if(fraction.isZero)
        return Pair(0L, null)

    var acc = 0L
    var rest = fraction
    var e = referenceBit.exponent
    var head = 1L shl referenceIndex

    while(head != 0L)
    {
        rest.trySubtract(PowersOf2[e])?.let {
            acc = acc or head

            if(it.isZero)
                return Pair(acc, null)

            rest = it
        }

        --e
        head = head ushr 1
    }

    // rest must be non-zero
    return Pair(acc, rest)
}

/** Union between the possible encoding states of a decimal literal */
internal sealed class EncodedDecimal
{
    /** Represents this value as a rounded double bound */
    abstract fun toDoubleBound(r : Rounding) : DoubleBound
    /** Represents this value as an exact double, if possible */
    abstract val preciseDouble : Double?
    /** The smallest real range that contains this value */
    val smallestContainingRange : RealRange by lazy {
        RealRange(toDoubleBound(DOWN), toDoubleBound(UP))
    }

    /** The case in which a number is too small in magnitude to be represented as double.
     * @param nearestIsZero If true, rounding the target towards nearest would result in 0.0
     */
    data class AbsurdlySmall(val negative : Boolean, val nearestIsZero : Boolean = true) : EncodedDecimal()
    {
        private val zero = if(negative) -0.0 else +0.0
        private val infimum = Double.MIN_VALUE.setSign(negative)

        override fun toDoubleBound(r: Rounding): Finite = Finite(when(r) {
            NEAREST -> if(nearestIsZero) zero else infimum
            TO_ZERO -> zero
            UP -> if(negative) -0.0 else Double.MIN_VALUE
            DOWN -> if(negative) -Double.MIN_VALUE else 0.0
            AWAY -> infimum
        })

        override val preciseDouble: Nothing? = null
    }

    /** The case in which a number is too large in magnitude to be represented as double. */
    data class AbsurdlyHuge(val negative : Boolean) : EncodedDecimal()
    {
        override val preciseDouble: Nothing? = null

        override fun toDoubleBound(r: Rounding): DoubleBound = when(r) {
            // infinity is always infinitely far away from any finite number
            NEAREST, TO_ZERO -> Finite(Double.MAX_VALUE.setSign(negative))
            UP -> if(negative) Finite(-Double.MAX_VALUE) else PositiveInfinity
            DOWN -> if(negative) NegativeInfinity else Finite(Double.MAX_VALUE)
            AWAY -> if(negative) PositiveInfinity else NegativeInfinity
        }
    }

    /** The case in which a number can be represented as a regular double
     * @param truncated The result of rounding the target toward 0
     * @param wasRounded If true, there was some rest left over outside the bounds of [truncated]
     * @param isNearest If true, [truncated] also coincides with the result of rounding the target towards nearest
     * */
    data class Sane(
        val truncated : Double, val wasRounded : Boolean, val isNearest : Boolean,
    ) : EncodedDecimal()
    {
        /** The result of rounding the target away from 0 */
        private val away get() = when {
            !wasRounded -> truncated
            truncated < 0 -> truncated.nextDown()
            else -> truncated.nextUp()
        }

        override val preciseDouble: Double? = if(wasRounded) null else truncated

        override fun toDoubleBound(r: Rounding): Finite = Finite(when(r) {
            else if !wasRounded -> truncated
            NEAREST -> if(isNearest) truncated else away
            TO_ZERO -> truncated
            UP -> if(truncated < 0) truncated else away
            DOWN -> if(truncated < 0) away else truncated
            AWAY -> away
        })
    }
}

internal fun Decimal.encode() : EncodedDecimal
{
    if(this.isZero)
        return Sane(0.0, wasRounded = false, true)

    val sign : Boolean = this.sign < 0
    val fraction = this.absoluteValue
    val decimalExponent = this.decimalExponent

    // catch values with absurd magnitudes. Some unrepresentable values are close enough to the cutoff to propagate further
    // This also avoids generating too many binary fractions (which technically makes the exponent search constant time)
    when {
        decimalExponent < BINARY64.MIN_DECIMAL_EXPONENT -> return AbsurdlySmall(sign)
        decimalExponent > BINARY64.MAX_DECIMAL_EXPONENT -> return AbsurdlyHuge(sign)
    }

    // this is the 53rd bit of the mantissa, which is implicitly 1 (for normal numbers!)
    val highestBit = PowersOf2.infimum(fraction)

    return when(highestBit.exponent) {
        in BINARY64.POSSIBLE_EXPONENTS -> {
            val subnormal = highestBit.exponent in BINARY64.SUBNORMAL_EXPONENTS

            // includes the implicit leading 1 bit (if normal) + an extra bit to tell which way nearest should round
            val refIx = when {
                subnormal -> highestBit.exponent - BINARY64.MIN_SUBNORMAL_EXPONENT
                else -> BINARY64.MANTISSA_WIDTH + 1
            }

            // includes the implicit leading 1 bit + an extra bit to tell which way nearest should round
            val (oversizedMantissa, rest) = encodeFraction(fraction, highestBit, refIx)
            // value of the "halves" place immediately after the encoded mantissa
            val nextBit = oversizedMantissa.isOdd
            val mantissa = (oversizedMantissa ushr 1) and BINARY64.MANTISSA_MASK
            val truncated = when {
                subnormal -> BINARY64.makeSubnormal(sign, mantissa)
                else -> BINARY64.makeNormal(sign, highestBit.exponent, mantissa)
            }

            val isNearest = when {
                rest !== null -> !nextBit // there is some extra rest, so no tied case
                !nextBit -> false // rest doesn't matter if < 1/2
                // tie to even: even value is considered nearest, odd value isn't
                else -> !mantissa.isOdd
            }

            Sane(truncated, wasRounded = rest !== null || nextBit, isNearest = isNearest)
        }
        else if highestBit.exponent > BINARY64.MAX_NORMAL_EXPONENT -> AbsurdlyHuge(sign)
        else -> AbsurdlySmall(sign, nearestIsZero =
            (highestBit.exponent < BINARY64.MIN_SUBNORMAL_EXPONENT - 1) // i.e. 0.000|0...1
                || this == highestBit.value // i.e. 0.000|1 which is rounded toward even, so 0
            // otherwise 0.000|1(001), i.e. a value > the next half which is rounded away from 0
        )
    }
}

private val DECIMAL_FMT = Regex("^[-+]?[0-9]*(\\.[0-9]+)?([eE][-+]?[0-9]+)?$")

internal fun String.toDecimal() : EncodedDecimal
{
    if(this.isEmpty() || !DECIMAL_FMT.matches(this))
        throw NumberFormatException("Illegal decimal literal")

    val big = Decimal.fromString(this)

    if(big === null)
    { // exponent overflow
        val negative = this.startsWith('-')
        val exponentNegative = this.contains("E-", ignoreCase = true)

        // we return an encoded Decimal so that we can shortcut here
        return when {
            exponentNegative -> AbsurdlySmall(negative)
            else -> AbsurdlyHuge(negative)
        }
    }

    return big.encode()
}
