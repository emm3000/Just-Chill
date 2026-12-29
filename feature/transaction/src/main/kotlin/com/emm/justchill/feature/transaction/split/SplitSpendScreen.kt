package com.emm.justchill.feature.transaction.split

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalFocusManager
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.TypedAmountSheet
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.transaction.scrollThumb
import com.emm.justchill.feature.transaction.split.components.KnownPeopleChips
import com.emm.justchill.feature.transaction.split.components.PersonField
import com.emm.justchill.feature.transaction.split.components.ShareRows
import com.emm.justchill.feature.transaction.split.components.SpendBeingSplit
import com.emm.justchill.feature.transaction.split.components.SplitFoot
import com.emm.justchill.feature.transaction.split.components.rememberPressOnceStill
import kotlin.math.roundToInt

@Composable
internal fun SplitSpendScreen(
    state: SplitSpendUiState,
    onIntent: (SplitSpendIntent) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val page: SplitSpendPage = state.page
    val isLocked: Boolean = state.splitting?.saving?.isLocked == true

    BackHandler(enabled = isLocked) {}
    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = "Repartir", exit = HeaderExit.Back { if (!isLocked) onBack() })
        when (page) {
            SplitSpendPage.Loading -> LoadingState(modifier = Modifier.weight(1f))

            is SplitSpendPage.Unreadable -> FailedState(
                title = "No pudimos leer este gasto",
                isRetrying = page.isRetrying,
                onRetry = { onIntent(SplitSpendIntent.RetryClicked) },
                modifier = Modifier.weight(1f),
            )

            SplitSpendPage.Gone -> Unit

            is SplitSpendPage.Splitting -> SplitOnPage(page = page, onIntent = onIntent, onSave = onSave)
        }
    }
}

@Composable
private fun ColumnScope.SplitOnPage(
    page: SplitSpendPage.Splitting,
    onIntent: (SplitSpendIntent) -> Unit,
    onSave: () -> Unit,
) {
    val focusManager: FocusManager = LocalFocusManager.current
    val pressOnceStill: (() -> Unit) -> Unit = rememberPressOnceStill(page.split to page.personWithOpenShare)
    val openShare: PersonShare? = page.openShare

    SplitScroll(page = page, onIntent = onIntent, modifier = Modifier.weight(1f))
    SplitFoot(
        page = page,
        onSave = {
            pressOnceStill {
                focusManager.clearFocus()
                onSave()
            }
        },
    )
    if (openShare != null) {
        TypedAmountSheet(
            title = "¿Cuánto le toca a ${openShare.personName}?",
            text = "El gasto fue de ${page.spend.amount.balanceFormatted()}.",
            amount = openShare.amount,
            onDone = { amount -> onIntent(SplitSpendIntent.ShareTyped(amount)) },
        )
    }
}

@Composable
private fun SplitScroll(
    page: SplitSpendPage.Splitting,
    onIntent: (SplitSpendIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val inTheColumn: Modifier = Modifier.padding(horizontal = spacing.s5)
    val scroll: ScrollState = rememberScrollState()
    var fieldTop: Int by remember { mutableIntStateOf(0) }
    var fieldBottom: Int by remember { mutableIntStateOf(0) }
    var isTyping: Boolean by remember { mutableStateOf(false) }

    LaunchedEffect(isTyping, scroll.viewportSize, page.typed.isPending, page.typed.refusal != null) {
        if (isTyping) scroll.animateScrollTo(maxOf(fieldTop, fieldBottom - scroll.viewportSize))
    }

    Column(modifier = modifier.fillMaxWidth().scrollThumb(scroll).verticalScroll(scroll)) {
        SpendBeingSplit(page = page, modifier = inTheColumn)
        PersonField(
            typed = page.typed,
            isLocked = page.saving.isLocked,
            isUnderASheet = page.openShare != null,
            onNameChange = { name -> onIntent(SplitSpendIntent.NameTyped(name, page.typed.rewriteCount)) },
            onAdd = { name -> onIntent(SplitSpendIntent.TypedPersonAdded(name, page.typed.rewriteCount)) },
            modifier = inTheColumn
                .padding(top = spacing.s3)
                .onPlaced { field: LayoutCoordinates ->
                    fieldTop = field.positionInParent().y.roundToInt()
                    fieldBottom = fieldTop + field.size.height
                }
                .onFocusChanged { focus: FocusState -> isTyping = focus.isFocused },
        )
        KnownPeopleChips(
            page = page,
            onClick = { name -> onIntent(SplitSpendIntent.KnownPersonClicked(name)) },
            modifier = inTheColumn.padding(top = spacing.s2),
        )
        ShareRows(page = page, onIntent = onIntent, modifier = Modifier.padding(top = spacing.s2))
        if (page.hasChangedShares) {
            EmmChip(
                label = "Partes iguales",
                onClick = { onIntent(SplitSpendIntent.EqualSharesClicked) },
                modifier = inTheColumn.padding(top = spacing.s2),
            )
        }
        if (page.hasAnswer) {
            Text(
                text = page.wayBack(),
                style = LocalEmmType.current.bodyM,
                color = LocalEmmColors.current.textSecondary,
                modifier = inTheColumn.padding(vertical = spacing.s4),
            )
        }
    }
}

@PreviewAtom
@Composable
private fun SplitSpendScreenPreview() {
    EmmTheme {
        SplitSpendScreen(
            state = SplitSpendUiState(populatedSplitPage()),
            onIntent = {},
            onSave = {},
            onBack = {},
        )
    }
}
