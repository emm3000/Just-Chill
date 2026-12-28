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

    var openings: Int = 0
        private set

    val isOpen: Boolean
        get() = openRequest != null

    override val activityResultRegistry: ActivityResultRegistry = object : ActivityResultRegistry() {
        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            openRequest = requestCode
            openings++
        }
    }

    @Composable
    fun Provide(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides this, content)
    }

    fun pickUnreadable() {
        shadowOf(ApplicationProvider.getApplicationContext<Context>().contentResolver)
            .registerInputStreamSupplier(DOCUMENT) { error("The cloud file could not be read") }
        pick()
    }

    fun pick(document: HeldDocument) {
        shadowOf(ApplicationProvider.getApplicationContext<Context>().contentResolver)
            .registerInputStreamSupplier(document.uri, document::open)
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
        activityResultRegistry.dispatchResult(takeRequest(), Activity.RESULT_CANCELED, null)
    }

    private fun pick(uri: Uri = DOCUMENT) {
        activityResultRegistry.dispatchResult(takeRequest(), Activity.RESULT_OK, Intent().setData(uri))
    }

    private fun takeRequest(): Int = checkNotNull(openRequest).also { openRequest = null }

    private companion object {
        val DOCUMENT: Uri = Uri.parse("content://cloud/backup.json")
    }
}
