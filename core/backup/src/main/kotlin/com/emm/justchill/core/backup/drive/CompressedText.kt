package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.domain.shared.error.DomainException
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

internal fun String.compressed(): ByteArray {
    val bytes = ByteArrayOutputStream()
    GZIPOutputStream(bytes).use { gzip: GZIPOutputStream -> gzip.write(encodeToByteArray()) }
    return bytes.toByteArray()
}

internal fun ByteArray.decompressed(): String = try {
    GZIPInputStream(inputStream()).use { gzip: GZIPInputStream -> gzip.readBytes().decodeToString() }
} catch (e: IOException) {
    throw DomainException.SerializationError(e)
}
