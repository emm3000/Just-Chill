package com.emm.justchill.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SectionLevel
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AddAccountScreen(
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    vm: AddAccountViewModel = koinViewModel(),
) {
    val state: AddAccountUiState by vm.state.collectAsStateWithLifecycle()
    val currentOnBack: () -> Unit by rememberUpdatedState(onBack)

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            AddAccountEffect.AccountSaved -> currentOnBack()

            is AddAccountEffect.ShowError -> snackbarHostState.showEmmSnackbar(
                message = effect.message,
                tone = EmmSnackbarTone.Error,
            )
        }
    }

    AddAccountContent(
        state = state,
        onIntent = vm::onIntent,
        onBack = onBack,
    )
}

@Composable
internal fun AddAccountContent(
    state: AddAccountUiState,
    onIntent: (AddAccountIntent) -> Unit,
    onBack: () -> Unit = {},
) {
    var isPickingType: Boolean by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg),
    ) {
        JcTopBar(
            title = "Nueva cuenta",
            left = { BackBtn(onClick = onBack) },
        )

        AccountProperties(
            state = state,
            onIntent = onIntent,
            onPickType = { isPickingType = true },
            modifier = Modifier.weight(1f),
        )

        StickyCTA(
            label = "Crear cuenta",
            interaction = if (state.isEnabled) CtaInteraction.Enabled else CtaInteraction.Disabled,
            onClick = { onIntent(AddAccountIntent.OnSave) },
        )
    }

    if (isPickingType) {
        AccountTypeSheet(
            selected = state.selectedType,
            onSelect = { type: AccountType -> onIntent(AddAccountIntent.OnTypeChange(type)) },
            onDismiss = { isPickingType = false },
        )
    }
}

@Composable
private fun AccountProperties(
    state: AddAccountUiState,
    onIntent: (AddAccountIntent) -> Unit,
    onPickType: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        SectionHeader(title = "Atajos peruanos", level = SectionLevel.Group)
        AccountShortcuts(
            selectedName = state.name,
            onSelect = { shortcut: AccountShortcut ->
                onIntent(AddAccountIntent.OnNameChange(shortcut.name))
                onIntent(AddAccountIntent.OnTypeChange(shortcut.type))
            },
        )
        PropertyRow(
            icon = Icons.Outlined.Edit,
            label = "Nombre",
            modifier = Modifier.padding(top = spacing.s4),
        ) {
            UnderlineTextField(
                value = state.name,
                onValueChange = { onIntent(AddAccountIntent.OnNameChange(it)) },
                modifier = Modifier.fillValueColumn(narrowest = spacing.s16),
                placeholder = "ejm. Yape",
                error = state.nameError,
            )
        }
        PropertyRow(
            icon = state.selectedType.toIcon(),
            label = "Tipo",
            action = LabeledAction(label = "Cambiar tipo", onClick = onPickType),
        ) {
            PropertyValue(text = state.selectedType.toLabel())
        }
    }
}

private fun Modifier.fillValueColumn(narrowest: Dp): Modifier = fillMaxWidth().width(narrowest)

@Preview
@Composable
private fun AddAccountScreenPreview() {
    EmmTheme {
        AddAccountContent(
            state = AddAccountUiState(
                name = "Yape",
                selectedType = AccountType.Wallet,
                isEnabled = true,
            ),
            onIntent = {},
        )
    }
}
