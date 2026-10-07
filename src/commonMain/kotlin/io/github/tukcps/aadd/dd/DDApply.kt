@file:Suppress("UNCHECKED_CAST")

package io.github.tukcps.aadd.dd

import io.github.tukcps.aadd.values.ScalarValue
import kotlin.jvm.JvmName
import kotlin.math.min


/**
 * Applies a unary function to a DD.
 */
fun<ValueType : ScalarValue> DD<ValueType>.applyUnaryGeneric(f : (ValueType) -> ValueType) : DD<ValueType> =
    map(namespace) { builder.leaf(f(it)) }

/**
 * Applies a unary function to a DD.
 * The function returns a DD, and hence can "split" ranges.
 */
fun<ValueType : ScalarValue> DD<ValueType>.applyUnarySplitGeneric(f : (ValueType) -> DD<ValueType>) : DD<ValueType> =
    map(namespace, f)


/**
 * Applies a binary function op on a DD (receiver) and a second, non-DD parameter.
 * As the return value of the function is a DD, the function's result must be mapped to a DD.
 * @receiver 1st parameter of the function, a DD
 * @param other 2nd parameter of the function, not a DD.
 * @param op the function (ValueType, OtherValueType) -> ResultType.
 * @return result of binary operation on this and g.
 */
internal fun <ValueType: ScalarValue, OtherType: Any>
        DD<ValueType>.applyDDOtherGeneric(
            other: OtherType,
            op: (ValueType, OtherType) -> ValueType,
): DD<ValueType> = applyUnaryGeneric { op(it, other) }

/**
 * Applies a binary function op on two DD: receiver, parameter.
 * As the return value of the function is a DD, the op may split the result in two or more leaves.
 * @receiver 1st parameter of the function
 * @param other 2nd parameter of the function
 * @param op the function (Leaf, Leaf) -> DDType
 * @return result of binary operation on this and g.
 */
internal fun <ValueType: ScalarValue> DD<ValueType>.applySplitGeneric(
    other: DD<ValueType>,
    op: (ValueType, ValueType) -> DD<ValueType>
): DD<ValueType> = map(other, namespace, op)


/**
 * Applies a binary function `op` on two parameters `receiver` and `other`.
 * @param other parameter to be applied on this.
 * @param op the function (ValueType, ValueType) -> ValueType
 * @return result of binary operation on this and other.
 */
@JvmName("applyGenericValueValue")
internal fun <ValueType: ScalarValue> DD<ValueType>.applyGeneric(
    other: DD<ValueType>,
    op: (ValueType, ValueType) -> ValueType
): DD<ValueType> = map(other, namespace) { x,y -> builder.leaf(op(x, y)) }

/**
 * Applies a function with two parameters on the DD.
 * In this one, the function maps two **leaves** to a DD.
 * @param other parameter to be applied on this.
 * @param op the function (LeafType, LeafType) -> DDType
 * @return result of binary operation on this and other.
 */
internal fun <ValueType: ScalarValue> DD<ValueType>.applyGeneric(
    other: DD<ValueType>,
    op: (DD.Leaf<ValueType>, DD.Leaf<ValueType>) -> DD<ValueType>
): DD<ValueType> = mapLeaves(other, namespace, true, op)
