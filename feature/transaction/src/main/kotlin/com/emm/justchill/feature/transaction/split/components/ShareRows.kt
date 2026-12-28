package com.emm.justchill.feature.transaction.split.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.atoms.HeaderButton
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.PersonTile
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.edgeGiveback
import com.emm.justchill.feature.transaction.split.SplitSpendIntent
import com.emm.justchill.feature.transaction.split.SplitSpendPage
import com.emm.justchill.feature.transaction.split.populatedSplitPage
import kotlinx.coroutines.flow.map

@Composable
internal fun ShareRows(
    page: SplitSpendPage.Splitting,
    onIntent: (SplitSpendIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pressOnceStill: (() -> Unit) -> Unit = rememberPressOnceStill(page.people.map(SplitPerson::name))

    Column(modifier = modifier) {
        OwnShareRow(share = page.ownShare)
        page.split.shares.forEach { share: PersonShare ->
            key(share.personName) {
                PersonShareRow(
                    share = share,
                    onShareClick = { pressOnceStill { onIntent(SplitSpendIntent.ShareClicked(share.personName)) } },
                    onRemove = { pressOnceStill { onIntent(SplitSpendIntent.PersonRemoved(share.personName)) } },
                )
            }
        }
    }
}

@Composable
private fun OwnShareRow(share: Money) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    ListRow(
        title = "Tú",
        lead = { PersonTile(name = "Tú") },
        end = RowEnd.Controls(edgeGiveback = spacing.edgeGiveback(spacing.s6)) {
            Text(
                text = share.balanceFormatted(),
                style = LocalEmmType.current.amountM,
                color = LocalEmmColors.current.textPrimary,
                maxLines = 1,
                modifier = Modifier.padding(start = spacing.s4, end = spacing.s4 + spacing.s12),
            )
        },
    )
}

@Composable
private fun PersonShareRow(share: PersonShare, onShareClick: () -> Unit, onRemove: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val amount: String = share.amount.balanceFormatted()

    ListRow(
        title = share.personName,
        lead = { PersonTile(name = share.personName) },
        end = RowEnd.Controls(edgeGiveback = spacing.edgeGiveback(spacing.s6)) {
            EmmChip(
                label = amount,
                labelStyle = LocalEmmType.current.amountM,
                spokenLabel = "$amount, cambiar la parte de ${share.personName}",
                onClick = onShareClick,
            )
            HeaderButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Quitar a ${share.personName}",
                onClick = onRemove,
            )
        },
    )
}

@PreviewAtom
@Composable
private fun ShareRowsPreview() {
    EmmTheme { ShareRows(page = populatedSplitPage(), onIntent = {}) }
}
