package com.emm.justchill.core.testing

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class RecoveringRead<T>(private val value: T) {

    var isReadable: Boolean = false

    var attempts: Int = 0
        private set

    fun read(): Flow<T> = flow {
        attempts++
        if (!isReadable) emitAll(failedRead())
        emit(value)
        awaitCancellation()
    }
}
