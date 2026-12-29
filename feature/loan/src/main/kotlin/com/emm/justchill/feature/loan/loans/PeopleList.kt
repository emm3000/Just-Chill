package com.emm.justchill.feature.loan.loans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.atoms.OutdatedRowsNotice
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.navigation.BottomBarSpace
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.loan.FailedRead

@Composable
internal fun PeopleList(
    page: LoansPageUi.People,
    onRetry: () -> Unit,
    onOpenPerson: (PersonRowUi) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val balances: PeopleBalancesUi = page.balances

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = BottomBarSpace + spacing.s6),
        modifier = modifier,
    ) {
        if (page.failedRead != null) {
            item {
                OutdatedRowsNotice(
                    text = "No pudimos volver a leer tus deudas.",
                    isRetrying = page.failedRead == FailedRead.Retrying,
                    onRetry = onRetry,
                    modifier = Modifier.padding(start = spacing.s5, end = spacing.s5, bottom = spacing.s5),
                )
            }
        }
        item { LoansTotals(lentTotal = balances.lent?.total, borrowedTotal = balances.borrowed?.total) }
        if (balances.lent != null) openPeople(title = "Te deben", people = balances.lent.people, onOpenPerson)
        if (balances.borrowed != null) openPeople(title = "Debes", people = balances.borrowed.people, onOpenPerson)
        if (balances.settled.isNotEmpty()) {
            item { SectionTitle(title = "Al día") }
            personRows(balances.settled, onOpenPerson)
        }
    }
}

private fun LazyListScope.openPeople(title: String, people: List<PersonRowUi>, onOpenPerson: (PersonRowUi) -> Unit) {
    item { SectionTitle(title = title, total = countOfPeople(people.size)) }
    personRows(people, onOpenPerson)
}

private fun LazyListScope.personRows(people: List<PersonRowUi>, onOpenPerson: (PersonRowUi) -> Unit) {
    items(people, key = { person -> "${person.direction}-${person.personKey}" }) { person ->
        PersonRow(person = person, onOpen = dropUnlessResumed { onOpenPerson(person) })
    }
}

private fun countOfPeople(count: Int): String = if (count == 1) "1 persona" else "$count personas"

@PreviewAtom
@Composable
private fun PeopleListPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            PeopleList(
                page = LoansPageUi.People(
                    balances = PeopleBalancesUi(
                        lent = OpenBalancesUi(
                            total = "S/\u00A0245.00",
                            people = listOf(
                                PersonRowUi(
                                    personKey = "ana torres",
                                    personName = "Ana Torres",
                                    direction = LoanDirection.Lent,
                                    dateLine = "Desde el 22 de noviembre",
                                    remaining = "S/\u00A0245.00",
                                ),
                            ),
                        ),
                        borrowed = null,
                        settled = emptyList(),
                    ),
                    failedRead = FailedRead.Stopped,
                ),
                onRetry = {},
                onOpenPerson = {},
            )
        }
    }
}
