package io.github.tukcps.aadd.values.bounds

import io.github.tukcps.aadd.util.toDouble
import io.github.tukcps.aadd.util.toDoubleExact
import io.github.tukcps.aadd.values.IntegerRange
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.rounding.Rounding
import kotlin.jvm.JvmInline
import kotlin.math.sign

/**
 * A bound on the extended integer number line.
 *
 * A [LongBound] represents either a finite integer value or an infinite
 * boundary.
 *
 * Invalid mathematical results are not represented as bounds. If an
 * operation has no valid result, the corresponding range is represented
 * by [io.github.tukcps.aadd.values.IntegerRange.Empty].
 *
 * Note: Implemented as interface + value type for the general case of a finite value.
 * No object allocation hence for finite values.
 */
sealed interface LongBound : Bound {
    companion object {
        /**
         * Parses a single integer bound.
         * Permits leading or trailing whitespace.
         *
         * @throws NumberFormatException If a finite number is specified that does not fit within the bounds of [Long]
         * @param text textual bound
         * @return parsed bound
         */
        fun parse(text: String): LongBound =
            when (text.trim()) {
                "*", "+*" -> PositiveInfinity
                "-*" -> NegativeInfinity
                else -> Finite(text.trim().toLong())
            }
    }

    /**
     * Returns the finite value.
     * @throws ClassCastException if this bound is not finite
     */
    val finiteValue: Long
        get() = (this as Finite).value

    /**
     * Finite integer bound.
     */
    @JvmInline
    value class Finite(val value: Long) : LongBound
    {
        override fun toString(): String = value.toString()
    }

    /**
     * Positive infinity.
     */
    data object PositiveInfinity : LongBound
    {
        override fun toString(): String = "*"
    }

    /**
     * Negative infinity.
     */
    data object NegativeInfinity : LongBound
    {
        override fun toString(): String = "-*"
    }

    override val isFinite: Boolean
        get() = this is Finite
    override val isInfinite: Boolean
        get() = this === PositiveInfinity || this === NegativeInfinity

    override val isPositiveInfinity: Boolean
        get() = this === PositiveInfinity

    override val isNegativeInfinity: Boolean
        get() = this === NegativeInfinity

    override val isZero: Boolean
        get() = this is Finite && value == 0L

    override val isOne: Boolean
        get() = this is Finite && value == 1L

    override val sign : Int get() = when(this) {
	    is Finite -> value.sign
	    NegativeInfinity -> -1
	    PositiveInfinity -> +1
    }

    infix fun eq(other: Long): Boolean =
        LongMath.compare(this, Finite(other)) == 0

    infix fun Long.eq(other: LongBound): Boolean =
        LongMath.compare(Finite(this), other) == 0

    fun toDoubleBound(r : Rounding): DoubleBound = when(this) {
        is Finite -> DoubleBound.Finite(this.value.toDouble(r))
        NegativeInfinity -> DoubleBound.NegativeInfinity
        PositiveInfinity -> DoubleBound.PositiveInfinity
    }

    fun toDouble(r : Rounding): Double = when(this) {
        is Finite -> this.value.toDouble(r)
        NegativeInfinity -> Double.NEGATIVE_INFINITY
        PositiveInfinity -> Double.POSITIVE_INFINITY
    }

    fun toDoubleExact() : RealRange = when(this) {
        is Finite -> value.toDoubleExact()
        NegativeInfinity -> RealRange(DoubleBound.NegativeInfinity)
        PositiveInfinity -> RealRange(DoubleBound.PositiveInfinity)
    }

    /** Narrows this bound to an integer.
     * Returns `null` if the value isn't finite, or does not fit within the bounds of [Int]
     */
    fun toIntOrNull() : Int? = when(this) {
        is Finite if value in Int.MIN_VALUE.toLong() .. Int.MAX_VALUE.toLong() -> value.toInt()
        else -> null
    }

    /** Compact [IntegerRange] constructor.
     * Not in LongBoundOperators to explicitly shadow the default implementation via [Comparable].
     */
    operator fun rangeTo(max : LongBound) = IntegerRange(this, max)
    operator fun rangeUntil(max : LongBound) = rangeTo(max - 1L)

    /**
     * Returns a textual representation.
     *
     * Examples:
     *
     * ```
     * 42       -> "42"
     * +∞       -> "*"
     * -∞       -> "-*"
     * ```
     */
    abstract override fun toString(): String
}
