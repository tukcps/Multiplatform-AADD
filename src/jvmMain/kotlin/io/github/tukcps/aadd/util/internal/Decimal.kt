package io.github.tukcps.aadd.util.internal

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Wrapper around the underlying digit storage type that exposes only required operations */
internal actual class Decimal(val value : BigDecimal) : Comparable<Decimal>
{
    actual companion object {
        private val arbitraryPrecision = MathContext(0, RoundingMode.UNNECESSARY)

        actual val ONE : Decimal = Decimal(BigDecimal.ONE)
        private val TWO = Decimal(BigDecimal.TWO)

        actual fun fromString(str : String) : Decimal? = try {
            Decimal(BigDecimal(str))
        } catch(_ : NumberFormatException) {
            // actually signifies exponent overflow
            null
        }
    }

    actual val sign get() = value.signum()
    actual val isZero get() = sign == 0

    /** The exponent for this number in scientific notation */
    actual val decimalExponent get() = value.precision() - value.scale() - 1
    actual val absoluteValue get() = if(sign < 0) Decimal(-value) else this

    actual override fun compareTo(other : Decimal) = value.compareTo(other.value)

    /** Tries to subtract from this decimal, only succeeding if the result would be non-negative */
    actual fun trySubtract(other : Decimal) : Decimal? = when {
        value >= other.value -> Decimal(value - other.value)
        else -> null
    }

    actual fun double() = Decimal(value.multiply(TWO.value, arbitraryPrecision))
    actual fun halve() = Decimal(value.divide(TWO.value, arbitraryPrecision))

    override fun hashCode() : Int = value.hashCode()
    override fun equals(other : Any?) : Boolean = other is Decimal && (value === other.value || compareTo(other) == 0)
    override fun toString() = value.toString()
}


