package io.github.tukcps.aadd.values

import kotlin.jvm.JvmInline

/**
 * ## Howto extend DD:
 * - We need first to extend the sealed Interface ScalarValue _indirectly_ via e.g. StringValue.
 * - Then define a new class that extends this interface, e.g., Str that has a "value".
 */
@JvmInline
value class Str(
    val str: String = ""
): ScalarValue