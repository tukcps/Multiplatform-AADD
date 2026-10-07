package io.github.tukcps.aadd.values.real.aa

import io.github.tukcps.aadd.DDBuilder.RealMath.pow
import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.bounds.DoubleBound
import io.github.tukcps.aadd.values.bounds.toDoubleBound
import kotlin.math.nextDown
import kotlin.math.nextUp

// Just special cases of the pow function ...
/** Real cube root; unlike pow(x, 1/3) it is also defined for negative arguments. */
fun cbrt(x: AffineForm): AffineForm = when {
    x.isEmpty() -> x.builder.AF.Empty
    x.min >= DoubleBound.Finite(0.0) -> PowFunction(1.0 / 3.0).approximate(x)
    else -> AffineForm.range(x.builder, cbrtBound(x.min, false), cbrtBound(x.max, true))
}

private fun cbrtBound(b: DoubleBound, up: Boolean): DoubleBound = when (b) {
    is DoubleBound.Finite -> kotlin.math.cbrt(b.value).let { if (up) it.nextUp() else it.nextDown() }.toDoubleBound() ?: b
    else -> b
}
fun root(x: AffineForm, degree: Double) = pow(x, 1.0 / degree)
fun root(x: AffineForm, degree: AffineForm) = pow(x.builder.leaf((x)), invSplit(degree))