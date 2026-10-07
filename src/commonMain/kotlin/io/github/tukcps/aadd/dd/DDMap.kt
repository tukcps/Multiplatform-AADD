package io.github.tukcps.aadd.dd

import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.util.internal.Ord.*
import io.github.tukcps.aadd.util.internal.cmp
import io.github.tukcps.aadd.values.ScalarValue
import io.github.tukcps.aadd.util.internal.partition

fun<A : ScalarValue, B : ScalarValue> DD<A>.mapLeaves(
    ns : DDBuilder.Namespace<DD.Leaf<B>>,
    f : (DD.Leaf<A>) -> DD<B>
): DD<B> = when(this) {
    // shortcut conditions
    else if isInfeasible() -> ns.Infeasible
    else if this == this.namespace.Empty -> ns.Empty
    is DD.Leaf<A> -> f(this)
    is DD.Internal<A> -> builder.ite(index, T.mapLeaves(ns, f), F.mapLeaves(ns, f))
}

fun<A : ScalarValue, B : ScalarValue, C : ScalarValue> DD<A>.mapLeaves(
    other : DD<B>,
    ns : DDBuilder.Namespace<DD.Leaf<C>>,
    shortcut : Boolean = true,
    f : (DD.Leaf<A>, DD.Leaf<B>) -> DD<C>
): DD<C>
{
    fun splitLeft(l : DD.Internal<A>) = builder.ite(
        index, l.T.mapLeaves(other, ns, shortcut, f), l.F.mapLeaves(other, ns, shortcut, f)
    )
    fun splitRight(r : DD.Internal<B>) = builder.ite(
        r.index, mapLeaves(r.T, ns, shortcut, f), mapLeaves(r.F, ns, shortcut, f)
    )
    fun splitBoth(l : DD.Internal<A>, r : DD.Internal<B>) = builder.ite(
        index, l.T.mapLeaves(r.T, ns, shortcut, f), l.F.mapLeaves(r.F, ns, shortcut, f)
    )

    // Shortcuts must be disabled for operations like join where empty/infeasible operands are neutral.
    if (shortcut) when {
        this.isInfeasible() || other.isInfeasible() -> return ns.Infeasible
        this == this.namespace.Empty || other == other.namespace.Empty -> return ns.Empty
    }

    return when(this) {
        is DD.Leaf<A> -> when(other) {
            is DD.Leaf<B> -> f(this, other)
            is DD.Internal<B> -> splitRight(other)
        }
        is DD.Internal<A> -> when(other) {
            is DD.Leaf<B> -> splitLeft(this)
            is DD.Internal<B> -> when(this.index cmp other.index) {
                LT -> splitLeft(this)
                EQ -> splitBoth(this, other)
                GT -> splitRight(other)
            }
        }
    }
}

/** Variant of binary [mapLeaves] that calls the mapping function as soon as a left value is reduced to a leaf,
 * potentially passing an entire subtree of the right argument.
 */
fun<A : ScalarValue, B : ScalarValue, C : ScalarValue> DD<A>.mapLeavesShortcut(
    other : DD<B>,
    ns : DDBuilder.Namespace<DD.Leaf<C>>,
    f : (DD.Leaf<A>, DD<B>) -> DD<C>
): DD<C>
{
    fun splitLeft(l : DD.Internal<A>) = builder.ite(
        index, l.T.mapLeavesShortcut(other, ns, f), l.F.mapLeavesShortcut(other, ns, f)
    )
    fun splitRight(r : DD.Internal<B>) = builder.ite(
        r.index, mapLeavesShortcut(r.T, ns, f), mapLeavesShortcut(r.F, ns, f)
    )
    fun splitBoth(l : DD.Internal<A>, r : DD.Internal<B>) = builder.ite(
        index, l.T.mapLeavesShortcut(r.T, ns, f), l.F.mapLeavesShortcut(r.F, ns, f)
    )

    when { // shortcut conditions
        this.isInfeasible() || other.isInfeasible() -> return ns.Infeasible
        this == this.namespace.Empty || other == other.namespace.Empty -> return ns.Empty
    }

    return when(this) {
        is DD.Leaf<A> -> f(this, other)
        is DD.Internal<A> -> when(other) {
            is DD.Leaf<B> -> splitLeft(this)
            is DD.Internal<B> -> when(this.index cmp other.index) {
                LT -> splitLeft(this)
                EQ -> splitBoth(this, other)
                GT -> splitRight(other)
            }
        }
    }
}


/** N-ary shortcutting [mapLeaves]
 * @param lazy If true, [f] may be called with infeasible/empty leaves from [others].
 *             Otherwise, such leaves shortcut to infeasible/empty return values.
 *             Infeasible/empty leaves of [this] are still dropped.
 * */
fun<A : ScalarValue, B : ScalarValue, C : ScalarValue> DD<A>.mapLeavesShortcutNAry(
    others : List<DD<B>>,
    ns : DDBuilder.Namespace<DD.Leaf<C>>,
    lazy : Boolean = false,
    f : (DD.Leaf<A>, List<DD<B>>) -> DD<C>
) : DD<C>
{
    require(others.isNotEmpty())

    when { // shortcut conditions
        this.isInfeasible() || (!lazy && others.any { it.isInfeasible() }) -> return ns.Infeasible
        this == this.namespace.Empty || (!lazy && others.any { it == it.namespace.Empty }) -> return ns.Empty
        this is DD.Leaf<A> -> return f(this, others)
    }

    val splitIndex = minOf(this.index, others.minOf { it.index })
    fun<T : ScalarValue> branch(b : DD<T>) = when {
        b.index == splitIndex -> {
            b as DD.Internal
            b.T to b.F
        }
        else -> b to b
    }

    val (nT, nF) = branch(this)
    val (oT, oF) = others.partition { branch(it) }

    return builder.internal(
        splitIndex,
        nT.mapLeavesShortcutNAry(oT, ns, lazy, f),
        nF.mapLeavesShortcutNAry(oF, ns, lazy, f)
    )
}

/**
 * A generalization of unary [applyUnaryGeneric] that may map between DDs of different types.
 * @param ns The namespace of the resulting DD. Required for shortcutting infeasible/empty leaves.
 * @throws ClassCastException If [B] is [ScalarValue] itself, and [f] returned DDs of inequal types
 */
fun<A : ScalarValue, B : ScalarValue> DD<A>.map(
    ns : DDBuilder.Namespace<DD.Leaf<B>>,
    f : (A) -> DD<B>
): DD<B> = mapLeaves(ns) { l -> f(l.value) }

/**
 * A generalization of binary [applyGeneric] that may map between DDs of different types.
 * @param ns The namespace of the resulting DD. Required for shortcutting infeasible/empty leaves.
 * @throws ClassCastException If [C] is [ScalarValue] itself, and [f] returned DDs of inequal types
 */
fun<A : ScalarValue, B : ScalarValue, C : ScalarValue> DD<A>.map(
    other : DD<B>,
    ns : DDBuilder.Namespace<DD.Leaf<C>>,
    f : (A, B) -> DD<C>
): DD<C> = mapLeaves(other, ns, true) { l,r -> f(l.value, r.value) }

infix fun<T : ScalarValue> DD<T>.join(other : DD<T>) : DD<T> = mapLeaves(other, namespace, shortcut = false) { x, y ->
    builder.join(x,y)
}
