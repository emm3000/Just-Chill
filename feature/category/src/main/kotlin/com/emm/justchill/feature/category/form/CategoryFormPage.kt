package com.emm.justchill.feature.category.form

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalFocusManager
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlin.math.roundToInt

private const val CATEGORY_NAME: String = "categoryName"

@Composable
internal fun CategoryFormPage(
    title: String,
    form: CategoryFormUi,
    save: CategoryFormSave,
    namePlaceholder: String,
    isUnderASheet: Boolean,
    onChange: (CategoryFormChange) -> Unit,
    onBack: (name: String) -> Unit,
    modifier: Modifier = Modifier,
    isNameFocusedAtFirst: Boolean = false,
    underSave: @Composable ColumnScope.() -> Unit = { Spacer(modifier = Modifier.height(LocalEmmSpacing.current.s4)) },
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val focusManager: FocusManager = LocalFocusManager.current
    val scroll: ScrollState = rememberScrollState()
    var iconsTop: Int by remember { mutableIntStateOf(0) }
    val isSearchingIcons: Boolean = form.iconQuery != null
    val name: TypedText = rememberTypedText(
        recordId = CATEGORY_NAME,
        startingText = form.name,
        onTextChange = { typed: String -> onChange(CategoryFormChange.NameTyped(typed)) },
        canChange = { _, _ -> form.canBeTyped },
        rewriteCount = form.rewriteCount,
    )
    val saveAfterTyping: () -> Unit = {
        focusManager.clearFocus()
        save.onSave(name.text)
    }
    val leave: () -> Unit = { onBack(name.text) }

    BackHandler(enabled = form.hasChanges || form.saving.isRunning, onBack = leave)
    LaunchedEffect(form.saving.failureCount) {
        if (form.saving.failure?.isAboutTheName == true) scroll.animateScrollTo(0)
    }
    LaunchedEffect(isSearchingIcons) {
        if (isSearchingIcons) scroll.animateScrollTo(iconsTop)
    }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = title, exit = HeaderExit.Back(leave))
        Column(modifier = Modifier.weight(1f).verticalScroll(scroll)) {
            CategoryPreview(form = form, modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2))
            CategoryNameField(
                form = form,
                name = name,
                placeholder = namePlaceholder,
                onDone = saveAfterTyping,
                isFocusedAtFirst = isNameFocusedAtFirst,
                isUnderASheet = isUnderASheet,
                modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s3),
            )
            CategoryColorPicker(form = form, onChange = onChange)
            CategoryIconPicker(
                form = form,
                isUnderASheet = isUnderASheet,
                onChange = onChange,
                modifier = Modifier.onPlaced { icons: LayoutCoordinates ->
                    iconsTop = icons.positionInParent().y.roundToInt()
                },
            )
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5).padding(top = spacing.s2)) {
            val failure: String? = form.saving.failure?.wordsBesideTheButton
            FailureLine(
                message = failure,
                failureCount = form.saving.failureCount,
                modifier = Modifier.padding(bottom = if (failure == null) spacing.s0 else spacing.s2),
            )
            MainButton(label = save.label, onClick = saveAfterTyping, state = form.saveState(save.canSave))
            underSave()
        }
    }
}

private fun CategoryFormUi.saveState(canSave: Boolean): ButtonState = when {
    saving.isRunning -> ButtonState.Busy
    canSave -> ButtonState.Enabled
    else -> ButtonState.Disabled
}

@PreviewAtom
@Composable
private fun CategoryFormPagePreview() {
    EmmTheme {
        CategoryFormPage(
            title = "Comida",
            form = CategoryFormUi(start = CategoryUpdate(name = "Comida", icon = "food", color = "orange")),
            save = CategoryFormSave(label = "Guardar cambios", canSave = false, onSave = {}),
            namePlaceholder = "ej. Comida",
            isUnderASheet = false,
            onChange = {},
            onBack = {},
        )
    }
}
