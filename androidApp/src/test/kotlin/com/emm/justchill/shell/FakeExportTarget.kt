package com.emm.justchill.shell

internal class FakeExportTarget(private val onWrite: () -> ExportWrite) : ExportTarget {

    val calls: MutableList<String> = mutableListOf()

    override fun write(json: String): ExportWrite {
        calls += "write"
        return onWrite()
    }

    override fun deleteIfEmpty() {
        calls += "deleteIfEmpty"
    }

    override fun delete() {
        calls += "delete"
    }
}
