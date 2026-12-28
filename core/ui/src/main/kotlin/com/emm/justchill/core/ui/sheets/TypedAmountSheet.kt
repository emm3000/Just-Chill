package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.amount.toTypedAmount
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.Keypad
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.MainButtonGround
import com.emm.justchill.core.ui.atoms.TypedAmountLine
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val typedAmountSaver: Saver<TypedAmount, String> = Saver(
    save = { typed: TypedAmount -> typed.text },
    restore = { text: String -> TypedAmount(text) },
)

@Composable
fun TypedAmountSheet(
    title: String,
    amount: Money,
    onDone: (Money) -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val inTheColumn: Modifier = Modifier.padding(horizontal = spacing.s5)
    var typed: TypedAmount by key(amount) {
        rememberSaveable(stateSaver = typedAmountSaver) { mutableStateOf(amount.toTypedAmount()) }
    }
    val hasAmount: Boolean = typed.money != Money.Zero
    val close: () -> Unit = { onDone(if (hasAmount) typed.money else amount) }

    EmmSheet(onDismissRequest = close, modifier = modifier) {
        SheetTitle(text = title)
        if (text != null) {
            Text(
                text = text,
                style = LocalEmmType.current.bodyL,
                color = LocalEmmColors.current.textSecondary,
                modifier = inTheColumn,
            )
        }
        TypedAmountLine(typed = typed, modifier = inTheColumn)
        Keypad(
            onKey = { key: KeypadKey -> typed = typed.after(key) },
            modifier = inTheColumn.weight(1f, fill = false),
        )
        MainButton(
            label = "Listo",
            onClick = close,
            ground = MainButtonGround.TextPrimary,
            state = if (hasAmount) ButtonState.Enabled else ButtonState.Disabled,
            modifier = inTheColumn.padding(top = spacing.s2, bottom = spacing.s4),
        )
    }
}

@PreviewAtom
@Composable
private fun TypedAmountSheetPreview() {
    EmmTheme { TypedAmountSheet(title = "¿Cuánto fue?", amount = Money(cents = 1_800L), onDone = {}) }
}
