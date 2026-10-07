package io.github.tukcps.aadd.values

import io.github.tukcps.aadd.values.bool.XBool

enum class XBoolImpl : XBool, ScalarValue {
    True,
    False,
    // Possibly either True or False, e.g. depends on an external unknown input
    All { override fun toString() = "Unknown" },
    // Neither True nor False, e.g., Predicate on value that is NaN
    Empty;

    override val value = this

    private fun contains(other : XBoolImpl) : Boolean = when {
        this == All -> true
        other == Empty -> true
        else -> this == other
    }

    private fun intersect(other : XBoolImpl) : XBoolImpl = when {
        this == All || other == Empty -> other
        this == Empty || other == All -> this
        this == other -> this
        else -> Empty
    }

    override fun contains(other: XBool) : Boolean = contains(other.value)
    override fun intersect(other: XBool) : XBoolImpl = intersect(other.value)

    private fun or(other : XBoolImpl) : XBoolImpl = when {
        this == Empty || other == Empty -> Empty
        this == True || other == True -> True
        this == All || other == All -> All
        else -> False
    }

    infix fun or(other : XBool) = or(other.value)

    private fun and(other : XBoolImpl) : XBoolImpl = when {
        this == Empty || other == Empty -> Empty
        this == False || other == False -> False
        this == All || other == All -> All
        else -> True
    }

    infix fun and(other : XBool) = and(other.value)

    private fun join(other : XBoolImpl) = when {
        this == All || other == Empty -> this
        this == Empty || other == All -> other
        this == other -> this
        else -> All
    }

    infix fun join(other : XBool) = join(other.value)
}