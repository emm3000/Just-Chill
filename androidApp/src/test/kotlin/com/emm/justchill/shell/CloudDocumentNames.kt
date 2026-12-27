package com.emm.justchill.shell

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.OpenableColumns
import org.robolectric.shadows.ShadowContentResolver
import java.util.concurrent.ConcurrentHashMap

internal class CloudDocumentNames : ContentProvider() {

    private val names: MutableMap<Uri, String> = ConcurrentHashMap()

    fun publish(document: Uri, name: String?) {
        ShadowContentResolver.registerProviderInternal(document.authority, this)
        if (name != null) names[document] = name
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor = MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply { addRow(arrayOf(names[uri])) }

    override fun getType(uri: Uri): String = "application/json"

    override fun insert(uri: Uri, values: ContentValues?): Uri = error("The picker only reads")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        error("The picker only reads")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int =
        error("The picker only reads")
}
