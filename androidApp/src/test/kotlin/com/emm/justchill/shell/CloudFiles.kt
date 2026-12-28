package com.emm.justchill.shell

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import org.robolectric.Robolectric
import java.io.File
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

internal class CloudFiles : ContentProvider() {

    private val files: MutableMap<Uri, File> = ConcurrentHashMap()

    fun hold(document: Uri, text: String) {
        files[document] = File.createTempFile("cloud", ".json").apply {
            deleteOnExit()
            writeText(text)
        }
    }

    fun textOf(document: Uri): String? = files[document]?.readText()

    fun truncated(document: Uri): OutputStream = files.getValue(document).outputStream()

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor = error("The picker never asks for a name")

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
        ParcelFileDescriptor.open(files.getValue(uri), ParcelFileDescriptor.parseMode(mode))

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        check(method == DELETE_DOCUMENT) { "Unexpected call to the provider: $method" }
        files.clear()
        return Bundle()
    }

    override fun getType(uri: Uri): String = "application/json"

    override fun insert(uri: Uri, values: ContentValues?): Uri = error("The picker never inserts")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        error("The picker deletes through a call")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int =
        error("The picker never updates")

    companion object {
        private const val DELETE_DOCUMENT: String = "android:deleteDocument"

        fun open(): CloudFiles = Robolectric.buildContentProvider(CloudFiles::class.java).create("cloud").get()
    }
}
