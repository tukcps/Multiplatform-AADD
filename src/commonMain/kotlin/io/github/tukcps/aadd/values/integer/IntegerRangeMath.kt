package io.github.tukcps.aadd.values.integer

import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.dd.IDD
import io.github.tukcps.aadd.values.IntegerRange
import io.github.tukcps.aadd.values.bounds.LongBound
import io.github.tukcps.aadd.values.bounds.LongMath
import io.github.tukcps.aadd.values.bounds.LongMath.max
import io.github.tukcps.aadd.values.bounds.LongMath.min
import io.github.tukcps.aadd.values.bounds.minus
import io.github.tukcps.aadd.values.bounds.plus
import io.github.tukcps.aadd.values.bounds.unaryMinus
import kotlin.comparisons.maxOf
import kotlin.math.*

/**
 * ## Mathematical functions on [io.github.tukcps.aadd.values.IntegerRange]s.
 *
 * Every function is interpreted as the image of a convex subset of the
 * integer numbers under the corresponding mathematical function.
 *
 * Since an [io.github.tukcps.aadd.values.IntegerRange] can represent only convex subsets of ℤ, the
 * result is always the smallest convex integer subset containing all
 * possible results.
 *
 * ### Constraint propagation
 *
 * Mathematical functions follow *constraint propagation semantics*.
 * Undefined operands do **not** automatically yield [io.github.tukcps.aadd.values.IntegerRange.Empty].
 * Instead, every input value for which the operation is defined contributes
 * to the result.
 *
 * Consequently, [io.github.tukcps.aadd.values.IntegerRange.Empty] is returned **only if no valid result
 * exists**.
 *
 * Examples:
 *
 * * `sqrt([-1,4]) = [0,2]`
 * * `sqrt([-4,-1]) = Empty`
 * * `log([-1,10]) = [0,ln(10)]`
 * * `1 / [0,0] = Empty`
 *
 * Thus, every operation computes the smallest convex integer subset
 * containing all valid results.
 *
 * `abs` returns the absolute value.
 */


/**
 * Returns the sum of two integer ranges.
 *
 * The operation follows set semantics:
 *
 *     A + B = { a + b | a ∈ A, b ∈ B }
 *
 * Undefined bound combinations are conservatively enclosed.
 *
 * @param a 1st summand
 * @param b 2nd summand
 * @return enclosing sum range
 */
fun add(a: IntegerRange, b: IntegerRange): IntegerRange {
    if (a.isEmpty() || b.isEmpty()) return IntegerRange.Empty
    val lower = a.min + b.min
    val upper = a.max + b.max
    return IntegerRange(lower ?: LongBound.NegativeInfinity, upper ?: LongBound.PositiveInfinity)
}

fun add(a: IntegerRange, b: Long): IntegerRange {
    if (a.isEmpty()) return IntegerRange.Empty
    val lower = a.min + LongBound.Finite(b)
    val upper = a.max + LongBound.Finite(b)
    return IntegerRange(lower, upper)
}

/**
 * Returns the difference of two integer ranges.
 * The operation follows set semantics:
 *
 *     A - B = { a - b | a ∈ A, b ∈ B }
 *
 * Undefined combinations are conservatively enclosed.
 * @param a range
 * @return enclosing difference range
 */
fun subtract(a: IntegerRange, b: IntegerRange): IntegerRange {
    if (a.isEmpty() || b.isEmpty()) return IntegerRange.Empty
    val lower = a.min - b.max
    val upper = a.max - b.min
    return IntegerRange(lower ?: LongBound.NegativeInfinity, upper ?: LongBound.PositiveInfinity)
}

fun subtract(a: IntegerRange, b: Long): IntegerRange {
    if (a.isEmpty()) return IntegerRange.Empty
    val lower = a.min - LongBound.Finite(b)
    val upper = a.max - LongBound.Finite(b)
    return IntegerRange(lower, upper)
}

/**
 * Returns the product of two integer ranges.
 *
 * The operation follows set semantics:
 *
 *     A * B = { a * b | a ∈ A, b ∈ B }
 *
 * The result is the smallest convex integer range containing
 * all possible products.
 *
 * @param a 1st range
 * @param b 2nd range
 * @return enclosing product range
 */
fun multiply(a: IntegerRange, b: IntegerRange): IntegerRange {
    if (a.isEmpty() || b.isEmpty()) return IntegerRange.Empty

    // Exact zero absorbs all products incl. infinities.
    if (a.isZero() || b.isZero()) return IntegerRange.Zero

    val products = listOf(
        LongMath.multiply(a.min, b.min),
        LongMath.multiply(a.min, b.max),
        LongMath.multiply(a.max, b.min),
        LongMath.multiply(a.max, b.max)
    )

    val defined = products.filterNotNull()

    return if (defined.isEmpty()) {
        IntegerRange.All
    } else {
        IntegerRange(
            min(*defined.toTypedArray()),
            max(*defined.toTypedArray())
        )
    }
}


/**
 * Returns the quotient of two integer ranges.
 *
 * Division follows set semantics:
 *
 *     A / B = { a / b | a ∈ A, b ∈ B, b != 0 }
 *
 * Divisor intervals containing zero are split into their valid
 * positive and negative parts.
 *
 * @param a dividend range
 * @param b divisor range
 * @return enclosing quotient range
 */
fun divide(a: IntegerRange, b: IntegerRange): IntegerRange {

    /**
     * Splits a range at zero.
     *
     * Returns the non-zero parts of this range.
     */
    fun IntegerRange.splitAtZero(): List<IntegerRange> =
        when {
            isEmpty() ->
                emptyList()

            max < LongBound.Finite(0) ||
                    min > LongBound.Finite(0) ->
                listOf(this)

            isZero() ->
                emptyList()

            else -> {
                val result = mutableListOf<IntegerRange>()

                if (min < LongBound.Finite(0))
                    result += IntegerRange(
                        min,
                        LongBound.Finite(-1)
                    )

                if (max > LongBound.Finite(0))
                    result += IntegerRange(
                        LongBound.Finite(1),
                        max
                    )

                result
            }
        }

    if (a.isEmpty() || b.isEmpty()) return IntegerRange.Empty

    val divisors = b.splitAtZero()

    if (divisors.isEmpty()) return IntegerRange.Empty

    var result = IntegerRange.Empty

    for (divisor in divisors) {
        val quotients = listOf(
            LongMath.divide(a.min, divisor.min),
            LongMath.divide(a.min, divisor.max),
            LongMath.divide(a.max, divisor.min),
            LongMath.divide(a.max, divisor.max)
        )

        val defined = quotients.filterNotNull()

        if (defined.isNotEmpty()) {
            val part = IntegerRange(
                min(*defined.toTypedArray()),
                max(*defined.toTypedArray())
            )

            result =
                if (result.isEmpty())
                    part
                else
                    result join part
        }
    }
    return result
}


/**
 * Returns the remainder of two integer ranges with the semantics of Kotlin's `%`
 * (the sign of the result follows the dividend):
 *
 *     A % B = { a % b | a ∈ A, b ∈ B, b != 0 }
 *
 * @param a dividend range
 * @param b divisor range
 * @return enclosing remainder range; Empty if the divisor is {0} or an operand is empty
 */
fun remainder(a: IntegerRange, b: IntegerRange): IntegerRange {
    if (a.isEmpty() || b.isEmpty() || b.isZero()) return IntegerRange.Empty

    val a0 = a.min
    val a1 = a.max
    if (a0 is LongBound.Finite && a0 == a1 && b.isScalar() && b.min is LongBound.Finite)
        return IntegerRange(a0.value % (b.min as LongBound.Finite).value)

    // |a % b| <= |b| - 1 and |a % b| <= |a|
    val bAbs = max(LongMath.abs(b.min), LongMath.abs(b.max))
    val cap: LongBound =
        if (bAbs is LongBound.Finite) LongBound.Finite(bAbs.value - 1) else LongBound.PositiveInfinity

    return when {
        // a is smaller than every divisor: remainder is a itself
        a.min >= LongBound.Finite(0) && b.min > a.max -> a
        a.min >= LongBound.Finite(0) -> IntegerRange(LongBound.Finite(0), min(a.max, cap))
        a.max <= LongBound.Finite(0) -> IntegerRange(max(a.min, -cap), LongBound.Finite(0))
        else -> IntegerRange(max(a.min, -cap), min(a.max, cap))
    }
}

/**
 * Returns the absolute value of an IntegerRange:
 *
 *     abs(S) = { |x| | x ∈ S }
 *
 * The result overapproximates the smallest convex integer set containing
 * all possible absolute values.
 * @param value input range
 * @return range containing all absolute values
 */
fun abs(value: IntegerRange): IntegerRange =
    when {
        value.isEmpty() ->
            IntegerRange.Empty

        value.max <= LongBound.Finite(0) ->
            IntegerRange(
                absBound(value.max),
                absBound(value.min)
            )

        value.min >= LongBound.Finite(0) ->
            value

        else ->
            IntegerRange(
                LongBound.Finite(0),
                maxOf(
                    absBound(value.min),
                    absBound(value.max)
                )
            )
    }

private fun absBound(value: LongBound): LongBound =
    LongMath.abs(value)

/**
 * Calculates the square of this integer range.
 * The operation follows set semantics:
 *
 *     sqr(S) = { x² | x ∈ S }
 *
 * @return enclosing range of all squared values
 */
fun sqr(x: IntegerRange): IntegerRange =
    when {
        x.isEmpty() -> IntegerRange.Empty
        x.min >= LongBound.Finite(0) -> x * x
        x.max <= LongBound.Finite(0) -> x * x
        else -> IntegerRange(
            LongBound.Finite(0),
            max(
                LongMath.multiply(x.min, x.min)
                    ?: LongBound.PositiveInfinity,
                LongMath.multiply(x.max, x.max)
                    ?: LongBound.PositiveInfinity
            )
        )
    }

/**
 * Calculates the square root of this integer range.
 * The square root is only defined for non-negative values.
 * Negative parts of the input range are removed.
 * The operation follows set semantics:
 *
 *     sqrt(S) = { sqrt(x) | x ∈ S and x >= 0 }
 *
 * TODO: Use split and lower value!
 * @param value the value from which sqrt is calculated
 * @return enclosing range of all square roots
 */
fun sqrt(value: IntegerRange): IntegerRange =
    when {
        value.isEmpty() -> IntegerRange.Empty
        value.max < LongBound.Finite(0) -> IntegerRange.Empty
        else -> {
            val lower = when (value.min) {
                LongBound.NegativeInfinity -> LongBound.Finite(0L)
                LongBound.PositiveInfinity -> LongBound.PositiveInfinity
                is LongBound.Finite -> if (value.min.value <= 0L) {
                    LongBound.Finite(0L)
                } else {
                    LongBound.Finite(floor(sqrt(value.min.value.toDouble())).toLong())
                }
            }

            val upper = when (value.max) {
                LongBound.PositiveInfinity -> LongBound.PositiveInfinity
                is LongBound.Finite -> LongBound.Finite(
                    ceil(sqrt(value.max.value.toDouble())).toLong()
                )
                LongBound.NegativeInfinity -> LongBound.Finite(0)
            }
            IntegerRange(lower, upper)
        }
    }

fun sqrt(builder: DDBuilder, value: IntegerRange): IDD =
    builder.integer(sqrt(value))

/**
 * Calculates the multi-valued inverse of sqr (both positive and negative solutions).
 */
fun inverseSqr(value: IntegerRange): IntegerRange =
    when {
        value.isEmpty() -> IntegerRange.Empty
        value.max < LongBound.Finite(0) -> IntegerRange.Empty
        else -> {
            val upper = when (value.max) {
                LongBound.PositiveInfinity -> LongBound.PositiveInfinity
                is LongBound.Finite -> LongBound.Finite(
                    ceil(kotlin.math.sqrt(value.max.value.toDouble())).toLong()
                )
                LongBound.NegativeInfinity -> LongBound.Finite(0)
            }
            IntegerRange(-upper, upper)
        }
    }

fun inverseSqr(builder: DDBuilder, value: IntegerRange): IDD =
    when {
        value.isEmpty() -> builder.Integers.Empty
        value.max < LongBound.Finite(0) -> builder.Integers.Empty
        else -> {
            val lower = when (value.min) {
                LongBound.NegativeInfinity -> LongBound.Finite(0L)
                LongBound.PositiveInfinity -> LongBound.PositiveInfinity
                is LongBound.Finite -> if (value.min.value <= 0L) {
                    LongBound.Finite(0L)
                } else {
                    LongBound.Finite(ceil(sqrt(value.min.value.toDouble())).toLong())
                }
            }

            val upper =
                when (value.max) {
                    LongBound.PositiveInfinity -> LongBound.PositiveInfinity
                    is LongBound.Finite -> LongBound.Finite(
                        ceil(sqrt(value.max.value.toDouble())).toLong()
                    )
                    LongBound.NegativeInfinity -> LongBound.Finite(0)
                }

            val v = builder.boolean("x")
            val result = v.ite(
                builder.integer(-upper .. -lower),
                builder.integer(lower .. upper))
            result
        }
    }

/**
 * Calculates the n-th root of this integer set.
 *
 * The operation follows constraint propagation semantics:
 *
 *     root(S,n) = { x^(1/n) | x ∈ S and x^(1/n) is defined }
 *
 * Invalid input values are discarded. [IntegerRange.Empty] is returned only
 * if no valid result exists.
 *
 * The result is the smallest convex integer subset containing all valid
 * roots.
 *
 * @param n integer root degree
 * @return enclosing integer range of all valid roots
 */
fun root(value: IntegerRange, n: Long): IntegerRange {
    if (value.isEmpty() || n == 0L) return IntegerRange.Empty
    if (n == 1L) return value

    val degree = kotlin.math.abs(n)

    // Remove invalid values for even roots.
    val input = if (degree % 2L == 0L) {
        when {
            value.max < LongBound.Finite(0) -> return IntegerRange.Empty
            value.min < LongBound.Finite(0) -> IntegerRange(LongBound.Finite(0), value.max)
            else -> value
        }
    } else { value }

    fun nthRoot(value: LongBound): Double =
        when (value) {
            LongBound.NegativeInfinity ->
                if (degree % 2L == 1L)
                    Double.NEGATIVE_INFINITY
                else
                    0.0

            LongBound.PositiveInfinity ->
                Double.POSITIVE_INFINITY

            is LongBound.Finite ->
                if (value.value < 0) {
                    -(-value.value.toDouble())
                        .pow(1.0 / degree.toDouble())
                } else {
                    value.value.toDouble()
                        .pow(1.0 / degree.toDouble())
                }
        }

    val lower = nthRoot(input.min)
    val upper = nthRoot(input.max)

    val lowerBound = when {
        lower == Double.NEGATIVE_INFINITY -> LongBound.NegativeInfinity
        lower == Double.POSITIVE_INFINITY -> LongBound.PositiveInfinity
        lower.isNaN() -> return IntegerRange.Empty
        else -> LongBound.Finite(floor(lower).toLong())
    }

    val upperBound = when {
        upper == Double.NEGATIVE_INFINITY -> LongBound.NegativeInfinity
        upper == Double.POSITIVE_INFINITY -> LongBound.PositiveInfinity
        upper.isNaN() -> return IntegerRange.Empty
        else -> LongBound.Finite(ceil(upper).toLong())
    }

    val result = IntegerRange(lowerBound, upperBound)

    return if (n < 0)
        IntegerRange.One / result
    else
        result
}

/**
 * Calculates roots for a range of possible root degrees.
 *
 * The operation follows constraint propagation semantics:
 *
 *     root(S,N) = { x^(1/n) | x ∈ S, n ∈ N and defined }
 *
 * Every valid degree contributes to the result. The returned range is the
 * smallest convex integer set containing all possible roots.
 *
 * @param value value x
 * @param degree possible root degrees n
 * @return enclosing integer range of all valid roots
 */
fun root(value: IntegerRange, degree: IntegerRange): IntegerRange {
    if (value.isEmpty() || degree.isEmpty()) return IntegerRange.Empty
    if (!degree.isFinite()) return IntegerRange.All
    if (degree.isScalar()) return root(value, degree.min.finiteValue)

    val minDegree = degree.min.finiteValue
    val maxDegree = degree.max.finiteValue

    // Degree zero is undefined; the remaining degrees still contribute.
    var result = IntegerRange.Empty
    if (minDegree < 0L)
        result = result join rootOverDegrees(value, minDegree, minOf(maxDegree, -1L))
    if (maxDegree > 0L)
        result = result join rootOverDegrees(value, maxOf(minDegree, 1L), maxDegree)
    return result
}

/**
 * Hull of the roots of [value] over all degrees in [lo]..[hi], none of which is zero.
 *
 * Small ranges are enumerated. For large ranges the result only depends on the
 * parity of the degree and is monotone in it per parity class, so the four
 * extremal degrees suffice.
 */
private fun rootOverDegrees(value: IntegerRange, lo: Long, hi: Long): IntegerRange {
    val candidates: Collection<Long> =
        if (hi - lo < 32L) (lo..hi).toList()
        else listOf(lo, lo + 1, hi - 1, hi)

    var result = IntegerRange.Empty
    for (d in candidates)
        result = result join root(value, d)
    return result
}

/**
 * Calculates the exponential function of this integer set.
 * The operation follows constraint propagation semantics:
 *
 *     exp(S) = { e^x | x ∈ S }
 *
 * Since exp is monotonically increasing, the result is determined by the
 * interval boundaries.
 * The returned range is the smallest convex integer set containing all
 * possible results.
 *
 * @return enclosing integer range of all exponential values
 */
fun exp(x: IntegerRange): IntegerRange {
    if (x.isEmpty()) return IntegerRange.Empty

    val lower = when (val min = x.min) {
        LongBound.NegativeInfinity -> LongBound.Finite(0L)
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            val d = kotlin.math.exp(min.value.toDouble())
            if (d.isInfinite() || d > Long.MAX_VALUE) LongBound.PositiveInfinity
            else if (d <= 0.0) LongBound.Finite(0L)
            else LongBound.Finite(floor(d).toLong())
        }
    }

    val upper = when (val max = x.max) {
        LongBound.NegativeInfinity -> LongBound.Finite(0L)
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            val d = kotlin.math.exp(max.value.toDouble())
            if (d.isInfinite() || d > Long.MAX_VALUE) LongBound.PositiveInfinity
            else if (d <= 0.0) LongBound.Finite(0L)
            else LongBound.Finite(ceil(d).toLong())
        }
    }

    return IntegerRange(lower, upper)
}


/**
 * Calculates the natural logarithm.
 * Only positive input values are considered.
 * @return enclosing range of logarithmic values
 */
fun ln(x: IntegerRange): IntegerRange {
    if (x.isEmpty() || x.max <= LongBound.Finite(0L)) return IntegerRange.Empty

    val lower = when (val min = x.min) {
        LongBound.NegativeInfinity -> LongBound.Finite(0L)
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            if (min.value <= 1L) LongBound.Finite(0L)
            else {
                val d = ln(min.value.toDouble())
                LongBound.Finite(floor(d).toLong())
            }
        }
    }

    val upper = when (val max = x.max) {
        LongBound.NegativeInfinity -> return IntegerRange.Empty
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            if (max.value <= 0L) return IntegerRange.Empty
            val d = ln(max.value.toDouble())
            LongBound.Finite(ceil(d).toLong())
        }
    }

    return IntegerRange(lower, upper)
}

fun log(x: IntegerRange, base: IntegerRange): IntegerRange {
    if (x.isEmpty() || base.isEmpty() || base.max <= LongBound.Finite(1L))
        return IntegerRange.Empty

    val bMin = maxOf(2L, (base.min as? LongBound.Finite)?.value ?: 2L)
    if (base.isScalar()) return log(x, bMin)

    val high = log(x, bMin)
    val low = (base.max as? LongBound.Finite)?.let { log(x, it.value) } ?: IntegerRange.Zero
    return low join high
}

fun log(x: Long, base: Long): Long {
    require(x > 0)
    require(base > 1)

    var power = 1L
    var result = 0L

    while (power <= x / base) {
        power *= base
        result++
    }
    return result
}

fun log(x: IntegerRange, base: Long): IntegerRange {
    require(base > 1)
    if (x.isEmpty() || x.max <= LongBound.Finite(0L)) return IntegerRange.Empty
    if (x.isOne()) return IntegerRange.Zero

    val lower = when (val min = x.min) {
        LongBound.NegativeInfinity -> LongBound.Finite(0L)
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            if (min.value <= 1L) LongBound.Finite(0L)
            else LongBound.Finite(log(min.value, base))
        }
    }

    val upper = when (val max = x.max) {
        LongBound.NegativeInfinity -> return IntegerRange.Empty
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            if (max.value <= 0L) return IntegerRange.Empty
            val floor = log(max.value, base)
            var p = 1L
            for (i in 0 until floor) {
                p *= base
            }
            val ceil = if (p == max.value) floor else floor + 1L
            LongBound.Finite(ceil)
        }
    }

    return IntegerRange(lower, upper)
}

fun log2(x: IntegerRange): IntegerRange {
    if (x.isEmpty() || x.max <= LongBound.Finite(0L)) return IntegerRange.Empty
    if (x.isOne()) return IntegerRange.Zero

    val lower = when (val min = x.min) {
        LongBound.NegativeInfinity -> LongBound.Finite(0L)
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            if (min.value <= 1L) LongBound.Finite(0L)
            else LongBound.Finite(log2(min.value))
        }
    }

    val upper = when (val max = x.max) {
        LongBound.NegativeInfinity -> return IntegerRange.Empty
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            if (max.value <= 0L) return IntegerRange.Empty
            val floor = log2(max.value)
            val ceil = if (max.value and (max.value - 1L) == 0L) floor else floor + 1L
            LongBound.Finite(ceil)
        }
    }

    return IntegerRange(lower, upper)
}

private fun log2(x: Long): Long {
    require(x > 0)
    return 63L - x.countLeadingZeroBits()
}

fun log10(x: IntegerRange): IntegerRange = log(x, 10L)

private fun log10(x: Long): Long = log(x, 10L)


/** Returns the additive inverse. */
fun negate(x: IntegerRange): IntegerRange =
    IntegerRange(-x.max, -x.min)

/** Returns b^exp. */
fun pow(base: IntegerRange, exp: Long): IntegerRange {
    if (base.isEmpty()) return IntegerRange.Empty

    if (exp < 0L) {
        val hasOne = LongBound.Finite(1L) in base
        val hasMinusOne = LongBound.Finite(-1L) in base

        return when {
            !hasOne && !hasMinusOne -> IntegerRange.Empty
            exp % 2L == 0L          -> IntegerRange.One
            hasOne && hasMinusOne   -> IntegerRange(-1L, 1L)
            hasOne                  -> IntegerRange.One
            else                    -> IntegerRange(-1L)
        }
    }

    if (exp == 0L) return IntegerRange.One
    fun p(x: LongBound) = requireNotNull(LongMath.pow(x, exp))

    return when {
        exp % 2L != 0L -> IntegerRange(p(base.min), p(base.max))
        base.max <= 0L -> IntegerRange(p(base.max), p(base.min))
        base.min >= 0L -> IntegerRange(p(base.min), p(base.max))
        else -> IntegerRange(LongBound.Finite(0L), max(p(base.min), p(base.max)))
    }
}

/** Returns b^e for b∈base and e∈exp. */
fun pow(base: IntegerRange, exp: IntegerRange): IntegerRange {
    if (base.isEmpty() || exp.isEmpty()) return IntegerRange.Empty
    if (!exp.isFinite()) return IntegerRange.All

    val lo = exp.min.finiteValue
    val hi = exp.max.finiteValue

    // Small ranges are enumerated. For large ranges the bounds of b^e are monotone in e
    // within each parity class (and |b^e| is constant for |b| <= 1), so the extremal
    // exponents plus the small ones that change the regime are sufficient.
    val exponents: Collection<Long> =
        if (hi - lo < 64L) (lo..hi).toList()
        else listOf(lo, lo + 1, hi - 1, hi, -2L, -1L, 0L, 1L, 2L).filter { it in lo..hi }

    var result = IntegerRange.Empty
    for (e in exponents)
        result = result join pow(base, e)
    return result
}

/**
 * Computes 2^x for a non-negative integer interval.
 *
 * @throws IllegalArgumentException if [x] contains negative values.
 */
fun pow2(x: IntegerRange): IntegerRange {
    if (x.isEmpty()) return IntegerRange.Empty

    val lower = when (val min = x.min) {
        LongBound.NegativeInfinity -> LongBound.Finite(0L)
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            when {
                min.value < 0L -> LongBound.Finite(0L)
                min.value > 62L -> LongBound.PositiveInfinity
                else -> LongBound.Finite(1L shl min.value.toInt())
            }
        }
    }

    val upper = when (val max = x.max) {
        LongBound.NegativeInfinity -> LongBound.Finite(0L)
        LongBound.PositiveInfinity -> LongBound.PositiveInfinity
        is LongBound.Finite -> {
            when {
                max.value < 0L -> LongBound.Finite(1L)
                max.value > 62L -> LongBound.PositiveInfinity
                else -> LongBound.Finite(1L shl max.value.toInt())
            }
        }
    }

    return IntegerRange(lower, upper)
}
