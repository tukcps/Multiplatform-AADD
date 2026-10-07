package io.github.tukcps.aadd.values.real.aa

import io.github.tukcps.aadd.dd.AADD
import io.github.tukcps.aadd.values.AffineForm
import kotlin.uuid.Uuid

/**
 * Multi-valued inverse of the square function (sqr).
 * Returns both the positive and negative solutions of the square root.
 */

fun inverseSqr(x: AffineForm): AADD {
    val pos = SqrtFunction.approximate(x)
    val neg = -pos
    val sel = x.builder.variable(Uuid.random().toString())
    val both = sel.ite(x.builder.leaf(pos), x.builder.leaf(neg))
    return both
}
