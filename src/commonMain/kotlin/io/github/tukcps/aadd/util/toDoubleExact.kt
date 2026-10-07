package io.github.tukcps.aadd.util

import io.github.tukcps.aadd.util.internal.BINARY64
import io.github.tukcps.aadd.util.internal.BINARY64.MANTISSA_MASK
import io.github.tukcps.aadd.util.internal.BINARY64.MANTISSA_WIDTH
import io.github.tukcps.aadd.util.internal.isOdd
import io.github.tukcps.aadd.util.internal.takeLowestBits
import io.github.tukcps.aadd.util.internal.toDecimal
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.rounding.Rounding
import io.github.tukcps.aadd.values.real.rounding.Rounding.*
import kotlin.math.absoluteValue
import kotlin.math.nextDown
import kotlin.math.nextUp

/**
 * Converts a string into a platform double.
 * If the given value cannot be represented by a [Double] value exactly, returns the two Double values that are closest.
 *
 * Accepts finite decimal literals, with optional sign, and optional exponent.
 * The decimal separator and fractional digits may be omitted.
 * If no digits appear before a decimal dot, 0 is assumed as the integer component.
 *
 * The result will never be empty.
 * It may contain one infinite bound if the given finite value cannot be represented with finite values.
 * In that case, the other bound is the finite [Double] value closest to the given value.
 */
fun String.toDoubleExact() : RealRange = toDecimal().smallestContainingRange


fun Long.toDouble(r : Rounding) : Double
{
    val sign = this < 0
    val abs = this.absoluteValue
    val highestIx = 63 - abs.countLeadingZeroBits()

    if(highestIx < 0)
        return 0.0

    val lostBits = highestIx - MANTISSA_WIDTH

    if(lostBits <= 0)
        return BINARY64.makeNormal(sign, highestIx, (abs shl -lostBits) and MANTISSA_MASK)

    val truncatedMantissa = (abs ushr lostBits) and MANTISSA_MASK
    val truncated = BINARY64.makeNormal(sign, highestIx, truncatedMantissa)
    val lost = abs.takeLowestBits(lostBits)

    if(lost == 0L)
        // only 0s were lost; truncation is exact
        return truncated

    val away = if(sign) truncated.nextDown() else truncated.nextUp()
    // value of the highest lost bit, i.e. the halfway point between truncated and away
    val halfway = 1L shl (lostBits - 1)

    return when(r) {
        NEAREST -> when {
            lost < halfway -> truncated
            lost > halfway -> away
            // exact tie: round to even
            truncatedMantissa.isOdd -> away
            else -> truncated
        }
        TO_ZERO -> truncated
        UP -> if(sign) truncated else away
        DOWN -> if(sign) away else truncated
        AWAY -> away
    }
}

fun Long.toDoubleExact() : RealRange = RealRange(
    toDouble(DOWN), toDouble(UP)
)
