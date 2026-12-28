package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.rememberFailureToldOncePerCount
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.transaction.capture.PadPrompt

private const val ASK_AMOUNT: String = "¿Cuánto fue?"

@Composable
internal fun padPromptHeight(): Dp = with(LocalDensity.current) { LocalEmmType.current.titleM.lineHeight.toDp() }

@Composable
internal fun PadPromptLine(
    prompt: PadPrompt,
    type: TransactionType,
    attemptCount: Int,
    modifier: Modifier = Modifier,
) {
    val text: String = prompt.textFor(type)
    val toldText: String? = rememberFailureToldOncePerCount(text, attemptCount)
    val style: TextStyle = LocalEmmType.current.titleM

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(padPromptHeight())
            .semantics(mergeDescendants = true) {
                if (prompt.answersATap) liveRegion = LiveRegionMode.Polite
                if (toldText != null) contentDescription = toldText
            },
    ) {
        Text(
            text = text,
            style = style,
            color = LocalEmmColors.current.promptInk(prompt),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize / 2, maxFontSize = style.fontSize),
            modifier = Modifier.semantics { hideFromAccessibility() },
        )
    }
}

private val PadPrompt.answersATap: Boolean
    get() = when (this) {
        PadPrompt.AmountMissing, PadPrompt.AccountMissing, PadPrompt.SaveFailed, PadPrompt.AlreadyNoted,
        PadPrompt.AskCategoryAgain,
        -> true

        PadPrompt.AskAmount, PadPrompt.AskCategory -> false
    }

private fun PadPrompt.textFor(type: TransactionType): String = when (this) {
    PadPrompt.AskAmount, PadPrompt.AmountMissing -> ASK_AMOUNT

    PadPrompt.AccountMissing -> "Crea una cuenta primero"

    PadPrompt.SaveFailed -> "No se guardó. Toca la categoría otra vez"

    PadPrompt.AlreadyNoted -> "Ya lo habías anotado. Toca para anotar otro"

    PadPrompt.AskCategory -> type.savingCategoryQuestion

    PadPrompt.AskCategoryAgain -> when (type) {
        TransactionType.Spend -> "Ya no está guardado. ¿En qué fue?"
        TransactionType.Income -> "Ya no está guardado. ¿De dónde vino?"
    }
}

private fun EmmColors.promptInk(prompt: PadPrompt): Color = when (prompt) {
    PadPrompt.AskAmount -> textSecondary
    PadPrompt.AmountMissing, PadPrompt.AccountMissing, PadPrompt.AlreadyNoted -> warning
    PadPrompt.AskCategory, PadPrompt.AskCategoryAgain -> textPrimary
    PadPrompt.SaveFailed -> danger
}

@PreviewAtom
@Composable
private fun PadPromptLinePreview() {
    EmmTheme {
        PadPromptLine(prompt = PadPrompt.AmountMissing, type = TransactionType.Spend, attemptCount = 1)
    }
}
