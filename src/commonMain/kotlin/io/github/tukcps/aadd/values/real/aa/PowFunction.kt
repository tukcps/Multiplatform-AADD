package io.github.tukcps.aadd.values.real.aa

import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.AffineForm.Companion.create
import io.github.tukcps.aadd.values.AffineForm.Companion.math
import io.github.tukcps.aadd.values.AffineForm.Companion.range
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import io.github.tukcps.aadd.values.real.ia.add as addIA
import io.github.tukcps.aadd.values.real.ia.subtract as subtractIA
import io.github.tukcps.aadd.values.real.ia.multiply as multiplyIA
import io.github.tukcps.aadd.values.real.rounding.IEEE754RoundingMath
import io.github.tukcps.aadd.values.real.rounding.Rounding
import kotlin.math.*
import io.github.tukcps.aadd.values.real.ia.pow as powIA

private val Double.isInteger: Boolean
    get() = this == toLong().toDouble()

private val Double.isEvenInteger: Boolean
    get() = isInteger && toLong() % 2L == 0L

private val Double.isOddInteger: Boolean
    get() = isInteger && toLong() % 2L != 0L

/**
 * Power function x^c with constant exponent.
 *
 * Affine approximations are computed using first-order Taylor approximation
 * with an interval enclosure.
 */
internal class PowFunction(
    private val exponent: Double
) : UnaryFunction {

    private val math = IEEE754RoundingMath

    override val domain = when {
            exponent.isInteger && exponent >= 0.0 -> RealRange.Reals
            exponent.isInteger -> RealRange.Reals    // TODO ℝ \ {0}
            else -> RealRange(DoubleBound.Finite(0.0), DoubleBound.PositiveInfinity)
        }

    override val image = when {
            exponent == 0.0 -> RealRange(1.0..1.0)
            exponent.isEvenInteger -> RealRange(DoubleBound.Finite(0.0), DoubleBound.PositiveInfinity)
            else -> RealRange.Reals
        }

    override fun curvature(x: RealRange) = when {
        exponent == 0.0 -> Curvature.CONVEX
        exponent == 1.0 -> Curvature.MIXED
        // x^-1, x^-3, ...: concave on the negative axis, convex on the positive one.
        exponent < 0.0 && exponent.isOddInteger ->
            if (x.max.toDouble() <= 0.0) Curvature.CONCAVE
            else if (x.min.toDouble() >= 0.0) Curvature.CONVEX
            else Curvature.MIXED
        exponent < 0.0  -> Curvature.CONVEX
        exponent < 1.0  -> Curvature.CONCAVE
        exponent.isEvenInteger -> Curvature.CONVEX
        exponent.isOddInteger -> Curvature.MIXED
        else -> Curvature.CONVEX
    }

    override fun value(x: Double, rounding: Rounding) =
        math.pow(x, exponent, rounding)

    override fun range(x: RealRange) =
        powIA(x, exponent)

    override fun derivative(x: Double, rounding: Rounding) =
        math.mul(exponent, math.pow(x, exponent - 1.0, rounding), rounding)

    override fun secondDerivativeBound(x: RealRange): Double {
        if (exponent == 0.0 || exponent == 1.0)
            return 0.0

        val factor = abs(exponent * (exponent - 1.0))
        // |f''(x)| = factor * |x|^(exponent-2); the largest absolute value is at the interval end that is
        // farthest from (exponent >= 2) or closest to (exponent < 2) zero. Negative bases must not yield a negative bound.
        val lo = x.min.finiteValue
        val hi = x.max.finiteValue
        val farthest = max(abs(lo), abs(hi))
        val closest = if (lo <= 0.0 && hi >= 0.0) 0.0 else min(abs(lo), abs(hi))
        val arg = if (exponent > 2.0) farthest else closest

        return math.mul(
            factor,
            math.pow(arg, exponent - 2.0, Rounding.UP),
            Rounding.UP
        )
    }
}
internal fun PowFunction.linearize(x: AffineForm) =
    MinimaxApproximation.linearize(this, x)

fun pow(x: AffineForm, exponent: Double): AffineForm = PowFunction(exponent).approximate(x)

/**
 * Computes the power function x^y for affine arguments.
 *
 * A first-order affine approximation is constructed around the central values
 * of the operands. The nonlinear remainder is estimated from the four corner
 * values of the interval enclosure and added as an independent noise symbol.
 * The final affine form is created using the interval enclosure obtained by
 * interval arithmetic.
 */
fun pow(base: AffineForm, exponent: AffineForm): AffineForm {
    when {
        base.isEmpty() || exponent.isEmpty() -> return base.builder.AF.Empty
        base.isReals() || exponent.isReals() -> return base.builder.AF.All

        exponent.isZero() -> return base.builder.AF.One
        exponent.isOne() -> return base

        base.isZero() -> return base.builder.AF.Zero
        base.isOne() -> return base.builder.AF.One

        exponent.isScalar() -> return pow(base, exponent.central)
    }

    val ia = powIA(RealRange(base), RealRange(exponent))
    if (ia.isEmpty()) return base.builder.AF.Empty

    if (!base.isFinite() || !exponent.isFinite())
        return range(base.builder, ia)

    // x^y is only defined for x >= 0 (see powIA); linearize on that part of the base.
    val positive = RealRange(base).intersect(RealRange(DoubleBound.Finite(0.0), DoubleBound.PositiveInfinity))
    val lo = positive.min.finiteValue
    val hi = positive.max.finiteValue
    var x0 = base.central.coerceIn(lo, hi)
    if (x0 <= 0.0) x0 = hi / 2.0
    if (x0 <= 0.0) return range(base.builder, ia)
    val y0 = exponent.central

    val f0 = x0.pow(y0)

    val alphaX = y0 * x0.pow(y0 - 1.0)
    val alphaY = f0 * ln(x0)

    if (!f0.isFinite() || !alphaX.isFinite() || !alphaY.isFinite())
        return range(base.builder, ia)

    val linear = alphaX * base + alphaY * exponent

    // The corners of the box do not bound the remainder of a non-convex function like x^y.
    // Bound it soundly with interval arithmetic instead:
    //      remainder = x^y - (f0 + alphaX (x - x0) + alphaY (y - y0))
    val linearRange = addIA(
        addIA(
            RealRange(f0),
            multiplyIA(subtractIA(RealRange(positive), RealRange(x0)), RealRange(alphaX))
        ),
        multiplyIA(subtractIA(RealRange(exponent), RealRange(y0)), RealRange(alphaY))
    )
    val remainder = subtractIA(ia, linearRange)
    if (!remainder.isFinite())
        return range(base.builder, ia)

    val rMin = remainder.min.finiteValue
    val rMax = remainder.max.finiteValue

    return create(
        builder = base.builder,
        range = ia,
        central = linear.central - alphaX * x0 - alphaY * y0 + f0 + (rMin + rMax) / 2.0,
        newNoise = (math.sub(rMax, rMin, Rounding.UP) / 2.0)*1.000000000000001,
        xi = linear.xi
    )
}
