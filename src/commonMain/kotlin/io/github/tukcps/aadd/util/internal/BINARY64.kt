package io.github.tukcps.aadd.util.internal

/** Provides operations for bit-fiddling with doubles */
internal object BINARY64 {
    /** The number of bits in a 64-bit double's mantissa, excluding the implicit leading 1-bit */
    const val MANTISSA_WIDTH = 52
    const val EXPONENT_WIDTH = 11

    /** Implicit leading 1-bit of a normal double's mantissa */
    const val LEADING_ONE = (1L shl MANTISSA_WIDTH)

    const val MANTISSA_MASK = LEADING_ONE - 1L
    const val EXPONENT_MASK = ((1L shl EXPONENT_WIDTH) - 1L) shl MANTISSA_WIDTH
    const val SIGN_MASK = 1L shl (MANTISSA_WIDTH + EXPONENT_WIDTH)

    const val MAX_NORMAL_EXPONENT = 1023
    const val MIN_NORMAL_EXPONENT = -1022
    val NORMAL_EXPONENTS = MIN_NORMAL_EXPONENT .. MAX_NORMAL_EXPONENT

    /** Exponent corresponding to the most significant bit of a subnormal float's mantissa */
    const val MAX_SUBNORMAL_EXPONENT = MIN_NORMAL_EXPONENT - 1
    /** Exponent corresponding to the least significant bit of a subnormal float's mantissa */
    const val MIN_SUBNORMAL_EXPONENT = MAX_SUBNORMAL_EXPONENT - MANTISSA_WIDTH
    val SUBNORMAL_EXPONENTS = MIN_SUBNORMAL_EXPONENT .. MAX_SUBNORMAL_EXPONENT

    /** All exponent values that are legal, including normals and subnormals */
    val POSSIBLE_EXPONENTS = MIN_SUBNORMAL_EXPONENT .. MAX_NORMAL_EXPONENT

    /** The decimal exponent of the largest representable value */
    const val MAX_DECIMAL_EXPONENT = 308 // from wikipedia, we should probably compute this ourself...
    /** The decimal exponent of the smallest representable value (will be subnormal) */
    const val MIN_DECIMAL_EXPONENT = -324

    /** Value added to exponents s.t. they can be stored as unsigned */
    const val EXPONENT_BIAS = 1023

    /** The maximum integer that can be represented exactly as a double */
    const val MAX_EXACT_INTEGER = MANTISSA_MASK or LEADING_ONE
    const val MIN_EXACT_INTEGER = -MAX_EXACT_INTEGER

    /** Constructs a normal double directly from field values
     * @param sign Value of the sign bit (i.e. true = negative, false = positive)
     * @param exponent Actual (signed, unbiased) exponent value. Must be within [NORMAL_EXPONENTS]
     * @param mantissa Raw value of the mantissa. Only its [MANTISSA_WIDTH] least significant bits may be used.
     */
    fun makeNormal(sign : Boolean, exponent : Int, mantissa : Long) : Double
    {
        // mantissa must be within lowest 52 bits
        require(mantissa and MANTISSA_MASK == mantissa) { "Mantissa must be at most $MANTISSA_WIDTH bits wide" }
        require(exponent in NORMAL_EXPONENTS) { "Exponent not in normal range" }
        val biased = exponent + EXPONENT_BIAS

        return Double.fromBits(
            (if(sign) 1L else 0L)
                .shl(EXPONENT_WIDTH).or(biased.toLong())
                .shl(MANTISSA_WIDTH).or(mantissa)
        )
    }

    /** Constructs a subnormal double directly from field values. Also permits constructing 0 values. */
    fun makeSubnormal(sign : Boolean, mantissa : Long) : Double
    {
        require(mantissa and MANTISSA_MASK == mantissa) { "Mantissa must be at most $MANTISSA_WIDTH bits wide" }
        return Double.fromBits((if(sign) 1L else 0L).shl(EXPONENT_WIDTH + MANTISSA_WIDTH).or(mantissa))
    }

    /** Extracts the raw mantissa bits from a double value */
    fun mantissa(x : Double) = x.toRawBits() and MANTISSA_MASK
    /** Extracts the biased exponent value from a double value. Result will be in the range 0..2048. */
    fun biasedExponent(x : Double) = ((x.toRawBits() and EXPONENT_MASK) ushr MANTISSA_WIDTH).toInt()
    /** Extracts the raw exponent value (in unbiased form) from a double. */
    fun exponent(x : Double) = biasedExponent(x) - EXPONENT_BIAS
    fun signBit(x : Double) = (x.toRawBits() and SIGN_MASK) != 0L
}