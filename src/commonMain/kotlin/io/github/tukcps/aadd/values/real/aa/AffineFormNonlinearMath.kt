package io.github.tukcps.aadd.values.real.aa

import io.github.tukcps.aadd.DDBuilder.RealMath.times
import io.github.tukcps.aadd.dd.AADD
import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.values.AffineForm.Companion.create
import io.github.tukcps.aadd.values.AffineForm.Companion.math
import io.github.tukcps.aadd.values.AffineForm.Companion.range
import io.github.tukcps.aadd.values.AffineForm.Companion.scalar
import io.github.tukcps.aadd.values.IntegerRange
import io.github.tukcps.aadd.values.bounds.*
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.abs
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.max
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.min
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.negate
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.ia.multiply
import io.github.tukcps.aadd.values.real.rounding.IEEE754RoundingMath.midpoint
import io.github.tukcps.aadd.values.real.rounding.Rounding
import kotlin.math.*

//
// ------------------ Non-linear functions that do not (yet?) use central approximation methods -----------------
//

/**
 * Absolute value define with abs(x)=if(x<0) return -x
 * Taking the widest subinterval if 0.0 is contained and restraining the min max values
 */
fun abs(value: AffineForm): AffineForm {
    if (value.isEmpty()) return value.builder.AF.Empty
    return when {
        value.min >= DoubleBound.Finite(0.0) -> value
        value.max <= DoubleBound.Finite(0.0) -> negate(value)
        else -> {
            val high = max(value.max, negate(value.min))
            // |x| = s·x + d with s = sign(central) and d = 0 where s·x >= 0, d = -2·s·x otherwise.
            // Hence 0 <= d <= 2·(radius - |central|): keep the correlation with x and
            // cover d by shifting the center and adding noise.
            val s = if (value.central < 0.0) -1.0 else 1.0
            val extra = math.sub(value.radius, kotlin.math.abs(value.central), Rounding.UP)
            val xi = HashMap<Long, Double>(value.xi.size)
            for ((id, coeff) in value.xi) xi[id] = s * coeff
            when {
                value.central.isNaN() || !extra.isFinite() ->
                    range(value.builder, DoubleBound.Finite(0.0), high)
                extra <= 0.0 ->
                    create(value.builder, DoubleBound.Finite(0.0), high, s * value.central, 0.0, xi)
                else -> {
                    val central = s * value.central + extra
                    create(value.builder, DoubleBound.Finite(0.0), high, central, extra + 4.0 * central.ulp + extra.ulp, xi)
                }
            }
        }
    }
}

/**
 * Multiplies an affine form by a given scalar.
 * FP roundoff is considered as 1 ulp in each result.
 */
fun multiply(a: AffineForm, b: Double): AffineForm {
    when {
        a.isEmpty()      -> return a.builder.AF.Empty
        b.isNaN()        -> return a.builder.AF.Empty
        a.isReals()      -> return a.builder.AF.All
        a.isZero()       -> return scalar(a.builder, 0.0)
        a.isOne()        -> return scalar(a.builder, b)
        b == 0.0         -> return scalar(a.builder, 0.0)
        b == 1.0         -> return a
    }
    val newXi = HashMap<Long, Double>(a.builder.settings.affineFormHashMapSize)
    a.xi.keys.forEach { newXi[it] = math.mul(a.xi[it]!!, b, Rounding.AWAY) }
    val newCentralRounded = math.mulRounded(a.central, b)
    return create(a.builder,
        multiply(a as RealRange, RealRange(b)) ,
        newCentralRounded.value,
        newCentralRounded.error,
        newXi)
}

/**
 * Multiplication. Uses the simpler approximation proposed by Stolfi et al.
 * instead of the more precise but costlier version. Computes interval product
 * as well and keeps the intersection of the results, minimizing error propagation.
 */
fun multiply(a: AffineForm, b: AffineForm): AffineForm {
    check(a.builder == b.builder)
    when {
        a.isEmpty() || b.isEmpty()  -> return a.builder.AF.Empty
        a.isZero() && b.isFinite()  -> return scalar(a.builder, 0.0)
        b.isZero() && a.isFinite()  -> return scalar(a.builder, 0.0)
        a.isOne()                   -> return b
        b.isOne()                   -> return a
        a.isReals() || b.isReals()  -> return a.builder.AF.All
        a.min.isInfinite || a.max.isInfinite|| b.min.isInfinite || b.max.isInfinite
            -> return range(a.builder, multiply(a as RealRange, b as RealRange))
    }
    if (!a.isFinite() || !b.isFinite())  // Open range? --> IA
        return range(a.builder, multiply(a as RealRange, b as RealRange))

    val newCentral = math.mulRounded(a.central, b.central)
    var noise = math.mul(a.radius, b.radius, Rounding.AWAY)
    val nts = HashMap<Long, Double>()
    val idx: MutableSet<Long> = HashSet(a.xi.keys)
    idx.addAll(b.xi.keys)
    idx.forEach {
        val xi = if (a.xi.containsKey(it)) a.xi[it]!! else 0.0
        val yi = if (b.xi.containsKey(it)) b.xi[it]!! else 0.0
        nts[it] = xi * b.central + yi * a.central
        noise += nts[it]!!.ulp
    }
    return create(a.builder, multiply(a as RealRange, b as RealRange), newCentral.value, noise, nts)
}

fun divide(numerator: AffineForm, denominator: AffineForm): AADD =
    numerator.builder.leaf(numerator) * invSplit(denominator)

fun divide(numerator: AffineForm, denominator: Double): AffineForm = when {
    numerator.isEmpty() || denominator.isNaN() || denominator == 0.0 -> numerator.builder.AF.Empty
    else -> scaleByInexact(numerator, 1 / denominator)
}

/**
 * ceiling function for AFs
 */
fun ceil(value: AffineForm) : AffineForm {
    if (value.isEmpty()) return value.builder.AF.Empty
    return range(value.builder, mapFinite(value.min, { ceil(it) }), mapFinite(value.max, { ceil(it) }))
}

/** Applies [f] to a finite bound; infinite bounds are kept. */
private fun mapFinite(b: DoubleBound, f: (Double) -> Double): DoubleBound =
    if (b is DoubleBound.Finite) f(b.value).toDoubleBound() ?: b else b

/**
 * Inverse operation of ceil: ceil(x) in [lo, hi] implies lo - 1 < x <= floor(hi).
 */
fun invCeil(value: AffineForm) : AffineForm {
    if (value.isEmpty()) return value.builder.AF.Empty
    val lo = value.min.let { if (it is DoubleBound.Finite) math.sub(it.value, 1.0, Rounding.DOWN).toDoubleBound() ?: it else it }
    val hi = mapFinite(value.max, { floor(it) })
    return range(value.builder, lo, hi)
}

/**
 * ceiling function for AFs
 */
fun ceilAsLong(value: AffineForm) : LongBound =
    if (!value.max.isFinite) LongBound.PositiveInfinity
    else LongBound.Finite(ceil(value.max.finiteValue).toLong())

/**
 * floor function for AFs
 */
fun floor(value: AffineForm) : AffineForm {
    if (value.isEmpty()) return value.builder.AF.Empty
    val lb = mapFinite(value.min, { floor(it) })
    val ub = mapFinite(value.max, { floor(it) })
    if (!lb.isFinite || !ub.isFinite) return range(value.builder, lb, ub)
    val (c, err) = midpoint(lb, ub)
    val r = math.add(math.div(math.sub(ub.finiteValue, lb.finiteValue, Rounding.UP), 2.0, Rounding.UP), abs(err), Rounding.UP)
    val xi: HashMap<Long, Double> = HashMap() // not being used
    return create(value.builder, lb, ub, c, r, xi)
}

/**
 * Inverse operation to `floor`.
 */
fun invFloor(value: AffineForm) : AffineForm {
    if (value.isEmpty()) return value.builder.AF.Empty
    val lb = value.min
    val ub = math.add(value.max, DoubleBound.Finite(1.0), Rounding.UP) ?: return value.builder.AF.Empty
    if (!lb.isFinite || !ub.isFinite) return range(value.builder, lb, ub)
    val (c, err) = midpoint(lb, ub)
    // radius is half of the width
    val r = math.add(math.div(math.sub(ub.finiteValue, lb.finiteValue, Rounding.UP), 2.0, Rounding.UP), abs(err), Rounding.UP)
    val xi: HashMap<Long, Double> = HashMap() // not being used
    return create(value.builder, lb, ub, c, r, xi)
}

/**
 * floor function for AFs
 */
fun floorAsLong(value: AffineForm) : Long = floor(value.min.finiteValue).toLong()

/**
 * floor function for AFs
 */
fun floorToIntRange(value: AffineForm) : IntegerRange {
    if (value.isEmpty()) return IntegerRange(1L, 0L)
    fun bound(b: DoubleBound): LongBound = when (b) {
        DoubleBound.NegativeInfinity -> LongBound.NegativeInfinity
        DoubleBound.PositiveInfinity -> LongBound.PositiveInfinity
        is DoubleBound.Finite -> LongBound.Finite(floor(b.value).toLong())
    }
    return IntegerRange(bound(value.min), bound(value.max))
}

/**
 * 2^x function for AffineForms
 */
fun power2(value: AffineForm): AffineForm = exp(scaleByInexact(value, ln(2.0)))
fun log2(value: AffineForm): AffineForm = scaleByInexact(ln(value), 1 / ln(2.0))
fun log(value: AffineForm, base: AffineForm): AADD = divide(ln(value), ln(base))

/**
 * Intersection of a leaf and an interval returns a leaf.
 */
fun constrainTo(af: AffineForm, range: RealRange): AffineForm {

    // Scalars
    if (af.isScalar() && af.min in range) return scalar(af.builder, af.min)
    if (range.isScalar() && range.start in af) return scalar(af.builder, range.start)

    // range is in this, so we return range as new AF
    if ((af.min < range.start) && (range.endInclusive < af.max))
        return range(af.builder, range)

    // complete inclusion of this in range; we return this
    if ((range.start <= af.min) && range.endInclusive >= af.max)
        return range(af.builder, af)

    // no complete inclusion, so we create an AADD with range constraints
    val newMin = max(af.min, range.start)
    val newMax = min(af.max, range.endInclusive)
    val result = if (newMin == newMax)
        scalar(af.builder, newMin)
    else
        range(af.builder, newMin, newMax)
    return result
}
