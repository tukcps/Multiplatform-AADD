package io.github.tukcps.aadd.values.real.aa

import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import io.github.tukcps.aadd.values.real.rounding.*
import kotlin.math.ulp

/**
 * Computes linear minimax (Chebyshev) approximations.
 *
 * The approximation minimizes the maximum deviation from the function over
 * the complete argument interval. It is applicable to monotone convex or
 * concave functions providing an inverse derivative.
 */
internal object MinimaxApproximation : ApproximationScheme {

    private val math = IEEE754RoundingMath

    override fun linearize(
        function: UnaryFunction,
        argument: AffineForm
    ): LinearApproximation? {

        require(function.curvature(argument) != Curvature.MIXED)

        val a = argument.min.toDouble()
        val b = argument.max.toDouble()

        val fa = function.value(a, Rounding.NEAREST)
        val fb = function.value(b, Rounding.NEAREST)

        val alpha = math.div(
            math.sub(fb, fa, Rounding.NEAREST),
            b - a,
            Rounding.NEAREST
        )

        val c = function.inverseDerivative(alpha, argument)
        if (c == null || !c.isFinite() || c !in a..b) return null

        val fc = function.value(c, Rounding.NEAREST)

        val tangent = FMA.compute(-alpha, c, fc)
        val secant = FMA.compute(-alpha, a, fa)

        val delta = math.div(math.add(tangent, secant, Rounding.NEAREST), 2.0, Rounding.NEAREST)
        val noise = math.div(kotlin.math.abs(math.sub(tangent, secant, Rounding.UP)) + fc.ulp, 2.0, Rounding.UP)
        // alpha, delta and the function values are computed with rounding to nearest; cover their error.
        val magnitude = kotlin.math.abs(alpha) * maxOf(kotlin.math.abs(a), kotlin.math.abs(b)) +
                maxOf(kotlin.math.abs(fa), kotlin.math.abs(fb), kotlin.math.abs(fc))
        val slack = magnitude * 8.0 * 1.0.ulp
        val safeNoise = noise + slack
        return if (alpha.isFinite() && delta.isFinite() && safeNoise.isFinite())
            LinearApproximation(alpha = alpha, delta = delta, noise = safeNoise)
        else
            null
    }
}