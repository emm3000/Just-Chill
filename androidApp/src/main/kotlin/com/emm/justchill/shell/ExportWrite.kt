package com.emm.justchill.shell

import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.OutputStream

internal enum class ExportWrite { Saved, NeverOpened, Incomplete }

internal fun writeWhole(
    json: String,
    sync: (FileDescriptor) -> Unit = Os::fsync,
    open: () -> OutputStream?,
): ExportWrite {
    val content: ByteArray = json.toByteArray()
    val target: OutputStream = runCatching(open).getOrNull() ?: return ExportWrite.NeverOpened
    return runCatching {
        target.use { stream ->
            stream.write(content)
            if (stream is FileOutputStream) stream.fd.syncUnlessUnsupported(sync)
        }
    }.fold(onSuccess = { ExportWrite.Saved }, onFailure = { ExportWrite.Incomplete })
}

private fun FileDescriptor.syncUnlessUnsupported(sync: (FileDescriptor) -> Unit) {
    try {
        sync(this)
    } catch (e: ErrnoException) {
        if (!e.saysSyncIsUnsupported()) throw e
    }
}

private fun ErrnoException.saysSyncIsUnsupported(): Boolean =
    errno == OsConstants.EINVAL || errno == OsConstants.ENOSYS || errno == OsConstants.EOPNOTSUPP
