package com.emm.justchill.shell

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.PickedBackup
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.feature.profile.ProfileMessage
import com.emm.justchill.feature.profile.toText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

internal class PendingExport(val json: String, val onResult: (Boolean) -> Unit)

internal suspend fun <D : Any> settleExportResult(
    document: D?,
    pending: PendingExport?,
    io: CoroutineDispatcher,
    write: (D, String) -> Boolean,
    delete: (D) -> Unit,
    notify: suspend (String, EmmSnackbarTone) -> Unit,
) {
    if (document == null) return
    if (pending != null) {
        withContext(NonCancellable) {
            val saved: Boolean = withContext(io) { write(document, pending.json) }
            pending.onResult(saved)
        }
        return
    }
    withContext(io) { delete(document) }
    notify(ProfileMessage.ExportFailed.toText(), EmmSnackbarTone.Error)
}

internal class ImportPick(val document: Uri)

internal suspend fun <D : Any> settleImportResult(
    document: D,
    io: CoroutineDispatcher,
    read: (D) -> PickedBackup?,
    isLatestPick: () -> Boolean,
    onImport: (PickedBackup) -> Unit,
    notify: suspend (String, EmmSnackbarTone) -> Unit,
) {
    val backup: PickedBackup? = withContext(io) { runCatching { read(document) }.getOrNull() }
    if (!isLatestPick()) return
    if (backup == null) {
        notify(ProfileMessage.ImportFailed.toText(), EmmSnackbarTone.Error)
        return
    }
    onImport(backup)
}

@Composable
fun rememberPlatformHostActions(
    showMessage: (String, EmmSnackbarTone) -> Unit,
    pickedBackup: ResultSlot<PickedBackup>,
    io: CoroutineDispatcher,
): PlatformHostActions {
    val context: Context = LocalContext.current
    val scope: CoroutineScope = rememberCoroutineScope()
    val currentShowMessage: (String, EmmSnackbarTone) -> Unit by rememberUpdatedState(showMessage)

    var pendingExport by retain { mutableStateOf<PendingExport?>(null) }

    var unreadPick by retain { mutableStateOf<ImportPick?>(null) }

    val exportLauncher: ManagedActivityResultLauncher<String, Uri?> = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val pending: PendingExport? = pendingExport
        pendingExport = null
        scope.launch {
            settleExportResult(
                document = uri,
                pending = pending,
                io = io,
                write = { document, json ->
                    runCatching {
                        context.contentResolver.openOutputStream(document)?.use { stream ->
                            stream.bufferedWriter().use { it.write(json) }
                        } != null
                    }.getOrDefault(false)
                },
                delete = { document ->
                    runCatching {
                        DocumentsContract.deleteDocument(
                            context.contentResolver,
                            document,
                        )
                    }
                },
                notify = { message, tone -> currentShowMessage(message, tone) },
            )
        }
    }

    val importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?> = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pickedBackup.clear()
            unreadPick = ImportPick(uri)
        }
    }

    unreadPick?.let { pick ->
        LaunchedEffect(pick) {
            settleImportResult(
                document = pick.document,
                io = io,
                read = { document -> readBackup(context.contentResolver, document) },
                isLatestPick = { unreadPick === pick },
                onImport = pickedBackup::post,
                notify = { message, tone -> currentShowMessage(message, tone) },
            )
            if (unreadPick === pick) unreadPick = null
        }
    }

    return remember(context, scope, exportLauncher, importLauncher, io) {
        object : PlatformHostActions {
            override val showGoogleSignIn: Boolean = true
            override val supportsPrivacyPolicy: Boolean = true
            override val supportsBackup: Boolean = true

            override val onShareText: (String) -> Unit = { text ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(intent, "Compartir reporte"))
            }

            override val onOpenEmailApp: () -> Unit = {
                try {
                    val intent = Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_APP_EMAIL)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    currentShowMessage("No encontramos una app de correo en tu teléfono.", EmmSnackbarTone.Error)
                }
            }

            override val requestExport: (String, String, (Boolean) -> Unit) -> Unit = { fileName, json, onResult ->
                pendingExport = PendingExport(json, onResult)
                exportLauncher.launch(fileName)
            }

            override val requestImport: () -> Unit = {
                importLauncher.launch(arrayOf("application/json"))
            }

            override val shareCsv: (String, String, () -> Unit) -> Unit = { fileName, content, onFailed ->
                scope.launch {
                    val uri: Uri? = withContext(io) { writeSharedExport(context, fileName, content) }
                    if (uri == null || !startCsvChooser(context, fileName, uri)) onFailed()
                }
            }
        }
    }
}

private fun readBackup(resolver: ContentResolver, document: Uri): PickedBackup? {
    val json: String = resolver.openInputStream(document)?.bufferedReader()?.use { it.readText() } ?: return null
    return PickedBackup(fileName = displayName(resolver, document).orEmpty(), json = json)
}

private fun displayName(resolver: ContentResolver, document: Uri): String? = runCatching {
    resolver.query(document, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}.getOrNull()

private const val CSV_MIME_TYPE: String = "text/csv"
private const val SHARED_EXPORTS_DIR: String = "exports"

private fun startCsvChooser(context: Context, fileName: String, uri: Uri): Boolean = try {
    val send: Intent = Intent(Intent.ACTION_SEND)
        .setType(CSV_MIME_TYPE)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(fileName, uri)
    context.startActivity(Intent.createChooser(send, "Exportar movimientos"))
    true
} catch (_: ActivityNotFoundException) {
    false
}

private fun writeSharedExport(context: Context, fileName: String, content: String): Uri? = try {
    val directory: File = File(context.cacheDir, SHARED_EXPORTS_DIR).apply { mkdirs() }
    val file: File = File(directory, fileName).apply { writeText(content, Charsets.UTF_8) }
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
} catch (_: IOException) {
    null
} catch (_: IllegalArgumentException) {
    null
}
