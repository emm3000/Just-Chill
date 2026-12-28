package com.emm.justchill.core.domain.shared.backup

fun interface BackupMarkReader {

    fun mark(userId: String): BackupMark?
}
