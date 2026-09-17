package io.github.tukcps.aadd.util.internal

/** The geometric sequence of powers of 2, for some decimal type */
internal object PowersOf2
{
    private val zero = Decimal.ONE
    private val positives = memoized {
        var cur = zero

        while (true) {
            cur = cur.double()
            yield(cur)
        }
    }
    private val negatives = memoized {
        var cur = zero

        while (true) {
            cur = cur.halve()
            yield(cur)
        }
    }

    /** @return The value of 2^[exponent] via dynamic programming */
    operator fun get(exponent : Int) = when(exponent cmp 0) {
        Ord.LT -> negatives[-(exponent + 1)]
        Ord.EQ -> zero
        Ord.GT -> positives[exponent - 1]
    }

    /** The domain of already computed values */
    private val availableExponents : IntRange get() = -negatives.available .. positives.available

    /** A single entry in the power series
     * @property exponent The BINARY exponent that [value] corresponds to
     * @property value A value exactly equal to 2^[exponent]
     */
    data class Entry(val exponent : Int, val value : Decimal)
    private fun Entry(exponent : Int) = Entry(exponent, get(exponent))

    /** Produces the immediately next negative exponent */
    private fun nextNegative() = negatives.next().let { (ix,x) ->
        Entry(-ix - 1, x)
    }
    /** Produces the immediately next positive exponent */
    private fun nextPositive() = positives.next().let { (ix,x) ->
        Entry(ix + 1, x)
    }

    /** Finds the biggest power of 2 that is <= [x]
     * @param x A positive value
     */
    fun infimum(x : Decimal) : Entry
    {
        require(x.sign > 0) { "power of 2 must be positive" }

        when(val hit = binarySearch(availableExponents) { get(it) cmp x }) {
            // first try binary search over already computed values
            is SearchResult.Hit -> return Entry(hit.infimum)
            // then linear search over positive/negative exponents.
            // Because we must generate them in-order, we cannot use more efficient search here
            SearchResult.EntirelyGreater -> while(true) {
                val next = nextNegative()

                if(next.value <= x)
                    return next
            }
            SearchResult.EntirelyLesser -> while(true) {
                val next = nextPositive()

                return when(next.value cmp x) {
                    Ord.LT -> continue
                    Ord.EQ -> next
                    Ord.GT -> Entry(next.exponent - 1)
                }
            }
        }
    }
}