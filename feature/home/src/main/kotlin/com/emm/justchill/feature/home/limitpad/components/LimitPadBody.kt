package com.emm.justchill.feature.home.limitpad.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.Keypad
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.TypedAmountLine
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.limitpad.LIMIT_QUESTION
import com.emm.justchill.feature.home.limitpad.LimitAttempt
import com.emm.justchill.feature.home.limitpad.LimitChange
import com.emm.justchill.feature.home.limitpad.LimitPadIntent
import com.emm.justchill.feature.home.limitpad.LimitPadUiState
import com.emm.justchill.feature.home.limitpad.LimitRead
import com.emm.justchill.feature.home.limitpad.hint

@Composable
internal fun LimitPadBody(
    read: LimitRead.Answered,
    state: LimitPadUiState,
    onIntent: (LimitPadIntent) -> Unit,
    onKeepWithoutLimit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    LimitPadLayout(
        question = { LimitQuestion(hint = read.hint()) },
        amount = { TypedAmountLine(typed = state.typed) },
        note = {
            LimitNoteLine(
                read = read,
                attempt = state.attempt,
                attemptCount = state.attemptCount,
                modifier = Modifier.padding(vertical = spacing.s1),
            )
        },
        keypad = {
            Keypad(
                onKey = { key: KeypadKey -> onIntent(LimitPadIntent.KeyPressed(key)) },
                hasPoint = false,
                isEnabled = !state.isSaving,
            )
        },
        actions = {
            LimitActions(
                hasLimit = read.limit != null,
                attempt = state.attempt,
                onIntent = onIntent,
                onKeepWithoutLimit = onKeepWithoutLimit,
            )
        },
        modifier = modifier.padding(horizontal = spacing.s5),
    )
}

@Composable
private fun LimitQuestion(hint: String?) {
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s1),
        modifier = Modifier.fillMaxWidth().padding(bottom = spacing.s2).verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = LIMIT_QUESTION,
            style = type.headlineL.copy(lineBreak = LineBreak.Heading),
            color = LocalEmmColors.current.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        if (hint != null) Text(text = hint, style = type.bodyL, color = LocalEmmColors.current.textSecondary)
    }
}

@Composable
private fun LimitActions(
    hasLimit: Boolean,
    attempt: LimitAttempt,
    onIntent: (LimitPadIntent) -> Unit,
    onKeepWithoutLimit: () -> Unit,
) {
    val isSaving: Boolean = attempt is LimitAttempt.Running

    Column {
        MainButton(
            label = "Usar este límite",
            onClick = { onIntent(LimitPadIntent.UseLimitClicked) },
            state = attempt.mainButtonState(),
        )
        QuietButton(
            label = if (hasLimit) "Quitar el límite" else "Seguir sin límite",
            onClick = { if (hasLimit) onIntent(LimitPadIntent.RemoveLimitClicked) else onKeepWithoutLimit() },
            isEnabled = !isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun LimitAttempt.mainButtonState(): ButtonState = when (this) {
    LimitAttempt.Running(LimitChange.Set) -> ButtonState.Busy
    is LimitAttempt.Running -> ButtonState.Disabled
    LimitAttempt.None, LimitAttempt.Refused, is LimitAttempt.Failed -> ButtonState.Enabled
}
