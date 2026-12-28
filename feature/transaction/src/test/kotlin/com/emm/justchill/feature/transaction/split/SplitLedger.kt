package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.split.SplitSpendUseCase
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.testing.FakePersonBalanceRepository
import com.emm.justchill.feature.transaction.capture.PadAccounts
import com.emm.justchill.feature.transaction.capture.PadIds
import com.emm.justchill.feature.transaction.capture.food
import com.emm.justchill.feature.transaction.capture.yape
import com.emm.justchill.feature.transaction.edit.EditedMovements
import com.emm.justchill.feature.transaction.edit.OfferedCategories
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Instant

internal val dinner: Transaction = Transaction(
    transactionId = TransactionId("dinner"),
    type = TransactionType.Spend,
    amount = Money(4_500L),
    description = "Pollería",
    occurredAt = LocalDateTime(2026, Month.DECEMBER, 26, 20, 45),
    accountId = yape.accountId,
    categoryId = food.categoryId,
)

internal fun lentTo(name: String, direction: LoanDirection = LoanDirection.Lent): DirectedPersonBalance =
    DirectedPersonBalance(personKey(name), name, direction, PersonBalanceStatus.Settled(lastPaidOn = null))

private fun unreadablePeople(): Flow<List<DirectedPersonBalance>> =
    flow { throw DomainException.DatabaseError(IllegalStateException("people")) }

internal class SplitLedger(spend: Transaction = dinner) {

    val movements: EditedMovements = EditedMovements(spend)
    val writes: FakeSpendSplitRepository = FakeSpendSplitRepository(movements)
    val people: MutableStateFlow<List<DirectedPersonBalance>> =
        MutableStateFlow(listOf("Ana Torres", "Luis", "Juan", "Rosa").map { name: String -> lentTo(name) })

    var arePeopleReadable: Boolean = true

    var spend: Transaction?
        get() = movements.stored.value.singleOrNull()
        set(value) {
            movements.stored.value = listOfNotNull(value)
        }

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val nineInTheMorning: Clock = object : Clock {
        override fun now(): Instant =
            LocalDateTime(2026, Month.DECEMBER, 27, 9, 0).toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
    }

    fun openPage(): SplitSpendViewModel = SplitSpendViewModel(
        transactionId = dinner.transactionId.value,
        transactionRepository = movements,
        accountRepository = PadAccounts(MutableStateFlow(listOf(yape))),
        categoryRepository = OfferedCategories(MutableStateFlow(listOf(food))),
        personBalanceRepository = FakePersonBalanceRepository { if (arePeopleReadable) people else unreadablePeople() },
        splitSpend = SplitSpendUseCase(writes, PadIds("loan"), nineInTheMorning, lima),
    )
}
