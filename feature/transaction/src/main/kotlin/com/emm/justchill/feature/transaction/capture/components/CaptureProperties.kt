package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertySwitchRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.SegmentOption
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.transaction.capture.TransactionSheet

private val TYPE_OPTIONS: List<SegmentOption<TransactionType>> = listOf(
    SegmentOption(value = TransactionType.Income, label = "Ingreso"),
    SegmentOption(value = TransactionType.Spend, label = "Gasto"),
)

private const val NOTHING_CHOSEN: String = "—"

@Composable
internal fun CaptureProperties(values: CaptureValues, actions: CaptureActions, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        PropertySwitchRow(
            icon = Icons.Outlined.SwapVert,
            label = "Tipo",
            options = TYPE_OPTIONS,
            selected = values.transactionType,
            onSelect = actions.onTypeChange,
        )
        CategoryRow(
            category = values.category,
            onClick = { actions.onSheetRequested(TransactionSheet.Category) },
        )
        if (values.hasNoAccounts) {
            CreateAccountRow(onClick = actions.onAddNewAccount)
        } else {
            PropertyRow(
                icon = Icons.Outlined.AccountBalanceWallet,
                label = "Cuenta",
                action = LabeledAction(
                    label = "Cambiar la cuenta",
                    onClick = { actions.onSheetRequested(TransactionSheet.Account) },
                ),
            ) {
                PropertyValue(text = values.accountName ?: NOTHING_CHOSEN)
            }
        }
        PropertyRow(
            icon = Icons.Outlined.CalendarToday,
            label = "Fecha",
            action = LabeledAction(
                label = "Cambiar la fecha",
                onClick = { actions.onSheetRequested(TransactionSheet.Date) },
            ),
        ) {
            PropertyValue(text = values.dateLabel)
        }
    }
}

@Composable
private fun CategoryRow(category: SelectableCategory?, onClick: () -> Unit) {
    PropertyRow(
        icon = Icons.Outlined.Sell,
        label = "Categoría",
        action = LabeledAction(label = "Cambiar la categoría", onClick = onClick),
    ) {
        if (category == null) {
            PropertyValue(text = NOTHING_CHOSEN)
        } else {
            CategoryTag(name = category.name, hue = LocalEmmColors.current.resolvedHue(category.colorId))
        }
    }
}

@Composable
private fun CreateAccountRow(onClick: () -> Unit) {
    val requester: BringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(requester) { requester.bringIntoView() }

    PropertyRow(
        icon = Icons.Outlined.AccountBalanceWallet,
        label = "Cuenta",
        action = LabeledAction(label = "Crear una cuenta", onClick = onClick),
        modifier = Modifier.bringIntoViewRequester(requester),
    ) {
        PropertyValue(text = "Crear cuenta")
    }
}
