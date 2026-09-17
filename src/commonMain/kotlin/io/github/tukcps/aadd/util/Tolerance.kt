package io.github.tukcps.aadd.util

import io.github.tukcps.aadd.values.real.DoubleBound
import io.github.tukcps.aadd.values.real.ia.*
import io.github.tukcps.aadd.values.real.toDoubleBound
import kotlin.math.ulp

/** Widens this range by a whole number of ULPs */
private fun RealRange.widenByULP(n : Int) : RealRange
{
    fun widen(b : DoubleBound, m : Int) = when(b) {
        is DoubleBound.Finite -> DoubleBound.Finite(b.value + m * b.value.ulp)
        DoubleBound.NegativeInfinity, DoubleBound.PositiveInfinity -> b
    }

    return RealRange(widen(min, -n), widen(max, n))
}

/** Encapsulates different tolerances used throughout the codebase
 * @param relative An acceptable relative error. e.g. 0.1 for 10% tolerance in both directions.
 * @param absolute An acceptable absolute error, e.g. 0.5 for 0.5 in both directions.
 *                 Applied after [relative].
 * @param ulps A whole number of ULPs of tolerance.
 *             Applied after both [relative] and [absolute] (and to the ULP of that resulting value).
 * */
data class Tolerance(val relative : Double = 0.0, val absolute : Double = 0.0, val ulps : Int = 0)
{
    init {
        require(relative.isFinite() && relative >= 0.0) { "relative error must be finite and non-negative" }
        require(absolute.isFinite() && absolute >= 0.0) { "relative error must be finite and non-negative" }
        require(ulps >= 0) { "ULP error must be non-negative" }
    }

    private val relativeFactor = when(relative) {
        0.0 -> null
        // these operators guarantee proper outwards rounding
        else -> RealRange(1.0) + (RealRange(-1.0, +1.0) * relative)
    }

    /** Values acceptable as zero */
    val zero = widen(0.0)

    /** Widens a range to the maximum acceptable range under these tolerance settings */
    fun widen(r : RealRange) : RealRange
    {
        var r = r

        relativeFactor?.let {
            r *= it
        }

        if(absolute != 0.0)
            r += RealRange(-absolute, +absolute)

        if(ulps != 0)
            r = r.widenByULP(ulps)

        return r
    }

    fun widen(x : DoubleBound) : RealRange = widen(RealRange(x,x))

    /** Widens a double to the range of all values acceptable as equal under these tolerance settings */
    fun widen(x : Double) : RealRange = widen(x.toDoubleBound() ?: throw IllegalArgumentException("Input was NaN"))

    fun areEqual(a : Double, b : Double) : Boolean
    {
        val x = a.toDoubleBound()
        val y = b.toDoubleBound()

        // NaN != NaN
        return x !== null && y !== null && areEqual(x, y)
    }

    fun areEqual(a : DoubleBound, b : DoubleBound) : Boolean = when {
        a == b -> true
        a is DoubleBound.Finite && b is DoubleBound.Finite -> a in widen(b) || b in widen(a)
        else -> false // unequal infinities or infinite == finite
    }

    fun areEqual(a : RealRange, b : RealRange) : Boolean = when {
        a.isEmpty() || b.isEmpty() -> a.isEmpty() && b.isEmpty()
        else -> areEqual(a.min, b.min) && areEqual(a.max, b.max)
    }
}
