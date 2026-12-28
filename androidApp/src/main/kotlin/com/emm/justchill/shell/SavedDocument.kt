package com.emm.justchill.shell

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract

internal class SavedDocument(private val resolver: ContentResolver, private val uri: Uri) : ExportTarget {

    override fun write(json: String): ExportWrite = writeWhole(json) { resolver.openOutputStream(uri, "wt") }

    override fun deleteIfEmpty() {
        if (isEmpty()) delete()
    }

    override fun delete() {
        val _: Result<Boolean> = runCatching { DocumentsContract.deleteDocument(resolver, uri) }
    }

    private fun isEmpty(): Boolean =
        runCatching { resolver.openInputStream(uri)?.use { stream -> stream.read() < 0 } }.getOrNull() == true
}
