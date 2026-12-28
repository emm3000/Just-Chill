package com.emm.justchill.shell

internal interface ExportTarget {

    fun write(json: String): ExportWrite

    fun deleteIfEmpty()

    fun delete()
}
