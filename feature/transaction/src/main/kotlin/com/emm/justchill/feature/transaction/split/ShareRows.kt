package com.emm.justchill.feature.transaction.split

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun ShareRows(
    ownShare: Money,
    shares: List<PersonShare>,
    onShareClick: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    Column {
        PropertyRow(
            icon = Icons.Outlined.AccountCircle,
            label = "Tú",
            modifier = Modifier.heightIn(min = LocalEmmSpacing.current.s12),
        ) {
            PropertyValue(text = ownShare.balanceFormatted())
        }
        shares.forEach { share: PersonShare ->
            PersonShareRow(
                share = share,
                onClick = { onShareClick(share.personName) },
                onRemove = { onRemove(share.personName) },
            )
        }
    }
}

@Composable
private fun PersonShareRow(share: PersonShare, onClick: () -> Unit, onRemove: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = spacing.s4)) {
        PropertyRow(
            icon = Icons.Outlined.Person,
            label = share.personName,
            action = LabeledAction(label = "Cambiar su parte", onClick = onClick),
            modifier = Modifier.weight(1f),
        ) {
            PropertyValue(text = share.amount.balanceFormatted())
        }
        IconBtn(
            icon = Icons.Outlined.Close,
            onClick = onRemove,
            contentDescription = "Quitar a ${share.personName}",
        )
    }
}

private val previewShare: Money = Money(2_000L)

@PreviewAtom
@Composable
private fun ShareRowsPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            ShareRows(
                ownShare = previewShare,
                shares = listOf(PersonShare("Ana", previewShare), PersonShare("María Fernanda", previewShare)),
                onShareClick = {},
                onRemove = {},
            )
        }
    }
}
