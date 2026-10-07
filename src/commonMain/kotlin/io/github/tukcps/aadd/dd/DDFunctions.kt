@file:Suppress("UNCHECKED_CAST")
package io.github.tukcps.aadd.dd

import io.github.tukcps.aadd.DDBuilder.BoolMath.and
import io.github.tukcps.aadd.DDBuilder.BoolMath.or
import io.github.tukcps.aadd.DDBuilder.IntMath.div
import io.github.tukcps.aadd.DDBuilder.IntMath.exp
import io.github.tukcps.aadd.DDBuilder.IntMath.inverseSqr
import io.github.tukcps.aadd.DDBuilder.IntMath.ln
import io.github.tukcps.aadd.DDBuilder.IntMath.log
import io.github.tukcps.aadd.DDBuilder.IntMath.log2
import io.github.tukcps.aadd.DDBuilder.IntMath.minus
import io.github.tukcps.aadd.DDBuilder.IntMath.negate
import io.github.tukcps.aadd.DDBuilder.IntMath.plus
import io.github.tukcps.aadd.DDBuilder.IntMath.pow
import io.github.tukcps.aadd.DDBuilder.IntMath.pow2
import io.github.tukcps.aadd.DDBuilder.IntMath.sqr
import io.github.tukcps.aadd.DDBuilder.IntMath.sqrt
import io.github.tukcps.aadd.DDBuilder.IntMath.times
import io.github.tukcps.aadd.DDBuilder.RealMath.div
import io.github.tukcps.aadd.DDBuilder.RealMath.exp
import io.github.tukcps.aadd.DDBuilder.RealMath.inverseSqr
import io.github.tukcps.aadd.DDBuilder.RealMath.ln
import io.github.tukcps.aadd.DDBuilder.RealMath.log
import io.github.tukcps.aadd.DDBuilder.RealMath.log2
import io.github.tukcps.aadd.DDBuilder.RealMath.minus
import io.github.tukcps.aadd.DDBuilder.RealMath.negate
import io.github.tukcps.aadd.DDBuilder.RealMath.plus
import io.github.tukcps.aadd.DDBuilder.RealMath.pow
import io.github.tukcps.aadd.DDBuilder.RealMath.pow2
import io.github.tukcps.aadd.DDBuilder.RealMath.sqr
import io.github.tukcps.aadd.DDBuilder.RealMath.sqrt
import io.github.tukcps.aadd.DDBuilder.RealMath.times
import io.github.tukcps.aadd.DDException
import io.github.tukcps.aadd.util.Tolerance
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.bounds.LongBound
import kotlin.math.max

operator fun DD<*>.plus(other: DD<*>): DD<*> = when (this) {
    is AADD if other is AADD -> (this + other)
    is IDD  if other is IDD  -> (this + other)
    is BDD  if other is BDD  -> (this or other)
    else -> throw DDException("Addition of incompatible types.")
}

operator fun DD<*>.minus(other: DD<*>): DD<*> = when (this) {
    is AADD if other is AADD -> builder.realMath { (this@minus) - (other) }
    is IDD if other is IDD   -> this@minus - other
    else -> throw DDException("Subtraction of incompatible types.")
}

operator fun DD<*>.div(other: DD<*>): DD<*> = when(this) {
    is AADD if other is AADD -> (this / other)
    is IDD  if other is IDD  -> (this / other)
    else -> throw DDException("Division of incompatible types.")
}

operator fun DD<*>.times(other: DD<*>): DD<*> = when (this) {
    is AADD if other is AADD -> (this * other)
    is IDD if other is IDD   -> (this * other)
    is BDD if other is BDD   -> (this and other)
    else ->  throw DDException("Multiplication of incompatible types.")
}

operator fun DD<*>.times(other: Double): DD<*>  = when(this) {
    is AADD  -> (this * other)
    is IDD   -> (this * other)
    is StrDD -> (this * other)
    is BDD   -> throw DDException("Comparison of incompatible types.")
}

operator fun DD<*>.div(other: Double): DD<*> = when(this) {
    is AADD  -> (this / other)
    is IDD   -> (this / other)
    else     -> throw DDException("Comparison of incompatible types.")
}

operator fun DD<*>.plus(other: Double): DD<*> = when(this) {
    is AADD  -> (this + other)
    is IDD   -> (this + other)
    is StrDD -> (this + other)
    is BDD   -> throw DDException("Comparison of incompatible types.")
}

operator fun DD<*>.minus(other: Double): DD<*> = when(this) {
    is AADD  -> this - other
    is IDD   -> this - other
    else     -> throw DDException("Comparison of incompatible types.")
}

infix fun DD<*>.lessThan(other: DD<*>): BDD {
    if (this is AADD && other is AADD) return this lessThan other
    if (this is IDD  && other is IDD ) return this lessThan other
    else throw DDException("Comparison of incompatible types.")
}

fun DD<*>.lessThan(other : DD<*>, t : Tolerance?): BDD = when {
    this is AADD && other is AADD -> this.lessThan(other, t)
    this is IDD  && other is IDD  -> this lessThan other
    else -> throw DDException("Comparison of incompatible types.")
}

infix fun DD<*>.lessThanOrEquals(other: DD<*>): BDD {
    if (this is AADD && other is AADD) return this lessThanOrEquals other
    if (this is IDD  && other is IDD ) return this lessThanOrEquals other
    else throw DDException("Comparison of incompatible types.")
}

fun DD<*>.lessThanOrEquals (other : DD<*>, t : Tolerance?): BDD = when {
    this is AADD && other is AADD -> this.lessThanOrEquals (other, t)
    this is IDD  && other is IDD  -> this lessThanOrEquals  other
    else -> throw DDException("Comparison of incompatible types.")
}

infix fun DD<*>.greaterThan(other: DD<*>): BDD {
    if (this is AADD && other is AADD) return this greaterThan other
    if (this is IDD  && other is IDD ) return this greaterThan other
    else throw DDException("Comparison of incompatible types.")
}

fun DD<*>.greaterThan(other : DD<*>, t : Tolerance?): BDD = when {
    this is AADD && other is AADD -> this.greaterThan(other, t)
    this is IDD  && other is IDD  -> this greaterThan other
    else -> throw DDException("Comparison of incompatible types.")
}

infix fun DD<*>.greaterThanOrEquals(other: DD<*>): BDD {
    if (this is AADD && other is AADD) return this greaterThanOrEquals other
    if (this is IDD && other is IDD ) return this greaterThanOrEquals other
    else throw DDException("Comparison of incompatible types.")
}

fun DD<*>.greaterThanOrEquals(other : DD<*>, t : Tolerance?): BDD = when {
    this is AADD && other is AADD -> this.greaterThanOrEquals (other, t)
    this is IDD  && other is IDD  -> this greaterThanOrEquals  other
    else -> throw DDException("Comparison of incompatible types.")
}

operator fun DD<*>.unaryMinus(): DD<*> = when(this) {
    is AADD -> negate(this)
    is IDD  -> negate(this)
    else    -> throw DDException("Unary minus on incompatible type.")
}

fun DD<*>.ite(t: DD<*>, e: DD<*>): DD<*> = when(this) {
    else -> when (t) {
        is AADD if e is AADD -> (this as BDD).ite(t, e)
        is BDD if e is BDD   -> (this as BDD).ite(t, e)
        is IDD if e is IDD   -> (this as BDD).ite(t, e)
        is StrDD if e is StrDD -> (this as BDD).ite(t, e)
        else     -> throw DDException("ite on incompatible types.")
    }
}

/**
 * Calls the intersect functions of different kind of DD types
 * @param other: second parameter
 */
infix fun DD<*>.intersect(other: DD<*>): DD<*> =
    when (this) {
        is AADD -> this intersect other as AADD
        is BDD -> this intersect other as BDD
        is IDD -> this intersect other as IDD
        is StrDD -> this intersect other as StrDD
    }

operator fun DD<*>.contains(x : Long) = contains(LongBound.Finite(x))

operator fun DD<*>.contains(x : LongBound) = when(this) {
    is AADD -> min <= x && max >= x
    is IDD -> min <= x && max >= x
    else -> false
}

operator fun DD<*>.contains(x : Double) = contains(DoubleBound.Finite(x))

operator fun DD<*>.contains(x : DoubleBound) = when(this) {
    is AADD -> min <= x && max >= x
    is IDD ->  min <= x && max >= x
    else -> false
}

/**
 * Returns number of internal nodes in a BDD.
 */
fun DD<*>.numInternalNodes(node: DD<*> = this): Int = when(node) {
    is DD.Leaf<*> -> 0
    is DD.Internal<*> -> 1 + numInternalNodes(node.T) + numInternalNodes(node.F)
}

/**
 * Returns number of unknown variables;
 * is wrong I believe as max does not consider that T and F can have disjoint conditions.
 */
fun DD<*>.numUnknownVars(node: DD<*> = this): Int = when(node) {
    is DD.Leaf<*> ->  0
    is DD.Internal<*> -> max(node.index, max(numUnknownVars(node.T), numUnknownVars(node.F)))
}

fun log2(value: DD<*>): DD<*> = when (value) {
    is AADD -> log2(value)
    is IDD -> log2(value)
    else ->  throw DDException("log2 of incompatible types.")
}

fun pow2(value: DD<*>): DD<*> = when(value) {
    is AADD -> pow2(value)
    is IDD -> pow2(value)
    else ->  throw DDException("pow2 of incompatible types.")
}

fun log(value: DD<*>, base: DD<*>): DD<*> = when (value) {
    is AADD if base is AADD -> log(value, base)
    is IDD if base is IDD -> log(value, base)
    else ->  throw DDException("log2 of incompatible types.")
}

fun pow(value: DD<*>, base: DD<*>): DD<*> = when (value) {
    is AADD if base is AADD -> pow(value, base)
    is IDD if base is IDD -> pow(value, base)
    else ->  throw DDException("pow2 of incompatible types.")
}

fun ln(value: DD<*>): DD<*> = when (value) {
    is AADD -> ln(value)
    is IDD -> ln(value)
    else ->  throw DDException("ln of incompatible types.")
}

fun exp(value: DD<*>): DD<*> = when (value) {
    is AADD -> exp(value)
    is IDD -> exp(value)
    else ->  throw DDException("log2 of incompatible types.")
}

fun sqr(value: DD<*>): DD<*> = when (value) {
    is AADD -> sqr(value)
    is IDD -> sqr(value)
    else ->  throw DDException("sqr of incompatible types.")
}

fun inverseSqr(value: DD<*>): DD<*> = when (value) {
    is AADD -> inverseSqr(value)
    is IDD -> inverseSqr(value)
    else ->  throw DDException("inverseSqr of incompatible types.")
}

fun sqrt(value: DD<*>): DD<*> = when (value) {
    is AADD -> sqrt(value)
    is IDD -> sqrt(value)
    else ->  throw DDException("sqrt of incompatible types.")
}

// fun DD<*>.structurallyEquals(dd: DD<*>, other: DD<*>): Boolean =
//     structurallyEquals(dd, other)
