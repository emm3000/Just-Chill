package com.emm.justchill.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.EmmRowMenu
import com.emm.justchill.core.ui.atoms.EmmRowMenuGlyphSize
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.atoms.color
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.edgeGiveback

@Composable
internal fun AccountRow(row: AccountMonthUi, keptMonth: YearMonth?, onEdit: () -> Unit, onDelete: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val spokenSummary: String = accountSpokenSummary(row, keptMonth)

    Column {
        Hairline(insetStart = spacing.s4, insetEnd = spacing.s4)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.s4,
                    end = spacing.s4 - spacing.edgeGiveback(EmmRowMenuGlyphSize),
                    top = spacing.s2,
                    bottom = spacing.s2,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AccountsRowLayout(
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics { contentDescription = spokenSummary },
                icon = {
                    Icon(
                        imageVector = row.account.type.toIcon(),
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(spacing.s5),
                    )
                },
                title = {
                    Text(
                        text = row.account.name,
                        style = type.bodyL,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                amount = {
                    Text(
                        text = row.net,
                        style = type.amountM,
                        color = row.netTone.toAmountTone().color(colors),
                        softWrap = false,
                    )
                },
                subtitle = {
                    Text(
                        text = accountSubtitle(row.account.type.toLabel(), row.movementCount),
                        style = type.labelM,
                        color = colors.textSecondary,
                    )
                },
                caption = {
                    Text(
                        text = accountNetCaption(keptMonth),
                        style = type.labelM,
                        color = colors.textSecondary,
                    )
                },
            )

            EmmRowMenu(contentDescription = "Opciones de ${row.account.name}", onEdit = onEdit, onDelete = onDelete)
        }
    }
}

internal fun accountSubtitle(typeLabel: String, movementCount: Int): String = when (movementCount) {
    0 -> "Sin movimientos"
    1 -> "$typeLabel · 1 movimiento"
    else -> "$typeLabel · $movementCount movimientos"
}

internal fun accountNetCaption(keptMonth: YearMonth?): String =
    if (keptMonth == null) "este mes" else "en ${SpanishDateFormat.shortMonth(keptMonth.month)}"

internal fun accountSpokenSummary(row: AccountMonthUi, keptMonth: YearMonth?): String = listOf(
    row.account.name,
    accountSubtitle(row.account.type.toLabel(), row.movementCount),
    "Neto ${spokenNetMonth(keptMonth)} ${row.net}",
).joinToString(", ")

private fun spokenNetMonth(keptMonth: YearMonth?): String =
    if (keptMonth == null) "este mes" else "de ${SpanishDateFormat.fullMonth(keptMonth.month)}"

internal fun AccountNetTone.toAmountTone(): AmountTone = when (this) {
    AccountNetTone.Muted -> AmountTone.Mute
    AccountNetTone.Positive -> AmountTone.Pos
    AccountNetTone.Neutral -> AmountTone.Neutral
}

@Preview
@Composable
private fun AccountRowPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            AccountRow(
                row = AccountMonthUi(
                    account = Account(accountId = AccountId("1"), name = "BCP", type = AccountType.Bank),
                    movementCount = 5,
                    net = "+S/ 1,234,567.00",
                    netIsPositive = true,
                ),
                keptMonth = null,
                onEdit = {},
                onDelete = {},
            )
        }
    }
}
