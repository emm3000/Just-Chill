package com.emm.justchill.core.crash

import java.util.Collections
import java.util.IdentityHashMap

internal class MessagelessFailure(typeName: String, cause: Throwable?, stack: Array<StackTraceElement>) :
    Throwable(typeName, cause) {

    init {
        stackTrace = stack
    }
}

internal fun Throwable.withoutMessages(): Throwable = checkNotNull(
    chainOfCauses().foldRight(initial = null) { failure: Throwable, cause: Throwable? ->
        MessagelessFailure(failure.javaClass.name, cause, failure.stackTrace)
    },
)

internal fun Throwable.chainOfCauses(): List<Throwable> {
    val seen: MutableSet<Throwable> = Collections.newSetFromMap(IdentityHashMap())
    return generateSequence(this, Throwable::cause).takeWhile(seen::add).toList()
}
