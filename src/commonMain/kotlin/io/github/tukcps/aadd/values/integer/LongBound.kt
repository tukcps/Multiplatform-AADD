package io.github.tukcps.aadd.values.integer

import io.github.tukcps.aadd.values.Bound
import io.github.tukcps.aadd.values.real.DoubleBound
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
 * by [IntegerRange.Empty].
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

    /**
     * Positive infinity.
     */
    data object PositiveInfinity : LongBound

    /**
     * Negative infinity.
     */
    data object NegativeInfinity : LongBound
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

    /**
     * Compares two bounds on the extended integer number line.
     *
     * Only bounds of the same numeric domain can be compared.
     *
     * @param other bound to compare with
     * @return negative, zero, or positive according to ordering
     */
    override operator fun compareTo(other: Bound): Int {
        require(other is LongBound) { "Cannot compare LongBound with ${other::class.simpleName}" }
        return LongMath.compare(this, other)
    }

    infix operator fun compareTo(other: Long): Int =
        LongMath.compare(this, Finite(other))

    infix operator fun compareTo(other: Int): Int =
        LongMath.compare(this, Finite(other.toLong()))

    infix operator fun Long.compareTo(other: LongBound): Int =
        LongMath.compare(Finite(this), other)

    infix fun eq(other: Long): Boolean =
        LongMath.compare(this, Finite(other)) == 0

    infix fun Long.eq(other: LongBound): Boolean =
        LongMath.compare(Finite(this), other) == 0

    fun toDoubleBound(): DoubleBound = when {
        this.isFinite -> DoubleBound.Finite(this.finiteValue.toDouble())
        this.isNegativeInfinity -> DoubleBound.NegativeInfinity
        this.isPositiveInfinity -> DoubleBound.PositiveInfinity
        else -> throw IllegalStateException("Cannot convert $this to DoubleBound")
    }

    fun toDouble(): Double = when {
        this.isFinite -> this.finiteValue.toDouble()
        this.isNegativeInfinity -> Double.NEGATIVE_INFINITY
        this.isPositiveInfinity -> Double.POSITIVE_INFINITY
        else -> throw IllegalStateException("Cannot convert $this to Double")
    }

    /** Narrows this bound to an integer.
     * Returns `null` if the value isn't finite, or does not fit within the bounds of [Int]
     */
    fun toIntOrNull() : Int? = when(this) {
        is Finite if value in Int.MIN_VALUE.toLong() .. Int.MAX_VALUE.toLong() -> value.toInt()
        else -> null
    }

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
    fun asString(): String =
        when (this) {
            is Finite -> value.toString()
            PositiveInfinity -> "*"
            NegativeInfinity -> "-*"
        }
}