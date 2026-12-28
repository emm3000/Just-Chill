package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.TopUsedCombos
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionType
import org.junit.Test
import kotlin.test.assertEquals

class TransactionStatsMappersTest {

    @Test
    fun `topUsedCombos - skips combo with unknown type and returns only valid combos`() {
        val rows: List<TopUsedCombos> = listOf(
            TopUsedCombos(accountId = "acc-1", categoryId = "cat-1", type = "Income"),
            TopUsedCombos(accountId = "acc-2", categoryId = "cat-2", type = "INCOME"),
            TopUsedCombos(accountId = "acc-3", categoryId = "cat-3", type = "Spend"),
        )

        val result: List<FrequentCombo> = rows.mapNotNull(TopUsedCombos::toDomainOrNull)

        assertEquals(2, result.size)
        assertEquals("acc-1", result[0].accountId.value)
        assertEquals("acc-3", result[1].accountId.value)
    }

    @Test
    fun `topUsedCombos - all unknown types returns empty list`() {
        val rows: List<TopUsedCombos> = listOf(
            TopUsedCombos(accountId = "acc-1", categoryId = "cat-1", type = "INCOME"),
            TopUsedCombos(accountId = "acc-2", categoryId = "cat-2", type = "Transfer"),
        )

        val result: List<FrequentCombo> = rows.mapNotNull(TopUsedCombos::toDomainOrNull)

        assertEquals(emptyList(), result)
    }

    @Test
    fun `topUsedCombos - all valid types returns all combos`() {
        val rows: List<TopUsedCombos> = listOf(
            TopUsedCombos(accountId = "acc-1", categoryId = "cat-1", type = "Income"),
            TopUsedCombos(accountId = "acc-2", categoryId = "cat-2", type = "Spend"),
        )

        val result: List<FrequentCombo> = rows.mapNotNull(TopUsedCombos::toDomainOrNull)

        assertEquals(2, result.size)
        assertEquals(TransactionType.Income, result[0].type)
        assertEquals(TransactionType.Spend, result[1].type)
    }
}
