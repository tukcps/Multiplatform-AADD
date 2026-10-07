package io.github.tukcps.aadd.dd

import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.dd.IDD.Internal
import io.github.tukcps.aadd.values.IntegerRange
import kotlin.math.min

/**
 * Applies a unary operator on an IDD and returns its IDD result.
 * @param f operator to be applied on this IDD, returning the result. This remains unchanged.
 * @return result of operation.
 */
fun IDD.apply(f: (IntegerRange) -> IntegerRange): IDD =
    applyUnaryGeneric(f).mustBeIDD

fun IDD.applySplit(f: (DDBuilder, IntegerRange) -> IDD): IDD =
    applyUnarySplitGeneric { f(builder, it) }.mustBeIDD

/**
 * Applies a function with two parameters on the IDD
 * @param function the function
 * @param other parameter to be applied on this.
 * @return result of binary operation on this and g.
 */
internal fun IDD.applySplit(other: IDD, function: (IntegerRange, IntegerRange) -> IDD): IDD =
    applySplitGeneric(other,function).mustBeIDD

internal fun IDD.apply(other: IDD, function: (IntegerRange, IntegerRange) -> IntegerRange): IDD =
    applyGeneric(other, function).mustBeIDD

internal fun IDD.applyOther(other: Long, op: (IntegerRange, Long) -> IntegerRange): IDD =
    applyDDOtherGeneric(other, op).mustBeIDD

/**
 * Applies a multiplication of the IDD with a BDD
 * passed as a parameter and returns the result. The BDD is
 * interpreted as 1.0 for true and 0.0 for false.
 * The result is an IDD where the 0/1 are replaced with 0/AffineForm of the IDD.
 * @param other parameter to be multiplied with this.
 * @return result of binary operation on this and g.
 */
fun IDD.timesBDD(other: BDD): IDD
    = other.times(this).mustBeIDD

fun IDD.sqrt(): IDD = this.apply { io.github.tukcps.aadd.values.integer.sqrt(it) }
fun IDD.inverseSqr(): IDD = this.applySplit { b, it -> io.github.tukcps.aadd.values.integer.inverseSqr(b, it) }