package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import com.emm.justchill.core.presentation.format.MAX_AMOUNT_DIGITS
import com.emm.justchill.core.ui.Numpad
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun CapturePage(
    fields: CaptureFields,
    actions: CaptureActions,
    saveButton: CaptureSaveButton,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
) {
    val isKeyboardOpen: Boolean = isKeyboardOpen()
    val isTypingNote: Boolean = fields.isNoteFocused && isKeyboardOpen
    LeaveNoteWhenKeyboardCloses(isKeyboardOpen)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg),
    ) {
        header()
        AmountGivesWayLayout(
            shortestAmount = shortestAmountHeight(),
            amount = {
                CaptureAmount(
                    amount = fields.amount,
                    transactionType = fields.transactionType,
                    showCaret = !fields.isNoteFocused,
                )
            },
            form = { CaptureForm(fields, actions) },
            modifier = Modifier.weight(1f),
        )
        if (!isTypingNote) AmountKeypad(amount = fields.amount, onAmountChange = actions.onAmountChange)
        StickyCTA(label = saveButton.label, interaction = saveButton.interaction, onClick = actions.onSave)
    }
}

@Composable
private fun LeaveNoteWhenKeyboardCloses(isKeyboardOpen: Boolean) {
    val focusManager: FocusManager = LocalFocusManager.current

    LaunchedEffect(isKeyboardOpen) {
        if (!isKeyboardOpen) focusManager.clearFocus()
    }
}

@Composable
private fun CaptureForm(fields: CaptureFields, actions: CaptureActions) {
    val scroll: ScrollState = rememberScrollState()

    Column(modifier = Modifier.scrollThumb(scroll).verticalScroll(scroll)) {
        NoteField(
            note = fields.note,
            isFocused = fields.isNoteFocused,
            onNoteChange = actions.onNoteChange,
            onFocusChange = actions.onNoteFocusChange,
        )
        CaptureProperties(fields = fields, actions = actions)
    }
}

@Composable
private fun AmountKeypad(amount: String, onAmountChange: (String) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val append: (String) -> Unit = { digits: String -> onAmountChange((amount + digits).take(MAX_AMOUNT_DIGITS)) }

    Numpad(
        onDigit = { digit: Char -> append(digit.toString()) },
        onDoubleZero = { append("00") },
        onBackspace = { onAmountChange(amount.dropLast(1)) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.s4)
            .padding(bottom = spacing.s2),
    )
}
