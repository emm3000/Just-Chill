package com.emm.justchill.feature.transaction.split

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private const val LABEL: String = "Reparto"

@Composable
internal fun SplitOfferRow(offer: SplitOffer, onSplit: () -> Unit) {
    when (offer) {
        SplitOffer.None -> Unit

        SplitOffer.AfterSaving -> PropertyRow(
            icon = Icons.Outlined.Groups,
            label = LABEL,
            modifier = Modifier
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    disabled()
                }
                .heightIn(min = LocalEmmSpacing.current.s12),
        ) {
            PropertyValue(text = "Guarda tus cambios primero", tone = AmountTone.Mute)
        }

        SplitOffer.Ready -> PropertyRow(
            icon = Icons.Outlined.Groups,
            label = LABEL,
            action = LabeledAction(label = "Repartir el gasto", onClick = onSplit),
        ) {
            PropertyValue(text = "Pagué por todos")
        }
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
