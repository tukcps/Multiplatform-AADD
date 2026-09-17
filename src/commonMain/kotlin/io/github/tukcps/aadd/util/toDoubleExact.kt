package io.github.tukcps.aadd.util

import io.github.tukcps.aadd.util.internal.*
import io.github.tukcps.aadd.values.real.ia.RealRange

/**
 * Converts a string into a platform double.
 * If the given value cannot be represented by a [Double] value exactly, returns the two Double values that are closest.
 *
 * Accepts finite decimal literals, with optional sign, and optional exponent.
 * The decimal separator and fractional digits may be omitted.
 * If no digits appear before a decimal dot, 0 is assumed as the integer component.
 *
 * The result will never be empty.
 * It may contain one infinite bound if the given finite value cannot be represented with finite values.
 * In that case, the other bound is the finite [Double] value closest to the given value.
 */
fun String.toDoubleExact() : RealRange = toDecimal().smallestContainingRange
