package io.github.tukcps.aadd.util.internal

/** Expected implementation for an arbitrary precision decimal rational */
internal expect class Decimal : Comparable<Decimal>
{
    companion object {
        /** A value of 1 */
        val ONE : Decimal

        /** Tries to parse [str] as a string representation of a decimal.
         * @param str A string that must match the expected decimal format
         * @return null on exponent overflow
         * @see io.github.tukcps.aadd.util.toDoubleExact For the expected format
         */
        fun fromString(str : String) : Decimal?
    }

    /** The signum function of this value, i.e. -1, 0, or +1 */
    val sign : Int
    /** True iff this value represents 0 */
    val isZero : Boolean
    /** A value with equal magnitude whose [sign] will be >= 0 */
    val absoluteValue : Decimal

    /** The exponent for this number in scientific notation (without leading 0s)
     * i.e. the largest power of 10 that is <= this value.
     * An arbitrary value if [isZero] is true.
     */
    val decimalExponent : Int
    override fun compareTo(other: Decimal): Int

    /** Tries to subtract from this decimal, only succeeding if the result would be non-negative.
     * MAY modify this object but only on success
     */
    fun trySubtract(other : Decimal) : Decimal?

    fun double() : Decimal
    fun halve() : Decimal
}

