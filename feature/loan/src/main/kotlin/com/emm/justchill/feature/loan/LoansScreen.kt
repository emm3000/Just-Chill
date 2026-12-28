package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.presentation.loan.PersonBalanceUi
import com.emm.justchill.core.presentation.loan.PersonRemainingTone
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.atoms.IconTile
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.Pill
import com.emm.justchill.core.ui.atoms.PillTone
import com.emm.justchill.core.ui.atoms.color
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun LoansScreen(
    state: LoansUiState,
    onIntent: (LoansIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg),
    ) {
        JcTopBar(
            title = "",
            left = { BackBtn(onClick = onBack) },
            right = {
                IconBtn(
                    icon = Icons.Outlined.Add,
                    onClick = { onIntent(LoansIntent.OnAddLoanClick) },
                    contentDescription = "Nuevo préstamo",
                )
            },
        )

        LazyColumn(contentPadding = PaddingValues(bottom = spacing.s6)) {
            item { PageHeader(title = "Préstamos", modifier = Modifier.padding(bottom = spacing.s3)) }
            if (state.isUnreadable) {
                item { UnreadLoansCallout(unread = "tus préstamos") }
            }
            if (state.isOutdated) {
                item { OutdatedLoansCallout() }
            }
            if (state.isLoaded && state.people.isEmpty()) {
                item {
                    EmptyMessage(
                        icon = Icons.Outlined.People,
                        title = "Aún sin préstamos",
                        hint = "Lo que prestes y te devuelvan aparece aquí, por persona",
                    )
                }
            }
            items(state.people, key = { it.personKey }) { person ->
                PersonRow(
                    person = person,
                    onClick = { onIntent(LoansIntent.OnPersonClick(person.personKey, person.personName)) },
                )
            }
        }
    }
}

@Composable
private fun PersonRow(person: PersonBalanceUi, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val nameColor: Color = if (person.isSettled) colors.textSecondary else colors.textPrimary

    NavigableRowFrame(onClickLabel = "Ver los préstamos de esta persona", onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.s3),
            modifier = Modifier.clearAndSetSemantics { contentDescription = person.spokenSummary },
        ) {
            IconTile(icon = Icons.Outlined.Person)
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = person.personName,
                    style = type.titleM,
                    color = nameColor,
                    modifier = Modifier.padding(end = spacing.s3),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.s2),
                ) {
                    if (person.isSettled) Pill(text = "Liquidado", tone = PillTone.Pos)
                    Text(
                        text = person.remaining,
                        style = type.amountM,
                        color = person.tone.amountTone().color(colors),
                    )
                }
            }
        }
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun LoansScreenPreview() {
    EmmTheme {
        LoansScreen(
            state = LoansUiState(
                isLoaded = true,
                people = listOf(
                    PersonBalanceUi(
                        personKey = "juan",
                        personName = "Juan",
                        remaining = "+S/ 250.00",
                        isSettled = false,
                        tone = PersonRemainingTone.Positive,
                    ),
                    PersonBalanceUi(
                        personKey = "maria-fernanda",
                        personName = "María Fernanda Rodríguez Quispe",
                        remaining = "+S/ 999,999.99",
                        isSettled = false,
                        tone = PersonRemainingTone.Positive,
                    ),
                    PersonBalanceUi(
                        personKey = "maria",
                        personName = "María",
                        remaining = "S/ 0.00",
                        isSettled = true,
                        tone = PersonRemainingTone.Muted,
                    ),
                ),
            ),
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun LoansScreenEmptyPreview() {
    EmmTheme {
        LoansScreen(state = LoansUiState(isLoaded = true), onIntent = {}, onBack = {})
    }
}
