package com.emm.justchill.shell

import com.emm.justchill.core.ui.navigation.PickedFile
import java.io.ByteArrayOutputStream
import java.io.InputStream

internal const val LARGEST_COPY_BYTES: Int = 64 * 1024 * 1024

internal fun readPickedFile(largestBytes: Int = LARGEST_COPY_BYTES, open: () -> InputStream?): PickedFile =
    runCatching { open()?.use { stream -> stream.readUpTo(largestBytes) } ?: PickedFile.Unreadable }
        .getOrElse { cause -> if (cause is OutOfMemoryError) PickedFile.TooLarge else PickedFile.Unreadable }

private fun InputStream.readUpTo(largestBytes: Int): PickedFile {
    val content = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var count: Int = read(buffer)
    while (count >= 0 && content.size() + count <= largestBytes) {
        content.write(buffer, 0, count)
        count = read(buffer)
    }
    return if (count >= 0) PickedFile.TooLarge else PickedFile.Text(content.toString(Charsets.UTF_8.name()))
}
