package io.github.tukcps.aadd.util.internal

import kotlin.math.max
import kotlin.math.min

/** Number of items contained in this integer range */
internal val ClosedRange<Int>.size get() = if(isEmpty()) 0 else endInclusive - start + 1

internal fun ClosedRange<Int>.drop(n : Int) = when {
    n < 0 -> throw IllegalArgumentException()
    size <= n -> IntRange.EMPTY
    else -> (start + n) .. endInclusive
}

internal inline fun ClosedRange<Int>.dropLastWhile(condition : (Int) -> Boolean) : IntRange
{
    val l = start
    var r = endInclusive

    while(l <= r && condition(r))
        --r

    return l .. r
}

internal inline fun<T> Iterable<T>.countWhile(condition : (T) -> Boolean) : Int
{
    var n = 0

    for(x in this)
    {
        if(! condition(x))
            break

        ++n
    }

    return n
}

internal fun convexHull(xs : List<IntRange>) : IntRange
{
    var best : IntRange? = null

    for(r in xs)
    {
        if(r.isEmpty())
            continue

        best = best?.let { b ->
                min(b.first, r.first) .. max(b.last, r.last)
            } ?: r
    }

    return best ?: IntRange.EMPTY
}

internal fun convexHull(vararg xs : IntRange) = convexHull(xs.asList())
