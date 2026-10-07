package io.github.tukcps.aadd.util.internal

internal fun Long.getBit(ix : Int) = (this ushr ix) and 1L != 0L

internal fun Long.takeLowestBits(n : Int) : Long = when(n) {
    in 0..62 -> this and ((1L shl n) - 1L)
    63 -> this and Long.MAX_VALUE // avoid relying on overflow semantics
    64 -> this // skip masking
    else -> throw IllegalArgumentException()
}


/**
 * Shifts a value s.t. the bit at index [from] moves to index [to]
 * Indices may be outside the valid bit positions.
 */
internal fun Long.autoShift(from : Int, to : Int) : Long = when(val d = to - from) {
    !in -63..63 -> 0L // non-wrapping shift
    in -63..-1 -> ushr(-d)
    in 1..63 -> shl(d)
    else -> this // d == 0
}

/** Constructs a bitmask for the given range of bit indices */
internal fun bitmask(r : IntRange) : Long
{
    TODO()
}