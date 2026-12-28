package com.emm.justchill.feature.category

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.PropertySwitchRow
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SectionLevel
import com.emm.justchill.core.ui.atoms.SegmentOption
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import org.koin.compose.viewmodel.koinViewModel

private val typeOptions: List<SegmentOption<CategoryType>> = listOf(
    SegmentOption(value = CategoryType.Income, label = "Ingreso"),
    SegmentOption(value = CategoryType.Spend, label = "Gasto"),
)

@Composable
fun AddCategoryScreen(
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    isTypeFixed: Boolean = false,
    onCategorySave: (Category) -> Unit = {},
    vm: AddCategoryViewModel = koinViewModel(),
) {
    val state: AddCategoryUiState by vm.state.collectAsStateWithLifecycle()
    val keyboard: SoftwareKeyboardController? = LocalSoftwareKeyboardController.current
    val currentOnCategorySave: (Category) -> Unit by rememberUpdatedState(onCategorySave)
    val dismissAndBack: () -> Unit = {
        keyboard?.hide()
        onBack()
    }

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            is AddCategoryEffect.CategorySaved -> {
                keyboard?.hide()
                currentOnCategorySave(effect.created)
            }

            is AddCategoryEffect.ShowError -> snackbarHostState.showEmmSnackbar(
                message = effect.message,
                tone = EmmSnackbarTone.Error,
            )
        }
    }

    AddCategoryContent(
        state = state,
        isTypeFixed = isTypeFixed,
        onIntent = vm::onIntent,
        onBack = dismissAndBack,
    )
}

@Composable
internal fun AddCategoryContent(
    state: AddCategoryUiState,
    onIntent: (AddCategoryIntent) -> Unit,
    isTypeFixed: Boolean = false,
    onBack: () -> Unit = {},
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val focusManager: FocusManager = LocalFocusManager.current
    val nameFocus: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (state.name.isBlank()) nameFocus.requestFocus()
    }

    val attemptSave: () -> Unit = {
        if (state.isAllFieldValidated) {
            focusManager.clearFocus()
            onIntent(AddCategoryIntent.OnSave)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        JcTopBar(
            title = "Nueva categoría",
            left = { BackBtn(onClick = onBack) },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.s4),
            verticalArrangement = Arrangement.spacedBy(spacing.s4),
        ) {
            val selectedIcon: CategoryIcon = AppIconCatalog.findById(state.iconId)

            Spacer(Modifier.height(spacing.s1))

            CategoryIconTag(
                name = state.previewName,
                icon = selectedIcon.icon,
                hue = colors.resolvedHue(state.colorId),
            )

            Section(title = "Nombre") {
                UnderlineTextField(
                    value = state.name,
                    onValueChange = { onIntent(AddCategoryIntent.OnNameChange(it)) },
                    placeholder = "ej. Comida",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { attemptSave() }),
                    modifier = Modifier.focusRequester(nameFocus),
                )
            }

            if (!isTypeFixed) {
                PropertySwitchRow(
                    icon = Icons.Outlined.SwapVert,
                    label = "Tipo",
                    options = typeOptions,
                    selected = state.categoryType,
                    onSelect = { onIntent(AddCategoryIntent.OnCategoryTypeChange(it)) },
                    column = spacing.s0,
                )
            }

            Section(title = "Ícono") {
                IconGrid(
                    selected = selectedIcon,
                    onSelect = { onIntent(AddCategoryIntent.OnIconChange(it.id)) },
                )
            }

            Section(title = "Color") {
                ColorGrid(
                    selected = state.colorId,
                    onSelect = { onIntent(AddCategoryIntent.OnColorChange(it)) },
                )
            }

            Spacer(Modifier.height(spacing.s2))
        }

        StickyCTA(
            label = state.saveLabel,
            interaction = if (state.isAllFieldValidated) CtaInteraction.Enabled else CtaInteraction.Disabled,
            onClick = attemptSave,
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column {
        SectionHeader(title = title, level = SectionLevel.Group, column = spacing.s0)
        content()
    }
}

@Preview
@Composable
private fun AddCategoryScreenPreview() {
    EmmTheme {
        AddCategoryContent(
            state = AddCategoryUiState(
                name = "Regalos",
                categoryType = CategoryType.Spend,
                isAllFieldValidated = true,
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun AddCategoryScreenEmptyPreview() {
    EmmTheme {
        AddCategoryContent(
            state = AddCategoryUiState(),
            onIntent = {},
        )
    }
}
