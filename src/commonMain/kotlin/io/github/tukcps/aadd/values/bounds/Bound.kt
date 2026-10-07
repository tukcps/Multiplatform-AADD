package io.github.tukcps.aadd.values.bounds

/**
 * A bound on an ordered numeric domain.
 *
 * A bound may represent
 *
 * * a finite value,
 * * positive infinity,
 * * negative infinity.
 *
 * Concrete implementations are provided by
 * `LongBound` and `DoubleBound`.
 *
 * The total ordering is
 *
 *     -∞ < finite values < +∞ < NaN
 */
sealed interface Bound : Comparable<Bound> {

    /**
     * Returns whether this bound is finite.
     */
    val isFinite: Boolean

    /**
     * Returns whether this bound is infinite.
     */
    val isInfinite: Boolean

    /**
     * Returns whether this bound represents positive infinity.
     */
    val isPositiveInfinity: Boolean

    /**
     * Returns whether this bound represents negative infinity.
     */
    val isNegativeInfinity: Boolean

    /**
     * Returns whether this bound represents zero.
     */
    val isZero: Boolean

    /**
     * Returns whether this bound represents one.
     */
    val isOne: Boolean

    /**
     * Returns -1 if this bound is negative, 0 if it is exactly 0, or +1 if it is positive.
     */
    val sign : Int

    /**
     * Compares two bounds on the extended real number line.
     *
     * This is an internal total ordering used for sorting and selecting
     * bounds. Mathematical comparisons of ranges are handled separately.
     *
     * @param other bound to compare with
     * @return negative, zero or positive according to ordering
     */
    override operator fun compareTo(other: Bound): Int = when {
        this.isFinite && other.isFinite -> when(this) {
            is DoubleBound -> when(other) {
                is DoubleBound -> compareDoubles(finiteValue, other.finiteValue)
                is LongBound -> compareDoubleToLong(finiteValue, other.finiteValue)
            }
            is LongBound -> when(other) {
                is DoubleBound -> -compareDoubleToLong(other.finiteValue, finiteValue)
                is LongBound -> finiteValue.compareTo(other.finiteValue)
            }
        }
        // one infinite
        other.isFinite -> this.sign
        this.isFinite  -> -other.sign
        // both infinite
        else -> this.sign.compareTo(other.sign)
    }

    operator fun compareTo(other : Long) : Int = compareTo(LongBound.Finite(other))
    operator fun compareTo(other : Int) : Int = compareTo(other.toLong())
    operator fun compareTo(other : Double) : Int = compareTo(other.toDoubleBound() ?: throw IllegalStateException("Cannot compare against NaN"))
}

/** Exact comparison of a finite double with a long; avoids the precision loss of converting the long to double. */
private fun compareDoubleToLong(d: Double, l: Long): Int = when {
    d >= 9.223372036854775807E18 -> 1  // 2^63 > Long.MAX_VALUE
    d < -9.223372036854775808E18 -> -1
    else -> {
        val truncated = d.toLong()
        val c = truncated.compareTo(l)
        when {
            c != 0 -> c
            d > truncated.toDouble() -> 1
            d < truncated.toDouble() -> -1
            else -> 0
        }
    }
}

/** Compares finite doubles numerically: unlike [Double.compareTo], -0.0 and 0.0 are equal. */
internal fun compareDoubles(a: Double, b: Double): Int = when {
    a < b -> -1
    a > b -> 1
    else -> 0
}
