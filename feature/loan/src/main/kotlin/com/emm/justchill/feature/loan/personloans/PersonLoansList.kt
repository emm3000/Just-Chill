package com.emm.justchill.feature.loan.personloans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.ui.atoms.OutdatedRowsNotice
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.loan.FailedRead

@Composable
internal fun PersonLoansList(
    page: PersonLoansPageUi.Loans,
    direction: LoanDirection,
    canAskForMoney: Boolean,
    onIntent: (PersonLoansIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    LazyColumn(contentPadding = PaddingValues(bottom = spacing.s6), modifier = modifier) {
        if (page.failedRead != null) {
            item {
                OutdatedRowsNotice(
                    text = "No pudimos volver a leer estas deudas.",
                    isRetrying = page.failedRead == FailedRead.Retrying,
                    onRetry = { onIntent(PersonLoansIntent.RetryClicked) },
                    modifier = Modifier.padding(start = spacing.s5, end = spacing.s5, bottom = spacing.s5),
                )
            }
        }
        item { PersonBalanceSummary(summary = page.summary, direction = direction) }
        if (page.summary is PersonBalanceSummaryUi.Open) {
            item {
                PersonActions(
                    direction = direction,
                    canAskForMoney = canAskForMoney,
                    onAskForMoney = dropUnlessResumed { onIntent(PersonLoansIntent.PaymentRequestClicked) },
                    onNotePayment = dropUnlessResumed { onIntent(PersonLoansIntent.PaymentClicked) },
                    modifier = Modifier.padding(start = spacing.s5, top = spacing.s4, end = spacing.s5),
                )
            }
        }
        if (page.otherDirection != null) {
            item {
                OtherDirectionRow(
                    row = page.otherDirection,
                    onOpen = dropUnlessResumed { onIntent(PersonLoansIntent.OtherDirectionClicked) },
                    modifier = Modifier.padding(top = spacing.s4),
                )
            }
        }
        if (page.events.isNotEmpty()) loanEvents(page.events, onIntent)
    }
}

private fun LazyListScope.loanEvents(events: List<LoanEventUi>, onIntent: (PersonLoansIntent) -> Unit) {
    item { SectionTitle(title = "Lo que pasó") }
    items(events, key = { event -> event.key }) { event ->
        LoanEventRow(
            event = event,
            onOpen = dropUnlessResumed { onIntent(PersonLoansIntent.RecordClicked(event.record)) },
        )
    }
}

@PreviewAtom
@Composable
private fun PersonLoansListPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            PersonLoansList(
                page = PersonLoansPageUi.Loans(
                    summary = PersonBalanceSummaryUi.Open("S/\u00A080.00", "Desde el 3 de diciembre"),
                    otherDirection = OtherDirectionUi("También te debe", "Desde ayer", "S/\u00A0245.00"),
                    events = listOf(
                        LoanEventUi(
                            key = "loan-1",
                            record = LoanRecord.Debt(LoanId("1")),
                            title = "Pasajes a Ica",
                            secondLine = "3 dic",
                            amount = "S/\u00A080.00",
                            spokenAmount = "te prestó S/\u00A080.00",
                            isMoneyReceived = true,
                        ),
                    ),
                    failedRead = null,
                ),
                direction = LoanDirection.Borrowed,
                canAskForMoney = false,
                onIntent = {},
            )
        }
    }
}
