package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

private const val TWENTY_NINES: String = "99999999999999999999"

class SearchTransactionsTextTest {

    private lateinit var fixture: TransactionSearchFixture

    @Before
    fun setUp() {
        fixture = TransactionSearchFixture()
    }

    @After
    fun tearDown() {
        fixture.close()
    }

    @Test
    fun `an unaccented query finds an accented note`() = runTest {
        insertNotes("Café con leche", "Taxi")

        assertEquals(setOf("Café con leche"), search("cafe"))
    }

    @Test
    fun `an accented capital in a note matches its lowercase`() = runTest {
        insertNotes("ÚTILES", "Taxi")

        assertEquals(setOf("ÚTILES"), search("útiles"))
    }

    @Test
    fun `a decimal amount finds the notes that hold it as written`() = runTest {
        insertNotes("vuelto 15.50", "piso 15")

        assertEquals(setOf("vuelto 15.50"), search("15.50"))
    }

    @Test
    fun `a decimal amount finds the row of that amount`() = runTest {
        insertNotes("piso 15")
        insertNote("almuerzo", amount = 1_550L)

        assertEquals(setOf("almuerzo"), search("15.50"))
    }

    @Test
    fun `a number too long to be an amount finds the note that holds it`() = runTest {
        insertNotes("recibo $TWENTY_NINES", "recibo 99")

        assertEquals(setOf("recibo $TWENTY_NINES"), search(TWENTY_NINES))
    }

    @Test
    fun `a percent sign is found as written`() = runTest {
        insertNotes("descuento 10% hoy", "descuento 10 hoy")

        assertEquals(setOf("descuento 10% hoy"), search("10% hoy"))
    }

    @Test
    fun `an underscore is found as written`() = runTest {
        insertNotes("pago_luz", "pago luz")

        assertEquals(setOf("pago_luz"), search("pago_luz"))
    }

    @Test
    fun `a backslash is found as written`() = runTest {
        insertNotes("luz\\agua", "luz agua")

        assertEquals(setOf("luz\\agua"), search("luz\\"))
    }

    @Test
    fun `a word finds the movements of the category it names`() = runTest {
        fixture.insertCategory(id = "food", name = "Comida rápida")
        fixture.insertTransaction(
            id = "without a note",
            description = "",
            occurredAt = "2026-08-01T00:00:00",
            categoryId = "food",
        )
        insertNotes("Taxi")

        assertEquals(setOf(""), search("rapida"))
    }

    private suspend fun search(query: String): Set<String> {
        val results: List<TransactionWithCategory> = fixture.search(query = query)
        return results.map(TransactionWithCategory::description).toSet()
    }

    private fun insertNotes(vararg notes: String) {
        notes.forEach { note: String -> insertNote(note) }
    }

    private fun insertNote(note: String, amount: Long = 100L) {
        fixture.insertTransaction(
            id = note,
            description = note,
            occurredAt = "2026-08-01T00:00:00",
            amount = amount,
        )
    }
}
