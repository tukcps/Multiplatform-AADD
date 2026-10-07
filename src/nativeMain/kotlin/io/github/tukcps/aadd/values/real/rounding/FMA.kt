package io.github.tukcps.aadd.values.real.rounding

internal actual object FMA {
    /**
     * No hardware FMA is available here; the product is computed exactly as a double-double
     * (Dekker) and summed with the addend, which is correct up to a final rounding of the
     * (tiny) low-order parts.
     */
    actual fun compute(a: Double, b: Double, c: Double): Double {
        val p = ErrorFreeTransforms.twoProd(a, b)
        if (!p.value.isFinite() || !c.isFinite()) return a * b + c
        val s = ErrorFreeTransforms.twoSum(p.value, c)
        return s.value + (s.error + p.error)
    }
}
