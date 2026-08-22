package io.github.tukcps.aadd.values.integer

import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.dd.IDD
import io.github.tukcps.aadd.values.integer.LongMath.max
import io.github.tukcps.aadd.values.integer.LongMath.min
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow

/**
 * ## Mathematical functions on [IntegerRange]s.
 *
 * Every function is interpreted as the image of a convex subset of the
 * integer numbers under the corresponding mathematical function.
 *
 * Since an [IntegerRange] can represent only convex subsets of ℤ, the
 * result is always the smallest convex integer subset containing all
 * possible results.
 *
 * ### Constraint propagation
 *
 * Mathematical functions follow *constraint propagation semantics*.
 * Undefined operands do **not** automatically yield [IntegerRange.Empty].
 * Instead, every input value for which the operation is defined contributes
 * to the result.
 *
 * Consequently, [IntegerRange.Empty] is returned **only if no valid result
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
    return IntegerRange(lower ?: LongBound.NegativeInfinity, upper ?: LongBound.PositiveInfinity)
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
    return IntegerRange(lower ?: LongBound.NegativeInfinity, upper ?: LongBound.PositiveInfinity)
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
            max(LongMath.multiply(x.min, x.min)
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
            val lower =
                if (value.min < LongBound.Finite(0)) 0L
                else ceil(kotlin.math.sqrt(value.min.finiteValue.toDouble())).toLong()

            val upper =
                when (value.max) {
                    LongBound.PositiveInfinity -> LongBound.PositiveInfinity
                    is LongBound.Finite -> LongBound.Finite(
                            ceil(kotlin.math.sqrt(value.max.value.toDouble())).toLong()
                    )
                    LongBound.NegativeInfinity -> LongBound.Finite(0)
                }
            IntegerRange(-upper, upper)
        }
    }

fun sqrt(builder: DDBuilder, value: IntegerRange): IDD =
    when {
        value.isEmpty() -> builder.Integers.Empty
        value.max < LongBound.Finite(0) -> builder.Integers.Empty
        else -> {
            val lower =
                if (value.min < LongBound.Finite(0)) LongBound.Finite(0L)
                else LongBound.Finite(ceil(kotlin.math.sqrt(value.min.finiteValue.toDouble())).toLong())

            val upper =
                when (value.max) {
                    LongBound.PositiveInfinity -> LongBound.PositiveInfinity
                    is LongBound.Finite -> LongBound.Finite(
                        ceil(kotlin.math.sqrt(value.max.value.toDouble())).toLong()
                    )
                    LongBound.NegativeInfinity -> LongBound.Finite(0)
                }

            val v = builder.boolean("x")
            val result = v.ite(
                builder.integer(-upper .. -lower),
                builder.integer(lower ..upper))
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

    val result = IntegerRange(
        LongBound.Finite(floor(lower).toLong()),
        LongBound.Finite(ceil(upper).toLong())
    )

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

    if (minDegree <= 0L && maxDegree >= 0L)
        return value.rootRangeExcludingZero(minDegree, maxDegree)

    /*
     * Exact enumeration for small degree ranges.
     */
    val count = maxDegree - minDegree + 1

    if (count <= 32) {
        var result = IntegerRange.Empty

        for (degree in minDegree..maxDegree) {
            val current = root(value, degree)

            result = if (result.isEmpty())
                current
            else
                result join current
        }
        return result
    }

    /*
     * Large finite ranges:
     * use the extremal degrees.
     */
    val low = root(value, minDegree)
    val high = root(value, maxDegree)

    return low join high
}

/**
 * Handles root degree ranges containing zero.
 *
 * Degree zero is undefined, but other degrees may still produce results.
 */
private fun IntegerRange.rootRangeExcludingZero(
    minDegree: Long,
    maxDegree: Long
): IntegerRange {
    var result = IntegerRange.Empty

    for (degree in minDegree..maxDegree) {
        if (degree == 0L)
            continue

        val current = root(this, degree)

        result = if (result.isEmpty())
            current
        else
            result join current
    }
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
fun exp(x: IntegerRange): IntegerRange =
    if (x.isEmpty()) IntegerRange.Empty
    else IntegerRange(LongMath.exp(x.min), LongMath.exp(x.max))


/**
 * Calculates the natural logarithm.
 * Only positive input values are considered.
 * @return enclosing range of logarithmic values
 */
fun ln(x: IntegerRange): IntegerRange {
    if (x.max <= LongBound.Finite(0)) return IntegerRange.Empty
    val lower = when {
            x.min <= LongBound.Finite(0) -> LongBound.NegativeInfinity
            else -> LongMath.ln(x.min)!!
        }
    val upper = LongMath.ln(x.max) ?: return IntegerRange.Empty
    return IntegerRange(lower, upper)
}

fun log(x: IntegerRange, base: IntegerRange): IntegerRange =
    ln(x) / ln(base)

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
    if (x.isEmpty()) return IntegerRange.Empty
    if (x.isOne()) return IntegerRange.Zero
    val min = max(x.min, LongBound.Finite(1) )
    if (min.isInfinite) return IntegerRange(LongBound.PositiveInfinity, LongBound.PositiveInfinity)
    return IntegerRange(log(min.finiteValue, base), log(x.max.finiteValue, base))
}

fun log2(x: IntegerRange): IntegerRange {
    if (x.isEmpty()) return IntegerRange.Empty
    if (x.isOne()) return IntegerRange.Zero
    val min = max(x.min, LongBound.Finite(1))
    if (min.isInfinite) return IntegerRange(LongBound.PositiveInfinity, LongBound.PositiveInfinity)
    return IntegerRange(
        log2(min.finiteValue),
        log2(x.max.finiteValue)
    )
}

private fun log2(x: Long): Long {
    require(x > 0)
    return 63L - x.countLeadingZeroBits()
}

fun log10(x: IntegerRange): IntegerRange =
    IntegerRange(
        log10(x.min.finiteValue),
        log10(x.max.finiteValue)
    )

private fun log10(x: Long): Long {
    require(x > 0)
    var n = x
    var result = 0L
    while (n >= 10) {
        n /= 10
        result++
    }
    return result
}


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

    var result = IntegerRange.Empty
    var e = exp.min.finiteValue
    val last = exp.max.finiteValue

    while (true) {
        result = result join pow(base, e)
        if (e == last) break
        e++
    }

    return result
}

/**
 * Computes 2^x for a non-negative integer interval.
 *
 * @throws IllegalArgumentException if [x] contains negative values.
 */
fun pow2(x: IntegerRange): IntegerRange = when {
    x.isEmpty() -> IntegerRange.Empty
    x.max > 62L -> IntegerRange.All
    else -> IntegerRange(
        1L shl kotlin.math.max(x.min.finiteValue.toInt(), 0),
        1L shl x.max.finiteValue.toInt()
    )
}
