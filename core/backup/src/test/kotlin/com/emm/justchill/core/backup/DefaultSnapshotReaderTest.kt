package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class DefaultSnapshotReaderTest {

    private val reader = DefaultSnapshotReader()

    @Test
    fun `the moment of the copy is the one its file says`() = runTest {
        val saved: Instant = Instant.parse("2026-12-27T15:00:00Z")

        assertEquals(saved, reader.read(emptyFile(version = "6", exportedAt = saved)).exportedAt)
    }

    @Test
    fun `an empty file is damaged`() = runTest {
        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(""))
    }

    @Test
    fun `a file that is no JSON is damaged`() = runTest {
        assertEquals(ValidationCode.BackupFileInvalid, refusalOf("%PDF-1.7"))
    }

    @Test
    fun `a file cut half way is damaged`() = runTest {
        val whole: String = emptyFile(version = "6")

        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(whole.take(whole.length / 2)))
    }

    @Test
    fun `a file without its date is damaged`() = runTest {
        val file: String = emptyFile(version = "6").replace("exportedAt", "savedAt")

        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(file))
    }

    @Test
    fun `a file one version newer comes from a newer app`() = runTest {
        assertEquals(ValidationCode.BackupVersionUnsupported, refusalOf(emptyFile(version = "7")))
    }

    @Test
    fun `a newer file is told apart though its shape is unknown`() = runTest {
        assertEquals(ValidationCode.BackupVersionUnsupported, refusalOf("""{"schemaVersion":7,"ledger":{}}"""))
    }

    @Test
    fun `a file one version older than the first is damaged`() = runTest {
        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(emptyFile(version = "0")))
    }

    @Test
    fun `a row that cannot be read is counted whatever it holds`() = runTest {
        for ([section: String, rows: Rows] in rowsBySection) {
            assertEquals(1, reader.read(fileWith(section, rows.unreadable)).unreadRows, section)
        }
    }

    @Test
    fun `the good row beside one that cannot be read is kept`() = runTest {
        for ([section: String, rows: Rows] in rowsBySection) {
            val alone: DatedSnapshot = reader.read(fileWith(section, rows.good))

            val beside: DatedSnapshot = reader.read(fileWith(section, rows.unreadable, rows.good))

            assertEquals(alone.content, beside.content, section)
        }
    }

    @Test
    fun `the rows that cannot be read are counted together`() = runTest {
        val file: String = fileWith(rowsBySection.mapValues { listOf(it.value.unreadable, it.value.good) })

        assertEquals(rowsBySection.size, reader.read(file).unreadRows)
    }

    @Test
    fun `every section but the accounts and the recurring movements counts what it loses`() {
        assertEquals(sectionsOfTheCurrentVersion() - "accounts" - "recurringMovements", rowsBySection.keys)
    }

    @Test
    fun `an account of an unknown type is read, so it is not counted`() = runTest {
        val copy: DatedSnapshot = reader.read(
            fileWith("accounts", """{"accountId":"a","name":"Banco","type":"Crypto"}"""),
        )

        assertEquals(listOf(1, 0), listOf(copy.content.accounts.size, copy.unreadRows))
    }

    @Test
    fun `a recurring movement that cannot be read is not counted`() = runTest {
        val recurring: String =
            """{"recurringMovementId":"r","name":"Alquiler","type":"Transfer","amountCents":100,""" +
                """"description":"","categoryId":null,"accountId":"a","frequency":"Monthly","dayOfMonth":5,""" +
                """"isActive":true,"lastConfirmedPeriod":null,"createdAt":1}"""

        val copy: DatedSnapshot = reader.read(fileWith("recurringMovements", recurring))

        assertEquals(emptyList(), copy.content.recurringMovements)
        assertEquals(0, copy.unreadRows)
    }

    @Test
    fun `a movement of the first version with an impossible date is counted`() = runTest {
        val movement: String = """{"transactionId":"m","type":"Spend","amountCents":100,"description":"",""" +
            """"date":${Long.MAX_VALUE},"accountId":"a","categoryId":null}"""

        val copy: DatedSnapshot = reader.read(fileWith("transactions", movement, version = "1"))

        assertEquals(emptyList(), copy.content.transactions)
        assertEquals(1, copy.unreadRows)
    }

    private fun sectionsOfTheCurrentVersion(): Set<String> {
        val empty = ExportPayloadDto(
            exportedAt = 0L,
            appVersion = "",
            accounts = emptyList(),
            categories = emptyList(),
            transactions = emptyList(),
            recurringMovements = emptyList(),
            loans = emptyList(),
            loanPayments = emptyList(),
            monthlyLimits = emptyList(),
        )
        val everyField = Json { encodeDefaults = true }
        return everyField.encodeToJsonElement(empty).jsonObject.filterValues { it is JsonArray }.keys
    }

    private fun fileWith(section: String, vararg rows: String, version: String = "6"): String =
        fileWith(mapOf(section to rows.toList()), version)

    private fun fileWith(rowsOf: Map<String, List<String>>, version: String = "6"): String =
        rowsOf.entries.fold(emptyFile(version)) { file: String, [section: String, rows: List<String>] ->
            file.replace("\"$section\":[]", "\"$section\":$rows")
        }

    private suspend fun refusalOf(file: String): ValidationCode =
        assertFailsWith<DomainException.ValidationError> { reader.read(file) }.code

    private fun emptyFile(version: String, exportedAt: Instant = Instant.fromEpochMilliseconds(0L)): String =
        """{"schemaVersion":$version,"exportedAt":${exportedAt.toEpochMilliseconds()},"appVersion":"2.7.0",""" +
            """"accounts":[],"categories":[],"transactions":[],"recurringMovements":[],"loans":[],""" +
            """"loanPayments":[],"monthlyLimits":[]}"""
}

private class Rows(val good: String, val unreadable: String)

private val rowsBySection: Map<String, Rows> = mapOf(
    "categories" to rowsThatDifferIn("Spend", "Both") { type ->
        """{"categoryId":"c","name":"Comida","icon":"food","color":"red","categoryType":"$type"}"""
    },
    "transactions" to rowsThatDifferIn("Spend", "Transfer") { type ->
        """{"transactionId":"m","type":"$type","amountCents":100,"description":"",""" +
            """"occurredAt":"2026-05-23T09:33:20","accountId":"a","categoryId":null}"""
    },
    "loans" to rowsThatDifferIn("2026-05-23T09:33:20", "ayer") { lentAt ->
        """{"loanId":"d","personName":"Rosa","personKey":"rosa","principalCents":100,"interestBps":0,""" +
            """"totalDueCents":100,"note":"","lentAt":"$lentAt","direction":"Lent"}"""
    },
    "loanPayments" to rowsThatDifferIn("Cash", "Barter") { method ->
        """{"paymentId":"p","loanId":"d","amountCents":100,"method":"$method",""" +
            """"paidAt":"2026-05-24T09:33:20","note":""}"""
    },
    "monthlyLimits" to rowsThatDifferIn("2026-05", "mayo") { month -> """{"month":"$month","amountCents":100}""" },
)

private fun rowsThatDifferIn(good: String, unreadable: String, row: (String) -> String): Rows =
    Rows(good = row(good), unreadable = row(unreadable))
