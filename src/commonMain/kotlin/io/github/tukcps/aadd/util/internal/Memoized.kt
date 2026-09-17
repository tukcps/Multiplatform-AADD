package io.github.tukcps.aadd.util.internal

/** A memoized view of a lazy sequence */
internal class Memoized<T>(private val iter : Iterator<T>)
{
    private val cache = ArrayList<T>(512)

    /** The number of sequence entries currently available */
    val available : Int get() = cache.size

    /** Generates the next entry of the memoized sequence
     * @throws NoSuchElementException If the sequence is finite and has no next element
     * */
    fun next() : Pair<Int, T>
    {
        val ix = cache.size
        val x = iter.next()
        cache.add(x)

        return ix to x
    }

    /** Retrieves the value at an arbitrary position in the wrapped sequence.
     * May advance iteration until the requested index is available.
     * @throws NoSuchElementException If the sequence is finite and ends before position [index]
     */
    operator fun get(index : Int) : T
    {
        require(index >= 0)

        if(cache.size > index)
            return cache[index]

        while(true)
        {
            val (ix,x) = next()

            if(ix == index)
                return x
        }
    }
}

/** Augments a sequence with a cache to retrieve previously produced values  */
internal fun<T> memoized(body : suspend SequenceScope<T>.() -> Unit) = Memoized(sequence(body).iterator())
