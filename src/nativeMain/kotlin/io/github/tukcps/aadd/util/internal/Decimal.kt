package io.github.tukcps.aadd.util.internal

import io.github.tukcps.aadd.values.integer.LongBound
import io.github.tukcps.aadd.values.integer.plus
import kotlin.experimental.ExperimentalNativeApi

private val Int.isOdd get() = (this and 1) == 1
private val Byte.isOdd get() = toInt().isOdd
private fun Boolean.int(n : Int) = if(this) n else 0
private val Boolean.int get() = int(1)
private const val B0 = 0.toByte()

/** An arbitrary-precision number. */
@OptIn(ExperimentalNativeApi::class) // for assert
internal actual class Decimal(
    val negative : Boolean,
    /** The digits of this number, treated as a fraction with one leading digit.
     * i.e. "1234567" corresponds to a value (before applying scale) of "1.234567"
     *
     * Stored as byte values in the range 0..9, in order from most to least significant.
     * This wastes 5 bits per byte, but packed BCD is more complicated + no kotlin support
     *
     * Must not be mutated externally after constructing the object.
     *
     * @see slice For translating external indices into array indices
     */
    val digitStorage : ByteArray,
    /** A multiplier applied to [digitStorage], stored as a power of 10 */
    actual val decimalExponent : Int,
    /** Selects a subrange of [digitStorage] that contains the actual digits.
     * Used to discard trailing and leading 0s.
     * An empty range corresponds to a 0 value.
     */
    val slice : IntRange = digitStorage.indices,
) : Comparable<Decimal>
{
    actual companion object {
        actual val ONE: Decimal = Decimal(false, byteArrayOf(1), 0)
        val ZERO : Decimal = Decimal(false, byteArrayOf(), 0)

        /** Normalizes a decimal before constructing.
         * Trims off leading and trailing 0s (preserving fraction value).
         * Turns 0-values into canonical [ZERO].
         */
        fun normalize(negative : Boolean, buf : ByteArray, decimalExponent : Int, slice : IntRange = buf.indices) : Decimal
        {
            val leading = slice.countWhile { buf[it] == B0 }
            val slice = slice.drop(leading).dropLastWhile { buf[it] == B0 }

            if(slice.isEmpty())
                return ZERO // all 0s

            return Decimal(negative, buf, decimalExponent - leading, slice)
        }

        actual fun fromString(str: String): Decimal?
        {
            /** @return the minimum positive value in [xs] */
            fun minPos(vararg xs : Int) = xs.asSequence().filter { it >= 0 }.min()

            // maybe this method should accept a regex match as proof of syntax + to avoid re-doing this unpacking...
            val (hasSign, negative) = when(str[0]) {
                '+' -> Pair(true, false)
                '-' -> Pair(true, true)
                else -> Pair(false, false)
            }
            val dot = str.indexOf('.')
            val e = str.indexOf('E', ignoreCase = true)

            val wholePart = (hasSign.int ..< minPos(dot, e, str.length))
            val fractionPart = if(dot < 0) IntRange.EMPTY else (dot+1 ..< minPos(e, str.length))
            val expPart = if(e < 0) IntRange.EMPTY else e+1 ..< str.length

            // adjust exponent s.t. it is correct for leftmost digit (-1 is correct for a 0-width whole part)
            val exponentAdjust = wholePart.size - 1 // this could overflow if the number has 2^31 digits...

            if((wholePart.asSequence() + fractionPart.asSequence()).all { str[it] == '0' })
                // check this first so that exponent overflow is ignored in this case
                return ZERO

            val exponent = if(expPart.isEmpty()) exponentAdjust else try {
                (LongBound.parse(str.substring(expPart)) + exponentAdjust).toIntOrNull()
                    // catch arithmetic exponent overflow
                    ?: return null
            } catch(_ : NumberFormatException) {
                return null // must be exponent overflow, since we already checked for format
            }

            // store into array
            val digits = ByteArray(wholePart.size + fractionPart.size)

            for((i,j) in (wholePart.asSequence() + fractionPart.asSequence()).withIndex())
                digits[i] = str[j].digitToInt().toByte()

            return normalize(negative, digits, exponent)
        }
    }

    init {
        if(slice.isEmpty())
        {
            assert(decimalExponent == 0) { "Canonical 0.0 must have exponent 0" }
            assert(!negative) { "-0.0 is forbidden" }
        }
        else
        {
            assert(firstDigit != B0) { "Leading 0" }
            assert(lastDigit != B0) { "Trailing 0" }
        }
    }

    actual val isZero : Boolean = slice.isEmpty()

    actual val sign: Int = when {
        isZero -> 0
        negative -> -1
        else -> +1
    }

    actual val absoluteValue: Decimal get() = when {
        negative -> Decimal(false, digitStorage, decimalExponent, slice)
        else -> this
    }

    val digits = slice.asSequence().map { digitStorage[it] }
    val reversedDigits = slice.reversed().asSequence().map { digitStorage[it] }

    /** The leftmost i.e. most significant digit */
    val firstDigit get() = when {
        slice.isEmpty() -> 0
        else -> digitStorage[slice.first]
    }
    /** The rightmost i.e. least significant digit */
    val lastDigit get() = when {
        slice.isEmpty() -> 0
        else -> digitStorage[slice.last]
    }

    /** The range of exponents for which this decimal has non-zero digits */
    val exponentRange = decimalExponent - slice.size + 1 .. decimalExponent

    /** Retrieves the digit of this decimal with exponent [x],
     * i.e. `floor(this / (10^x)) % 10`
     * Pads the decimal with infinitely many 0s left and right.
     */
    fun getDigit(x : Int) : Byte = when {
        x !in exponentRange -> B0
        else -> digitStorage[slice.first + decimalExponent - x]
    }

    actual override operator fun compareTo(other: Decimal): Int = (sign cmp sign).or {
        if(isZero) // signs are already equal
            return Ord.EQ.int

        decimalExponent cmp other.decimalExponent
    }.or {
        // lexicographical is correct because we enforce canonical form
        digits.asIterable() ord other.digits.asIterable()
    }.int

    actual fun trySubtract(other: Decimal): Decimal? {
        require(!this.negative && !other.negative) { "Negative operands to trySubtract not supported" }

        when {
            this.isZero && other.isZero -> return ZERO
            this.isZero -> return null
            other.isZero -> return this
        }

        if((this.decimalExponent cmp other.decimalExponent) or (firstDigit cmp other.firstDigit) == Ord.LT)
            return null // trivially lesser

        val exponents = convexHull(this.exponentRange, other.exponentRange)
        val buf = ByteArray(exponents.size) // Just an upper bound, we may need to slice afterward
        var i = buf.size // right to left
        var carry = false

        for(e in exponents) // low to high
        {
            var digit = this.getDigit(e).toInt() - other.getDigit(e).toInt() - carry.int
            carry = digit < 0

            if(carry)
            {
                digit += 10
                assert(digit >= 0)
            }

            buf[--i] = digit.toByte()
        }

        return when {
            carry -> null
            else -> normalize(false, buf, decimalExponent, i ..< buf.size)
        }
    }

    actual fun double(): Decimal {
        if(isZero)
            return ZERO

        val dropLast = lastDigit == 5.toByte()
        val prepend1 = firstDigit >= 5

        val buf = ByteArray(slice.size - dropLast.int + prepend1.int)
        var i = buf.size // right to left
        var carry = 0
        var tail = dropLast // track whether a 0 value needs to be dropped still

        for(d in reversedDigits.map { it.toInt() }) // low to high
        {
            val acc = d*2 + carry
            val digit = acc % 10
            carry = acc / 10

            if(!tail || digit != 0)
            {
                buf[--i] = digit.toByte()
                tail = false
            }
        }

        if(carry != 0)
            buf[--i] = carry.toByte()

        assert(i == 0) { "Our length math was wrong" }
        return Decimal(negative, buf, decimalExponent + prepend1.int)
    }

    actual fun halve(): Decimal
    {
        if(isZero)
            return ZERO

        val dropFirst = firstDigit < 2 // whether the first digit will get dropped
        val append5 = lastDigit.isOdd // whether the last digit will need a .5 extension

        val buf = ByteArray(slice.size - dropFirst.int + append5.int)
        var i = 0
        var carry = false

        for(d in digits.map { it.toInt() })
        {
            val digit = d/2 + carry.int(5)
            carry = d.isOdd

            if(i != 0 || digit != 0)
                buf[i++] = digit.toByte()
        }

        if(carry)
            buf[i++] = carry.int(5).toByte()

        assert(i == buf.size) { "Our length math was wrong" }
        return Decimal(negative, buf, decimalExponent - dropFirst.int)
    }

    override fun equals(other: Any?): Boolean = other is Decimal && (this cmp other) == Ord.EQ

    private val hashCode by lazy {
        val i = negative.hashCode()*31 + decimalExponent.hashCode()
        digits.fold(i) { acc, d -> acc*31 + d.hashCode()  }
    }

    override fun hashCode(): Int = hashCode

    fun toScientificString(
        forceSign : Boolean = false, forceDot : Boolean = false,
        forceExponent : Boolean = false, forceExponentSign : Boolean = false
    ): String = buildString {
        if(forceSign || negative)
            append(if(negative) '-' else '+')

        var head = true
        var dot = false

        for(i in slice)
        {
            if(!head && !dot)
            {
                append('.')
                dot = true
            }

            append('0' + digitStorage[i].toInt())
            head = false
        }

        if(head)
            append('0')

        if(!dot && forceDot)
            append(".0")

        if(forceExponent || decimalExponent != 0)
        {
            append("E")

            if(forceExponentSign && decimalExponent >= 0)
                append('+')

            append(decimalExponent)
        }
    }

    override fun toString(): String = toScientificString()
}