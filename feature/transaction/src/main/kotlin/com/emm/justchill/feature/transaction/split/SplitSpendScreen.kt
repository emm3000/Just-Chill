package com.emm.justchill.feature.transaction.split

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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.domain.split.SpendSplit
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.presentation.format.moneyCentsString
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.Callout
import com.emm.justchill.core.ui.atoms.CalloutTone
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.OutlinedCta
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.sheets.AmountInputSheet
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun SplitSpendScreen(state: SplitSpendUiState, onIntent: (SplitSpendIntent) -> Unit, onBack: () -> Unit) {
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
                .verticalScroll(rememberScrollState())
                .padding(bottom = LocalEmmSpacing.current.s4),
        ) {
            val split: SpendSplit? = state.split
            if (split != null) {
                SpendProperties(split = split, dateLabel = state.dateLabel)
                PeopleSection(state = state, onIntent = onIntent)
                SharesSection(state = state, split = split, onIntent = onIntent)
                if (state.isReady) Aftermath(split = split)
            }
        }
        ConfirmBar(state = state, onConfirm = { onIntent(SplitSpendIntent.OnConfirm) })
    }

    val openShare: PersonShare? = state.openShare
    if (openShare != null) {
        AmountInputSheet(
            amountDigits = moneyCentsString(openShare.amount),
            title = "Parte de ${openShare.personName}",
            subtitle = "El gasto es de ${state.spendAmount.balanceFormatted()}",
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
private fun PeopleSection(state: SplitSpendUiState, onIntent: (SplitSpendIntent) -> Unit) {
    Column {
        SectionHeader(title = "¿Quién más participó?")
        PersonNameField(
            name = state.typedName,
            error = state.nameError,
            onNameChange = { onIntent(SplitSpendIntent.OnNameChange(it)) },
            onAdd = { onIntent(SplitSpendIntent.OnPersonAdd) },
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
private fun Aftermath(split: SpendSplit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val original: String = split.spend.amount.balanceFormatted()

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = Modifier.padding(horizontal = spacing.s4),
    ) {
        Callout(
            icon = Icons.Outlined.AccountBalanceWallet,
            text = AnnotatedString(
                "Tu cuenta mostrará un gasto de ${split.ownShare.balanceFormatted()}, " +
                    "aunque de ella salieron $original.",
            ),
            tone = CalloutTone.Slate,
        )
        Text(
            text = "No se deshace solo: para volver atrás, pon $original en el gasto y borra los préstamos.",
            style = LocalEmmType.current.bodyM,
            color = LocalEmmColors.current.textSecondary,
        )
    }
}

@Composable
private fun ConfirmBar(state: SplitSpendUiState, onConfirm: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val error: String? = state.error
    val hint: String? = state.pendingName?.let { name: String -> "Toca + para agregar a $name" }
    val message: String? = error ?: hint
    val messageColor: Color = if (error != null) colors.danger else colors.textSecondary

    Column {
        if (message != null) {
            Text(
                text = message,
                style = LocalEmmType.current.bodyM,
                color = messageColor,
                modifier = Modifier
                    .padding(horizontal = spacing.s4, vertical = spacing.s2)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        StickyCTA(
            label = "Repartir el gasto",
            sublabel = state.split?.takeIf { state.isReady }?.let { split: SpendSplit ->
                "De ${split.spend.amount.balanceFormatted()} a ${split.ownShare.balanceFormatted()}"
            },
            interaction = when {
                state.isSaving -> CtaInteraction.Loading
                state.canConfirm -> CtaInteraction.Enabled
                else -> CtaInteraction.Disabled
            },
            onClick = onConfirm,
        )
    }
}
