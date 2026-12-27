package com.emm.justchill.shell

import java.io.OutputStream

internal enum class ExportWrite { Saved, NeverOpened, Incomplete }

internal fun writeWhole(json: String, open: () -> OutputStream?): ExportWrite {
    val content: ByteArray = json.toByteArray()
    val target: OutputStream = runCatching(open).getOrNull() ?: return ExportWrite.NeverOpened
    return runCatching { target.use { stream -> stream.write(content) } }
        .fold(onSuccess = { ExportWrite.Saved }, onFailure = { ExportWrite.Incomplete })
}
