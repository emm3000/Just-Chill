package com.emm.justchill.shell

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.PickedFile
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

internal class PendingExport(val json: String, val onResult: (FileSaveResult) -> Unit)

internal suspend fun settleExportResult(
    target: ExportTarget?,
    pending: PendingExport?,
    io: CoroutineDispatcher,
    notifyLostExport: () -> Unit,
) {
    if (target == null) {
        pending?.onResult(FileSaveResult.Cancelled)
        return
    }
    withContext(NonCancellable) {
        if (pending == null) {
            withContext(io) { target.deleteIfEmpty() }
            notifyLostExport()
        } else {
            pending.onResult(withContext(io) { target.save(pending.json) })
        }
    }
}

private fun ExportTarget.save(json: String): FileSaveResult = when (write(json)) {
    ExportWrite.Saved -> FileSaveResult.Saved

    ExportWrite.NeverOpened -> {
        deleteIfEmpty()
        FileSaveResult.Failed
    }

    ExportWrite.Incomplete -> {
        delete()
        FileSaveResult.Incomplete
    }
}

internal class ImportPick(val document: Uri)

internal suspend fun <D : Any> settleImportResult(
    document: D,
    io: CoroutineDispatcher,
    read: (D) -> PickedFile,
    isLatestPick: () -> Boolean,
    onPicked: (PickedFile) -> Unit,
) {
    val file: PickedFile = withContext(io) { read(document) }
    if (isLatestPick()) onPicked(file)
}

@Composable
fun rememberPlatformHostActions(
    showMessage: (String, EmmSnackbarTone) -> Unit,
    pickedFile: ResultSlot<PickedFile>,
    io: CoroutineDispatcher,
): PlatformHostActions {
    val context: Context = LocalContext.current
    val scope: CoroutineScope = rememberCoroutineScope()
    val currentShowMessage: (String, EmmSnackbarTone) -> Unit by rememberUpdatedState(showMessage)

    var pendingExport by retain { mutableStateOf<PendingExport?>(null) }

    var onImportClosed by retain { mutableStateOf<() -> Unit>({}) }

    var unreadPick by retain { mutableStateOf<ImportPick?>(null) }

    val exportLauncher: ManagedActivityResultLauncher<String, Uri?> = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val pending: PendingExport? = pendingExport
        pendingExport = null
        scope.launch {
            settleExportResult(
                target = uri?.let { document -> SavedDocument(context.contentResolver, document) },
                pending = pending,
                io = io,
                notifyLostExport = {
                    currentShowMessage(ProfileMessage.ExportFailed.toText(), EmmSnackbarTone.Error)
                },
            )
        }
    }

    val importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?> = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        onImportClosed()
        if (uri != null) {
            pickedFile.post(PickedFile.BeingRead)
            unreadPick = ImportPick(uri)
        }
    }

    unreadPick?.let { pick ->
        LaunchedEffect(pick) {
            settleImportResult(
                document = pick.document,
                io = io,
                read = { document -> readPickedFile { context.contentResolver.openInputStream(document) } },
                isLatestPick = { unreadPick === pick },
                onPicked = pickedFile::post,
            )
            if (unreadPick === pick) unreadPick = null
        }
    }

    return remember(context, scope, exportLauncher, importLauncher, io) {
        object : PlatformHostActions {
            override val showGoogleSignIn: Boolean = true
            override val supportsPrivacyPolicy: Boolean = true
            override val supportsBackup: Boolean = true

            override val onShareText: (String, String) -> Unit = { title, text ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(intent, title))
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

            override val requestExport: (String, String, (FileSaveResult) -> Unit) -> Unit = {
                    fileName,
                    json,
                    onResult,
                ->
                pendingExport = PendingExport(json, onResult)
                exportLauncher.launch(fileName)
            }

            override val requestImport: (() -> Unit) -> Unit = { onClosed ->
                onImportClosed = onClosed
                importLauncher.launch(arrayOf(ANY_FILE))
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

private const val ANY_FILE: String = "*/*"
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
