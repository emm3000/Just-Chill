package com.emm.justchill.shell

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows.shadowOf
import java.io.OutputStream

internal class DocumentPicker : ActivityResultRegistryOwner {

    val files: CloudFiles by lazy { CloudFiles.open() }

    private var openRequest: Int? = null

    override val activityResultRegistry: ActivityResultRegistry = object : ActivityResultRegistry() {
        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            openRequest = requestCode
        }
    }

    @Composable
    fun Provide(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides this, content)
    }

    fun pickReadable(json: String) {
        shadowOf(ApplicationProvider.getApplicationContext<Context>().contentResolver)
            .registerInputStreamSupplier(DOCUMENT) { json.byteInputStream() }
        pick()
    }

    fun pickUnreadable() {
        shadowOf(ApplicationProvider.getApplicationContext<Context>().contentResolver)
            .registerInputStreamSupplier(DOCUMENT) { error("The cloud file could not be read") }
        pick()
    }

    fun pick(document: HeldDocument) {
        shadowOf(ApplicationProvider.getApplicationContext<Context>().contentResolver)
            .registerInputStreamSupplier(document.uri, document::open)
        files.name(document.uri, document.name)
        pick(document.uri)
    }

    fun openForWriting(document: Uri, open: () -> OutputStream) {
        shadowOf(ApplicationProvider.getApplicationContext<Context>().contentResolver)
            .registerOutputStreamSupplier(document, open)
    }

    fun saveOver(document: Uri) {
        pick(document)
    }

    fun cancel() {
        activityResultRegistry.dispatchResult(checkNotNull(openRequest), Activity.RESULT_CANCELED, null)
    }

    private fun pick(uri: Uri = DOCUMENT) {
        activityResultRegistry.dispatchResult(checkNotNull(openRequest), Activity.RESULT_OK, Intent().setData(uri))
    }

    private companion object {
        val DOCUMENT: Uri = Uri.parse("content://cloud/backup.json")
    }
}
