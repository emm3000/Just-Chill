package com.emm.justchill.core.database.recurring

import com.emm.justchill.core.database.Recurring_movements
import com.emm.justchill.core.domain.recurring.Frequency
import com.emm.justchill.core.domain.transaction.TransactionType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RecurringMappersTest {

    @Test
    fun `asExternalModelOrNull - valid type and frequency returns RecurringMovement`() {
        val row = recurringRow("rm-1", "Income", "Monthly")
        val result = row.asExternalModelOrNull()
        assertNotNull(result)
        assertEquals(TransactionType.Income, result.type)
        assertEquals(Frequency.Monthly, result.frequency)
    }

    @Test
    fun `asExternalModelOrNull - unknown type returns null`() {
        assertNull(recurringRow("rm-1", "INCOME", "Monthly").asExternalModelOrNull())
    }

    @Test
    fun `asExternalModelOrNull - unknown frequency returns null`() {
        assertNull(recurringRow("rm-1", "Income", "MONTHLY").asExternalModelOrNull())
    }

    @Test
    fun `asExternalModelOrNull - unknown type and unknown frequency returns null`() {
        assertNull(recurringRow("rm-1", "Transfer", "Weekly").asExternalModelOrNull())
    }

    @Test
    fun `list asExternalModel - unknown type row is skipped, valid rows survive`() {
        val rows = listOf(
            recurringRow("rm-good-1", "Income", "Monthly"),
            recurringRow("rm-bad", "INCOME", "Monthly"),
            recurringRow("rm-good-2", "Spend", "Monthly"),
        )
        val result = rows.asExternalModel()
        assertEquals(2, result.size)
        assertEquals("rm-good-1", result[0].id.value)
        assertEquals("rm-good-2", result[1].id.value)
    }

    @Test
    fun `list asExternalModel - unknown frequency row is skipped`() {
        val rows = listOf(
            recurringRow("rm-1", "Income", "Monthly"),
            recurringRow("rm-2", "Spend", "MONTHLY"),
        )
        val result = rows.asExternalModel()
        assertEquals(1, result.size)
        assertEquals("rm-1", result[0].id.value)
    }

    private fun recurringRow(id: String, type: String, frequency: String): Recurring_movements = Recurring_movements(
        id = id,
        name = "Test movement",
        type = type,
        amount = 100_00L,
        description = "desc",
        categoryId = null,
        accountId = "acc-1",
        frequency = frequency,
        dayOfMonth = 15L,
        isActive = 1L,
        lastConfirmedPeriod = null,
        createdAt = 0L,
        updatedAt = 0L,
        userId = null,
        deletedAt = null,
        syncState = "Pending",
    )
}
