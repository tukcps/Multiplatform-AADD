package io.github.tukcps.aadd.dd

import io.github.tukcps.aadd.dd.AADD.Internal
import io.github.tukcps.aadd.dd.AADD.Leaf
import io.github.tukcps.aadd.values.AffineForm

/**
 * Applies a unary operator on an AADD and returns its AADD result.
 * @param function operator to be applied on this AADD, returning the result. This remains unchanged.
 * @return result of operation.
 */
fun AADD.applySplit(function: (AffineForm) -> AADD): AADD =
    applyUnarySplitGeneric(function).mustBeAADD

fun AADD.apply(function: (AffineForm) -> AffineForm): AADD =
    applyUnaryGeneric(function).mustBeAADD

fun AADD.apply(other: AADD, op: (AffineForm, AffineForm) -> AffineForm): AADD =
    applyGeneric(other) { a: AffineForm, b: AffineForm -> op(a, b) }.mustBeAADD

fun AADD.applySplit(other: AADD, op: (AffineForm, AffineForm) -> AADD): AADD =
    applySplitGeneric(other, op).mustBeAADD

fun AADD.applyOther(other: Double, op: (AffineForm, Double) -> AffineForm): AADD =
    applyDDOtherGeneric(other, op).mustBeAADD


/**
 * Applies a multiplication of the AADD with a BDD passed as a parameter and returns result.
 * The BDD is interpreted as 1.0 for true and 0.0 for false.
 * The result is an AADD where the 0/1 are replaced with 0/AffineForm of the AADD.
 * @param other parameter to be multiplied with this.
 * @return result of binary operation on this and g.
 */
fun AADD.timesBDD(other: BDD): AADD =
    other.times(this).mustBeAADD
