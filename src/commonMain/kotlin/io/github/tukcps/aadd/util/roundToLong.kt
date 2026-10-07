package io.github.tukcps.aadd.util

import io.github.tukcps.aadd.util.internal.BINARY64
import io.github.tukcps.aadd.util.internal.BINARY64.LEADING_ONE
import io.github.tukcps.aadd.util.internal.BINARY64.MANTISSA_WIDTH
import io.github.tukcps.aadd.util.internal.autoShift
import io.github.tukcps.aadd.util.internal.isOdd
import io.github.tukcps.aadd.util.internal.takeLowestBits
import io.github.tukcps.aadd.values.IntegerRange
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.bounds.LongBound
import io.github.tukcps.aadd.values.bounds.LongBound.Finite
import io.github.tukcps.aadd.values.bounds.plus
import io.github.tukcps.aadd.values.bounds.toDoubleBound
import io.github.tukcps.aadd.values.bounds.unaryMinus
import io.github.tukcps.aadd.values.real.rounding.Rounding
import io.github.tukcps.aadd.values.real.rounding.Rounding.*
import kotlin.math.absoluteValue
import kotlin.math.truncate

private fun LongBound.setSign(x : Double) = if(x < 0.0) unaryMinus() else this

private fun<T> Rounding.pick(sign : Double, nearest : T, truncated : T, away : T) : T = when(this) {
    NEAREST -> nearest
    TO_ZERO -> truncated
    UP   -> if(sign < 0.0) truncated else away
    DOWN -> if(sign < 0.0) away      else truncated
    AWAY -> away
}

/** Rounds a double to a Long using the given rounding mode.
 *
 * @param fractionRounding The rounding mode to use for numbers with fractional part.
 * @param wholeRounding If the number is whole but imprecise, this rounding is applied to fill the missing precision.
 *      If set to [NEAREST] or [TO_ZERO], the whole number value is returned as-is.
 *      With [AWAY], the missing bits are set to 1, giving the largest integer that could possibly map to the given float.
 */
fun DoubleBound.roundToLong(fractionRounding : Rounding, wholeRounding : Rounding = NEAREST) : LongBound = when(this) {
    DoubleBound.NegativeInfinity -> LongBound.NegativeInfinity
    DoubleBound.PositiveInfinity -> LongBound.PositiveInfinity
    is DoubleBound.Finite -> when(val e = BINARY64.exponent(value)) {
        else if value in -0.0 .. 0.0 -> Finite(0L)
        in 64 .. Int.MAX_VALUE -> if(value < 0) LongBound.NegativeInfinity else LongBound.PositiveInfinity
        63 -> when {
            value > 0.0 -> LongBound.PositiveInfinity
            BINARY64.mantissa(value) == 0L -> Finite(Long.MIN_VALUE)
            else -> LongBound.NegativeInfinity
        }
        in MANTISSA_WIDTH+1 ..< 63 -> { // whole number (but imprecise)
            val abs = BINARY64.mantissa(value).or(LEADING_ONE).autoShift(from = MANTISSA_WIDTH, to = e)
            val lostBits = e - MANTISSA_WIDTH

            val x = wholeRounding.pick(value,
                nearest = abs,
                truncated = abs,
                away = abs or (1L shl lostBits).dec()
            )

            Finite(x).setSign(value)
        }
        // exact whole number
        MANTISSA_WIDTH -> Finite(BINARY64.mantissa(value) or LEADING_ONE).setSign(value)
        // number with fractional part
        else -> {
            val abs = value.absoluteValue
            val whole = truncate(abs)
            val rest = abs - whole
            val x = whole.toLong()

            val increment = rest != 0.0 && fractionRounding.pick(value,
                nearest = when {
                    rest < 0.5 -> false
                    rest > 0.5 -> true
                    else -> x.isOdd
                },
                away = true,
                truncated = false
            )

            return (Finite(x) + if(increment) 1 else 0).setSign(value)
        }
    }
}

fun Double.roundToLong(r : Rounding, secondary: Rounding = NEAREST) =
    this.toDoubleBound()?.roundToLong(r, secondary)
