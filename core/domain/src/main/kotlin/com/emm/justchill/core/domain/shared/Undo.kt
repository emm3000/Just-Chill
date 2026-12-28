package com.emm.justchill.core.domain.shared

fun interface Undo {

    suspend operator fun invoke()
}
