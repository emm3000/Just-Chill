package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.presentation.loan.PersonBalanceUi
import com.emm.justchill.core.presentation.loan.PersonRemainingTone
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.Pill
import com.emm.justchill.core.ui.atoms.PillTone
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun PersonLoansScreen(
    state: PersonLoansUiState,
    onIntent: (PersonLoansIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        JcTopBar(
            title = "",
            left = { BackBtn(onClick = onBack) },
            right = {
                if (state.hasPaymentRequest) {
                    PaymentRequestBtn(
                        isEnabled = state.canSharePaymentRequest,
                        onClick = { onIntent(PersonLoansIntent.OnPaymentRequestClick) },
                    )
                }
            },
        )

        LazyColumn(contentPadding = PaddingValues(bottom = spacing.s6)) {
            item { PageHeader(title = state.personName, icon = Icons.Outlined.Person, iconHue = colors.blue) }
            if (state.isOutdated) {
                item { OutdatedLoansCallout() }
            }
            if (state.totals != null) {
                item { PersonProperties(totals = state.totals, modifier = Modifier.padding(top = spacing.s2)) }
            }
            when {
                state.isUnreadable -> item { UnreadLoansCallout(unread = "los préstamos de esta persona") }

                !state.isLoaded -> Unit

                state.loans.isEmpty() -> item {
                    EmptyMessage(
                        icon = Icons.Outlined.Payments,
                        title = "Sin préstamos con ${state.personName}",
                    )
                }

                else -> item { SectionHeader(title = "Préstamos", modifier = Modifier.padding(top = spacing.s6)) }
            }
            items(state.loans, key = { it.loanId }) { loan ->
                LoanRow(
                    loan = loan,
                    onClick = { onIntent(PersonLoansIntent.OnLoanClick(loan.loanId)) },
                )
            }
        }
    }
}

@Composable
private fun LoanRow(loan: LoanRowUi, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val leadColor: Color = if (loan.isSettled) colors.textSecondary else colors.textPrimary

    NavigableRowFrame(onClickLabel = "Ver detalle del préstamo", onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.s1)) {
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = loan.readableLentAt,
                    style = type.bodyL,
                    color = leadColor,
                    modifier = Modifier.padding(end = spacing.s3),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.s2),
                ) {
                    if (loan.isSettled) Pill(text = "Liquidado", tone = PillTone.Pos)
                    Text(text = loan.remaining, style = type.amountM, color = leadColor)
                }
            }
            Text(
                text = "Prestado ${loan.principal} · Total ${loan.totalDue} · Pagado ${loan.paidSoFar}",
                style = type.caption,
                color = colors.textSecondary,
            )
        }
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun PersonLoansScreenPreview() {
    EmmTheme {
        PersonLoansScreen(
            state = PersonLoansUiState(
                personName = "Juan",
                isLoaded = true,
                totals = PersonTotalsUi(
                    balance = PersonBalanceUi(
                        personKey = "juan",
                        personName = "Juan",
                        remaining = "+S/ 160.00",
                        isSettled = false,
                        tone = PersonRemainingTone.Positive,
                    ),
                    principal = "S/ 300.00",
                    totalDueWithInterest = "S/ 310.00",
                    paidSoFar = "S/ 150.00",
                    paymentRequest = "Me debes S/ 160.00, ¿me yapeas?",
                ),
                loans = listOf(
                    LoanRowUi(
                        loanId = "1",
                        principal = "S/ 200.00",
                        totalDue = "S/ 210.00",
                        paidSoFar = "S/ 50.00",
                        remaining = "S/ 160.00",
                        isSettled = false,
                        readableLentAt = "3 de julio",
                    ),
                    LoanRowUi(
                        loanId = "2",
                        principal = "S/ 100.00",
                        totalDue = "S/ 100.00",
                        paidSoFar = "S/ 100.00",
                        remaining = "S/ 0.00",
                        isSettled = true,
                        readableLentAt = "12 de mayo",
                    ),
                ),
            ),
            onIntent = {},
            onBack = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun PersonLoansScreenEmptyPreview() {
    EmmTheme {
        PersonLoansScreen(
            state = PersonLoansUiState(personName = "Juan", isLoaded = true),
            onIntent = {},
            onBack = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun PersonLoansScreenOverflowPreview() {
    EmmTheme {
        PersonLoansScreen(
            state = PersonLoansUiState(
                personName = "María Fernanda Rodríguez Quispe",
                isLoaded = true,
                loans = listOf(
                    LoanRowUi(
                        loanId = "1",
                        principal = "S/ 200.00",
                        totalDue = "S/ 210.00",
                        paidSoFar = "S/ 50.00",
                        remaining = "S/ 160.00",
                        isSettled = false,
                        readableLentAt = "3 de julio",
                    ),
                ),
            ),
            onIntent = {},
            onBack = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
