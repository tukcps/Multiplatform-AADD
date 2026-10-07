package io.github.tukcps.aadd.values.bounds

import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import io.github.tukcps.aadd.values.bounds.toDoubleBound
import io.github.tukcps.aadd.values.real.ia.RealRange
import kotlin.jvm.JvmName

/**
 * For use with CARE!
 * No dedicated rounding, just convenience, might be dropped if too error-prone.
 */
operator fun DoubleBound?.plus(other: DoubleBound?): DoubleBound? = this?.let { (this.toDouble() + other.toDouble()).toDoubleBound()}
operator fun DoubleBound?.plus(other: Double): DoubleBound? = this?.let { (this.toDouble() + other).toDoubleBound() }
operator fun Double.plus(other: DoubleBound?): DoubleBound? = (this + other.toDouble()).toDoubleBound()

operator fun DoubleBound?.minus(other: DoubleBound?): DoubleBound? = (this.toDouble() - other.toDouble()).toDoubleBound()
operator fun DoubleBound?.minus(other: Double): DoubleBound? = (this.toDouble() - other).toDoubleBound()
operator fun Double.minus(other: DoubleBound?): DoubleBound? = (this - other.toDouble()).toDoubleBound()

operator fun DoubleBound?.times(other: DoubleBound?): DoubleBound? = (this.toDouble() * other.toDouble()).toDoubleBound()
operator fun DoubleBound?.times(other: Double): DoubleBound? = (this.toDouble() * other).toDoubleBound()
operator fun Double.times(other: DoubleBound?): DoubleBound? = (this * other.toDouble()).toDoubleBound()

operator fun DoubleBound?.div(other: DoubleBound?): DoubleBound? = (this.toDouble() / other.toDouble()).toDoubleBound()
operator fun DoubleBound?.div(other: Double): DoubleBound? = (this.toDouble() / other).toDoubleBound()
operator fun Double.div(other: DoubleBound?): DoubleBound? = (this / other.toDouble()).toDoubleBound()

operator fun DoubleBound?.rem(other: DoubleBound): DoubleBound? = (this.toDouble() % other.toDouble()).toDoubleBound()
operator fun DoubleBound?.rem(other: Double): DoubleBound? = (this.toDouble() % other).toDoubleBound()

@JvmName("nullableUnaryMinus")
operator fun DoubleBound.unaryMinus(): DoubleBound = DoubleBoundMath.negate(this)
operator fun DoubleBound?.unaryMinus() : DoubleBound? = this?.unaryMinus()

operator fun DoubleBound.rangeTo(max : Double) = RealRange(
    this,
    max.toDoubleBound() ?: throw IllegalArgumentException("NaN not allowed as range bound")
)
operator fun Double.rangeTo(max : DoubleBound) : RealRange = RealRange(
    this.toDoubleBound() ?: throw IllegalArgumentException("NaN not allowed as range bound"),
    max
)
