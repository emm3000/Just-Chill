package com.emm.justchill.feature.transaction.split

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.domain.split.SpendSplit
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.presentation.format.moneyCentsString
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.OutlinedCta
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.sheets.AmountInputSheet
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.transaction.scrollThumb

@Composable
internal fun SplitSpendScreen(state: SplitSpendUiState, onIntent: (SplitSpendIntent) -> Unit, onBack: () -> Unit) {
    val scroll: ScrollState = rememberScrollState()
    val split: SpendSplit? = state.split

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg),
    ) {
        JcTopBar(title = "Pagué por todos", left = { BackBtn(onClick = onBack) })
        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .scrollThumb(scroll)
                .verticalScroll(scroll)
                .padding(bottom = LocalEmmSpacing.current.s4),
        ) {
            if (split != null) {
                SpendProperties(split = split, dateLabel = state.dateLabel)
                PeopleSection(state = state, onIntent = onIntent, pageHeight = scroll.viewportSize)
                SharesSection(state = state, split = split, onIntent = onIntent)
                if (state.isReady) WayBack(original = split.spend.amount)
            }
        }
        SplitConfirmBar(state = state, onConfirm = { onIntent(SplitSpendIntent.OnConfirm) })
    }

    val openShare: PersonShare? = state.openShare
    if (split != null && openShare != null) {
        AmountInputSheet(
            amountDigits = moneyCentsString(openShare.amount),
            title = "Parte de ${openShare.personName}",
            subtitle = "El gasto es de ${split.spend.amount.balanceFormatted()}",
            tone = AmountTone.Neutral,
            onAmountConfirm = { onIntent(SplitSpendIntent.OnShareChange(it)) },
            onDismiss = { onIntent(SplitSpendIntent.OnShareDismiss) },
        )
    }
}

@Composable
private fun SpendProperties(split: SpendSplit, dateLabel: String) {
    Column {
        PropertyRow(icon = Icons.Outlined.Payments, label = "Gasto") {
            PropertyValue(text = split.spend.amount.balanceFormatted())
        }
        PropertyRow(icon = Icons.AutoMirrored.Outlined.Notes, label = "Nota") {
            PropertyValue(text = split.loanNote)
        }
        PropertyRow(icon = Icons.Outlined.CalendarToday, label = "Fecha") {
            PropertyValue(text = dateLabel)
        }
    }
}

@Composable
private fun PeopleSection(state: SplitSpendUiState, onIntent: (SplitSpendIntent) -> Unit, pageHeight: Int) {
    Column {
        SectionHeader(title = "¿Quién más participó?")
        PersonNameField(
            name = state.typedName,
            error = state.nameError,
            onNameChange = { onIntent(SplitSpendIntent.OnNameChange(it)) },
            onAdd = { onIntent(SplitSpendIntent.OnPersonAdd) },
            pageHeight = pageHeight,
            modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4),
        )
        state.offeredPeople.forEach { name: String ->
            PropertyRow(
                icon = Icons.Outlined.History,
                label = "Conocido",
                action = LabeledAction(
                    label = "Agregar al reparto",
                    onClick = { onIntent(SplitSpendIntent.OnKnownPersonAdd(name)) },
                ),
            ) {
                PropertyValue(text = name)
            }
        }
    }
}

@Composable
private fun SharesSection(state: SplitSpendUiState, split: SpendSplit, onIntent: (SplitSpendIntent) -> Unit) {
    Column {
        SectionHeader(title = "La parte de cada uno")
        ShareRows(
            ownShare = split.ownShare,
            shares = split.shares,
            onShareClick = { onIntent(SplitSpendIntent.OnShareClick(it)) },
            onRemove = { onIntent(SplitSpendIntent.OnPersonRemove(it)) },
        )
        if (state.hasCustomShares) {
            OutlinedCta(
                label = "Partes iguales",
                onClick = { onIntent(SplitSpendIntent.OnEqualShares) },
                modifier = Modifier
                    .padding(horizontal = LocalEmmSpacing.current.s4)
                    .padding(top = LocalEmmSpacing.current.s2),
            )
        }
    }
}

@Composable
private fun WayBack(original: Money) {
    Text(
        text = "No se deshace solo: para volver atrás, pon ${original.balanceFormatted()} en el gasto " +
            "y borra los préstamos.",
        style = LocalEmmType.current.bodyM,
        color = LocalEmmColors.current.textSecondary,
        modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4),
    )
}
