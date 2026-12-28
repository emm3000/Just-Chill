package com.emm.justchill.feature.transaction.split

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun SplitOfferRow(offer: SplitOffer, onSplit: () -> Unit) {
    when (offer) {
        SplitOffer.None -> Unit
        SplitOffer.AfterSaving -> OfferRow(value = "Guarda primero", enabled = false, onSplit = onSplit)
        SplitOffer.Ready -> OfferRow(value = "Pagué por todos", enabled = true, onSplit = onSplit)
    }
}

@Composable
private fun OfferRow(value: String, enabled: Boolean, onSplit: () -> Unit) {
    PropertyRow(
        icon = Icons.Outlined.Groups,
        label = "Reparto",
        action = LabeledAction(label = "Repartir el gasto", onClick = onSplit),
        enabled = enabled,
    ) {
        PropertyValue(text = value, tone = if (enabled) AmountTone.Neutral else AmountTone.Mute)
    }
}

@PreviewAtom
@Composable
private fun SplitOfferRowPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            SplitOffer.entries.forEach { offer: SplitOffer -> SplitOfferRow(offer = offer, onSplit = {}) }
        }
    }
}
