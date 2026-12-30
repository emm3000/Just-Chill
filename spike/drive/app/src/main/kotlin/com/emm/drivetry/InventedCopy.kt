package com.emm.drivetry

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
enum class CopySize(val movements: Int, val label: String) {
    YEAR(movements = 2_000, label = "75 KB"),
    BIG(movements = 25_500, label = "1 MB"),
}

data class CopyName(
    val phone: String,
    val installation: String,
    val writtenAt: Long,
    val size: CopySize,
    val seed: Int,
) {
    val fileName: String
        get() = listOf(phone, installation, writtenAt, size.name, seed).joinToString("_") + SUFFIX

    companion object {
        private const val SUFFIX: String = ".json.gz"
        private const val PARTS: Int = 5

        fun parse(fileName: String): CopyName? {
            val parts: List<String> = fileName.removeSuffix(SUFFIX).split("_")
            if (!fileName.endsWith(SUFFIX) || parts.size != PARTS) return null
            val writtenAt: Long = parts[2].toLongOrNull() ?: return null
            val size: CopySize = CopySize.entries.find { it.name == parts[3] } ?: return null
            val seed: Int = parts[4].toIntOrNull() ?: return null
            return CopyName(phone = parts[0], installation = parts[1], writtenAt = writtenAt, size = size, seed = seed)
        }
    }
}

enum class Comparison(val label: String) {
    IDENTICAL("idéntica"),
    DIFFERENT("DISTINTA de la que se subió"),
    UNREADABLE("NO SE PUEDE ABRIR: está cortada o dañada"),
}

fun compressedCopy(name: CopyName): ByteArray {
    val compressed = ByteArrayOutputStream()
    GZIPOutputStream(compressed).use { it.write(inventedMovements(name)) }
    return compressed.toByteArray()
}

fun compare(name: CopyName, downloaded: ByteArray): Comparison {
    val content: ByteArray = try {
        GZIPInputStream(ByteArrayInputStream(downloaded)).use { it.readBytes() }
    } catch (_: IOException) {
        return Comparison.UNREADABLE
    }
    return if (content.contentEquals(inventedMovements(name))) Comparison.IDENTICAL else Comparison.DIFFERENT
}

private val NOTES: List<String> = listOf("almuerzo", "pasaje", "mercado", "café", "luz", "farmacia", "", "")
private val CATEGORIES: List<String> = listOf("comida", "transporte", "casa", "salud", "otros")
private const val FIRST_DAY_MILLIS: Long = 1_767_225_600_000
private const val STEP_MILLIS: Int = 17_000_000

private fun inventedMovements(name: CopyName): ByteArray {
    val random = Random(name.seed)
    var occurredAt: Long = FIRST_DAY_MILLIS
    return (1..name.size.movements).joinToString(separator = ",", prefix = "{\"transactions\":[", postfix = "]}") {
        occurredAt += random.nextInt(STEP_MILLIS)
        val id = UUID(random.nextLong(), random.nextLong())
        val amount: Int = random.nextInt(from = 100, until = 30_000)
        "{\"id\":\"$id\",\"type\":\"SPENDING\",\"amountCents\":$amount,\"currency\":\"PEN\"," +
            "\"categoryId\":\"${CATEGORIES.random(random)}\",\"accountId\":\"efectivo\"," +
            "\"note\":\"${NOTES.random(random)}\",\"occurredAt\":$occurredAt}"
    }.toByteArray()
}
