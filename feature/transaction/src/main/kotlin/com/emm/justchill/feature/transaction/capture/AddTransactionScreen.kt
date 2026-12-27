package com.emm.justchill.feature.transaction.capture

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.category.selectableColorIds
import com.emm.justchill.core.presentation.transaction.Catalog
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.preview.PreviewWindowEdges
import com.emm.justchill.core.ui.sheets.AccountPickerSheet
import com.emm.justchill.core.ui.sheets.CategoryPickerSheet
import com.emm.justchill.core.ui.sheets.DatePickerSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.capture.components.CaptureActions
import com.emm.justchill.feature.transaction.capture.components.CaptureFields
import com.emm.justchill.feature.transaction.capture.components.CapturePage
import com.emm.justchill.feature.transaction.capture.components.CaptureSaveButton
import com.emm.justchill.feature.transaction.capture.components.MonthSpendLine
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

private fun ctaInteraction(state: AddTransactionUiState): CtaInteraction = when {
    state.isSaving -> CtaInteraction.Loading
    state.isSaveEnabled -> CtaInteraction.Enabled
    else -> CtaInteraction.Disabled
}

private fun ctaLabel(state: AddTransactionUiState): String = when {
    state.hasNoAccounts -> "Crea una cuenta primero"
    state.transactionType == TransactionType.Spend -> "Anotar gasto"
    else -> "Anotar ingreso"
}

@Composable
fun AddTransactionScreen(
    vm: AddTransactionViewModel,
    onClose: () -> Unit,
    onSaveSuccess: (YearMonth) -> Unit,
    snackbarHostState: SnackbarHostState,
    onOpenTransactions: () -> Unit,
    onAddNewCategory: (CategoryType) -> Unit = {},
    onAddNewAccount: () -> Unit = {},
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val currentOnSaveSuccess: (YearMonth) -> Unit by rememberUpdatedState(onSaveSuccess)

    LaunchedEffect(vm) {
        vm.effect.collect { effect ->
            when (effect) {
                is AddTransactionEffect.TransactionSaved -> currentOnSaveSuccess(effect.month)

                is AddTransactionEffect.ShowError -> launch {
                    snackbarHostState.showEmmSnackbar(message = effect.message, tone = EmmSnackbarTone.Error)
                }
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onIntent(AddTransactionIntent.OnResumed) }

    AddTransactionScreenContent(
        state = state,
        onIntent = vm::onIntent,
        onSave = { vm.onIntent(AddTransactionIntent.OnSave) },
        onClose = onClose,
        onOpenTransactions = onOpenTransactions,
        onAddNewCategory = onAddNewCategory,
        onAddNewAccount = onAddNewAccount,
    )
}

@Composable
fun AddTransactionScreenContent(
    state: AddTransactionUiState,
    onIntent: (AddTransactionIntent) -> Unit,
    onClose: () -> Unit,
    onOpenTransactions: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    onAddNewCategory: (CategoryType) -> Unit = {},
    onAddNewAccount: () -> Unit = {},
) {
    CapturePage(
        fields = CaptureFields(
            amount = state.amount,
            note = state.description,
            isNoteFocused = state.isNoteFocused,
            transactionType = state.transactionType,
            category = state.categorySelected,
            accountName = state.accountSelected?.name,
            hasNoAccounts = state.hasNoAccounts,
            dateLabel = state.dateLabel,
        ),
        actions = CaptureActions(
            onAmountChange = { onIntent(AddTransactionIntent.OnAmountChange(it)) },
            onNoteChange = { onIntent(AddTransactionIntent.OnDescriptionChange(it)) },
            onNoteFocusChange = { onIntent(AddTransactionIntent.OnNoteFocusChange(it)) },
            onTypeChange = { onIntent(AddTransactionIntent.OnTransactionTypeChange(it)) },
            onSheetRequested = { onIntent(AddTransactionIntent.OnSheetRequested(it)) },
            onAddNewAccount = onAddNewAccount,
            onSave = onSave,
        ),
        saveButton = CaptureSaveButton(label = ctaLabel(state), interaction = ctaInteraction(state)),
        modifier = modifier,
    ) {
        PadHeader(
            monthSpendLabel = state.monthSpendLabel,
            monthSpendAmount = state.monthSpendAmount,
            onClose = onClose,
            onOpenTransactions = onOpenTransactions,
        )
    }

    OpenSheet(
        state = state,
        onIntent = onIntent,
        onAddNewCategory = onAddNewCategory,
        onAddNewAccount = onAddNewAccount,
    )
}

@Composable
private fun PadHeader(
    monthSpendLabel: String,
    monthSpendAmount: String,
    onClose: () -> Unit,
    onOpenTransactions: () -> Unit,
) {
    Row(
        modifier = Modifier.padding(start = LocalEmmSpacing.current.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBtn(icon = Icons.Outlined.Close, onClick = onClose, contentDescription = "Cerrar")
        MonthSpendLine(
            label = monthSpendLabel,
            amount = monthSpendAmount,
            onClick = onOpenTransactions,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun OpenSheet(
    state: AddTransactionUiState,
    onIntent: (AddTransactionIntent) -> Unit,
    onAddNewCategory: (CategoryType) -> Unit,
    onAddNewAccount: () -> Unit,
) {
    when (state.openSheet) {
        TransactionSheet.Account -> AccountPickerSheet(
            accounts = state.accounts,
            selectedAccountId = state.accountSelected?.accountId?.value,
            onSelect = { onIntent(AddTransactionIntent.OnAccountSelected(it)) },
            onDismiss = { onIntent(AddTransactionIntent.OnSheetDismissed) },
            onAddNew = { onAddNewAccount() },
        )

        TransactionSheet.Category -> CategoryPickerSheet(
            frequent = state.frequentCategories,
            other = state.otherCategories,
            search = state::categoriesMatching,
            selectedCategoryId = state.categorySelected?.categoryId?.value,
            onSelect = { onIntent(AddTransactionIntent.OnCategorySelected(it)) },
            onAddNew = { onAddNewCategory(state.transactionType.categoryType) },
            onDismiss = { onIntent(AddTransactionIntent.OnSheetDismissed) },
        )

        TransactionSheet.Date -> DatePickerSheet(
            currentDate = state.pickerDate,
            today = state.today,
            shortcuts = state.dateShortcuts,
            onConfirm = { date -> onIntent(AddTransactionIntent.OnDateSelected(date)) },
            onDismiss = { onIntent(AddTransactionIntent.OnSheetDismissed) },
        )

        null -> Unit
    }
}

@Preview
@Composable
private fun AddTransactionPreview() {
    EmmTheme {
        val categories = remember {
            buildList {
                repeat(5) {
                    add(
                        SelectableCategory(
                            categoryId = CategoryId("$it"),
                            name = "Categoría $it",
                            iconId = AppIconCatalog.catalog[it].id,
                            colorId = selectableColorIds[it],
                            categoryType = CategoryType.Income,
                        ),
                    )
                }
            }
        }
        AddTransactionScreenContent(
            state = AddTransactionUiState(
                today = LocalDate(2026, Month.AUGUST, 10),
                catalog = Catalog.Loaded(
                    accounts = emptyList(),
                    categories = categories.groupBy(SelectableCategory::categoryType),
                ),
                amount = "8540",
                transactionType = TransactionType.Spend,
            ),
            onIntent = {},
            onClose = {},
            onOpenTransactions = {},
            onSave = {},
        )
    }
}

@PreviewRedmi15C
@PreviewWindowEdges
@Composable
private fun AddTransactionPopulatedPreview() {
    EmmTheme {
        AddTransactionScreenContent(
            state = populatedCaptureState(),
            onIntent = {},
            onClose = {},
            onOpenTransactions = {},
            onSave = {},
        )
    }
}
