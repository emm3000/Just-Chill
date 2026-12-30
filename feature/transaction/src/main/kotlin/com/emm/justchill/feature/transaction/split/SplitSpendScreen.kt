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
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.atoms.scrollThumb
import com.emm.justchill.core.ui.editor.LeaveUnsavedSheet
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.TypedAmountSheet
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.transaction.split.components.KnownPeopleChips
import com.emm.justchill.feature.transaction.split.components.PersonField
import com.emm.justchill.feature.transaction.split.components.ShareRows
import com.emm.justchill.feature.transaction.split.components.SpendBeingSplit
import com.emm.justchill.feature.transaction.split.components.SplitFoot
import com.emm.justchill.feature.transaction.split.components.rememberClickWhenStill
import kotlin.math.roundToInt

private const val PERSON_TO_ADD: String = "personToAdd"

@Composable
internal fun SplitSpendScreen(
    state: SplitSpendUiState,
    onIntent: (SplitSpendIntent) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val page: SplitSpendPage = state.page
    val isLocked: Boolean = state.splitting?.saving?.isLocked == true
    val typed: TypedPerson = state.splitting?.typed ?: TypedPerson()
    val name: TypedText = rememberTypedText(
        recordId = PERSON_TO_ADD,
        startingText = typed.name,
        onTextChange = { text -> onIntent(SplitSpendIntent.NameTyped(text, typed.rewriteCount)) },
        canChange = { _, _ -> !isLocked },
        rewriteCount = typed.rewriteCount,
    )
    val onBack: () -> Unit = { onIntent(SplitSpendIntent.BackClicked(name.text)) }

    BackHandler(enabled = isLocked || state.splitting?.losesSomething(name.text) == true, onBack = onBack)
    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = "Repartir", exit = HeaderExit.Back(onBack))
        when (page) {
            SplitSpendPage.Loading -> LoadingState(modifier = Modifier.weight(1f))

            SplitSpendPage.Unreadable -> FailedState(
                title = "No pudimos leer este gasto",
                onRetry = { onIntent(SplitSpendIntent.RetryClicked) },
                modifier = Modifier.weight(1f),
            )

            SplitSpendPage.Gone -> Unit

            is SplitSpendPage.Splitting -> SplitOnPage(page = page, name = name, onIntent = onIntent, onSave = onSave)
        }
    }
}

@Composable
private fun ColumnScope.SplitOnPage(
    page: SplitSpendPage.Splitting,
    name: TypedText,
    onIntent: (SplitSpendIntent) -> Unit,
    onSave: () -> Unit,
) {
    val focusManager: FocusManager = LocalFocusManager.current
    val clickWhenStill: (() -> Unit) -> Unit = rememberClickWhenStill(page.split to page.personWithOpenShare)
    val openShare: PersonShare? = page.openShare

    SplitScroll(page = page, name = name, onIntent = onIntent, modifier = Modifier.weight(1f))
    SplitFoot(
        page = page,
        onSave = {
            clickWhenStill {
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
    if (page.isAskingToLeave) {
        LeaveUnsavedSheet(
            whatIsLost = WHAT_LEAVING_LOSES,
            onLeave = { onIntent(SplitSpendIntent.LeaveConfirmed) },
            onStay = { onIntent(SplitSpendIntent.LeaveDismissed) },
        )
    }
}

@Composable
private fun SplitScroll(
    page: SplitSpendPage.Splitting,
    name: TypedText,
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
            name = name,
            isUnderASheet = page.openShare != null || page.isAskingToLeave,
            onAdd = { onIntent(SplitSpendIntent.TypedPersonAdded(name.text, page.typed.rewriteCount)) },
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
            onClick = { person -> onIntent(SplitSpendIntent.KnownPersonClicked(person)) },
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
        )
    }
}
