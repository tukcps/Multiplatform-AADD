package io.github.tukcps.aadd.values.real.aa

import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.rounding.IEEE754RoundingMath
import io.github.tukcps.aadd.values.real.rounding.Rounding

internal object SqrFunction : UnaryFunction {

    override val domain: RealRange = RealRange.Reals
    override val image: RealRange = RealRange(0.0..Double.POSITIVE_INFINITY)

    override fun curvature(x: RealRange): Curvature =
        Curvature.CONVEX

    override fun value(x: Double, rounding: Rounding): Double =
        IEEE754RoundingMath.mul(x, x, rounding)

    override fun range(x: RealRange): RealRange {
        if (x.isEmpty()) return RealRange.Empty
        return if (x.min.toDouble() >= 0.0)
            RealRange(
                value(x.min.toDouble(), Rounding.DOWN),
                value(x.max.toDouble(), Rounding.UP)
            )
        else if (x.max.toDouble() <= 0.0)
            RealRange(
                value(x.max.toDouble(), Rounding.DOWN),
                value(x.min.toDouble(), Rounding.UP)
            )
        else
            RealRange(
                0.0,
                maxOf(
                    value(x.min.toDouble(), Rounding.UP),
                    value(x.max.toDouble(), Rounding.UP)
                )
            )
    }

    override fun derivative(x: Double, rounding: Rounding): Double =
        IEEE754RoundingMath.mul(2.0, x, rounding)

    override fun secondDerivativeBound(x: RealRange): Double = 2.0
}

fun sqr(x: AffineForm): AffineForm =
    SqrFunction.approximate(x)
