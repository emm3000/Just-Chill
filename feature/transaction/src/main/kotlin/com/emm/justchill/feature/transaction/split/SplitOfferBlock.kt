package com.emm.justchill.feature.transaction.split

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.Block
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun SplitOfferBlock(offer: SplitOffer, onSplit: () -> Unit, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val isReady: Boolean = offer == SplitOffer.Ready

    if (offer == SplitOffer.None) return

    Block(modifier = modifier) {
        Text(text = "¿Pagaste por todos?", style = type.titleM, color = colors.textPrimary)
        Text(
            text = if (isReady) "Repártelo y sabrás quién te debe." else "Guarda los cambios y podrás repartirlo.",
            style = type.bodyM,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = spacing.s1, bottom = spacing.s3),
        )
        NeutralButton(
            label = "Repartir",
            onClick = onSplit,
            state = if (isReady) ButtonState.Enabled else ButtonState.Disabled,
        )
    }
}

@PreviewAtom
@Composable
private fun SplitOfferBlockPreview() {
    EmmTheme {
        Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4)) {
            SplitOffer.entries.forEach { offer: SplitOffer -> SplitOfferBlock(offer = offer, onSplit = {}) }
        }
    }
}
