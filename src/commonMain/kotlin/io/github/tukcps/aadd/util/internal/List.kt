package io.github.tukcps.aadd.util.internal

internal inline fun<T,A,B> Iterable<T>.partition(f : (T) -> Pair<A,B>) : Pair<List<A>, List<B>>
{
    val size = (this as? Collection)?.size
    val aBuf = if(size !== null) ArrayList<A>(size) else mutableListOf<A>()
    val bBuf = if(size !== null) ArrayList<B>(size) else mutableListOf<B>()

    for(x in this)
    {
        val (a,b) = f(x)
        aBuf.add(a)
        bBuf.add(b)
    }

    return Pair(aBuf, bBuf)
}
