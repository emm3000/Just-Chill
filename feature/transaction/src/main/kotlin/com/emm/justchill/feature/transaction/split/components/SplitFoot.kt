package com.emm.justchill.feature.transaction.split.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.transaction.split.SPLIT_FAILED
import com.emm.justchill.feature.transaction.split.SplitSavingStep
import com.emm.justchill.feature.transaction.split.SplitSpendPage
import com.emm.justchill.feature.transaction.split.pendingText
import com.emm.justchill.feature.transaction.split.populatedSplitPage
import com.emm.justchill.feature.transaction.split.refusalText
import com.emm.justchill.feature.transaction.split.whatWillHappen

@Composable
internal fun SplitFoot(page: SplitSpendPage.Splitting, onSave: () -> Unit, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val refusal: String? = page.refusalText()
    val pending: String? = page.pendingText()
    val failure: String? = refusal ?: SPLIT_FAILED.takeIf { page.saving.step == SplitSavingStep.Failed }

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s2),
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s2),
    ) {
        when {
            refusal != null -> Unit

            pending != null -> FootText(text = pending, style = type.bodyL, color = colors.textSecondary)

            page.hasAnswer && !page.typed.isPending ->
                FootText(text = page.whatWillHappen(), style = type.titleM, color = colors.textPrimary)
        }
        FailureLine(message = failure, failureCount = page.saving.failureCount)
        MainButton(label = "Guardar el reparto", onClick = onSave, state = page.saveState())
    }
}

@Composable
private fun FootText(text: String, style: TextStyle, color: Color) {
    Text(
        text = text,
        style = style,
        color = color,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private fun SplitSpendPage.Splitting.saveState(): ButtonState = when {
    saving.isLocked -> ButtonState.Busy
    canSave -> ButtonState.Enabled
    else -> ButtonState.Disabled
}

@PreviewAtom
@Composable
private fun SplitFootPreview() {
    EmmTheme { SplitFoot(page = populatedSplitPage(), onSave = {}) }
}
