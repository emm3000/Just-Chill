package com.emm.justchill.core.domain.shared.backup

fun interface LiveLedger {

    suspend fun export(): LocalSnapshot
}
