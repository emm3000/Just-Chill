package com.emm.justchill.feature.loan.addloan

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.testing.FakeLoanUndoRepository
import com.emm.justchill.core.testing.FakePersonBalanceRepository
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.PadWarnings
import com.emm.justchill.feature.loan.TakenBackLoan
import com.emm.justchill.feature.loan.leftByTheProcess
import com.emm.justchill.feature.loan.lima
import com.emm.justchill.feature.loan.loans.borrowedFromRosa
import com.emm.justchill.feature.loan.loans.lentToAna
import com.emm.justchill.feature.loan.loans.lentToLuis
import com.emm.justchill.feature.loan.today
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Instant

internal class AddLoanLedger {

    val loans: HeldLoanRepository = HeldLoanRepository()
    val people: FakePersonBalanceRepository =
        FakePersonBalanceRepository { MutableStateFlow(listOf(lentToAna, lentToLuis, borrowedFromRosa)) }

    val undo: FakeLoanUndoRepository = FakeLoanUndoRepository()
    val warnings: PadWarnings = PadWarnings()

    private val savedState: SavedStateHandle = SavedStateHandle()
    private val days: MutableStateFlow<LocalDate> = MutableStateFlow(today)
    private var now: LocalDateTime = LocalDateTime(today, LocalTime(14, 30))
    private val clock: Clock = object : Clock {
        override fun now(): Instant = this@AddLoanLedger.now.toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
    }
    private val ids: UniqueIdProvider = object : UniqueIdProvider {
        private var handedOut: Int = 0
        override val id: String get() = "loan-${++handedOut}"
    }

    fun moveTo(moment: LocalDateTime) {
        now = moment
        days.value = moment.date
    }

    fun openPad(takenBack: TakenBackLoan? = null, savedState: SavedStateHandle = this.savedState): AddLoanViewModel =
        openPadOffScreen(takenBack, savedState).apply { onIntent(AddLoanIntent.OnResumed) }

    fun openPadOffScreen(takenBack: TakenBackLoan?, savedState: SavedStateHandle): AddLoanViewModel = AddLoanViewModel(
        takenBack = takenBack,
        createLoan = CreateLoanUseCase(loans, clock, lima),
        uniqueIdProvider = ids,
        personBalanceRepository = people,
        loanUndoRepository = undo,
        todayFlow = FakeTodayFlow(days),
        clock = clock,
        zone = lima,
        savedState = savedState,
        logger = warnings,
    )

    fun openPadAfterProcessDeath(takenBack: TakenBackLoan? = null): AddLoanViewModel = openPad(
        takenBack = takenBack,
        savedState = stateLeftByTheProcess(),
    )

    fun stateLeftByTheProcess(): SavedStateHandle = savedState.leftByTheProcess()
}

internal fun AddLoanViewModel.press(keys: String) {
    keys.forEach { key: Char ->
        val pressed: KeypadKey = if (key == '.') KeypadKey.Point else KeypadKey.Digit(key.digitToInt())
        onIntent(AddLoanIntent.OnKeyPressed(pressed))
    }
}

internal fun AddLoanViewModel.tap(personName: String) {
    onIntent(AddLoanIntent.OnPersonPicked(personName))
}

internal fun AddLoanViewModel.note(text: String) {
    onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Note))
    onIntent(AddLoanIntent.OnNoteClosed(text))
}
