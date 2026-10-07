@file:OptIn(ExperimentalContracts::class)

package io.github.tukcps.aadd.dd

import io.github.tukcps.aadd.dd.DD.Internal
import io.github.tukcps.aadd.dd.DD.Leaf
import io.github.tukcps.aadd.values.*
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

// These getters encode assertions that are trivial since DD is sealed, but not inferrable for kotlin's type checker

val DD<XBoolImpl>.mustBeBDD : BDD get() {
    contract { returns() implies (this@mustBeBDD is BDD) }
    return this as BDD
}

val Leaf<XBoolImpl>.mustBeBDD : BDD.Leaf get() {
    contract { returns() implies (this@mustBeBDD is BDD.Leaf) }
    return this as BDD.Leaf
}

val Internal<XBoolImpl>.mustBeBDD : BDD.Internal get() {
    contract { returns() implies (this@mustBeBDD is BDD.Internal) }
    return this as BDD.Internal
}

val DD<IntegerRange>.mustBeIDD : IDD get() {
    contract { returns() implies (this@mustBeIDD is IDD) }
    return this as IDD
}

val Leaf<IntegerRange>.mustBeIDD : IDD.Leaf get() {
    contract { returns() implies (this@mustBeIDD is IDD.Leaf) }
    return this as IDD.Leaf
}

val Internal<IntegerRange>.mustBeIDD : IDD.Internal get() {
    contract { returns() implies (this@mustBeIDD is IDD.Internal) }
    return this as IDD.Internal
}

val DD<AffineForm>.mustBeAADD : AADD get() {
    contract { returns() implies (this@mustBeAADD is AADD) }
    return this as AADD
}

val Leaf<AffineForm>.mustBeAADD : AADD.Leaf get() {
    contract { returns() implies (this@mustBeAADD is AADD.Leaf) }
    return this as AADD.Leaf
}

val Internal<AffineForm>.mustBeAADD : AADD.Internal get() {
    contract { returns() implies (this@mustBeAADD is AADD.Internal) }
    return this as AADD.Internal
}

val DD<Str>.mustBeStrDD : StrDD get() {
    contract { returns() implies (this@mustBeStrDD is StrDD) }
    return this as StrDD
}

val Leaf<Str>.mustBeStrDD : StrDD.Leaf get() {
    contract { returns() implies (this@mustBeStrDD is StrDD.Leaf) }
    return this as StrDD.Leaf
}

val Internal<Str>.mustBeStrDD : StrDD.Internal get() {
    contract { returns() implies (this@mustBeStrDD is StrDD.Internal) }
    return this as StrDD.Internal
}


fun<ValueType : ScalarValue> DD<ValueType>.structurallyEquals(other: DD<ValueType>): Boolean {
    return when (this) {
        is Leaf<ValueType> if other is Leaf<ValueType> -> {
            (this.value == other.value) && (this.status == other.status)
        }

        is Internal<ValueType> if other is Internal<ValueType> ->
                (this.index == other.index)
                && (this.status == other.status)
                && this.T.structurallyEquals(other.T)
                && this.F.structurallyEquals(other.F)

        else -> false
    } //one argument is null
}

fun<ValueType : ScalarValue> DD<ValueType>.containsSubDD(subDD: DD<ValueType>): Boolean {
    return when (this) {
        is Leaf -> subDD is Leaf && (this.value == subDD.value && this.status == subDD.status)
        is Internal -> this.T.containsSubDD(subDD) || this.F.containsSubDD(subDD)
    }
}