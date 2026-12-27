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

internal class ImportPicker : ActivityResultRegistryOwner {

    @Volatile
    var hasFailedToRead: Boolean = false
        private set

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
            .registerInputStreamSupplier(DOCUMENT) {
                hasFailedToRead = true
                error("The cloud file could not be read")
            }
        pick()
    }

    private fun pick() {
        activityResultRegistry.dispatchResult(
            checkNotNull(openRequest),
            Activity.RESULT_OK,
            Intent().setData(DOCUMENT),
        )
    }

    private companion object {
        val DOCUMENT: Uri = Uri.parse("content://cloud/backup.json")
    }
}
