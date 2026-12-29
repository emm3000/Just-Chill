package com.emm.justchill.feature.loan.addpayment

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.RegisterPersonPaymentUseCase
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.KeypadKey.Digit
import com.emm.justchill.core.presentation.amount.KeypadKey.Point
import com.emm.justchill.core.testing.FakeLoanPaymentUndoRepository
import com.emm.justchill.core.testing.FakePersonPaymentRepository
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.feature.loan.AddPaymentRoute
import com.emm.justchill.feature.loan.leftByTheProcess
import com.emm.justchill.feature.loan.lima
import com.emm.justchill.feature.loan.personloans.airportTaxi
import com.emm.justchill.feature.loan.personloans.birthdayLunch
import com.emm.justchill.feature.loan.personloans.concertTickets
import com.emm.justchill.feature.loan.today
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Instant

internal class AddPaymentLedger {

    val payments: FakePersonPaymentRepository = FakePersonPaymentRepository(
        listOf(birthdayLunch.balance, concertTickets.balance, airportTaxi.balance),
    )
    val held: HeldPersonPaymentRepository = HeldPersonPaymentRepository(payments)
    val undo: FakeLoanPaymentUndoRepository = FakeLoanPaymentUndoRepository()

    private val savedState: SavedStateHandle = SavedStateHandle()
    private val days: MutableStateFlow<LocalDate> = MutableStateFlow(today)
    private var now: LocalDateTime = LocalDateTime(today, LocalTime(14, 30))
    private val clock: Clock = object : Clock {
        override fun now(): Instant = this@AddPaymentLedger.now.toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
    }
    private val ids: UniqueIdProvider = object : UniqueIdProvider {
        private var handedOut: Int = 0
        override val id: String get() = "payment-${++handedOut}"
    }

    fun moveTo(moment: LocalDateTime) {
        now = moment
        days.value = moment.date
    }

    fun openPad(route: AddPaymentRoute = anaPays, savedState: SavedStateHandle = this.savedState): AddPaymentViewModel =
        openPadOffScreen(route, savedState).apply { onIntent(AddPaymentIntent.OnResumed) }

    fun openPadOffScreen(route: AddPaymentRoute, savedState: SavedStateHandle): AddPaymentViewModel =
        AddPaymentViewModel(
            route = route,
            registerPayment = RegisterPersonPaymentUseCase(held, ids, clock, lima),
            uniqueIdProvider = ids,
            personPaymentRepository = held,
            loanPaymentRepository = PaymentsSavedByThePad(payments),
            loanPaymentUndoRepository = undo,
            todayFlow = FakeTodayFlow(days),
            clock = clock,
            zone = lima,
            savedState = savedState,
        )

    fun openPadAfterProcessDeath(route: AddPaymentRoute = anaPays): AddPaymentViewModel = openPad(
        route = route,
        savedState = stateLeftByTheProcess(),
    )

    fun stateLeftByTheProcess(): SavedStateHandle = savedState.leftByTheProcess()
}

internal val anaPays: AddPaymentRoute = AddPaymentRoute("ana torres", "Ana Torres", LoanDirection.Lent)

internal val anaIsPaid: AddPaymentRoute = anaPays.copy(direction = LoanDirection.Borrowed)

internal fun AddPaymentViewModel.press(keys: String) {
    keys.forEach { key: Char ->
        val pressed: KeypadKey = if (key == '.') KeypadKey.Point else KeypadKey.Digit(key.digitToInt())
        onIntent(AddPaymentIntent.OnKeyPressed(pressed))
    }
}

internal fun AddPaymentViewModel.save() {
    onIntent(AddPaymentIntent.OnSaveClicked)
}

internal fun AddPaymentViewModel.note(text: String) {
    onIntent(AddPaymentIntent.OnSheetRequested(AddPaymentSheet.Note))
    onIntent(AddPaymentIntent.OnNoteClosed(text))
}
