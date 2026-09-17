package io.github.tukcps.aadd.util.internal

import io.github.tukcps.aadd.util.internal.Ord.EQ
import io.github.tukcps.aadd.util.internal.Ord.GT
import io.github.tukcps.aadd.util.internal.Ord.LT
import io.github.tukcps.aadd.util.isNotEmpty
import kotlin.math.sign

/** Enum type for more idiomatic pattern match on comparisons */
internal enum class Ord(val int : Int) { LT(-1), EQ(0), GT(+1) }
internal infix fun<T : Comparable<T>> T.cmp(x : T) = Ord.entries[compareTo(x).sign + 1]
/** Allows chaining of [Ord] with [EQ] fallthrough.
 * @receiver Returned only if it isn't [EQ]
 * @param o Returned if `this` is [EQ]
 * @return The first non-[EQ] encountered in the arguments, or [EQ] if both are [EQ]
 */
internal infix fun Ord.or(o : Ord) = when(this) {
    LT, GT -> this
    EQ -> o
}
/** [Ord]-chaining with short-circuiting evaluation.
 * @param lazy Only evaluated if needed
 */
internal inline infix fun Ord.or(lazy : () -> Ord) = when(this) {
    LT, GT -> this
    EQ -> lazy()
}

/** @return lexicographical order of iterables */
internal infix fun<T : Comparable<T>> Iterable<T>.ord(ys : Iterable<T>) : Ord
{
    val i = this.iterator()
    val j = ys.iterator()

    while(i.hasNext() && j.hasNext())
    {
        when(val c = i.next() cmp j.next()) {
            EQ -> continue
            else -> return c
        }
    }

    return when {
        i.hasNext() -> GT
        j.hasNext() -> LT
        else -> EQ
    }
}

/** Result of [binarySearch] */
internal sealed class SearchResult
{
    /** The entire search range was greater than the target value */
    data object EntirelyGreater : SearchResult()
    /** The entire search range was less than the target value */
    data object EntirelyLesser : SearchResult()
    /** A proper infimum was found, or possibly an exactly matching value */
    data class Hit(
        val infimum : Int,
        val exact : Boolean
    ) : SearchResult()
}

/** Performs binary search over a finite domain. Finds the infimum if no exact hit exists.
 * @param ord Function that orders results. Returns e.g. LT to indicate that the given value is less than the target value
 */
internal inline fun binarySearch(domain : IntRange, ord : (Int) -> Ord) : SearchResult
{
    require(domain.isNotEmpty())

    when(ord(domain.first))
    {
        LT -> {} // boundary OK
        EQ -> return SearchResult.Hit(domain.first, true)
        GT -> return SearchResult.EntirelyGreater
    }

    when(ord(domain.last))
    {
        LT -> return SearchResult.EntirelyLesser
        EQ -> return SearchResult.Hit(domain.last, true)
        GT -> {} // Boundary OK
    }

    var tooLow = domain.first
    var tooHigh = domain.last

    while(tooLow + 1 < tooHigh)
    {
        // tooLow < mid < tooHigh
        val mid = tooLow + (tooHigh - tooLow) / 2

        when(ord(mid))
        {
            LT -> tooLow = mid
            EQ -> return SearchResult.Hit(mid, true)
            GT -> tooHigh = mid
        }
    }

    // `tooHigh` will now equal `tooLow + 1`
    return SearchResult.Hit(tooLow, false)
}
