package io.github.tukcps.aadd.values.bool


import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.dd.BDD
import io.github.tukcps.aadd.dd.DD
import io.github.tukcps.aadd.values.XBoolImpl

/**
 * The interface XBool serves as an abstraction of a multivalued Boolean variable.
 * It can take the values
 * - True,
 * - False,
 * - XBool (for unknown in the sense that it can be refined to True or False),
 * - Empty (Not-a-Boolean; for the case that a value or dependency is not "Feasible" by a path condition)
 */
interface XBool {
    // Value
    val value: XBoolImpl

    // The constants ...
    companion object {
        val Empty = XBoolImpl.Empty
        val True = XBoolImpl.True
        val False = XBoolImpl.False
        @Deprecated("Replace with All", ReplaceWith("All"))
        val XBool get() = All
        val All = XBoolImpl.All

        fun valueOf(s: String): XBoolImpl = when(s) {
            "True" -> True
            "False" -> False
            "X", "All" -> All
            "NaB" -> Empty
            "Empty" -> Empty
            else -> throw IllegalArgumentException("Not an XBool value")
        }

        /** Pretend constructor for lifting boolean values */
        operator fun invoke(boolean: Boolean) = when(boolean) {
            true -> True
            false -> False
        }
    }

    override fun equals(other: Any?): Boolean
    fun intersect(other: XBool): XBool
    operator fun contains(other: XBool): Boolean

    fun valueOf(dd: DD<*>): XBool =
        when(dd) {
            dd.builder.Bool.True -> True
            dd.builder.Bool.False -> False
            dd.builder.Bool.All -> All
            dd.builder.Bool.Empty -> Empty
            else -> TODO(" Experimental NOT in use ")
        }

    fun bddLeafOf(builder: DDBuilder): BDD.Leaf =
        when(this.value) {
            XBoolImpl.True -> builder.Bool.True
            XBoolImpl.False -> builder.Bool.False
            XBoolImpl.All -> builder.Bool.All
            XBoolImpl.Empty -> builder.Bool.Empty
        }

    fun equals(other : Boolean) = value == XBool(other)
}

