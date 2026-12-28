package com.emm.justchill.core.domain.split

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SpendSplitTest {

    @Test
    fun `eighty soles among four leave twenty to each`() {
        val split: SpendSplit = splitOf(8_000L, *peopleNamed("Ana", "Beto", "Caro"))

        assertEquals(listOf(2_000L, 2_000L, 2_000L), split.shareCents())
        assertEquals(Money(2_000L), split.ownShare)
    }

    @Test
    fun `the spare cents go to the reader`() {
        val split: SpendSplit = splitOf(10_001L, *peopleNamed("Ana", "Beto"))

        assertEquals(listOf(3_333L, 3_333L), split.shareCents())
        assertEquals(Money(3_335L), split.ownShare)
    }

    @Test
    fun `every split adds up to the original amount`() {
        val amounts: List<Long> = listOf(4L, 7L, 100L, 1_999L, 8_000L, 10_001L, 999_999_999L)
        val tables: List<Array<SplitPerson>> = listOf(
            peopleNamed("Ana"),
            peopleNamed("Ana", "Beto"),
            peopleNamed("Ana", "Beto", "Caro"),
            arrayOf(SplitPerson("Ana", customShare = Money(1L)), SplitPerson("Beto")),
        )

        amounts.forEach { cents: Long ->
            tables.forEach { people: Array<SplitPerson> ->
                val split: SpendSplit = splitOf(cents, *people)

                assertNull(split.refusal, "$cents among ${people.size + 1}")
                assertEquals(cents, split.shareCents().sum() + split.ownShare.cents, "$cents among ${people.size + 1}")
            }
        }
    }

    @Test
    fun `a changed share leaves the rest in equal parts among the others`() {
        val split: SpendSplit =
            splitOf(8_000L, SplitPerson("Ana", customShare = Money(1_000L)), *peopleNamed("Beto", "Caro"))

        assertEquals(listOf(1_000L, 2_333L, 2_333L), split.shareCents())
        assertEquals(Money(2_334L), split.ownShare)
    }

    @Test
    fun `with every share changed the reader keeps what is left`() {
        val split: SpendSplit = splitOf(
            8_000L,
            SplitPerson("Ana", customShare = Money(1_000L)),
            SplitPerson("Beto", customShare = Money(1_500L)),
        )

        assertEquals(Money(5_500L), split.ownShare)
    }

    @Test
    fun `an income is refused`() {
        val split: SpendSplit = splitOf(8_000L, *peopleNamed("Ana"), type = TransactionType.Income)

        assertEquals(ValidationCode.OnlySpendsAreSplit, split.refusal)
    }

    @Test
    fun `nobody else is refused`() {
        assertEquals(ValidationCode.SplitWithoutPeople, splitOf(8_000L).refusal)
    }

    @Test
    fun `a blank name is refused`() {
        assertEquals(ValidationCode.PersonRequired, splitOf(8_000L, *peopleNamed("Ana", "  ")).refusal)
    }

    @Test
    fun `every spelling of one person is refused as a repeat`() {
        listOf("Ana", "ana", "Ana ", " ANA", "Aná").forEach { spelling: String ->
            val split: SpendSplit = splitOf(8_000L, *peopleNamed("Ana", spelling))

            assertEquals(ValidationCode.SplitPersonRepeated, split.refusal, "«$spelling»")
        }
    }

    @Test
    fun `a share of zero is refused`() {
        val split: SpendSplit = splitOf(8_000L, SplitPerson("Ana", customShare = Money.Zero))

        assertEquals(ValidationCode.SplitShareMustBePositive, split.refusal)
    }

    @Test
    fun `less than one cent for each person is refused`() {
        assertEquals(ValidationCode.SplitShareMustBePositive, splitOf(2L, *peopleNamed("Ana", "Beto")).refusal)
    }

    @Test
    fun `shares above the original amount are refused`() {
        val split: SpendSplit =
            splitOf(8_000L, SplitPerson("Ana", customShare = Money(8_001L)), *peopleNamed("Beto"))

        assertEquals(ValidationCode.SplitAboveSpend, split.refusal)
    }

    @Test
    fun `shares that leave the reader nothing are refused`() {
        val split: SpendSplit = splitOf(8_000L, SplitPerson("Ana", customShare = Money(8_000L)))

        assertEquals(ValidationCode.SplitWithoutOwnShare, split.refusal)
    }

    @Test
    fun `the loans take the note of the spend`() {
        assertEquals("Almuerzo", splitOf(8_000L).loanNote)
    }

    @Test
    fun `the loans leave out the blank lines around the note`() {
        val spend: Transaction = lunch.copy(description = "Almuerzo\n")

        assertEquals("Almuerzo", SpendSplit(spend, categoryName = null, people = emptyList()).loanNote)
    }

    @Test
    fun `without a note the loans take the category`() {
        val split: SpendSplit = splitOf(8_000L)

        assertEquals("Comida", split.copy(spend = split.spend.copy(description = " ")).loanNote)
    }

    @Test
    fun `without a note or a category the loans still say what they are`() {
        val split: SpendSplit = splitOf(8_000L)
        val bare: SpendSplit = split.copy(spend = split.spend.copy(description = ""), categoryName = null)

        assertEquals("Gasto compartido", bare.loanNote)
    }

    private fun SpendSplit.shareCents(): List<Long> = shares.map { share: PersonShare -> share.amount.cents }
}
