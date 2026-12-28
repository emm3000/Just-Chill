package com.emm.justchill.core.backup

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.seed.shippedLedgerSeeds
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.preview.LedgerFigures
import com.emm.justchill.core.domain.shared.backup.preview.LeftAlone
import com.emm.justchill.core.domain.shared.backup.preview.OnlyOnPhone
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.inMemorySqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZoneContext
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class RestorePreviewOfAFileTest {

    private var now: Instant = Instant.parse("2026-12-20T15:00:00Z")
    private val movingClock: Clock = object : Clock {
        override fun now(): Instant = now
    }
    private val driver: SqlDriver = inMemorySqliteDriver()
    private val store = SqlDelightSnapshotStore(
        LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined),
        movingClock,
    )
    private val backups = FileCopies(store)
    private val previewRestore = PreviewRestoreUseCase(
        liveLedger = store,
        seeds = shippedLedgerSeeds(),
        timeZone = TimeZoneContext.System.get("America/Lima"),
        comparing = Dispatchers.Unconfined,
    )

    @Before
    fun fillThePhone() {
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        runBlocking {
            store.replaceAllWith(PHONE.copy(transactions = PHONE.transactions + movement("deleted-on-phone")))
            store.replaceAllWith(PHONE)
        }
        now = Instant.parse("2026-12-28T15:00:00Z")
    }

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `a version 1 file is told before it is restored`() = runTest {
        assertEquals(
            previewOfAFileOlderThanDebts(LocalDateTime(2025, Month.MAY, 23, 6, 33, 20), movements = 3),
            preview(V1_FILE),
        )
    }

    @Test
    fun `a version 2 file is told before it is restored`() = runTest {
        assertEquals(
            previewOfAFileOlderThanDebts(LocalDateTime(2025, Month.MAY, 23, 6, 33, 20), movements = 3),
            preview(V2_FILE),
        )
    }

    @Test
    fun `a version 3 file is told before it is restored`() = runTest {
        assertEquals(
            previewOfAFileOlderThanDebts(LocalDateTime(2026, Month.JULY, 25, 12, 20), movements = 1),
            preview(V3_FILE),
        )
    }

    @Test
    fun `a version 4 file is told before it is restored`() = runTest {
        val expected: RestorePreview = previewOfAGoldenFile(
            debtsInCopy = 1,
            onlyOnPhone = ONLY_ON_PHONE.copy(debts = 1, payments = 1, paymentsOfDebtsThatStay = 1),
            leftAlone = LeftAlone(lentDebts = 0, borrowedDebts = 1, monthsThatSetLimit = 2),
        )

        assertEquals(expected, preview(goldenFile("snapshot-v4-trunk.json")))
    }

    @Test
    fun `a version 5 file is told before it is restored`() = runTest {
        val expected: RestorePreview = previewOfAGoldenFile(
            debtsInCopy = 1,
            onlyOnPhone = ONLY_ON_PHONE.copy(
                debts = 1,
                payments = 1,
                paymentsOfDebtsThatStay = 1,
                monthsThatSetLimit = 1,
                limitInForce = LIMIT,
            ),
            leftAlone = LeftAlone(lentDebts = 0, borrowedDebts = 1, monthsThatSetLimit = 0),
        )

        assertEquals(expected, preview(goldenFile("snapshot-v5.json")))
    }

    @Test
    fun `a version 6 file is told before it is restored`() = runTest {
        val expected: RestorePreview = previewOfAGoldenFile(
            debtsInCopy = 2,
            onlyOnPhone = ONLY_ON_PHONE.copy(
                debts = 2,
                payments = 2,
                paymentsOfDebtsThatStay = 1,
                monthsThatSetLimit = 1,
                limitInForce = LIMIT,
            ),
            leftAlone = LeftAlone(lentDebts = 0, borrowedDebts = 0, monthsThatSetLimit = 0),
        )

        assertEquals(expected, preview(goldenFile("snapshot-v6.json")))
    }

    @Test
    fun `restoring a version 1 file loses what its preview said`() = runTest {
        assertRestoreLosesWhatWasTold(V1_FILE)
    }

    @Test
    fun `restoring a version 2 file loses what its preview said`() = runTest {
        assertRestoreLosesWhatWasTold(V2_FILE)
    }

    @Test
    fun `restoring a version 3 file loses what its preview said`() = runTest {
        assertRestoreLosesWhatWasTold(V3_FILE)
    }

    @Test
    fun `restoring a version 4 file loses what its preview said`() = runTest {
        assertRestoreLosesWhatWasTold(goldenFile("snapshot-v4-trunk.json"))
    }

    @Test
    fun `restoring a version 5 file loses what its preview said`() = runTest {
        assertRestoreLosesWhatWasTold(goldenFile("snapshot-v5.json"))
    }

    @Test
    fun `restoring a version 6 file loses what its preview said`() = runTest {
        assertRestoreLosesWhatWasTold(goldenFile("snapshot-v6.json"))
    }

    @Test
    fun `a preview leaves every column of every row as it was`() = runTest {
        val before: Map<String, List<List<String?>>> = driver.everyLedgerRow()

        preview(goldenFile("snapshot-v6.json"))

        assertEquals(before, driver.everyLedgerRow())
    }

    private suspend fun preview(file: String): RestorePreview =
        previewRestore(DefaultSnapshotReader().read(file)).preview

    private suspend fun assertRestoreLosesWhatWasTold(file: String) {
        val told: OnlyOnPhone = preview(file).onlyOnPhone
        val before: LocalSnapshot = store.export()

        backups.restore(file)

        val lost: OnlyOnPhone = rowsLostBetween(before, store.export())
        assertEquals(lost, told)
    }

    private fun rowsLostBetween(before: LocalSnapshot, after: LocalSnapshot): OnlyOnPhone = OnlyOnPhone(
        movements = (before.transactions.map { it.transactionId } - after.transactions.map { it.transactionId }).size,
        debts = (before.loans.map { it.id } - after.loans.map { it.id }).size,
        payments = (before.loanPayments.map { it.id } - after.loanPayments.map { it.id }).size,
        paymentsOfDebtsThatStay = before.loanPayments.count { payment ->
            after.loanPayments.none { it.id == payment.id } && after.loans.any { it.id == payment.loanId }
        },
        accountsMadeByHand = before.accounts.filter { kept -> after.accounts.none { it.accountId == kept.accountId } },
        categoriesMadeByHand = before.categories
            .filter { kept -> after.categories.none { it.categoryId == kept.categoryId } },
        monthsThatSetLimit = (limitedMonthsOf(before) - limitedMonthsOf(after)).size,
        limitInForce = lastLimitOf(before).takeIf { it != lastLimitOf(after) },
    )

    private fun limitedMonthsOf(ledger: LocalSnapshot): Set<YearMonth> =
        checkNotNull(ledger.monthlyLimits).filter { it.amount != null }.map { it.month }.toSet()

    private fun lastLimitOf(ledger: LocalSnapshot): Money? =
        checkNotNull(ledger.monthlyLimits).sortedBy { it.month }.lastOrNull()?.amount

    private fun previewOfAFileOlderThanDebts(takenAt: LocalDateTime, movements: Int): RestorePreview = RestorePreview(
        copyTakenAt = takenAt,
        phone = LedgerFigures(movements = 2, debts = 3),
        copy = LedgerFigures(movements = movements, debts = 0),
        onlyOnPhone = ONLY_ON_PHONE,
        leftAlone = LeftAlone(lentDebts = 2, borrowedDebts = 1, monthsThatSetLimit = 2),
        isPhoneUntouched = false,
    )

    private fun previewOfAGoldenFile(debtsInCopy: Int, onlyOnPhone: OnlyOnPhone, leftAlone: LeftAlone): RestorePreview =
        RestorePreview(
            copyTakenAt = LocalDateTime(2025, Month.AUGUST, 12, 7, 0),
            phone = LedgerFigures(movements = 2, debts = 3),
            copy = LedgerFigures(movements = 1, debts = debtsInCopy),
            onlyOnPhone = onlyOnPhone,
            leftAlone = leftAlone,
            isPhoneUntouched = false,
        )

    private fun goldenFile(name: String): String = checkNotNull(javaClass.getResource("/backup/$name")).readText()

    private companion object {
        const val V1_FILE: String = BackupV1CompatibilityTest.V1_BACKUP
        const val V2_FILE: String = BackupV2CompatibilityTest.V2_BACKUP
        const val V3_FILE: String = BackupV3CompatibilityTest.V3_BACKUP

        val LIMIT: Money = Money(100_000L)
        val NOON: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0)
        val WALLET: Account = Account(AccountId("wallet"), "Billetera")
        val PETS: Category = Category(CategoryId("pets"), "Mascotas", "pets", "teal", CategoryType.Spend)

        val ONLY_ON_PHONE: OnlyOnPhone = OnlyOnPhone(
            movements = 1,
            debts = 0,
            payments = 0,
            paymentsOfDebtsThatStay = 0,
            accountsMadeByHand = listOf(WALLET),
            categoriesMadeByHand = listOf(PETS),
            monthsThatSetLimit = 0,
            limitInForce = null,
        )

        val PHONE: LocalSnapshot = LocalSnapshot(
            accounts = listOf(WALLET),
            categories = listOf(PETS),
            transactions = listOf(movement("tx-1"), movement("only-on-phone")),
            recurringMovements = emptyList(),
            loanDirections = LoanDirection.entries.toSet(),
            loans = listOf(
                debt("loan-1", LoanDirection.Lent),
                debt("lent-on-phone", LoanDirection.Lent),
                debt("borrowed-on-phone", LoanDirection.Borrowed),
            ),
            loanPayments = listOf(payment("paid-to-me", "loan-1"), payment("paid-by-me", "borrowed-on-phone")),
            monthlyLimits = listOf(limitFrom(Month.MAY), limitFrom(Month.JULY)),
        )

        fun movement(id: String): Transaction = Transaction(
            transactionId = TransactionId(id),
            type = TransactionType.Spend,
            amount = Money(1_800L),
            description = "",
            occurredAt = NOON,
            accountId = WALLET.accountId,
            categoryId = null,
        )

        fun debt(id: String, direction: LoanDirection): Loan =
            Loan(LoanId(id), "Ana", "ana", Money(10_000L), 0, Money(10_000L), "", NOON, direction)

        fun payment(id: String, debtId: String): LoanPayment =
            LoanPayment(LoanPaymentId(id), LoanId(debtId), Money(4_000L), PaymentMethod.Cash, NOON, "")

        fun limitFrom(month: Month): MonthlyLimit = MonthlyLimit(YearMonth(2026, month), LIMIT)
    }
}
